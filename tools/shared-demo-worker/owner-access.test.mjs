import assert from 'node:assert/strict';
import test from 'node:test';
import { generateKeyPair, SignJWT } from 'jose';
import { verifyFirebaseIdToken } from './owner-access.mjs';
import { createWorker } from './worker.mjs';

const project = 'um-owner-preflight-test';
const origin = 'https://worker.test';
const testToken = 'fixture.header.signature';
const env = { FIREBASE_PROJECT_ID: project };
const now = Math.floor(Date.now() / 1000);
const verified = {
  aud: project, sub: 'owner-fixture', iat: now - 30, auth_time: now - 120,
  email: 'owner@siswa.um.edu.my', email_verified: true,
  firebase: { sign_in_provider: 'password' },
};

function request(path, headers = { Authorization: 'Bearer ' + testToken }) {
  return new Request(origin + path, { headers });
}

test('standard JOSE verification accepts a fixture for the requested Firebase issuer and audience', async () => {
  const { privateKey, publicKey } = await generateKeyPair('RS256');
  const token = await new SignJWT(verified)
    .setProtectedHeader({ alg: 'RS256', kid: 'fixture-key' })
    .setIssuer('https://securetoken.google.com/' + project)
    .setExpirationTime(now + 120)
    .sign(privateKey);
  assert.equal((await verifyFirebaseIdToken(token, project, publicKey)).sub, verified.sub);
  await assert.rejects(verifyFirebaseIdToken(token, 'different-firebase-project', publicKey), { status: 401 });
});

test('session accepts a verified UM password account without returning private identity fields', async () => {
  const worker = createWorker({ verifyToken: async () => verified });
  const result = await worker.fetch(request('/v1/session'), env);
  assert.equal(result.status, 200);
  assert.deepEqual(await result.json(), { authorized: true });
  assert.equal(result.headers.get('Cache-Control'), 'no-store');
});

test('no bearer token or no project configuration cannot silently fall back', async () => {
  const worker = createWorker({ verifyToken: async () => { throw new Error('unexpected verifier call'); } });
  assert.equal((await worker.fetch(request('/v1/session', {}), env)).status, 401);
  assert.equal((await worker.fetch(request('/v1/session'), {})).status, 503);
});

test('unverified, non-UM and non-password accounts do not gain report access', async () => {
  const cases = [
    { ...verified, email_verified: false },
    { ...verified, email: 'visitor@example.invalid' },
    { ...verified, firebase: { sign_in_provider: 'anonymous' } },
  ];
  for (const claims of cases) {
    const worker = createWorker({ verifyToken: async () => claims,
      requestFirestore: async () => assert.fail('Firestore was called before the eligibility check') });
    assert.equal((await worker.fetch(request('/v1/reports/sample/access'), env)).status, 403);
  }
});

test('owner check reads only the owner under the caller’s Firebase rules', async () => {
  const worker = createWorker({
    verifyToken: async () => verified,
    requestFirestore: async (url, options) => {
      assert.equal(url.origin, 'https://firestore.googleapis.com');
      assert.equal(url.pathname, '/v1/projects/' + project + '/databases/(default)/documents/flood_reports/sample');
      assert.equal(url.searchParams.get('mask.fieldPaths'), 'userId');
      assert.equal(options.headers.Authorization, 'Bearer ' + testToken);
      assert.equal(options.redirect, 'error');
      return Response.json({ fields: { userId: { stringValue: verified.sub } } });
    },
  });
  const result = await worker.fetch(request('/v1/reports/sample/access'), env);
  assert.equal(result.status, 200);
  assert.deepEqual(await result.json(), { authorized: true });
});

test('another account cannot learn whether a private report exists', async () => {
  const callers = [
    Response.json({ fields: { userId: { stringValue: 'other-owner' } } }),
    new Response(null, { status: 403 }),
    new Response(null, { status: 404 }),
  ];
  for (const response of callers) {
    const worker = createWorker({ verifyToken: async () => verified,
      requestFirestore: async () => response });
    const result = await worker.fetch(request('/v1/reports/sample/access'), env);
    assert.equal(result.status, 404);
    assert.deepEqual(await result.json(), { error: 'report_not_found' });
  }
});

test('Firestore failure denies access without returning upstream details', async () => {
  const worker = createWorker({ verifyToken: async () => verified,
    requestFirestore: async () => { throw new Error('internal details'); } });
  const result = await worker.fetch(request('/v1/reports/sample/access'), env);
  assert.equal(result.status, 503);
  assert.deepEqual(await result.json(), { error: 'report_access_unavailable' });
});
