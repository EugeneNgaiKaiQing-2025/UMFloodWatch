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

export async function authenticateOwner(request, env, verifyToken = verifyFirebaseIdToken, allowVisitor = false) {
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
  const isUm = umDomains.has(emailParts[1]);
  if (emailParts.length !== 2 || !emailParts[0] || (!allowVisitor && !isUm)
      || claims.email_verified !== true || claims.firebase?.sign_in_provider !== 'password') {
    throw new AccessError(403, 'verified_um_account_required');
  }
  return { token, projectId, uid: claims.sub, email: emailParts.join('@'), isUm };
}

export async function requireOwnedReport(reportId, identity, requestFirestore = fetch, demoOnly = false) {
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(reportId)) {
    throw new AccessError(404, 'report_not_found');
  }
  const url = new URL('https://firestore.googleapis.com/v1/projects/' + identity.projectId
    + '/databases/(default)/documents/flood_reports/' + reportId);
  url.searchParams.set('mask.fieldPaths', 'userId');
  if (demoOnly) url.searchParams.append('mask.fieldPaths', 'isSyntheticDemo');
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
  if (document?.fields?.userId?.stringValue !== identity.uid
      || (demoOnly && document?.fields?.isSyntheticDemo?.booleanValue !== true)) {
    throw new AccessError(404, 'report_not_found');
  }
}

export async function requireVisitorDemoSlot(reportId, identity, requestFirestore = fetch) {
  if (reportId !== ('vd-' + identity.uid + '-1') && reportId !== ('vd-' + identity.uid + '-2')) {
    throw new AccessError(403, 'demo_slot_required');
  }
  const response = await requestFirestore(
    new URL('https://firestore.googleapis.com/v1/projects/' + identity.projectId
      + '/databases/(default)/documents/visitor_demo_uploaders/' + encodeURIComponent(identity.uid)),
    { headers: { Authorization: 'Bearer ' + identity.token }, redirect: 'error', signal: AbortSignal.timeout(5000) },
  );
  if (response.status === 401) throw new AccessError(401, 'invalid_session');
  if (response.status === 403 || response.status === 404) throw new AccessError(403, 'demo_upload_not_granted');
  if (!response.ok) throw new AccessError(503, 'report_access_unavailable');
  const grant = await response.json();
  const expires = Date.parse(grant?.fields?.expiresAt?.timestampValue);
  if (!(expires > Date.now())) throw new AccessError(403, 'demo_upload_not_granted');
}

export async function reviewerPhotoOwner(reportId, identity, requestFirestore = fetch) {
  const base = 'https://firestore.googleapis.com/v1/projects/' + identity.projectId + '/databases/(default)/documents/';
  async function read(path, masks = []) {
    const url = new URL(base + path);
    for (const field of masks) url.searchParams.append('mask.fieldPaths', field);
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
    if (response.status === 403 || response.status === 404) return null;
    if (!response.ok) throw new AccessError(503, 'report_access_unavailable');
    const body = await response.json().catch(() => null);
    if (!body) throw new AccessError(503, 'report_access_unavailable');
    return body;
  }

  const role = await read('reviewer_roles/' + encodeURIComponent(identity.uid), ['enabled']);
  if (role?.fields?.enabled?.booleanValue !== true) {
    throw new AccessError(403, 'reviewer_required');
  }
  const [report, decision] = await Promise.all([
    read('flood_reports/' + reportId, ['userId', 'status', 'createdAt', 'description', 'isSyntheticDemo']),
    read('report_publication_reviews/' + reportId, ['decision']),
  ]);
  const fields = report?.fields;
  const owner = fields?.userId?.stringValue;
  const age = Date.now() - Date.parse(fields?.createdAt?.timestampValue);
  if (!owner || owner === identity.uid || decision || fields.status?.stringValue !== 'ACTIVE'
      || !Number.isFinite(age) || age < 0 || age >= 86400000
      || (fields.isSyntheticDemo?.booleanValue !== true
        && /\b(staging|synthetic|demo|simulated|test)\b/i.test(fields.description?.stringValue ?? ''))) {
    throw new AccessError(404, 'pending_report_not_found');
  }
  return { uid: owner };
}
