import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import worker from './worker.mjs';

const url = 'https://local.invalid';
const unused = () => { throw new Error('Preflight must not call a binding'); };
const bindings = { AI: { run: unused }, PRIVATE_PHOTOS: { put: unused } };

test('readiness reports binding presence without calling Firebase, AI, or storage', async () => {
  const response = await worker.fetch(new Request(url + '/health'), bindings);
  assert.equal(response.status, 200);
  assert.equal(response.headers.get('Cache-Control'), 'no-store');
  assert.deepEqual(await response.json(), {
    mode: 'preflight', aiBindingPresent: true, photoBindingPresent: true,
    uploadsEnabled: false, automaticPublicationEnabled: false,
  });
});

test('photo upload and publication stay disabled even when bindings exist', async () => {
  for (const path of ['/v1/reports/id/photo', '/v1/publication/id']) {
    const response = await worker.fetch(new Request(url + path, { method: 'POST' }), bindings);
    assert.equal(response.status, 503);
  }
});

test('readiness rejects write methods and does not imply missing bindings exist', async () => {
  const blocked = await worker.fetch(new Request(url + '/health', { method: 'POST' }), {});
  assert.equal(blocked.status, 405);
  const result = await (await worker.fetch(new Request(url + '/health'), {})).json();
  assert.equal(result.aiBindingPresent, false);
  assert.equal(result.photoBindingPresent, false);
});

test('Worker configuration has no public route or preview URL', async () => {
  const config = JSON.parse(await readFile(new URL('./wrangler.json', import.meta.url), 'utf8'));
  assert.equal(config.workers_dev, false);
  assert.equal(config.preview_urls, false);
  assert.equal(config.routes, undefined);
});
