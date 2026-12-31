import { AccessError } from './owner-access.mjs';
import { classifySanitizedJpeg } from './gemma-adapter.mjs';
import { assessmentKey, readPrivateAssessment } from './private-assessment.mjs';
import jpegTools from './staging-jpeg.cjs';

const maxBytes = 2 * 1024 * 1024;
const ttlSeconds = 24 * 60 * 60;

async function sha256(bytes) {
  return Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256', bytes)),
    (byte) => byte.toString(16).padStart(2, '0')).join('');
}

export async function stagingAllowed(env, identity) {
  if (env.ENABLE_STAGING_UPLOADS !== 'true') return false;
  if ((env.STAGING_TESTER_UIDS ?? '').split(',').map((item) => item.trim()).includes(identity.uid)) return true;
  if (!env.STAGING_TESTER_EMAIL_HASHES) return false;
  const emailHash = await sha256(new TextEncoder().encode(identity.email));
  return env.STAGING_TESTER_EMAIL_HASHES.split(',').includes(emailHash);
}

async function readPhotoBody(request) {
  if (request.headers.get('Content-Type')?.split(';')[0].trim().toLowerCase() !== 'image/jpeg') {
    throw new AccessError(415, 'jpeg_required');
  }
  const length = request.headers.get('Content-Length');
  if (length !== null && (!/^\d+$/.test(length) || Number(length) > maxBytes)) {
    throw new AccessError(413, 'photo_too_large');
  }
  if (!request.body) throw new AccessError(400, 'photo_required');
  const reader = request.body.getReader();
  const chunks = [];
  let size = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      size += value.byteLength;
      if (size > maxBytes) {
        await reader.cancel().catch(() => {});
        throw new AccessError(413, 'photo_too_large');
      }
      chunks.push(value);
    }
  } finally {
    reader.releaseLock();
  }
  const raw = new Uint8Array(size);
  let offset = 0;
  for (const chunk of chunks) {
    raw.set(chunk, offset);
    offset += chunk.byteLength;
  }
  try {
    return jpegTools.sanitizeJpeg(raw);
  } catch {
    throw new AccessError(400, 'invalid_jpeg');
  }
}

function requireStagingStorage(env) {
  if (env.ENABLE_STAGING_UPLOADS !== 'true') throw new AccessError(503, 'workflow_disabled');
  if (typeof env.PRIVATE_PHOTOS?.get !== 'function' || typeof env.PRIVATE_PHOTOS?.put !== 'function'
      || typeof env.PRIVATE_ASSESSMENTS?.get !== 'function' || typeof env.PRIVATE_ASSESSMENTS?.put !== 'function') {
    throw new AccessError(503, 'assessment_storage_not_configured');
  }
}

function bytesKey(uid, reportId, digest) {
  return 'photos:v1:' + encodeURIComponent(uid) + ':' + reportId + ':' + digest;
}

export async function assessStagingUpload(request, env, identity, reportId, classify = classifySanitizedJpeg) {
  requireStagingStorage(env);
  const photo = await readPhotoBody(request);
  const digest = await sha256(photo);
  const key = assessmentKey(identity.uid, reportId);
  const prior = await env.PRIVATE_ASSESSMENTS.get(key, 'json');
  if (prior) {
    if (prior.photoDigest !== digest) throw new AccessError(409, 'report_photo_exists');
    return readPrivateAssessment(env, identity.uid, reportId);
  }
  const result = await classify(env.AI, photo);
  await env.PRIVATE_PHOTOS.put(bytesKey(identity.uid, reportId, digest), photo, { expirationTtl: ttlSeconds });
  await env.PRIVATE_ASSESSMENTS.put(key, JSON.stringify({
    ...result, reportId, ownerUid: identity.uid, photoDigest: digest,
  }), { expirationTtl: ttlSeconds });
  return { ...result, visibility: 'OWNER_ONLY' };
}

export async function loadStagingPhoto(env, identity, reportId) {
  requireStagingStorage(env);
  const stored = await env.PRIVATE_ASSESSMENTS.get(assessmentKey(identity.uid, reportId), 'json');
  if (!stored || stored.ownerUid !== identity.uid || stored.reportId !== reportId
      || !/^[0-9a-f]{64}$/.test(stored.photoDigest ?? '')) {
    throw new AccessError(404, 'photo_not_found');
  }
  const photo = await env.PRIVATE_PHOTOS.get(bytesKey(identity.uid, reportId, stored.photoDigest), 'arrayBuffer');
  if (!photo) throw new AccessError(404, 'photo_not_found');
  return photo;
}
