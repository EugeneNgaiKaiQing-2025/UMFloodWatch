import assert from 'node:assert/strict';
import test from 'node:test';
import { createWorker } from './worker.mjs';

const project = 'um-private-result-test';
const endpoint = 'https://worker.test/v1/reports/sample/assessment';
const now = Math.floor(Date.now() / 1000);
const claims = {
  sub: 'user-one', aud: project, iat: now - 5, auth_time: now - 30,
  email: 'owner@siswa.um.edu.my', email_verified: true,
  firebase: { sign_in_provider: 'password' },
};
const assessment = {
  status: 'COMPLETE', ownerUid: 'user-one', reportId: 'sample',
  label: 'UNCERTAIN', model: '@cf/google/gemma-4-26b-a4b-it',
  photoPath: 'private/synthetic.jpg', providerTrace: 'internal',
};
const request = new Request(endpoint, { headers: { Authorization: 'Bearer fixture.header.signature' } });
const create = (who = claims) => createWorker({
  verifyToken: async () => who,
  requestFirestore: async () => Response.json({ fields: { userId: { stringValue: 'user-one' } } }),
});

test('authenticated owner receives only whitelisted assessment fields and no cache', async () => {
  const store = {
    async get(key, type) {
      assert.equal(key, 'assessments:v1:user-one:sample');
      assert.equal(type, 'json');
      return assessment;
    },
  };
  const response = await create().fetch(request, { FIREBASE_PROJECT_ID: project, PRIVATE_ASSESSMENTS: store });
  assert.equal(response.status, 200);
  assert.equal(response.headers.get('Cache-Control'), 'no-store');
  assert.deepEqual(await response.json(), {
    status: 'COMPLETE', label: 'UNCERTAIN', model: '@cf/google/gemma-4-26b-a4b-it', visibility: 'OWNER_ONLY',
  });
});

test('other verified member cannot read a private assessment, even with its report ID', async () => {
  const store = { get() { assert.fail('Must deny before fetching the assessment'); } };
  const response = await create({ ...claims, sub: 'user-two' }).fetch(request, {
    FIREBASE_PROJECT_ID: project, PRIVATE_ASSESSMENTS: store,
  });
  assert.equal(response.status, 404);
  assert.deepEqual(await response.json(), { error: 'report_not_found' });
});

test('mismatched record ownership never leaks raw result contents', async () => {
  const response = await create().fetch(request, {
    FIREBASE_PROJECT_ID: project,
    PRIVATE_ASSESSMENTS: { async get() { return { ...assessment, ownerUid: 'user-two' }; } },
  });
  assert.equal(response.status, 404);
  assert.deepEqual(await response.json(), { error: 'assessment_not_found' });
});

test('missing storage and incomplete result fail closed', async () => {
  const worker = create();
  const missing = await worker.fetch(request, { FIREBASE_PROJECT_ID: project });
  assert.equal(missing.status, 503);
  const partial = await worker.fetch(request, {
    FIREBASE_PROJECT_ID: project,
    PRIVATE_ASSESSMENTS: { async get() { return { ...assessment, status: 'PENDING' }; } },
  });
  assert.equal(partial.status, 503);
  assert.deepEqual(await partial.json(), { error: 'assessment_unavailable' });
});
