const http = require("node:http");
const crypto = require("node:crypto");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue, Timestamp, GeoPoint } = require("firebase-admin/firestore");
const { assessModelResult } = require("./assessment-policy.cjs");
const { communityStatusForVotes, isFloodLabel, SYNTHETIC_LABEL } = require("./community-policy.cjs");
const { sanitizeJpeg } = require("./image-safety.cjs");
const { createImageStorage } = require("./image-storage.cjs");

// Community publication remains trusted-backend-only and Emulator-only.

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
const storage = createImageStorage(process.env.FLOODWATCH_STORAGE_ROOT
  ? { storageRoot: process.env.FLOODWATCH_STORAGE_ROOT } : {});
const moderatorToken = process.env.FLOODWATCH_LOCAL_MODERATOR_TOKEN || "";
const maxBytes = 2 * 1024 * 1024;
const minAiConfidence = Number(process.env.FLOODWATCH_MIN_AI_CONFIDENCE || 0.70);
const confirmThreshold = Number(process.env.FLOODWATCH_CONFIRM_THRESHOLD || 3);
const clearedThreshold = Number(process.env.FLOODWATCH_CLEARED_THRESHOLD || 3);
const reportTtlMs = Number(process.env.FLOODWATCH_REPORT_TTL_HOURS || 24) * 60 * 60 * 1000;
if (!Number.isFinite(minAiConfidence) || minAiConfidence < 0 || minAiConfidence > 1
    || !Number.isInteger(confirmThreshold) || confirmThreshold < 2
    || !Number.isInteger(clearedThreshold) || clearedThreshold < 2
    || !Number.isFinite(reportTtlMs) || reportTtlMs < 3600000 || reportTtlMs > 168 * 3600000) {
  throw new Error("Invalid local assessment or community demonstration thresholds.");
}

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
    const version = typeof json.revision === "string" ? json.revision
      : typeof json.modelVersion === "string" ? json.modelVersion : "1fb5408";
    return assessModelResult(json.label, Number(json.confidence), minAiConfidence, version, json.model);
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
function reportIsStale(report) {
  return report && report.createdAt instanceof Timestamp && Date.now() - report.createdAt.toMillis() >= reportTtlMs;
}

function validateCommunityReport(reportId, report, zoneSnapshot, expectedUid) {
  if (!report || !safeId(reportId) || !safeId(report.userId) || !safeId(report.zoneId)) return "report_schema_invalid";
  if (expectedUid && report.userId !== expectedUid) return "report_owner_mismatch";
  if (report.status !== "ACTIVE") return "report_not_active";
  if (!["FLOOD", "BLOCKED_ROAD", "FALLEN_TREE"].includes(report.incidentType)
      || !["LOW", "MEDIUM", "HIGH"].includes(report.reportedSeverity)
      || typeof report.description !== "string" || report.description.trim().length < 1 || report.description.length > 2000
      || !(report.location instanceof GeoPoint)
      || !Number.isFinite(report.location.latitude) || Math.abs(report.location.latitude) > 90
      || !Number.isFinite(report.location.longitude) || Math.abs(report.location.longitude) > 180
      || (report.estimatedWaterLevelCm !== null && report.estimatedWaterLevelCm !== undefined
        && (!Number.isInteger(report.estimatedWaterLevelCm) || report.estimatedWaterLevelCm < 0))
      || report.photoPath !== "reports/" + report.userId + "/" + reportId + "/photo.jpg"
      || !(report.createdAt instanceof Timestamp)) return "report_schema_invalid";
  if (reportIsStale(report)) return "report_expired";
  const zone = zoneSnapshot && zoneSnapshot.exists ? zoneSnapshot.data() : null;
  const allowedTypes = ["GATE", "FACULTY", "COLLEGE", "ROAD", "WALKWAY"];
  if (!zone || !allowedTypes.includes(zone.zoneType) || typeof zone.name !== "string"
      || !(zone.location instanceof GeoPoint)) return "zone_not_found_or_invalid";
  return null;
}

function publicProjection(report, mode, syntheticDemo) {
  const assessment = report.aiAssessment && typeof report.aiAssessment === "object" ? report.aiAssessment : {};
  const confidence = Number(assessment.confidence);
  return {
    zoneId: report.zoneId, incidentType: report.incidentType, reportedSeverity: report.reportedSeverity,
    createdAt: report.createdAt, status: "ACTIVE", publicationStatus: "PUBLISHED", publicationMode: mode,
    communityStatus: "UNVERIFIED", confirmCount: 0, clearedCount: 0, votesUpdatedAt: Timestamp.now(),
    isSyntheticDemo: syntheticDemo, syntheticLabel: syntheticDemo ? SYNTHETIC_LABEL : null,
    aiAssessmentStatus: assessment.status || report.verificationStatus || "UNAVAILABLE",
    aiModelLabel: typeof assessment.modelLabel === "string" ? assessment.modelLabel : null,
    aiModelId: assessment.modelId || null,
    aiConfidence: Number.isFinite(confidence) && confidence >= 0 && confidence <= 1 ? confidence : null,
    aiModelVersion: assessment.modelVersion || null,
    aiAssessedAt: assessment.assessedAt instanceof Timestamp ? assessment.assessedAt : null,
    aiAssessmentSummary: report.aiSummary || null,
    aiAssessmentNotice: "AI classification is assistive only. It does not verify location, water depth, current conditions, or safety.",
    publishedAt: FieldValue.serverTimestamp()
  };
}

function makeCommunityAlert(reportId, report, zoneName, syntheticDemo) {
  const message = syntheticDemo
    ? SYNTHETIC_LABEL + ". Synthetic demonstration data only. This is not a real incident or official UM alert."
    : "Community report of " + incidentLabel(report.incidentType) + " near " + zoneName
      + ". AI assessed and unverified by official UM sources. Community feedback does not change authoritative campus risk status.";
  return {
    zoneId: report.zoneId, reportId,
    title: syntheticDemo ? SYNTHETIC_LABEL : "Community advisory near " + zoneName,
    message, severity: report.reportedSeverity, sourceType: "COMMUNITY_ADVISORY",
    communityStatus: "UNVERIFIED", isSyntheticDemo: syntheticDemo,
    syntheticLabel: syntheticDemo ? SYNTHETIC_LABEL : null, isActive: true,
    createdAt: FieldValue.serverTimestamp(), expiresAt: Timestamp.fromMillis(Date.now() + 2 * 60 * 60 * 1000)
  };
}

async function publishCommunityReport(reportId, options = {}) {
  const mode = options.mode || "AI_AUTOMATIC";
  const syntheticDemo = options.syntheticDemo === true;
  const reason = typeof options.reason === "string" ? options.reason.trim() : "";
  if (mode === "MANUAL_REVIEW"
      && (reason.length < 20 || reason.length > 500 || !safeSource(options.sourceUrl))) {
    throw Object.assign(new Error("manual_review_reason_and_https_source_required"), { status: 400 });
  }
  const reportRef = db.collection("flood_reports").doc(reportId);
  const publicRef = db.collection("public_reports").doc(reportId);
  const alertRef = db.collection("alerts").doc("report_" + reportId);
  const eventRef = db.collection("report_publication_events").doc(reportId);
  const reviewRef = db.collection("report_publication_reviews").doc(reportId);
  let idempotent = false;
  let publishedAsDemo = syntheticDemo;
  await db.runTransaction(async transaction => {
    const reportSnapshot = await transaction.get(reportRef);
    if (!reportSnapshot.exists) throw Object.assign(new Error("report_not_found"), { status: 404 });
    const report = reportSnapshot.data();
    const zoneRef = db.collection("campus_zones").doc(report.zoneId || "_invalid");
    const [zoneSnapshot, existingPublic, existingAlert, event, review] = await Promise.all([
      transaction.get(zoneRef), transaction.get(publicRef), transaction.get(alertRef),
      transaction.get(eventRef), transaction.get(reviewRef)
    ]);
    const invalid = validateCommunityReport(reportId, report, zoneSnapshot);
    if (invalid) throw Object.assign(new Error(invalid), { status: invalid === "report_expired" ? 410 : 422 });
    if (mode === "AI_AUTOMATIC") {
      const assessment = report.aiAssessment || {};
      if (report.incidentType !== "FLOOD" || report.verificationStatus !== "ANALYZED" || assessment.status !== "ANALYZED"
          || !isFloodLabel(assessment.modelLabel)) {
        throw Object.assign(new Error("eligible_ai_assessment_required"), { status: 409 });
      }
    }
    if (syntheticDemo && report.verificationStatus !== "ANALYZED") {
      throw Object.assign(new Error("analyzed_report_required_for_demo_publication"), { status: 409 });
    }
    const isDemo = syntheticDemo || report.isSyntheticDemo === true;
    const publicationMode = isDemo ? "SYNTHETIC_DEMO" : mode;
    publishedAsDemo = isDemo;
    const zoneName = String(zoneSnapshot.get("name")).replace(/[\r\n<>]/g, " ").slice(0, 120);
    const alert = makeCommunityAlert(reportId, { ...report, isSyntheticDemo: isDemo }, zoneName, isDemo);
    if (existingPublic.exists && existingPublic.get("publicationStatus") !== "PUBLISHED") {
      throw Object.assign(new Error("publication_conflict"), { status: 409 });
    }
    if (existingPublic.exists) {
      idempotent = true;
      if (isDemo && (existingPublic.get("isSyntheticDemo") !== true
          || existingPublic.get("syntheticLabel") !== SYNTHETIC_LABEL
          || existingPublic.get("publicationMode") !== "SYNTHETIC_DEMO")) {
        transaction.update(publicRef, { isSyntheticDemo: true, syntheticLabel: SYNTHETIC_LABEL, publicationMode: "SYNTHETIC_DEMO" });
      }
      if (!existingAlert.exists) transaction.create(alertRef, alert);
      else if (isDemo && (existingAlert.get("isSyntheticDemo") !== true
          || existingAlert.get("syntheticLabel") !== SYNTHETIC_LABEL
          || existingAlert.get("title") !== SYNTHETIC_LABEL)) {
        transaction.update(alertRef, { title: SYNTHETIC_LABEL, message: alert.message,
          isSyntheticDemo: true, syntheticLabel: SYNTHETIC_LABEL, sourceType: "COMMUNITY_ADVISORY" });
      }
    } else {
      transaction.create(publicRef, publicProjection(report, publicationMode, isDemo));
      transaction.create(alertRef, alert);
    }
    if (isDemo && (report.isSyntheticDemo !== true || report.syntheticLabel !== SYNTHETIC_LABEL)) {
      transaction.update(reportRef, { isSyntheticDemo: true, syntheticLabel: SYNTHETIC_LABEL,
        syntheticMarkedAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() });
    }
    if (mode === "MANUAL_REVIEW") {
      if (!review.exists) transaction.create(reviewRef, { reportId, reason, sourceUrl: options.sourceUrl,
        reviewedAt: FieldValue.serverTimestamp() });
    } else if (isDemo && event.exists
        && (event.get("publicationMode") !== "SYNTHETIC_DEMO" || event.get("isSyntheticDemo") !== true)) {
      transaction.update(eventRef, { publicationMode: "SYNTHETIC_DEMO", isSyntheticDemo: true,
        updatedAt: FieldValue.serverTimestamp() });
    } else if (!event.exists) {
      transaction.create(eventRef, { reportId, publicationMode, isSyntheticDemo: isDemo,
        createdAt: FieldValue.serverTimestamp() });
    }
  });
  return { reportId, publicationStatus: "PUBLISHED", communityStatus: "UNVERIFIED",
    syntheticLabel: publishedAsDemo ? SYNTHETIC_LABEL : null, alertId: "report_" + reportId, idempotent };
}

async function publishReport(reportId, input) {
  return publishCommunityReport(reportId, { mode: "MANUAL_REVIEW", reason: input.reason, sourceUrl: input.sourceUrl });
}

async function publishSyntheticDemo(reportId) {
  return publishCommunityReport(reportId, { mode: "SYNTHETIC_DEMO", syntheticDemo: true });
}

async function expireReportIfStale(reportId) {
  const reportRef = db.collection("flood_reports").doc(reportId);
  const publicRef = db.collection("public_reports").doc(reportId);
  const alertRef = db.collection("alerts").doc("report_" + reportId);
  return db.runTransaction(async transaction => {
    const report = await transaction.get(reportRef);
    if (!report.exists || report.get("status") !== "ACTIVE" || !reportIsStale(report.data())) return false;
    const [publicSnapshot, alert] = await Promise.all([transaction.get(publicRef), transaction.get(alertRef)]);
    transaction.update(reportRef, { status: "EXPIRED", updatedAt: FieldValue.serverTimestamp() });
    if (publicSnapshot.exists) transaction.update(publicRef, { status: "EXPIRED", communityStatus: "EXPIRED", expiredAt: FieldValue.serverTimestamp() });
    if (alert.exists) transaction.update(alertRef, { isActive: false, communityStatus: "EXPIRED", expiredAt: FieldValue.serverTimestamp() });
    return true;
  });
}

async function expireStaleReports() {
  const active = await db.collection("flood_reports").where("status", "==", "ACTIVE").limit(200).get();
  let expired = 0;
  for (const report of active.docs) if (reportIsStale(report.data()) && await expireReportIfStale(report.id)) expired++;
  return { expired };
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
    if (publicSnapshot.exists) transaction.update(publicRef, { status: "RESOLVED", communityStatus: "RESOLVED" });
    if (alertSnapshot.exists) transaction.update(alertRef, { isActive: false, communityStatus: "RESOLVED" });
    transaction.set(reviewRef, { reportId, reason, sourceUrl: input.sourceUrl, reviewedAt: FieldValue.serverTimestamp() });
  });
  return { reportId, status: "RESOLVED", communityStatus: "RESOLVED", idempotent: alreadyResolved };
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
    respond(response, 200, { ready: true, backend: "local-emulator-only", projectId, imageStorage: storage.driver,
      automaticCommunityPublication: true, minimumAiConfidence: minAiConfidence,
      confirmThreshold, clearedThreshold, reportTtlHours: reportTtlMs / 3600000 });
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
    match = /^\/v1\/moderation\/reports\/([A-Za-z0-9_-]{1,128})\/publish-demo$/.exec(url.pathname);
    if (request.method === "POST" && match) {
      requireLocalModerator(request);
      await readJson(request);
      respond(response, 200, await publishSyntheticDemo(match[1]));
      return;
    }
    if (request.method === "POST" && url.pathname === "/v1/moderation/expire-stale") {
      requireLocalModerator(request);
      await readJson(request).catch(() => ({}));
      respond(response, 200, await expireStaleReports());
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
      await expireReportIfStale(reportId);
      const voteRef = db.collection("flood_reports").doc(reportId).collection("votes");
      const publicRef = db.collection("public_reports").doc(reportId);
      const reportRef = db.collection("flood_reports").doc(reportId);
      const alertRef = db.collection("alerts").doc(`report_${reportId}`);
      const counts = await db.runTransaction(async transaction => {
        const [reportSnapshot, publicSnapshot, ownVote, votesSnapshot, alertSnapshot] = await Promise.all([
          transaction.get(reportRef), transaction.get(publicRef), transaction.get(voteRef.doc(identity.uid)),
          transaction.get(voteRef), transaction.get(alertRef)
        ]);
        if (!reportSnapshot.exists || !publicSnapshot.exists || !ownVote.exists
            || reportSnapshot.get("status") !== "ACTIVE" || publicSnapshot.get("status") !== "ACTIVE"
            || publicSnapshot.get("publicationStatus") !== "PUBLISHED") {
          throw Object.assign(new Error("active_published_vote_required"), { status: 409 });
        }
        let confirmCount = 0;
        let clearedCount = 0;
        for (const vote of votesSnapshot.docs) {
          if (vote.id === reportSnapshot.get("userId")) continue;
          if (!(vote.get("createdAt") instanceof Timestamp)) continue;
          if (vote.get("voteType") === "CONFIRM") confirmCount++;
          else if (vote.get("voteType") === "CLEARED") clearedCount++;
        }
        const communityStatus = communityStatusForVotes(confirmCount, clearedCount, confirmThreshold, clearedThreshold);
        transaction.update(publicRef, { confirmCount, clearedCount, communityStatus,
          votesUpdatedAt: FieldValue.serverTimestamp() });
        if (alertSnapshot.exists && alertSnapshot.get("isActive") === true) {
          transaction.update(alertRef, { confirmCount, clearedCount, communityStatus });
        }
        return { confirmCount, clearedCount, communityStatus, confirmThreshold, clearedThreshold,
          authoritativeZoneStatusChanged: false };
      });
      respond(response, 200, counts);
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
    if (await expireReportIfStale(reportId)) { respond(response, 410, { error: "report_expired" }); return; }
    const report = (await reportRef.get()).data();
    const zoneSnapshot = await db.collection("campus_zones").doc(report.zoneId || "_invalid").get();
    const invalid = validateCommunityReport(reportId, report, zoneSnapshot, identity.uid);
    if (invalid) { respond(response, invalid === "report_expired" ? 410 : 422, { error: invalid }); return; }
    const current = report.verificationStatus;
    if (current === "ANALYZED" || current === "REVIEW_REQUIRED") {
      let publicationStatus = "NOT_PUBLISHED_REVIEW_REQUIRED";
      const storedAssessment = report.aiAssessment || {};
      if (current === "ANALYZED" && report.incidentType === "FLOOD"
          && storedAssessment.status === "ANALYZED" && isFloodLabel(storedAssessment.modelLabel)) {
        try { await publishCommunityReport(reportId, { mode: "AI_AUTOMATIC" }); publicationStatus = "PUBLISHED"; }
        catch (error) { publicationStatus = "PENDING_RETRY"; console.warn("Automatic publication retry deferred: " + String(error.message || "publication_error")); }
      } else if (current === "ANALYZED" && report.incidentType !== "FLOOD") publicationStatus = "NOT_PUBLISHED_UNRELATED_INCIDENT";
      respond(response, 200, { verificationStatus: current, aiSummary: report.aiSummary || "Assessment already recorded.",
        aiAssessment: storedAssessment, publicationStatus, storage: "existing-private-asset", aiSeverity: null });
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
        modelLabel: null, confidence: null, modelVersion: "1fb5408",
        aiSummary: "Image assessment failed. The report remains unverified and requires review." };
    }
    const aiAssessment = { modelLabel: assessment.modelLabel || null,
      confidence: Number.isFinite(assessment.confidence) ? assessment.confidence : null,
      modelId: assessment.modelId || "unknown",
      modelVersion: assessment.modelVersion || "1fb5408",
      assessedAt: FieldValue.serverTimestamp(), status: assessment.verificationStatus };
    await reportRef.update({ verificationStatus: assessment.verificationStatus, aiSeverity: null,
      aiSummary: assessment.aiSummary, aiAssessment, updatedAt: FieldValue.serverTimestamp() });
    let publicationStatus = "NOT_PUBLISHED_REVIEW_REQUIRED";
    if (assessment.verificationStatus === "ANALYZED" && report.incidentType === "FLOOD"
        && isFloodLabel(assessment.modelLabel)) {
      try { await publishCommunityReport(reportId, { mode: "AI_AUTOMATIC" }); publicationStatus = "PUBLISHED"; }
      catch (error) { publicationStatus = "PENDING_RETRY"; console.warn("Automatic publication deferred: " + String(error.message || "publication_error")); }
    } else if (assessment.verificationStatus === "FAILED") publicationStatus = "NOT_PUBLISHED_ASSESSMENT_FAILED";
    else if (assessment.verificationStatus === "ANALYZED" && report.incidentType !== "FLOOD") {
      publicationStatus = "NOT_PUBLISHED_UNRELATED_INCIDENT";
    }
    respond(response, 200, { verificationStatus: assessment.verificationStatus,
      aiSummary: assessment.aiSummary, aiAssessment: { ...aiAssessment, assessedAt: undefined }, publicationStatus,
      storage: storage.driver === "local" ? "local-development-only" : "cloudinary-private", aiSeverity: null });
  } catch (error) {
    const status = Number(error.status) || 500;
    respond(response, status, { error: status < 500 ? error.message : "local_processing_failed" });
  }
});
server.listen(port, host, () => console.log(`Loopback-only UM FloodWatch emulator service listening on http://${host}:${port}`));
const expirySweep = setInterval(() => {
  expireStaleReports().catch(error => console.warn("Local stale-report sweep failed: " + String(error.message || "sweep_error")));
}, 60000);
expirySweep.unref();
