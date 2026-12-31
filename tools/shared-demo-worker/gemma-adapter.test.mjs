import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { classifySanitizedJpeg, GEMMA_MODEL } from './gemma-adapter.mjs';

const photos = new URL('./fixtures/', import.meta.url);
const labels = ['FLOODED_ROAD', 'WET_OR_PUDDLE', 'UNCERTAIN'];

test('the binding adapter preserves the verified three-photo categories and returns only an assessment', async () => {
  for (const [index, label] of labels.entries()) {
    const bytes = await readFile(new URL('case-0' + (index + 1) + '.jpg', photos));
    const ai = { async run(model, input) {
      assert.equal(model, GEMMA_MODEL);
      assert.equal(input.messages[0].content[1].image_url.url, 'data:image/jpeg;base64,' + bytes.toString('base64'));
      assert.match(input.messages[0].content[0].text, /whether travel is safe/);
      return { choices: [{ finish_reason: 'stop', message: { content: label } }] };
    } };
    assert.deepEqual(await classifySanitizedJpeg(ai, bytes), { status: 'COMPLETE', model: GEMMA_MODEL, label });
  }
});

test('bad or oversized inputs do not use the AI binding', async () => {
  const ai = { run() { assert.fail('invalid input should be rejected before inference'); } };
  await assert.rejects(classifySanitizedJpeg(ai, new Uint8Array(4)), /invalid_assessment_image/);
  await assert.rejects(classifySanitizedJpeg(ai, new Uint8Array(2 * 1024 * 1024 + 1)), /invalid_assessment_image/);
});

test('model refusal, truncation, and invalid labels do not produce a private result', async () => {
  const photo = await readFile(new URL('case-01.jpg', photos));
  for (const choice of [
    { finish_reason: 'length', message: { content: 'FLOODED_ROAD' } },
    { finish_reason: 'stop', message: { refusal: 'Cannot classify', content: 'FLOODED_ROAD' } },
    { finish_reason: 'stop', message: { content: 'SAFE' } },
  ]) {
    await assert.rejects(
      classifySanitizedJpeg({ run: async () => ({ choices: [choice] }) }, photo),
      /invalid_assessment_response/,
    );
  }
});
