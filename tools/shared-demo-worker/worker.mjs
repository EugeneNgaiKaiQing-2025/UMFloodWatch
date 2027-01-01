import { AccessError, authenticateOwner, requireOwnedReport, requireVisitorDemoSlot, reviewerPhotoOwner, verifyFirebaseIdToken } from './owner-access.mjs';
import { readPrivateAssessment } from './private-assessment.mjs';
import { assessStagingUpload, loadStagingPhoto } from './staging-upload.mjs';

const headers = { 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' };

export function createWorker({ verifyToken = verifyFirebaseIdToken, requestFirestore = fetch, classify } = {}) {
  return {
    async fetch(request, env) {
      const { pathname } = new URL(request.url);
      const reviewerPhoto = pathname.match(/^\/v1\/reviewer\/reports\/([A-Za-z0-9_-]{1,128})\/photo$/);
      if (reviewerPhoto) {
        if (request.method !== 'GET') {
          return Response.json({ error: 'method_not_allowed' }, { status: 405, headers: { ...headers, Allow: 'GET' } });
        }
        if (env.ENABLE_STAGING_UPLOADS !== 'true') {
          return Response.json({ error: 'workflow_disabled' }, { status: 503, headers });
        }
        try {
          const reviewer = await authenticateOwner(request, env, verifyToken);
          const owner = await reviewerPhotoOwner(reviewerPhoto[1], reviewer, requestFirestore);
          const photo = await loadStagingPhoto(env, owner, reviewerPhoto[1]);
          return new Response(photo, { headers: { ...headers, 'Content-Type': 'image/jpeg' } });
        } catch (error) {
          const status = error instanceof AccessError ? error.status : 503;
          return Response.json({ error: error instanceof AccessError ? error.code : 'access_check_unavailable' }, { status, headers });
        }
      }
      const reportAccess = pathname.match(/^\/v1\/reports\/([A-Za-z0-9_-]{1,128})\/(access|assessment|photo)$/);
      const photoRoute = reportAccess?.[2] === 'photo';
      if (photoRoute && env.ENABLE_STAGING_UPLOADS !== 'true') {
        return Response.json({ error: 'workflow_disabled' }, { status: 503, headers });
      }
      if (pathname === '/v1/session' || reportAccess) {
        if (request.method !== 'GET' && !(photoRoute && request.method === 'POST')) {
          return Response.json({ error: 'method_not_allowed' }, {
            status: 405, headers: { ...headers, Allow: 'GET' },
          });
        }
        try {
          const identity = await authenticateOwner(request, env, verifyToken,
            Boolean(reportAccess) && env.ENABLE_STAGING_UPLOADS === 'true');
          if (reportAccess) {
            const reservedDemo = reportAccess[1].startsWith('vd-') && !identity.isUm;
            if (reservedDemo) await requireVisitorDemoSlot(reportAccess[1], identity, requestFirestore);
            await requireOwnedReport(reportAccess[1], identity, requestFirestore, reservedDemo);
          }
          if (photoRoute && request.method === 'POST') {
            const assessment = await assessStagingUpload(request, env, identity, reportAccess[1], classify);
            return Response.json(assessment, { headers });
          }
          if (photoRoute) {
            const photo = await loadStagingPhoto(env, identity, reportAccess[1]);
            return new Response(photo, { headers: { ...headers, 'Content-Type': 'image/jpeg' } });
          }
          if (reportAccess?.[2] === 'assessment') {
            const assessment = await readPrivateAssessment(env, identity.uid, reportAccess[1]);
            return Response.json(assessment, { headers });
          }
          return Response.json({ authorized: true }, { headers });
        } catch (error) {
          if (error instanceof AccessError) {
            return Response.json({ error: error.code }, { status: error.status, headers });
          }
          return Response.json({ error: 'access_check_unavailable' }, { status: 503, headers });
        }
      }
      if (pathname !== '/health') {
        if (/^\/v1\/(?:reports|publication)(?:\/|$)/.test(pathname)) {
          return Response.json({ error: 'workflow_disabled' }, { status: 503, headers });
        }
        return Response.json({ error: 'not_found' }, { status: 404, headers });
      }
      if (request.method !== 'GET') {
        return Response.json({ error: 'method_not_allowed' }, {
          status: 405, headers: { ...headers, Allow: 'GET' },
        });
      }
      return Response.json({
        mode: 'preflight',
        aiBindingPresent: typeof env.AI?.run === 'function',
        photoBindingPresent: typeof env.PRIVATE_PHOTOS?.put === 'function',
        uploadsEnabled: env.ENABLE_STAGING_UPLOADS === 'true',
        automaticPublicationEnabled: false,
      }, { headers });
    },
  };
}

export default createWorker();
