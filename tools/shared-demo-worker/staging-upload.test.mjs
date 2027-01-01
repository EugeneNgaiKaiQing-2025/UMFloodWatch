import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { createWorker } from './worker.mjs';

const report = 'staging-case';
const project = 'staging-contract-test';
const origin = 'https://stage.test';
const photo = await readFile(new URL('./fixtures/case-01.jpg', import.meta.url));
const wet = await readFile(new URL('./fixtures/case-02.jpg', import.meta.url));

function setup(demo = false, visitorExpiry = null) {
  let classifications = 0;
  const records = new Map();
  const photos = new Map();
  const reviewers = new Set(['reviewer']);
  let reviewed = false;
  const env = {
    FIREBASE_PROJECT_ID: project, ENABLE_STAGING_UPLOADS: 'true',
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
      const uid = token.split('.')[0];
      return { sub: uid, aud: project, iat: now-4, auth_time: now-10, email_verified: true,
        email: uid === 'visitor' ? 'test@example.com'
          : uid === 'staff' ? 'fixture@um.edu.my' : 'fixture@siswa.um.edu.my',
        firebase: { sign_in_provider: 'password' } };
    },
    requestFirestore: async (url, options) => {
      const caller = options.headers.Authorization.split(' ')[1].split('.')[0];
      if (url.pathname.endsWith('/visitor_demo_uploaders/visitor')) {
        return visitorExpiry ? Response.json({ fields: { expiresAt: { timestampValue: visitorExpiry } } })
          : new Response(null, { status: 404 });
      }
      if (url.pathname.includes('/reviewer_roles/')) {
        return reviewers.has(caller) ? Response.json({ fields: { enabled: { booleanValue: true } } })
          : new Response(null, { status: 404 });
      }
      if (url.pathname.includes('/report_publication_reviews/')) {
        return reviewed ? Response.json({ fields: { decision: { stringValue: 'APPROVED' } } })
          : new Response(null, { status: 404 });
      }
      return Response.json({ fields: {
        userId: { stringValue: url.pathname.includes('/vd-visitor-') || url.pathname.endsWith('/visitor-case') ? 'visitor'
          : url.pathname.endsWith('/staff-case') ? 'staff' : 'one' }, status: { stringValue: 'ACTIVE' },
        createdAt: { timestampValue: new Date(Date.now() - 60000).toISOString() },
        description: { stringValue: demo ? 'TEST ONLY synthetic fixture' : 'Water across the road' },
        isSyntheticDemo: { booleanValue: demo },
      } });
    },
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
  return { env, send, photos, records, reviewers, markReviewed: () => { reviewed = true; }, count: () => classifications };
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

test('appointed reviewer can privately inspect a pending DEMO photo', async () => {
  const h = setup(true);
  assert.equal((await h.send('/v1/reports/' + report + '/photo', { method: 'POST', body: photo })).status, 200);
  const path = '/v1/reviewer/reports/' + report + '/photo';
  const image = await h.send(path, { uid: 'reviewer' });
  assert.equal(image.status, 200);
  assert.equal(image.headers.get('Cache-Control'), 'no-store');
  assert.equal((await h.send(path, { uid: 'two' })).status, 403);
  h.markReviewed();
  assert.equal((await h.send(path, { uid: 'reviewer' })).status, 404);
});

test('temporary Visitor grant allows only two owned DEMO slots and never permits publication', async () => {
  const future = new Date(Date.now() + 3600000).toISOString();
  const expired = new Date(Date.now() - 3600000).toISOString();
  const sendPhoto = (fixture, slot) => fixture.send('/v1/reports/' + slot + '/photo',
    { uid: 'visitor', method: 'POST', body: photo });
  assert.equal((await sendPhoto(setup(true), 'vd-visitor-1')).status, 403);
  assert.equal((await sendPhoto(setup(true, expired), 'vd-visitor-1')).status, 403);
  assert.equal((await sendPhoto(setup(false, future), 'vd-visitor-1')).status, 404);
  const h = setup(true, future);
  assert.equal((await sendPhoto(h, 'vd-visitor-1')).status, 200);
  assert.equal((await sendPhoto(h, 'vd-visitor-2')).status, 200);
  assert.equal((await sendPhoto(h, 'vd-visitor-3')).status, 403);
  assert.equal((await sendPhoto(h, report)).status, 404);
  assert.equal((await h.send('/v1/publication/vd-visitor-1', { uid: 'visitor', method: 'POST' })).status, 503);
  assert.equal((await h.send('/v1/reviewer/reports/vd-visitor-1/photo', { uid: 'visitor' })).status, 403);
});

test('verified Visitor can upload a private photo for their own formal report without a DEMO grant', async () => {
  const h = setup();
  const path = '/v1/reports/visitor-case';
  assert.equal((await h.send(path + '/photo', { uid: 'visitor', method: 'POST', body: photo })).status, 200);
  assert.equal((await h.send(path + '/photo', { uid: 'visitor' })).status, 200);
  assert.equal((await h.send(path + '/assessment', { uid: 'visitor' })).status, 200);
  assert.equal((await h.send(path + '/photo', { uid: 'two' })).status, 404);
  assert.equal((await h.send('/v1/reviewer/reports/visitor-case/photo', { uid: 'reviewer' })).status, 200);
  assert.equal((await h.send('/v1/reviewer/reports/visitor-case/photo', { uid: 'visitor' })).status, 403);
});

test('only an appointed reviewer can read the private photo of someone else’s pending report', async () => {
  const h = setup();
  const ownerPhoto = '/v1/reports/' + report + '/photo';
  const reviewPhoto = '/v1/reviewer/reports/' + report + '/photo';
  assert.equal((await h.send(ownerPhoto, { method: 'POST', body: photo })).status, 200);
  assert.equal((await h.send(reviewPhoto, { uid: 'two' })).status, 403);
  const result = await h.send(reviewPhoto, { uid: 'reviewer' });
  assert.equal(result.status, 200);
  assert.equal(result.headers.get('Cache-Control'), 'no-store');
  assert.equal(result.headers.get('Content-Type'), 'image/jpeg');
  assert.equal((await result.arrayBuffer()).byteLength, [...h.photos.values()][0].length);
  assert.equal((await h.send(reviewPhoto, { uid: 'reviewer', method: 'POST' })).status, 405);
  h.reviewers.add('one');
  assert.equal((await h.send(reviewPhoto)).status, 404);
  h.reviewers.delete('reviewer');
  assert.equal((await h.send(reviewPhoto, { uid: 'reviewer' })).status, 403);
  h.reviewers.add('reviewer');
  h.markReviewed();
  assert.equal((await h.send(reviewPhoto, { uid: 'reviewer' })).status, 404);
  assert.equal((await h.send(ownerPhoto)).status, 200);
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

test('ownership, image size and media type are checked before model usage', async () => {
  const h = setup();
  const path = '/v1/reports/' + report + '/photo';
  assert.equal((await h.send(path, { uid: 'two', method: 'POST', body: photo })).status, 404);
  assert.equal((await h.send(path, { method: 'POST', body: photo, type: 'application/octet-stream' })).status, 415);
  assert.equal((await h.send(path, { method: 'POST', body: new Uint8Array(2 * 1024 * 1024 + 1) })).status, 413);
  assert.equal((await h.send(path, { method: 'POST', body: new Uint8Array(8) })).status, 400);
  assert.equal(h.count(), 0);
});

test('missing storage fails closed without analysis', async () => {
  const h = setup();
  delete h.env.PRIVATE_PHOTOS;
  assert.equal((await h.send('/v1/reports/' + report + '/photo', { method: 'POST', body: photo })).status, 503);
  assert.equal(h.count(), 0);
});

test('verified student and staff accounts can upload and read only their own photo without roster membership', async () => {
  const h = setup();
  h.env.STAGING_TESTER_UIDS = 'unrelated-account';
  h.env.STAGING_TESTER_EMAIL_HASHES = '0'.repeat(64);
  for (const [uid, id] of [['one', report], ['staff', 'staff-case']]) {
    const path = '/v1/reports/' + id + '/photo';
    assert.equal((await h.send(path, { uid, method: 'POST', body: photo })).status, 200);
    assert.equal((await h.send(path, { uid })).status, 200);
    assert.equal((await h.send(path, { uid: 'two', method: 'POST', body: photo })).status, 404);
    assert.equal((await h.send(path, { uid: 'two' })).status, 404);
  }
  assert.equal(h.count(), 2);
});
