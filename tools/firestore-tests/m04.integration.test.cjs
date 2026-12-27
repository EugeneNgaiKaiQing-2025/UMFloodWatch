const { test } = require('node:test');
const assert = require('node:assert/strict');
const { spawn, spawnSync } = require('node:child_process');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { initializeApp, deleteApp } = require('firebase/app');
const { initializeAuth, inMemoryPersistence, connectAuthEmulator, createUserWithEmailAndPassword,
  sendEmailVerification, applyActionCode, reload } = require('firebase/auth');
const { getFirestore, connectFirestoreEmulator, doc, setDoc, getDoc, serverTimestamp, GeoPoint, terminate } = require('firebase/firestore');

const projectId = 'umfloodwatch-5b713';
const serviceDirectory = path.resolve(__dirname, '../local-services');
const python = process.env.PYTHON || path.join(serviceDirectory, '.venv', 'Scripts', 'python.exe');

function syntheticJpeg() {
  const generated = spawnSync(python, ['-c', "import io,sys; from PIL import Image; b=io.BytesIO(); Image.new('RGB',(224,224),(90,120,130)).save(b,format='JPEG',quality=85); sys.stdout.buffer.write(b.getvalue())"],
    { encoding: null, maxBuffer: 2 * 1024 * 1024 });
  assert.equal(generated.status, 0, generated.stderr && generated.stderr.toString());
  assert.ok(generated.stdout.length > 100);
  return generated.stdout;
}

async function waitForHealth(url, timeoutMs, child) {
  const deadline = Date.now() + timeoutMs;
  let lastError;
  while (Date.now() < deadline) {
    if (child && child.exitCode !== null) throw new Error(`Local child exited with ${child.exitCode}: ${child.capturedOutput || "no child output"}`);
    try {
      const response = await fetch(url, { signal: AbortSignal.timeout(1500) });
      if (response.ok) return await response.json();
    } catch (error) { lastError = error; }
    await new Promise(resolve => setTimeout(resolve, 500));
  }
  throw lastError || new Error(`Timed out waiting for ${url}`);
}

async function verifyEmail(auth, user, email) {
  await sendEmailVerification(user);
  const response = await fetch(`http://127.0.0.1:9099/emulator/v1/projects/${projectId}/oobCodes`);
  const codes = await response.json();
  const code = codes.oobCodes.find(item => item.email === email && item.requestType === 'VERIFY_EMAIL');
  assert.ok(code, 'Auth Emulator should expose the synthetic verification code');
  await applyActionCode(auth, code.oobCode);
  await reload(user);
  assert.equal(user.emailVerified, true);
  await user.getIdToken(true);
}

test('M04 local model processes a verified owner report through emulator-only trusted adapter', { timeout: 300000 }, async () => {
  assert.ok(fs.existsSync(python), 'Create the documented local Python 3.11 environment first');
  const image = syntheticJpeg();
  let modelProcess = null;
  let adapterProcess = null;
  const modelUrl = 'http://127.0.0.1:8788';
  try {
    let modelHealth;
    try { modelHealth = await waitForHealth(`${modelUrl}/health`, 1500); }
    catch (ignored) {
      modelProcess = spawn(python, [path.join(serviceDirectory, 'model_service.py')], {
        cwd: serviceDirectory, stdio: 'ignore', env: process.env, windowsHide: true
      });
      modelHealth = await waitForHealth(`${modelUrl}/health`, 240000, modelProcess);
    }
    assert.equal(modelHealth.revision, '1fb5408');

    adapterProcess = spawn(process.execPath, [path.join(serviceDirectory, 'server.cjs')], {
      cwd: serviceDirectory, stdio: ['ignore', 'pipe', 'pipe'], windowsHide: true,
      env: { ...process.env, FIRESTORE_EMULATOR_HOST: process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8080',
        FIREBASE_AUTH_EMULATOR_HOST: process.env.FIREBASE_AUTH_EMULATOR_HOST || '127.0.0.1:9099',
        GCLOUD_PROJECT: projectId, FLOODWATCH_LOCAL_PORT: '8787', FLOODWATCH_MODEL_URL: `${modelUrl}/assess` }
    });
    adapterProcess.capturedOutput = '';
    adapterProcess.stdout.on('data', data => { adapterProcess.capturedOutput += data.toString(); });
    adapterProcess.stderr.on('data', data => { adapterProcess.capturedOutput += data.toString(); });
    const health = await waitForHealth('http://127.0.0.1:8787/health', 15000, adapterProcess);
    assert.equal(health.backend, 'local-emulator-only');
    assert.equal(health.projectId, projectId);

    const app = initializeApp({ projectId, apiKey: 'local-test-key' }, `m04-${Date.now()}`);
    const auth = initializeAuth(app, { persistence: inMemoryPersistence });
    connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true });
    const db = getFirestore(app);
    connectFirestoreEmulator(db, '127.0.0.1', 8080);
    const email = `m04-${Date.now()}@siswa.um.edu.my`;
    const zoneId = `m04-zone-${Date.now()}`;
    const reportId = `m04-report-${Date.now()}`;
    try {
      const seed = await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/campus_zones/${zoneId}`, {
        method: 'PATCH', headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
        body: JSON.stringify({ fields: {
          name: { stringValue: 'Synthetic M04 zone' }, zoneType: { stringValue: 'GATE' },
          location: { geoPointValue: { latitude: 3.12, longitude: 101.65 } },
          pedestrianStatus: { stringValue: 'UNKNOWN' }, vehicleStatus: { stringValue: 'UNKNOWN' }
        } })
      });
      assert.equal(seed.ok, true, 'seed only the local Firestore Emulator');

      const { user } = await createUserWithEmailAndPassword(auth, email, 'TestPass123');
      await verifyEmail(auth, user, email);
      const ref = doc(db, 'flood_reports', reportId);
      await setDoc(ref, {
        userId: user.uid, zoneId, incidentType: 'FLOOD', description: 'Synthetic local model test image',
        location: new GeoPoint(3.12, 101.65), photoPath: `reports/${user.uid}/${reportId}/photo.jpg`,
        reportedSeverity: 'MEDIUM', estimatedWaterLevelCm: null, aiSeverity: null, aiSummary: null,
        verificationStatus: 'PENDING', status: 'ACTIVE', createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });

      const token = await user.getIdToken(true);
      const response = await fetch(`http://127.0.0.1:8787/v1/reports/${reportId}/photo`, {
        method: 'POST', headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'image/jpeg' }, body: image
      });
      const outcome = await response.json();
      assert.equal(response.status, 200, JSON.stringify(outcome));
      assert.ok(['ANALYZED', 'REVIEW_REQUIRED'].includes(outcome.verificationStatus));
      assert.equal(outcome.aiSeverity, null);
      assert.equal(outcome.storage, 'local-development-only');
      assert.match(outcome.aiSummary, /does not establish road safety/);
      const stored = await getDoc(ref);
      assert.equal(stored.get('verificationStatus'), outcome.verificationStatus);
      assert.equal(stored.get('aiSeverity'), null);
      assert.equal(stored.get('status'), 'ACTIVE');
    } finally {
      await terminate(db);
      await deleteApp(app);
    }
  } finally {
    if (adapterProcess) adapterProcess.kill();
    if (modelProcess) modelProcess.kill();
  }
});