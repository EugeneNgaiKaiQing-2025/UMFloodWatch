const http = require("node:http");
const fs = require("node:fs");
const path = require("node:path");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { assessModelResult } = require("./assessment-policy.cjs");

if (!process.env.FIRESTORE_EMULATOR_HOST || !process.env.FIREBASE_AUTH_EMULATOR_HOST) {
  throw new Error("Local services refuse to start without both Firebase Auth and Firestore emulator host variables.");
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
const storageRoot = path.join(__dirname, "data", "private_reports");
const maxBytes = 2 * 1024 * 1024;

function safeId(value) {
  return typeof value === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(value);
}
function respond(response, status, value) {
  const body = Buffer.from(JSON.stringify(value));
  response.writeHead(status, { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store", "Content-Length": body.length });
  response.end(body);
}
function readBody(request) {
  return new Promise((resolve, reject) => {
    const chunks = []; let total = 0;
    request.on("data", chunk => {
      total += chunk.length;
      if (total > maxBytes) { reject(Object.assign(new Error("image_too_large"), { status: 413 })); request.destroy(); return; }
      chunks.push(chunk);
    });
    request.on("end", () => resolve(Buffer.concat(chunks)));
    request.on("error", reject);
  });
}
async function authenticate(request) {
  const match = /^Bearer (.+)$/.exec(request.headers.authorization || "");
  if (!match) throw Object.assign(new Error("unauthorized"), { status: 401 });
  const identity = await auth.verifyIdToken(match[1]);
  const provider = identity.firebase && identity.firebase.sign_in_provider;
  if (!identity.email_verified || provider !== "password") throw Object.assign(new Error("verified_email_required"), { status: 403 });
  return identity;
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

const server = http.createServer(async (request, response) => {
  if (request.method === "GET" && request.url === "/health") {
    respond(response, 200, { ready: true, backend: "local-emulator-only", projectId });
    return;
  }
  const match = /^\/v1\/reports\/([A-Za-z0-9_-]{1,128})\/photo$/.exec(request.url || "");
  if (request.method !== "POST" || !match) { respond(response, 404, { error: "not_found" }); return; }
  try {
    const identity = await authenticate(request);
    if (!String(request.headers["content-type"] || "").toLowerCase().startsWith("image/jpeg")) {
      respond(response, 415, { error: "jpeg_required" }); return;
    }
    const reportId = match[1];
    const ref = db.collection("flood_reports").doc(reportId);
    const snapshot = await ref.get();
    if (!snapshot.exists || snapshot.get("userId") !== identity.uid) { respond(response, 404, { error: "report_not_found" }); return; }
    const current = snapshot.get("verificationStatus");
    if (snapshot.get("status") !== "ACTIVE") { respond(response, 409, { error: "report_not_active" }); return; }
    if (current === "ANALYZED" || current === "REVIEW_REQUIRED") {
      respond(response, 200, { verificationStatus: current, aiSummary: snapshot.get("aiSummary") || "Assessment already recorded." }); return;
    }
    if (current !== "PENDING" && current !== "FAILED") { respond(response, 409, { error: "report_not_assessable" }); return; }
    const image = await readBody(request);
    if (!image.length) { respond(response, 400, { error: "empty_image" }); return; }
    const destination = path.join(storageRoot, identity.uid, reportId + ".jpg");
    fs.mkdirSync(path.dirname(destination), { recursive: true });
    fs.writeFileSync(destination, image, { mode: 0o600 });
    let assessment;
    try { assessment = await assessPhoto(image); }
    catch (error) {
      assessment = { verificationStatus: "FAILED", aiSeverity: null,
        aiSummary: "Local image model is unavailable or failed. No flood or safety conclusion was recorded." };
    }
    await ref.update({ verificationStatus: assessment.verificationStatus, aiSeverity: null,
      aiSummary: assessment.aiSummary, updatedAt: FieldValue.serverTimestamp() });
    respond(response, 200, { verificationStatus: assessment.verificationStatus, aiSummary: assessment.aiSummary,
      storage: "local-development-only", aiSeverity: null });
  } catch (error) {
    const status = Number(error.status) || 500;
    respond(response, status, { error: status < 500 ? error.message : "local_processing_failed" });
  }
});
server.listen(port, host, () => console.log(`Loopback-only UM FloodWatch emulator service listening on http://${host}:${port}`));
