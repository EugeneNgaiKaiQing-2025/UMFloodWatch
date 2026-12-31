import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { classifySanitizedJpeg } from './gemma-adapter.mjs';
import { createWorker } from './worker.mjs';

test('simulated assessment is visible to its uploader only while upload and publication are closed', async () => {
  const project = 'um-staging-contract-test';
  const report = 'synthetic-fixture';
  const createdBy = 'uploader-account';
  const other = 'second-account';
  const now = Math.floor(Date.now() / 1000);
  const photo = await readFile(new URL('./fixtures/case-01.jpg', import.meta.url));
  const ai = {
    async run() {
      return { choices: [{ finish_reason: 'stop', message: { content: 'FLOODED_ROAD' } }] };
    },
  };

  // Seed a result as a test fixture. This test does not implement the upload or queue.
  const result = await classifySanitizedJpeg(ai, photo);
  const record = { ...result, ownerUid: createdBy, reportId: report };
  const env = {
    FIREBASE_PROJECT_ID: project,
    PRIVATE_ASSESSMENTS: {
      async get(key) {
        assert.equal(key, 'assessments:v1:' + createdBy + ':' + report);
        return record;
      },
    },
  };

  const worker = createWorker({
    async verifyToken(token) {
      return {
        aud: project, sub: token === 'owner.test.fixture' ? createdBy : other,
        iat: now - 5, auth_time: now - 30, email: 'fixture@siswa.um.edu.my',
        email_verified: true, firebase: { sign_in_provider: 'password' },
      };
    },
    async requestFirestore() {
      return Response.json({ fields: { userId: { stringValue: createdBy } } });
    },
  });

  const origin = 'https://local.test';
  const assessment = origin + '/v1/reports/' + report + '/assessment';
  const owner = await worker.fetch(new Request(assessment, {
    headers: { Authorization: 'Bearer owner.test.fixture' },
  }), env);
  assert.equal(owner.status, 200);
  assert.deepEqual(await owner.json(), { ...result, visibility: 'OWNER_ONLY' });

  const denied = await worker.fetch(new Request(assessment, {
    headers: { Authorization: 'Bearer other.test.fixture' },
  }), env);
  assert.equal(denied.status, 404);
  assert.equal((await worker.fetch(new Request(assessment), env)).status, 401);

  for (const path of ['/v1/reports/' + report + '/photo', '/v1/publication/' + report]) {
    const response = await worker.fetch(new Request(origin + path, { method: 'POST' }), env);
    assert.equal(response.status, 503);
  }
});
