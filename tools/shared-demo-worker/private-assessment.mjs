import { AccessError } from './owner-access.mjs';
import { GEMMA_MODEL, isGemmaLabel } from './gemma-adapter.mjs';

export function assessmentKey(uid, reportId) {
  return 'assessments:v1:' + encodeURIComponent(uid) + ':' + reportId;
}

export async function readPrivateAssessment(env, uid, reportId) {
  if (typeof env.PRIVATE_ASSESSMENTS?.get !== 'function') {
    throw new AccessError(503, 'assessment_storage_not_configured');
  }
  const key = assessmentKey(uid, reportId);
  let stored;
  try {
    stored = await env.PRIVATE_ASSESSMENTS.get(key, 'json');
  } catch {
    throw new AccessError(503, 'assessment_unavailable');
  }
  if (!stored || stored.ownerUid !== uid || stored.reportId !== reportId) {
    throw new AccessError(404, 'assessment_not_found');
  }
  if (stored.status !== 'COMPLETE' || stored.model !== GEMMA_MODEL || !isGemmaLabel(stored.label)) {
    throw new AccessError(503, 'assessment_unavailable');
  }
  return { status: 'COMPLETE', label: stored.label, model: GEMMA_MODEL, visibility: 'OWNER_ONLY' };
}
