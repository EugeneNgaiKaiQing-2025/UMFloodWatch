const http = require("node:http");
const crypto = require("node:crypto");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue, Timestamp } = require("firebase-admin/firestore");
const { assessModelResult } = require("./assessment-policy.cjs");
const { sanitizeJpeg } = require("./image-safety.cjs");
const { createImageStorage } = require("./image-storage.cjs");

function isLoopbackEndpoint(value, port) {
  const match = /^127\.0\.0\.1:(\d{1,5})$/.exec(String(value || ""));
  return !!match && Number(match[1]) === port;
}
if (!isLoopbackEndpoint(process.env.FIRESTORE_EMULATOR_HOST, 8080)
    || !isLoopbackEndpoint(process.env.FIREBASE_AUTH_EMULATOR_HOST, 9099)) {
  throw new Error("Local services require Firestore 127.0.0.1:8080 and Auth 127.0.0.1:9099 emulators.");
}
const projectId = process.env.GCLOUD_PROJECT || "umfloodwatch-5b713";
if (!/^umfloodwatch-5b713$/.test(projectId) && !projectId.startsWith("demo-")) {
  throw new Error("Unexpected Firebase project. Local services only accept the UM project emulator or a demo project.");
}
const app = initializeApp({ projectId });
const auth = getAuth(app);
const db = getFirestore(app);
const host = "127.0.0.1";
const port = Number(process.env.FLOODWATCH_LOCAL_PORT || 8787);
const modelUrl = process.env.FLOODWATCH_MODEL_URL || "http://127.0.0.1:8788/assess";
const parsedModelUrl = new URL(modelUrl);
if (parsedModelUrl.protocol !== "http:" || !["127.0.0.1", "localhost"].includes(parsedModelUrl.hostname)) {
  throw new Error("The local image model must use an HTTP loopback address.");
}
const storage = createImageStorage();
const moderatorToken = process.env.FLOODWATCH_LOCAL_MODERATOR_TOKEN || "";
const maxBytes = 2 * 1024 * 1024;

function safeId(value) {
  return typeof value === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(value);
}
function respond(response, status, value) {
  const body = Buffer.from(JSON.stringify(value));
  response.writeHead(status, { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store", "Content-Length": body.length });
  response.end(body);
}
function respondImage(response, image) {
  response.writeHead(200, { "Content-Type": "image/jpeg", "Cache-Control": "private, no-store", "Content-Length": image.length, "X-Content-Type-Options": "nosniff" });
  response.end(image);
}
function readBody(request, limit) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    let tooLarge = false;
    request.on("data", chunk => {
      total += chunk.length;
      if (total > limit) { tooLarge = true; chunks.length = 0; return; }
      if (!tooLarge) chunks.push(chunk);
    });
    request.on("end", () => tooLarge
      ? reject(Object.assign(new Error("payload_too_large"), { status: 413 }))
      : resolve(Buffer.concat(chunks)));
    request.on("error", reject);
  });
}
async function readJson(request, limit = 8192) {
  const bytes = await readBody(request, limit);
  try { return JSON.parse(bytes.toString("utf8")); }
  catch (ignored) { throw Object.assign(new Error("invalid_json"), { status: 400 }); }
}
async function authenticate(request) {
  const match = /^Bearer (.+)$/.exec(request.headers.authorization || "");
  if (!match) throw Object.assign(new Error("unauthorized"), { status: 401 });
  const identity = await auth.verifyIdToken(match[1]);
  const provider = identity.firebase && identity.firebase.sign_in_provider;
  const email = String(identity.email || "").trim().toLowerCase();
  const domain = email.includes("@") ? email.slice(email.lastIndexOf("@") + 1) : "";
  if (!identity.email_verified || provider !== "password"
      || (domain !== "um.edu.my" && domain !== "siswa.um.edu.my")) {
    throw Object.assign(new Error("verified_um_member_required"), { status: 403 });
  }
  return identity;
}
function requireLocalModerator(request) {
  if (moderatorToken.length < 32) throw Object.assign(new Error("local_moderation_disabled"), { status: 503 });
  const supplied = String(request.headers["x-local-moderator-token"] || "");
  const expectedBytes = Buffer.from(moderatorToken);
  const suppliedBytes = Buffer.from(supplied);
  if (expectedBytes.length !== suppliedBytes.length
      || !crypto.timingSafeEqual(expectedBytes, suppliedBytes)) {
    throw Object.assign(new Error("moderator_auth_required"), { status: 403 });
  }
}
async function assessPhoto(buffer) {
  const abort = new AbortController();
  const timeout = setTimeout(() => abort.abort(), 90000);
  try {
    const result = await fetch(modelUrl, { method: "POST", headers: { "Content-Type": "image/jpeg", "Content-Length": String(buffer.length) }, body: buffer, signal: abort.signal });
    if (!result.ok) throw new Error("local_model_unavailable");
    const json = await result.json();
    return assessModelResult(json.label, Number(json.confidence));
  } finally { clearTimeout(timeout); }
}
function safeSource(value) {
  try {
    const url = new URL(String(value || ""));
    return url.protocol === "https:" && url.hostname.length > 3;
  } catch (ignored) { return false; }
}
function incidentLabel(value) {
  return ({ FLOOD: "flooding", BLOCKED_ROAD: "a blocked road", FALLEN_TREE: "a fallen tree" })[value] || "a reported incident";
}
async function publishReport(reportId, input) {
  const reason = typeof input.reason === "string" ? input.reason.trim() : "";
  if (reason.length < 20 || reason.length > 500 || !safeSource(input.sourceUrl)) {
    throw Object.assign(new Error("publication_reason_and_https_source_required"), { status: 400 });
  }
  const reportRef = db.collection("flood_reports").doc(reportId);
  const reportSnapshot = await reportRef.get();
  if (!reportSnapshot.exists) throw Object.assign(new Error("report_not_found"), { status: 404 });
  const report = reportSnapshot.data();
  if (report.status !== "ACTIVE") throw Object.assign(new Error("report_not_active"), { status: 409 });
  if (!safeId(report.zoneId) || !["FLOOD", "BLOCKED_ROAD", "FALLEN_TREE"].includes(report.incidentType)
      || !["LOW", "MEDIUM", "HIGH"].includes(report.reportedSeverity)) {
    throw Object.assign(new Error("report_schema_invalid"), { status: 422 });
  }
  const publicRef = db.collection("public_reports").doc(reportId);
  const alertRef = db.collection("alerts").doc(`report_${reportId}`);
  const reviewRef = db.collection("report_publication_reviews").doc(reportId);
  const zoneSnapshot = await db.collection("campus_zones").doc(report.zoneId).get();
  const zoneName = String(zoneSnapshot.get("name") || "a campus location").replace(/[\r\n<>]/g, " ").slice(0, 120);
  const publicData = {
    zoneId: report.zoneId,
    incidentType: report.incidentType,
    reportedSeverity: report.reportedSeverity,
    createdAt: report.createdAt instanceof Timestamp ? report.createdAt : Timestamp.now(),
    status: "ACTIVE",
    publicationStatus: "PUBLISHED",
    confirmCount: 0,
    clearedCount: 0
  };
  const alertData = {
    zoneId: report.zoneId,
    reportId,
    title: `Reviewed report near ${zoneName}`,
    message: `A reviewed report of ${incidentLabel(report.incidentType)} was published near ${zoneName}. Check current conditions before travelling.`,
    severity: report.reportedSeverity,
    sourceType: "COMMUNITY_REPORT",
    isActive: true,
    createdAt: FieldValue.serverTimestamp(),
    expiresAt: Timestamp.fromMillis(Date.now() + 2 * 60 * 60 * 1000)
  };
  let alreadyPublished = false;
  await db.runTransaction(async transaction => {
    const existingPublic = await transaction.get(publicRef);
    const existingAlert = await transaction.get(alertRef);
    const existingReview = await transaction.get(reviewRef);
    if (existingPublic.exists) {
      if (existingPublic.get("publicationStatus") !== "PUBLISHED") throw Object.assign(new Error("publication_conflict"), { status: 409 });
      alreadyPublished = true;
      if (!existingAlert.exists) transaction.create(alertRef, alertData);
      if (!existingReview.exists) transaction.create(reviewRef, {
        reportId, reason, sourceUrl: input.sourceUrl, reviewedAt: FieldValue.serverTimestamp()
      });
      return;
    }
    transaction.create(publicRef, publicData);
    if (!existingAlert.exists) transaction.create(alertRef, alertData);
    transaction.create(reviewRef, { reportId, reason, sourceUrl: input.sourceUrl, reviewedAt: FieldValue.serverTimestamp() });
  });
  return { reportId, publicationStatus: "PUBLISHED", alertId: `report_${reportId}`, idempotent: alreadyPublished };
}
async function resolveReport(reportId, input) {
  const reason = typeof input.reason === "string" ? input.reason.trim() : "";
  if (reason.length < 20 || reason.length > 500 || !safeSource(input.sourceUrl)) {
    throw Object.assign(new Error("resolution_reason_and_https_source_required"), { status: 400 });
  }
  const reportRef = db.collection("flood_reports").doc(reportId);
  const publicRef = db.collection("public_reports").doc(reportId);
  const alertRef = db.collection("alerts").doc(`report_${reportId}`);
  const reviewRef = db.collection("report_resolution_reviews").doc(reportId);
  let alreadyResolved = false;
  await db.runTransaction(async transaction => {
    const reportSnapshot = await transaction.get(reportRef);
    if (!reportSnapshot.exists) throw Object.assign(new Error("report_not_found"), { status: 404 });
    if (reportSnapshot.get("status") === "RESOLVED") { alreadyResolved = true; return; }
    if (reportSnapshot.get("status") !== "ACTIVE") throw Object.assign(new Error("report_not_active"), { status: 409 });
    const publicSnapshot = await transaction.get(publicRef);
    const alertSnapshot = await transaction.get(alertRef);
    transaction.update(reportRef, { status: "RESOLVED", updatedAt: FieldValue.serverTimestamp() });
    if (publicSnapshot.exists) transaction.update(publicRef, { status: "RESOLVED" });
    if (alertSnapshot.exists) transaction.update(alertRef, { isActive: false });
    transaction.set(reviewRef, { reportId, reason, sourceUrl: input.sourceUrl, reviewedAt: FieldValue.serverTimestamp() });
  });
  return { reportId, status: "RESOLVED", idempotent: alreadyResolved };
}
async function updateZoneStatus(zoneId, input) {
  const allowed = new Set(["UNKNOWN", "CAUTION", "UNSAFE"]);
  const changes = {};
  for (const field of ["pedestrianStatus", "vehicleStatus"]) {
    if (Object.prototype.hasOwnProperty.call(input, field)) {
      if (!allowed.has(input[field])) throw Object.assign(new Error("status_must_be_unknown_caution_or_unsafe"), { status: 400 });
      changes[field] = input[field];
    }
  }
  const reason = typeof input.reason === "string" ? input.reason.trim() : "";
  const ttl = Number(input.expiresInMinutes || 60);
  if (Object.keys(changes).length === 0 || reason.length < 20 || reason.length > 500
      || !safeSource(input.sourceUrl) || !Number.isInteger(ttl) || ttl < 5 || ttl > 360) {
    throw Object.assign(new Error("valid_status_reason_https_source_and_ttl_required"), { status: 400 });
  }
  const zoneRef = db.collection("campus_zones").doc(zoneId);
  const zoneSnapshot = await zoneRef.get();
  if (!zoneSnapshot.exists) throw Object.assign(new Error("zone_not_found"), { status: 404 });
  const expiresAt = Timestamp.fromMillis(Date.now() + ttl * 60 * 1000);
  await db.runTransaction(async transaction => {
    transaction.update(zoneRef, { ...changes, updatedAt: FieldValue.serverTimestamp(), expiresAt });
    const reviewRef = db.collection("campus_zone_reviews").doc();
    transaction.create(reviewRef, { zoneId, ...changes, reason, sourceUrl: input.sourceUrl,
      expiresAt, reviewedAt: FieldValue.serverTimestamp() });
  });
  return { zoneId, ...changes, expiresAt: expiresAt.toDate().toISOString() };
}

const server = http.createServer(async (request, response) => {
  const url = new URL(request.url || "/", "http://127.0.0.1");
  if (request.method === "GET" && url.pathname === "/health") {
    respond(response, 200, { ready: true, backend: "local-emulator-only", projectId, imageStorage: storage.driver });
    return;
  }
  try {
    let match = /^\/v1\/moderation\/reports\/([A-Za-z0-9_-]{1,128})\/(publish|resolve)$/.exec(url.pathname);
    if (request.method === "POST" && match) {
      requireLocalModerator(request);
      const reportId = match[1];
       if (match[2] === "publish") respond(response, 200, await publishReport(reportId, await readJson(request)));
      else respond(response, 200, await resolveReport(reportId, await readJson(request)));
      return;
    }
    match = /^\/v1\/moderation\/zones\/([A-Za-z0-9_-]{1,128})\/status$/.exec(url.pathname);
    if (request.method === "POST" && match) {
      requireLocalModerator(request);
      respond(response, 200, await updateZoneStatus(match[1], await readJson(request)));
      return;
    }
    match = /^\/v1\/reports\/([A-Za-z0-9_-]{1,128})\/aggregate-votes$/.exec(url.pathname);
    if (request.method === "POST" && match) {
      const identity = await authenticate(request);
      const reportId = match[1];
      const voteRef = db.collection("flood_reports").doc(reportId).collection("votes");
      const publicRef = db.collection("public_reports").doc(reportId);
      const [ownVote, publicSnapshot, votesSnapshot] = await Promise.all([
        voteRef.doc(identity.uid).get(), publicRef.get(), voteRef.get()
      ]);
      if (!ownVote.exists || !publicSnapshot.exists || publicSnapshot.get("publicationStatus") !== "PUBLISHED"
          || publicSnapshot.get("status") !== "ACTIVE") {
        respond(response, 409, { error: "active_published_vote_required" });
        return;
      }
      let confirmCount = 0;
      let clearedCount = 0;
      for (const vote of votesSnapshot.docs) {
        if (vote.get("voteType") === "CONFIRM") confirmCount++;
        else if (vote.get("voteType") === "CLEARED") clearedCount++;
      }
      await publicRef.update({ confirmCount, clearedCount, votesUpdatedAt: FieldValue.serverTimestamp() });
      respond(response, 200, { confirmCount, clearedCount });
      return;
    }
    match = /^\/v1\/reports\/([A-Za-z0-9_-]{1,128})\/photo$/.exec(url.pathname);
    if (match && request.method === "GET") {
      const identity = await authenticate(request);
      const reportId = match[1];
      const [privateReport, publicReport, assetSnapshot] = await Promise.all([
        db.collection("flood_reports").doc(reportId).get(),
        db.collection("public_reports").doc(reportId).get(),
        db.collection("private_report_assets").doc(reportId).get()
      ]);
      const isOwner = privateReport.exists && privateReport.get("userId") === identity.uid;
      const isPublished = publicReport.exists && publicReport.get("publicationStatus") === "PUBLISHED"
        && publicReport.get("status") === "ACTIVE";
      if ((!isOwner && !isPublished) || !assetSnapshot.exists) {
        respond(response, 404, { error: "photo_not_found" });
        return;
      }
      const image = await storage.load(assetSnapshot.data());
      respondImage(response, image);
      return;
    }
    if (!match || request.method !== "POST") { respond(response, 404, { error: "not_found" }); return; }
    const identity = await authenticate(request);
    if (!String(request.headers["content-type"] || "").toLowerCase().startsWith("image/jpeg")) {
      respond(response, 415, { error: "jpeg_required" }); return;
    }
    const reportId = match[1];
    const reportRef = db.collection("flood_reports").doc(reportId);
    const snapshot = await reportRef.get();
    if (!snapshot.exists || snapshot.get("userId") !== identity.uid) { respond(response, 404, { error: "report_not_found" }); return; }
    if (snapshot.get("status") !== "ACTIVE") { respond(response, 409, { error: "report_not_active" }); return; }
    const current = snapshot.get("verificationStatus");
    if (current === "ANALYZED" || current === "REVIEW_REQUIRED") {
      respond(response, 200, { verificationStatus: current, aiSummary: snapshot.get("aiSummary") || "Assessment already recorded." });
      return;
    }
    if (current !== "PENDING" && current !== "FAILED") { respond(response, 409, { error: "report_not_assessable" }); return; }
    const assetRef = db.collection("private_report_assets").doc(reportId);
    const existingAsset = await assetRef.get();
    let image;
    let asset;
    if (existingAsset.exists) {
      asset = existingAsset.data();
      image = await storage.load(asset);
    } else {
      const original = await readBody(request, maxBytes);
      if (!original.length) { respond(response, 400, { error: "empty_image" }); return; }
      try { image = sanitizeJpeg(original); }
      catch (error) { respond(response, 415, { error: error.message }); return; }
      if (image.length > maxBytes) { respond(response, 413, { error: "image_too_large" }); return; }
      asset = await storage.save(identity.uid, reportId, image);
      try {
        await assetRef.create({ ...asset, createdAt: FieldValue.serverTimestamp() });
      } catch (error) {
        await storage.remove(asset).catch(() => {});
        throw error;
      }
    }
    let assessment;
    try { assessment = await assessPhoto(image); }
    catch (error) {
      assessment = { verificationStatus: "FAILED", aiSeverity: null,
        aiSummary: "Image review is unavailable. The report remains pending human review." };
    }
    await reportRef.update({ verificationStatus: assessment.verificationStatus, aiSeverity: null,
      aiSummary: assessment.aiSummary, updatedAt: FieldValue.serverTimestamp() });
    respond(response, 200, { verificationStatus: assessment.verificationStatus,
      aiSummary: assessment.aiSummary, storage: storage.driver === "local" ? "local-development-only" : "cloudinary-private", aiSeverity: null });
  } catch (error) {
    const status = Number(error.status) || 500;
    respond(response, status, { error: status < 500 ? error.message : "local_processing_failed" });
  }
});
server.listen(port, host, () => console.log(`Loopback-only UM FloodWatch emulator service listening on http://${host}:${port}`));
