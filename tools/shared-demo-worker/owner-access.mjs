import { createRemoteJWKSet, jwtVerify } from 'jose';

const firebaseKeys = createRemoteJWKSet(
  new URL('https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com'),
  { timeoutDuration: 4500 },
);
const umDomains = new Set(['um.edu.my', 'siswa.um.edu.my']);
const invalidTokenCodes = new Set([
  'ERR_JWT_EXPIRED', 'ERR_JWT_CLAIM_VALIDATION_FAILED', 'ERR_JWT_INVALID',
  'ERR_JWS_INVALID', 'ERR_JWS_SIGNATURE_VERIFICATION_FAILED',
  'ERR_JOSE_ALG_NOT_ALLOWED', 'ERR_JWKS_NO_MATCHING_KEY',
]);

export class AccessError extends Error {
  constructor(status, code) {
    super(code);
    this.status = status;
    this.code = code;
  }
}

export function firebaseProjectId(env) {
  const id = env.FIREBASE_PROJECT_ID;
  if (typeof id !== 'string' || !/^[a-z][a-z0-9-]{4,28}[a-z0-9]$/.test(id) || id.startsWith('demo-')) {
    throw new AccessError(503, 'identity_not_configured');
  }
  return id;
}

export async function verifyFirebaseIdToken(token, projectId, keys = firebaseKeys) {
  try {
    const { payload } = await jwtVerify(token, keys, {
      algorithms: ['RS256'],
      issuer: 'https://securetoken.google.com/' + projectId,
      audience: projectId,
      requiredClaims: ['sub', 'iat', 'exp', 'auth_time'],
    });
    return payload;
  } catch (error) {
    if (invalidTokenCodes.has(error?.code)) throw new AccessError(401, 'invalid_session');
    throw new AccessError(503, 'identity_unavailable');
  }
}

export async function authenticateOwner(request, env, verifyToken = verifyFirebaseIdToken) {
  const authorization = request.headers.get('Authorization');
  const match = authorization?.match(/^Bearer ([A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+)$/i);
  if (!match || match[1].length > 8192) throw new AccessError(401, 'authentication_required');
  const token = match[1];
  const projectId = firebaseProjectId(env);
  const claims = await verifyToken(token, projectId);
  const now = Math.floor(Date.now() / 1000);
  if (claims.aud !== projectId || typeof claims.sub !== 'string' || !claims.sub.length
      || claims.sub.length > 128 || !Number.isInteger(claims.iat) || claims.iat > now
      || !Number.isInteger(claims.auth_time) || claims.auth_time > now) {
    throw new AccessError(401, 'invalid_session');
  }
  const emailParts = typeof claims.email === 'string' ? claims.email.toLowerCase().trim().split('@') : [];
  if (emailParts.length !== 2 || !emailParts[0] || !umDomains.has(emailParts[1])
      || claims.email_verified !== true || claims.firebase?.sign_in_provider !== 'password') {
    throw new AccessError(403, 'verified_um_account_required');
  }
  return { token, projectId, uid: claims.sub, email: emailParts.join('@') };
}

export async function requireOwnedReport(reportId, identity, requestFirestore = fetch) {
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(reportId)) {
    throw new AccessError(404, 'report_not_found');
  }
  const url = new URL('https://firestore.googleapis.com/v1/projects/' + identity.projectId
    + '/databases/(default)/documents/flood_reports/' + reportId);
  url.searchParams.set('mask.fieldPaths', 'userId');
  let response;
  try {
    response = await requestFirestore(url, {
      headers: { Authorization: 'Bearer ' + identity.token },
      redirect: 'error',
      signal: AbortSignal.timeout(5000),
    });
  } catch {
    throw new AccessError(503, 'report_access_unavailable');
  }
  if (response.status === 401) throw new AccessError(401, 'invalid_session');
  if (response.status === 403 || response.status === 404) {
    throw new AccessError(404, 'report_not_found');
  }
  if (!response.ok) throw new AccessError(503, 'report_access_unavailable');
  const document = await response.json().catch(() => null);
  if (document?.fields?.userId?.stringValue !== identity.uid) {
    throw new AccessError(404, 'report_not_found');
  }
}
