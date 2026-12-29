const { test } = require("node:test");
const assert = require("node:assert/strict");
const { spawn, spawnSync } = require("node:child_process");
const http = require("node:http");
const net = require("node:net");
const os = require("node:os");
const path = require("node:path");
const fs = require("node:fs/promises");
const { initializeApp, deleteApp } = require("firebase/app");
const { initializeAuth, inMemoryPersistence, connectAuthEmulator, createUserWithEmailAndPassword,
  signInAnonymously, signInWithEmailAndPassword, sendEmailVerification, applyActionCode, reload, signOut, deleteUser } = require("firebase/auth");
const { getFirestore, connectFirestoreEmulator, doc, getDoc, collection, setDoc, serverTimestamp, GeoPoint, terminate } = require("firebase/firestore");

const projectId = "umfloodwatch-5b713";
let baseUrl;
const moderatorToken = "local-test-moderator-token-with-at-least-32-characters";
const backendPath = require.resolve("../local-services/server.cjs");

test("local backend refuses remote emulator or model endpoints", () => {
  const base = { ...process.env, GCLOUD_PROJECT: projectId,
    FIRESTORE_EMULATOR_HOST: "127.0.0.1:8080", FIREBASE_AUTH_EMULATOR_HOST: "127.0.0.1:9099" };
  const remoteEmulator = spawnSync(process.execPath, [backendPath], {
    cwd: require("node:path").resolve(__dirname, "../local-services"), windowsHide: true, encoding: "utf8",
    env: { ...base, FIRESTORE_EMULATOR_HOST: "firestore.googleapis.com:443" }
  });
  assert.notEqual(remoteEmulator.status, 0);
  assert.match(remoteEmulator.stderr, /require Firestore 127\.0\.0\.1:8080 and Auth 127\.0\.0\.1:9099 emulators/);
  const remoteModel = spawnSync(process.execPath, [backendPath], {
    cwd: require("node:path").resolve(__dirname, "../local-services"), windowsHide: true, encoding: "utf8",
    env: { ...base, FLOODWATCH_MODEL_URL: "https://model.example/assess" }
  });
  assert.notEqual(remoteModel.status, 0);
  assert.match(remoteModel.stderr, /image model must use an HTTP loopback address/);
});

async function seed(path, fields) {
  const response = await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
    method: "PATCH", headers: { Authorization: "Bearer owner", "Content-Type": "application/json" }, body: JSON.stringify({ fields })
  });
  assert.equal(response.ok, true, `emulator-only seed failed for ${path}`);
}
async function readAdminField(path, field) {
  const response = await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
    headers: { Authorization: "Bearer owner" }
  });
  assert.equal(response.ok, true, `emulator admin read failed for ${path}`);
  const document = await response.json();
  const value = document.fields && document.fields[field];
  if (!value) return undefined;
  if (Object.prototype.hasOwnProperty.call(value, "booleanValue")) return value.booleanValue;
  if (Object.prototype.hasOwnProperty.call(value, "stringValue")) return value.stringValue;
  return value;
}
async function verifyEmail(auth, user, email) {
  await sendEmailVerification(user);
  const codes = await (await fetch(`http://127.0.0.1:9099/emulator/v1/projects/${projectId}/oobCodes`)).json();
  const code = codes.oobCodes.find(item => item.email === email && item.requestType === "VERIFY_EMAIL");
  assert.ok(code);
  await applyActionCode(auth, code.oobCode);
  await reload(user);
  await user.getIdToken(true);
}
async function waitForHealth(child, timeoutMs = 15000) {
  const deadline = Date.now() + timeoutMs;
  let lastError;
  while (Date.now() < deadline) {
    if (child && child.exitCode !== null) throw new Error(child.capturedOutput || `backend exited ${child.exitCode}`);
    try {
      const response = await fetch(`${baseUrl}/health`, { signal: AbortSignal.timeout(1000) });
      if (response.ok) return response.json();
    } catch (error) { lastError = error; }
    await new Promise(resolve => setTimeout(resolve, 200));
  }
  throw lastError || new Error("backend health timeout");
}
async function freePort() {
  const server = net.createServer();
  await new Promise((resolve, reject) => server.listen(0, "127.0.0.1", resolve).once("error", reject));
  const port = server.address().port;
  await new Promise(resolve => server.close(resolve));
  return port;
}
async function request(path, options = {}) {
  const response = await fetch(baseUrl + path, options);
  let body;
  if ((response.headers.get("content-type") || "").includes("application/json")) body = await response.json();
  else body = Buffer.from(await response.arrayBuffer());
  return { status: response.status, body, headers: response.headers };
}
function jpegFixture() {
  return Buffer.from([0xff,0xd8,0xff,0xe1,0x00,0x08,0x45,0x78,0x69,0x66,0x00,0x00,
    0xff,0xe0,0x00,0x04,0x4a,0x46,0xff,0xda,0x00,0x06,0x01,0x01,0x00,0x00,0x21,0x22,0xff,0xd9]);
}

test("local trusted backend enforces verified identity, private photos and moderator lifecycle", { timeout: 60000 }, async () => {
  const model = http.createServer((req, res) => {
    const chunks = [];
    req.on("data", chunk => chunks.push(chunk));
    req.on("end", () => {
      assert.ok(Buffer.concat(chunks).length > 0);
      if (modelMode === "FAILED") {
        res.writeHead(503, { "content-type": "application/json" });
        res.end(JSON.stringify({ error: "test_model_unavailable" }));
        return;
      }
      res.writeHead(200, { "content-type": "application/json" });
      res.end(JSON.stringify(modelMode === "NON_FLOOD"
        ? { label: "Non Flooded", confidence: 0.96, model: "synthetic-model-fixture", revision: "test-revision" }
        : { label: "Flooded Scene", confidence: 0.86, model: "synthetic-model-fixture", revision: "test-revision" }));
    });
  });
  let modelMode = "FLOOD";
  await new Promise(resolve => model.listen(0, "127.0.0.1", resolve));
  const modelPort = model.address().port;
  const backendPort = await freePort();
  baseUrl = `http://127.0.0.1:${backendPort}`;
  const storageRoot = await fs.mkdtemp(path.join(os.tmpdir(), "um-floodwatch-local-backend-"));
  const backend = spawn(process.execPath, [backendPath], {
    cwd: require("node:path").resolve(__dirname, "../local-services"), windowsHide: true,
    stdio: ["ignore", "pipe", "pipe"], env: { ...process.env,
      FIRESTORE_EMULATOR_HOST: process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8080",
      FIREBASE_AUTH_EMULATOR_HOST: process.env.FIREBASE_AUTH_EMULATOR_HOST || "127.0.0.1:9099",
      GCLOUD_PROJECT: projectId, FLOODWATCH_LOCAL_PORT: String(backendPort),
      FLOODWATCH_MODEL_URL: `http://127.0.0.1:${modelPort}/assess`,
      FLOODWATCH_LOCAL_MODERATOR_TOKEN: moderatorToken, FLOODWATCH_STORAGE_DRIVER: "local",
      FLOODWATCH_STORAGE_ROOT: storageRoot, FLOODWATCH_CONFIRM_THRESHOLD: "2", FLOODWATCH_CLEARED_THRESHOLD: "2" }
  });
  backend.capturedOutput = "";
  backend.stdout.on("data", data => backend.capturedOutput += data.toString());
  backend.stderr.on("data", data => backend.capturedOutput += data.toString());
  const app = initializeApp({ projectId, apiKey: "local-test-key" }, `backend-${Date.now()}`);
  const auth = initializeAuth(app, { persistence: inMemoryPersistence });
  connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });
  const db = getFirestore(app);
  connectFirestoreEmulator(db, "127.0.0.1", 8080);
  const reportId = `backend-report-${Date.now()}`;
  const zoneId = `backend-zone-${Date.now()}`;
  const emailA = `backend-a-${Date.now()}@siswa.um.edu.my`;
  const emailB = `backend-b-${Date.now()}@um.edu.my`;
  let reportOwner;
  let publicReader;
  const createdUsers = [];
  const fixturePaths = [];
  try {
    const health = await waitForHealth(backend);
    assert.equal(health.backend, "local-emulator-only");
    fixturePaths.push(`campus_zones/${zoneId}`, `flood_reports/${reportId}`,
      `public_reports/${reportId}`, `alerts/report_${reportId}`, `report_publication_reviews/${reportId}`);
    await seed(`campus_zones/${zoneId}`, {
      name: { stringValue: "Synthetic Backend Zone" }, zoneType: { stringValue: "GATE" },
      location: { geoPointValue: { latitude: 3.12, longitude: 101.65 } },
      pedestrianStatus: { stringValue: "UNKNOWN" }, vehicleStatus: { stringValue: "UNKNOWN" }
    });
    const first = await createUserWithEmailAndPassword(auth, emailA, "TestPass123");
    reportOwner = first.user;
    createdUsers.push(reportOwner);
    await verifyEmail(auth, reportOwner, emailA);
    const reportRef = doc(db, "flood_reports", reportId);
    await setDoc(reportRef, {
      userId: reportOwner.uid, zoneId, incidentType: "FLOOD", description: "Synthetic report description containing private details",
      location: new GeoPoint(3.120123, 101.650987), photoPath: `reports/${reportOwner.uid}/${reportId}/photo.jpg`,
      reportedSeverity: "MEDIUM", estimatedWaterLevelCm: 12, aiSeverity: null, aiSummary: null,
      verificationStatus: "PENDING", status: "ACTIVE", createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });
    const ownerToken = await reportOwner.getIdToken(true);

    const autoReportId = `auto-report-${Date.now()}`;
    fixturePaths.push(`flood_reports/${autoReportId}`, `public_reports/${autoReportId}`,
      `alerts/report_${autoReportId}`, `report_publication_events/${autoReportId}`,
      `private_report_assets/${autoReportId}`);
    const autoRef = doc(db, "flood_reports", autoReportId);
    await setDoc(autoRef, {
      userId: reportOwner.uid, zoneId, incidentType: "FLOOD", description: "Automatic publication test with private description",
      location: new GeoPoint(3.120123, 101.650987), photoPath: `reports/${reportOwner.uid}/${autoReportId}/photo.jpg`,
      reportedSeverity: "HIGH", estimatedWaterLevelCm: null, aiSeverity: null, aiSummary: null,
      verificationStatus: "PENDING", status: "ACTIVE", createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });
    const ownerVoteRef = doc(db, "flood_reports", autoReportId, "votes", reportOwner.uid);
    await assert.rejects(setDoc(ownerVoteRef, { voteType: "CONFIRM", createdAt: serverTimestamp() }),
      undefined, "a reporter cannot vote on their own incident");
    const autoUpload = await request(`/v1/reports/${autoReportId}/photo`, {
      method: "POST", headers: { Authorization: `Bearer ${ownerToken}`, "content-type": "image/jpeg" }, body: jpegFixture()
    });
    assert.equal(autoUpload.status, 200, JSON.stringify(autoUpload.body));
    assert.equal(autoUpload.body.publicationStatus, "PUBLISHED");
    assert.equal(autoUpload.body.aiAssessment.modelLabel, "Flooded Scene");
    assert.equal(autoUpload.body.aiAssessment.modelVersion, "test-revision");
    const autoPrivate = (await getDoc(autoRef)).data();
    assert.equal(autoPrivate.reportedSeverity, "HIGH", "reported severity remains separate from AI output");
    assert.equal(autoPrivate.aiSeverity, null);
    assert.equal(autoPrivate.aiAssessment.modelId, "synthetic-model-fixture");
    const autoPublicRef = doc(db, "public_reports", autoReportId);
    const autoPublic = (await getDoc(autoPublicRef)).data();
    assert.equal(autoPublic.aiAssessmentStatus, "ANALYZED");
    assert.equal(autoPublic.aiModelLabel, "Flooded Scene");
    assert.equal(autoPublic.aiModelId, "synthetic-model-fixture");
    assert.equal(autoPublic.aiConfidence, 0.86);
    assert.equal(autoPublic.aiModelVersion, "test-revision");
    assert.equal(autoPublic.isSyntheticDemo, false);
    for (const privateField of ["userId", "description", "location", "photoPath", "aiSeverity"]) {
      assert.equal(Object.hasOwn(autoPublic, privateField), false, `${privateField} leaked into automatic public projection`);
    }
    const autoAlertRef = doc(db, "alerts", `report_${autoReportId}`);
    const autoAlert = (await getDoc(autoAlertRef)).data();
    assert.equal(autoAlert.sourceType, "COMMUNITY_ADVISORY");
    assert.equal(autoAlert.isActive, true);
    assert.equal(autoAlert.isSyntheticDemo, false);
    await assert.rejects(setDoc(autoPublicRef, { publicationStatus: "PUBLISHED" }));
    const publishedAgain = await request(`/v1/reports/${autoReportId}/photo`, {
      method: "POST", headers: { Authorization: `Bearer ${ownerToken}`, "content-type": "image/jpeg" }, body: jpegFixture()
    });
    assert.equal(publishedAgain.body.publicationStatus, "PUBLISHED");
    const eventResponse = await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/report_publication_events/${autoReportId}`, {
      headers: { Authorization: "Bearer owner" }
    });
    assert.equal(eventResponse.status, 200, "idempotent retry keeps one publication event");
    const demo = await request(`/v1/moderation/reports/${autoReportId}/publish-demo`, {
      method: "POST", headers: { "x-local-moderator-token": moderatorToken, "content-type": "application/json" }, body: "{}"
    });
    assert.equal(demo.status, 200);
    assert.equal(demo.body.syntheticLabel, "TEST ONLY – Simulated incident");
    assert.equal((await getDoc(autoPublicRef)).get("syntheticLabel"), "TEST ONLY – Simulated incident");
    assert.equal((await getDoc(autoAlertRef)).get("title"), "TEST ONLY – Simulated incident");
    const repeatedDemo = await request("/v1/moderation/reports/" + autoReportId + "/publish-demo", {
      method: "POST", headers: { "x-local-moderator-token": moderatorToken, "content-type": "application/json" }, body: "{}"
    });
    assert.equal(repeatedDemo.status, 200);
    assert.equal(repeatedDemo.body.idempotent, true);
    assert.equal((await getDoc(autoPublicRef)).get("publicationMode"), "SYNTHETIC_DEMO");
    assert.equal((await getDoc(autoAlertRef)).get("isSyntheticDemo"), true);
    assert.equal((await getDoc(autoAlertRef)).get("sourceUrl"), undefined);

    for (const mode of ["NON_FLOOD", "FAILED"]) {
      const heldId = `held-${mode.toLowerCase()}-${Date.now()}`;
      fixturePaths.push(`flood_reports/${heldId}`, `private_report_assets/${heldId}`);
      const heldRef = doc(db, "flood_reports", heldId);
      await setDoc(heldRef, {
        userId: reportOwner.uid, zoneId, incidentType: "FLOOD", description: `Assessment ${mode} fixture`,
        location: new GeoPoint(3.12, 101.65), photoPath: `reports/${reportOwner.uid}/${heldId}/photo.jpg`,
        reportedSeverity: "MEDIUM", estimatedWaterLevelCm: null, aiSeverity: null, aiSummary: null,
        verificationStatus: "PENDING", status: "ACTIVE", createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      modelMode = mode;
      const held = await request(`/v1/reports/${heldId}/photo`, {
        method: "POST", headers: { Authorization: `Bearer ${ownerToken}`, "content-type": "image/jpeg" }, body: jpegFixture()
      });
      assert.equal(held.status, 200);
      assert.equal(held.body.publicationStatus, mode === "FAILED" ? "NOT_PUBLISHED_ASSESSMENT_FAILED" : "NOT_PUBLISHED_REVIEW_REQUIRED");
      assert.equal((await getDoc(doc(db, "public_reports", heldId))).exists(), false);
    }
    const unrelatedId = `unrelated-${Date.now()}`;
    fixturePaths.push(`flood_reports/${unrelatedId}`, `private_report_assets/${unrelatedId}`);
    const unrelatedRef = doc(db, "flood_reports", unrelatedId);
    await setDoc(unrelatedRef, {
      userId: reportOwner.uid, zoneId, incidentType: "BLOCKED_ROAD", description: "Road blockage assessment fixture",
      location: new GeoPoint(3.12, 101.65), photoPath: `reports/${reportOwner.uid}/${unrelatedId}/photo.jpg`,
      reportedSeverity: "MEDIUM", estimatedWaterLevelCm: null, aiSeverity: null, aiSummary: null,
      verificationStatus: "PENDING", status: "ACTIVE", createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });
    modelMode = "FLOOD";
    const unrelated = await request(`/v1/reports/${unrelatedId}/photo`, {
      method: "POST", headers: { Authorization: `Bearer ${ownerToken}`, "content-type": "image/jpeg" }, body: jpegFixture()
    });
    assert.equal(unrelated.body.verificationStatus, "ANALYZED");
    assert.equal(unrelated.body.publicationStatus, "NOT_PUBLISHED_UNRELATED_INCIDENT");
    assert.equal((await getDoc(doc(db, "public_reports", unrelatedId))).exists(), false);
    const expiredId = `expired-${Date.now()}`;
    fixturePaths.push(`flood_reports/${expiredId}`);
    const expiredAt = new Date(Date.now() - 26 * 60 * 60 * 1000).toISOString();
    await seed(`flood_reports/${expiredId}`, {
      userId: { stringValue: reportOwner.uid }, zoneId: { stringValue: zoneId }, incidentType: { stringValue: "FLOOD" },
      description: { stringValue: "Expired integration test fixture" },
      location: { geoPointValue: { latitude: 3.12, longitude: 101.65 } },
      photoPath: { stringValue: `reports/${reportOwner.uid}/${expiredId}/photo.jpg` },
      reportedSeverity: { stringValue: "LOW" }, estimatedWaterLevelCm: { nullValue: null },
      aiSeverity: { nullValue: null }, aiSummary: { nullValue: null },
      verificationStatus: { stringValue: "PENDING" }, status: { stringValue: "ACTIVE" },
      createdAt: { timestampValue: expiredAt }, updatedAt: { timestampValue: expiredAt }
    });
    const expired = await request(`/v1/reports/${expiredId}/photo`, {
      method: "POST", headers: { Authorization: `Bearer ${ownerToken}`, "content-type": "image/jpeg" }, body: jpegFixture()
    });
    assert.equal(expired.status, 410);
    assert.equal(await readAdminField(`flood_reports/${expiredId}`, "status"), "EXPIRED");
    modelMode = "FLOOD";

    const denied = await request(`/v1/moderation/reports/${reportId}/publish`, { method: "POST" });
    assert.equal(denied.status, 403);
    const missingPublicationReview = await request(`/v1/moderation/reports/${reportId}/publish`, {
      method: "POST", headers: { "x-local-moderator-token": moderatorToken, "content-type": "application/json" }, body: "{}"
    });
    assert.equal(missingPublicationReview.status, 400);
    const published = await request(`/v1/moderation/reports/${reportId}/publish`, {
      method: "POST", headers: { "x-local-moderator-token": moderatorToken, "content-type": "application/json" },
      body: JSON.stringify({ reason: "Synthetic test fixture for the manual-review exception path", sourceUrl: "https://example.org/synthetic-test-reference" })
    });
    assert.equal(published.status, 200);
    assert.equal(published.body.publicationStatus, "PUBLISHED");
    assert.equal(await readAdminField(`report_publication_reviews/${reportId}`, "sourceUrl"), "https://example.org/synthetic-test-reference");
    const publicData = (await getDoc(doc(db, "public_reports", reportId))).data();
    assert.equal(publicData.publicationStatus, "PUBLISHED");
    for (const privateField of ["userId", "description", "location", "photoPath", "aiSummary", "aiSeverity"]) {
      assert.equal(Object.hasOwn(publicData, privateField), false, `${privateField} leaked into public projection`);
    }
    const alert = (await getDoc(doc(db, "alerts", `report_${reportId}`))).data();
    assert.equal(alert.isActive, true);
    assert.equal(alert.sourceType, "COMMUNITY_ADVISORY");

    const second = await createUserWithEmailAndPassword(auth, emailB, "TestPass123");
    publicReader = second.user;
    createdUsers.push(publicReader);
    await verifyEmail(auth, publicReader, emailB);
    const publicToken = await publicReader.getIdToken(true);
    await assert.rejects(getDoc(doc(db, "flood_reports", reportId)), error => error.code === "permission-denied");
    const photo = await request(`/v1/reports/${reportId}/photo`, { headers: { Authorization: `Bearer ${publicToken}` } });
    assert.equal(photo.status, 404, "published reports without uploaded photos must not fabricate a photo");

    const voteRef = doc(db, "flood_reports", reportId, "votes", publicReader.uid);
    fixturePaths.push(`flood_reports/${reportId}/votes/${publicReader.uid}`);
    await setDoc(voteRef, { voteType: "CONFIRM", createdAt: serverTimestamp() });
    const aggregation = await request(`/v1/reports/${reportId}/aggregate-votes`, {
      method: "POST", headers: { Authorization: `Bearer ${publicToken}` }
    });
    assert.equal(aggregation.status, 200);
    assert.equal(aggregation.body.confirmCount, 1);
    await assert.rejects(setDoc(voteRef, { voteType: "CLEARED", createdAt: serverTimestamp() }));

    for (const [suffix, voteType, expectedStatus] of [
      ["voter2", "CONFIRM", "UNVERIFIED"],
      ["voter3", "CONFIRM", "COMMUNITY_CONFIRMED"],
      ["voter4", "CLEARED", "COMMUNITY_CONFIRMED"],
      ["voter5", "CLEARED", "CONFLICTING_EVIDENCE"]
    ]) {
      const created = await createUserWithEmailAndPassword(auth, `backend-${suffix}-${Date.now()}@siswa.um.edu.my`, "TestPass123");
      createdUsers.push(created.user);
      await verifyEmail(auth, created.user, created.user.email);
      const token = await created.user.getIdToken(true);
      fixturePaths.push(`flood_reports/${autoReportId}/votes/${created.user.uid}`);
      const vote = doc(db, "flood_reports", autoReportId, "votes", created.user.uid);
      await setDoc(vote, { voteType, createdAt: serverTimestamp() });
      const aggregate = await request(`/v1/reports/${autoReportId}/aggregate-votes`, {
        method: "POST", headers: { Authorization: `Bearer ${token}` }
      });
      assert.equal(aggregate.status, 200);
      assert.equal(aggregate.body.communityStatus, expectedStatus);
      assert.equal(aggregate.body.authoritativeZoneStatusChanged, false);
    }
    assert.equal(await readAdminField(`flood_reports/${autoReportId}`, "status"), "ACTIVE",
      "community votes do not resolve the private incident");
    assert.equal((await getDoc(doc(db, "campus_zones", zoneId))).get("pedestrianStatus"), "UNKNOWN",
      "community votes never change the authoritative zone status");

    const photoUpload = await request(`/v1/reports/${reportId}/photo`, {
      method: "POST", headers: { Authorization: `Bearer ${ownerToken}`, "content-type": "image/jpeg" }, body: jpegFixture()
    });
    assert.equal(photoUpload.status, 200);
    assert.equal(photoUpload.body.verificationStatus, "ANALYZED");
    assert.equal(photoUpload.body.aiSeverity, null);
    const publicPhoto = await request(`/v1/reports/${reportId}/photo`, { headers: { Authorization: `Bearer ${publicToken}` } });
    assert.equal(publicPhoto.status, 200, "verified UM readers may fetch a published report photo through the private proxy");
    assert.equal(publicPhoto.body.includes(Buffer.from("Exif")), false);
    await signOut(auth);
    const ownerSession = await signInWithEmailAndPassword(auth, emailA, "TestPass123");
    await reload(ownerSession.user);
    await ownerSession.user.getIdToken(true);
    const storedReport = (await getDoc(reportRef)).data();
    assert.match(storedReport.aiSummary, /does not establish road safety/);
    await assert.rejects(getDoc(doc(db, "private_report_assets", reportId)), error => error.code === "permission-denied");
    const ownerPhoto = await request(`/v1/reports/${reportId}/photo`, { headers: { Authorization: `Bearer ${ownerToken}` } });
    assert.equal(ownerPhoto.status, 200);
    assert.equal(ownerPhoto.headers.get("cache-control"), "private, no-store");
    assert.equal(ownerPhoto.body.includes(Buffer.from("Exif")), false);

    const guest = await signInAnonymously(auth);
    const guestToken = await guest.user.getIdToken(true);
    const guestPhoto = await request(`/v1/reports/${reportId}/photo`, { headers: { Authorization: `Bearer ${guestToken}` } });
    assert.equal(guestPhoto.status, 403);

    const unsafeStatus = await request(`/v1/moderation/zones/${zoneId}/status`, {
      method: "POST", headers: { "x-local-moderator-token": moderatorToken, "content-type": "application/json" },
      body: JSON.stringify({ pedestrianStatus: "SAFE", reason: "Test should fail safe status", sourceUrl: "https://example.org/synthetic-test-reference", expiresInMinutes: 60 })
    });
    assert.equal(unsafeStatus.status, 400);
    assert.equal((await getDoc(doc(db, "campus_zones", zoneId))).get("pedestrianStatus"), "UNKNOWN");

    await signOut(auth);
    await signInAnonymously(auth);
    const guestPublish = await request(`/v1/moderation/reports/${reportId}/resolve`, {
      method: "POST", headers: { Authorization: `Bearer ${guestToken}`, "content-type": "application/json" },
      body: JSON.stringify({ reason: "guest must not be moderator", sourceUrl: "https://example.org/synthetic-test-reference" })
    });
    assert.equal(guestPublish.status, 403);

    const resolved = await request(`/v1/moderation/reports/${reportId}/resolve`, {
      method: "POST", headers: { "x-local-moderator-token": moderatorToken, "content-type": "application/json" },
      body: JSON.stringify({ reason: "Controlled synthetic test resolution after review", sourceUrl: "https://example.org/synthetic-test-reference" })
    });
    assert.equal(resolved.status, 200);
    await assert.rejects(getDoc(reportRef), error => error.code === "permission-denied");
    assert.equal((await getDoc(doc(db, "public_reports", reportId))).get("status"), "RESOLVED");
    assert.equal(await readAdminField(`alerts/report_${reportId}`, "isActive"), false);
    await signOut(auth);
    const finalOwner = await signInWithEmailAndPassword(auth, emailA, "TestPass123");
    await reload(finalOwner.user);
    await finalOwner.user.getIdToken(true);
    assert.equal((await getDoc(reportRef)).get("status"), "RESOLVED");
  } finally {
    backend.kill();
    await new Promise(resolve => model.close(resolve));
    for (const uid of new Set(createdUsers.map(user => user.uid))) {
      const account = createdUsers.find(user => user.uid === uid);
      if (account) await deleteUser(account).catch(() => {});
    }
    fixturePaths.push(`private_report_assets/${reportId}`);
    for (const path of fixturePaths) {
      await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
        method: "DELETE", headers: { Authorization: "Bearer owner" }
      }).catch(() => {});
    }
    await fs.rm(storageRoot, { recursive: true, force: true });
    await terminate(db);
    await deleteApp(app);
  }
});
