import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { createWorker } from './worker.mjs';

const report = 'staging-case';
const project = 'staging-contract-test';
const origin = 'https://stage.test';
const photo = await readFile(new URL('./fixtures/case-01.jpg', import.meta.url));
const wet = await readFile(new URL('./fixtures/case-02.jpg', import.meta.url));

function setup() {
  let classifications = 0;
  const records = new Map();
  const photos = new Map();
  const env = {
    FIREBASE_PROJECT_ID: project, ENABLE_STAGING_UPLOADS: 'true', STAGING_TESTER_UIDS: 'one,two',
    PRIVATE_ASSESSMENTS: {
      async get(key) { return records.has(key) ? JSON.parse(records.get(key)) : null; },
      async put(key, value, options) { assert.equal(options.expirationTtl, 86400); records.set(key, value); },
    },
    PRIVATE_PHOTOS: {
      async get(key) {
        const bytes = photos.get(key);
        return bytes ? Uint8Array.from(bytes).buffer : null;
      },
      async put(key, bytes, options) { assert.equal(options.expirationTtl, 86400); photos.set(key, bytes); },
    },
  };
  const worker = createWorker({
    verifyToken: async (token) => {
      const now = Math.floor(Date.now() / 1000);
      return { sub: token.split('.')[0], aud: project, iat: now-4, auth_time: now-10,
        email_verified: true, email: 'fixture@siswa.um.edu.my', firebase: { sign_in_provider: 'password' } };
    },
    requestFirestore: async () => Response.json({ fields: { userId: { stringValue: 'one' } } }),
    classify: async (_binding, bytes) => {
      classifications++;
      assert.ok(bytes.length > 0);
      return { status: 'COMPLETE', model: '@cf/google/gemma-4-26b-a4b-it', label: 'FLOODED_ROAD' };
    },
  });
  function send(path, { uid = 'one', method = 'GET', body, type = 'image/jpeg' } = {}) {
    return worker.fetch(new Request(origin + path, { method, body, headers: {
      Authorization: 'Bearer ' + uid + '.fixture.token',
      'Content-Type': type,
    } }), env);
  }
  return { env, send, photos, records, count: () => classifications };
}

test('owner can upload a synthetic JPEG then privately read the stored photo and result', async () => {
  const h = setup();
  const base = '/v1/reports/' + report;
  const upload = await h.send(base + '/photo', { method: 'POST', body: photo });
  assert.equal(upload.status, 200);
  const result = await h.send(base + '/assessment');
  assert.deepEqual(await result.json(), { status: 'COMPLETE', model: '@cf/google/gemma-4-26b-a4b-it',
    label: 'FLOODED_ROAD', visibility: 'OWNER_ONLY' });
  const image = await h.send(base + '/photo');
  assert.equal(image.headers.get('Cache-Control'), 'no-store');
  assert.equal(image.headers.get('Content-Type'), 'image/jpeg');
  assert.equal((await image.arrayBuffer()).byteLength, [...h.photos.values()][0].length);
  assert.equal((await h.send(base + '/photo', { uid: 'two' })).status, 404);
  assert.equal((await h.send(base + '/assessment', { uid: 'two' })).status, 404);
  assert.equal((await h.send('/v1/publication/' + report, { method: 'POST' })).status, 503);
});

test('ordinary repeat is served from private storage; replacement is declined', async () => {
  const h = setup();
  const path = '/v1/reports/' + report + '/photo';
  assert.equal((await h.send(path, { method: 'POST', body: photo })).status, 200);
  assert.equal((await h.send(path, { method: 'POST', body: photo })).status, 200);
  assert.equal((await h.send(path, { method: 'POST', body: wet })).status, 409);
  assert.equal(h.count(), 1);
  assert.equal(h.photos.size, 1);
});

test('owner, staging allowlist, image size and media type are checked before model usage', async () => {
  const h = setup();
  const path = '/v1/reports/' + report + '/photo';
  assert.equal((await h.send(path, { uid: 'two', method: 'POST', body: photo })).status, 404);
  assert.equal((await h.send(path, { method: 'POST', body: photo, type: 'application/octet-stream' })).status, 415);
  assert.equal((await h.send(path, { method: 'POST', body: new Uint8Array(2 * 1024 * 1024 + 1) })).status, 413);
  assert.equal((await h.send(path, { method: 'POST', body: new Uint8Array(8) })).status, 400);
  h.env.STAGING_TESTER_UIDS = 'two';
  assert.equal((await h.send(path, { method: 'POST', body: photo })).status, 403);
  assert.equal(h.count(), 0);
});

test('missing storage fails closed without analysis', async () => {
  const h = setup();
  delete h.env.PRIVATE_PHOTOS;
  assert.equal((await h.send('/v1/reports/' + report + '/photo', { method: 'POST', body: photo })).status, 503);
  assert.equal(h.count(), 0);
});

test('deployment email allowlist uses the verified account email', async () => {
  const h = setup();
  delete h.env.STAGING_TESTER_UIDS;
  const email = new TextEncoder().encode('fixture@siswa.um.edu.my');
  const digest = await crypto.subtle.digest('SHA-256', email);
  h.env.STAGING_TESTER_EMAIL_HASHES = Buffer.from(digest).toString('hex');
  assert.equal((await h.send('/v1/session')).status, 200);
  h.env.STAGING_TESTER_EMAIL_HASHES = '0'.repeat(64);
  assert.equal((await h.send('/v1/session')).status, 403);
});
