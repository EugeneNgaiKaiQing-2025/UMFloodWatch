const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { test } = require('node:test');
const { initializeTestEnvironment, assertFails, assertSucceeds } = require('@firebase/rules-unit-testing');
const { collection, doc, GeoPoint, getDoc, getDocs, limit, orderBy, query, serverTimestamp, setDoc, Timestamp, where, writeBatch } =
  require('firebase/firestore');

const fixture = {
  userId: 'reporter', zoneId: 'gate-kl', incidentType: 'FLOOD', reportedSeverity: 'LOW',
  createdAt: Timestamp.fromMillis(Date.now() - 60000), status: 'ACTIVE', description: 'Water across the road',
  photoPath: 'private-test-photo', aiSummary: 'private-test-analysis',
};

function decision(db, id, options = {}) {
  const { approve = true, reviewer = 'reviewer', includeAudit = true, includePublic = approve, extra = {}, demo = false,
    createdAt = fixture.createdAt } = options;
  const batch = writeBatch(db);
  if (includeAudit) {
    batch.set(doc(db, 'report_publication_reviews', id), {
      reportId: id, decision: approve ? 'APPROVED' : 'REJECTED', reviewerUid: reviewer,
      reason: 'Independently reviewed synthetic fixture', reviewedAt: serverTimestamp(),
      sourceUrl: approve && !demo ? 'https://example.invalid/review' : '',
    });
  }
  if (includePublic) {
    const { zoneId, incidentType, reportedSeverity } = fixture;
    const demoFields = demo ? {
      status: 'EXPIRED', publicationMode: 'SYNTHETIC_DEMO', communityStatus: 'EXPIRED',
      isSyntheticDemo: true, syntheticLabel: 'TEST ONLY – Simulated incident (DEMO)',
    } : {};
    batch.set(doc(db, 'public_reports', id), {
      zoneId, incidentType, reportedSeverity, createdAt, publishedAt: serverTimestamp(), status: 'ACTIVE',
      publicationStatus: 'PUBLISHED', publicationMode: 'MANUAL_REVIEW', communityStatus: 'UNVERIFIED',
      confirmCount: 0, clearedCount: 0, ...demoFields, ...extra,
    });
  }
  return batch.commit();
}

test('only appointed reviewers can read a bounded queue and record one atomic decision', async () => {
  assert(process.env.FIRESTORE_EMULATOR_HOST, 'Use a Firestore emulator.');
  const env = await initializeTestEnvironment({
    projectId: 'demo-umfloodwatch-reviewer',
    firestore: { rules: readFileSync(join(__dirname, '../../docs/firebase/production.rules'), 'utf8') },
  });
  const as = (uid, domain = 'siswa.um.edu.my') => env.authenticatedContext(uid, {
    email: uid + '@' + domain, email_verified: true, firebase: { sign_in_provider: 'password' },
  }).firestore();
  try {
    await env.withSecurityRulesDisabled(async context => {
      const db = context.firestore();
      for (const uid of ['reviewer', 'second', 'visitor']) {
        await setDoc(doc(db, 'reviewer_roles', uid), { enabled: true });
      }
      await setDoc(doc(db, 'reviewer_roles', 'revoked'), { enabled: false });
      await setDoc(doc(db, 'visitor_demo_uploaders', 'demo-guest'), {
        expiresAt: Timestamp.fromMillis(Date.now() + 3600000),
      });
      await setDoc(doc(db, 'visitor_demo_uploaders', 'expired-guest'), {
        expiresAt: Timestamp.fromMillis(Date.now() - 3600000),
      });
      for (const id of ['approved', 'reject', 'race', 'partial', 'private']) {
        await setDoc(doc(db, 'flood_reports', id), fixture);
      }
      await setDoc(doc(db, 'campus_zones', fixture.zoneId), { name: 'Fixture gate' });
      await setDoc(doc(db, 'flood_reports', 'self'), { ...fixture, userId: 'reviewer' });
      await setDoc(doc(db, 'flood_reports', 'demo'), { ...fixture, description: 'TEST ONLY staging report' });
      await setDoc(doc(db, 'flood_reports', 'stale'), {
        ...fixture, createdAt: Timestamp.fromMillis(Date.now() - 25 * 3600000),
      });
    });
    const reviewer = as('reviewer');
    const reporter = as('reporter');
    const visitor = as('visitor', 'example.com');
    for (const actor of [reporter, visitor, as('revoked')]) {
      await assertFails(getDocs(query(collection(actor, 'flood_reports'), orderBy('createdAt'), limit(20))));
      await assertFails(decision(actor, 'approved'));
    }
    await assertSucceeds(getDoc(doc(reporter, 'flood_reports', 'approved')));
    await assertFails(getDoc(doc(visitor, 'flood_reports', 'approved')));
    await assertFails(setDoc(doc(reporter, 'reviewer_roles', 'reporter'), { enabled: true }));
    await assertSucceeds(getDocs(query(collection(reviewer, 'flood_reports'), orderBy('createdAt'), limit(20))));
    await assertFails(getDocs(collection(reviewer, 'flood_reports')));
    await assertFails(decision(reviewer, 'partial', { includeAudit: false }));
    await assertFails(decision(reviewer, 'partial', { includePublic: false }));
    await assertFails(decision(reviewer, 'private', { extra: { photoPath: 'private' } }));
    await assertFails(decision(reviewer, 'private', { extra: { zoneId: 'forged-zone' } }));
    await assertFails(decision(reviewer, 'demo'));
    await assertFails(decision(reviewer, 'self', { approve: false }));
    await assertFails(decision(reviewer, 'stale', { approve: false }));
    const submit = (db, uid, id, demo = true, description = demo ? 'TEST ONLY – synthetic acceptance' : fixture.description) => setDoc(doc(db, 'flood_reports', id), {
      ...fixture, userId: uid, isSyntheticDemo: demo,
      description,
      location: new GeoPoint(3.12, 101.65), photoPath: 'reports/' + uid + '/' + id + '/photo.jpg',
      aiSummary: null, aiSeverity: null, estimatedWaterLevelCm: null, verificationStatus: 'PENDING',
      createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
    });
    await assertFails(submit(visitor, 'visitor', 'visitor-demo'));
    await assertSucceeds(submit(visitor, 'visitor', 'visitor-real', false));
    await assertFails(submit(visitor, 'reporter', 'visitor-forged-owner', false));
    await assertFails(setDoc(doc(visitor, 'flood_reports', 'visitor-real', 'votes', 'visitor'),
      { voteType: 'CONFIRM', createdAt: serverTimestamp() }));
    await assertFails(getDoc(doc(reporter, 'flood_reports', 'visitor-real')));
    await assertFails(getDoc(doc(visitor, 'public_reports', 'visitor-real')));
    const visitorReport = await assertSucceeds(getDoc(doc(reviewer, 'flood_reports', 'visitor-real')));
    await assertFails(decision(visitor, 'visitor-real', { reviewer: 'visitor', createdAt: visitorReport.data().createdAt }));
    await assertSucceeds(decision(reviewer, 'visitor-real', { createdAt: visitorReport.data().createdAt }));
    await assertSucceeds(submit(visitor, 'visitor', 'visitor-qa', false, 'QA-113 合成验收，仅供拒绝'));
    const qaReport = await assertSucceeds(getDoc(doc(reviewer, 'flood_reports', 'visitor-qa')));
    await assertFails(decision(reviewer, 'visitor-qa', { createdAt: qaReport.data().createdAt }));
    await assertSucceeds(decision(reviewer, 'visitor-qa', { approve: false }));
    await assertFails(getDoc(doc(visitor, 'public_reports', 'visitor-qa')));
    const unverified = env.authenticatedContext('unverified-visitor', {
      email: 'unverified@example.com', email_verified: false, firebase: { sign_in_provider: 'password' },
    }).firestore();
    await assertFails(submit(unverified, 'unverified-visitor', 'unverified-report', false));
    await assertFails(submit(as('expired-guest', 'example.com'), 'expired-guest', 'vd-expired-guest-1'));
    const demoGuest = as('demo-guest', 'example.com');
    const available = await assertSucceeds(getDoc(doc(demoGuest, 'flood_reports', 'vd-demo-guest-1')));
    assert(!available.exists());
    await assertFails(submit(reporter, 'reporter', 'vd-demo-guest-1'));
    await assertFails(submit(demoGuest, 'demo-guest', 'vd-demo-guest-1', false));
    await assertSucceeds(submit(demoGuest, 'demo-guest', 'vd-demo-guest-1'));
    await assertSucceeds(submit(demoGuest, 'demo-guest', 'vd-demo-guest-2'));
    await assertFails(submit(demoGuest, 'demo-guest', 'vd-demo-guest-3'));
    await assertFails(submit(demoGuest, 'demo-guest', 'vd-demo-guest-1'));
    await assertFails(getDoc(doc(demoGuest, 'flood_reports', 'approved')));
    await assertSucceeds(submit(reporter, 'reporter', 'demo-approve'));
    await assertSucceeds(submit(reporter, 'reporter', 'demo-reject'));
    const demoDoc = await getDoc(doc(reviewer, 'flood_reports', 'demo-approve'));
    const demoOptions = { demo: true, createdAt: demoDoc.data().createdAt };
    await assertFails(decision(reviewer, 'demo-approve', { createdAt: demoOptions.createdAt }));
    await assertFails(decision(reviewer, 'demo-approve', { ...demoOptions, extra: { status: 'ACTIVE' } }));
    await assertFails(decision(reviewer, 'demo-approve', { ...demoOptions, extra: { syntheticLabel: 'Flood confirmed' } }));
    await assertSucceeds(decision(reviewer, 'demo-approve', demoOptions));
    await assertSucceeds(decision(reviewer, 'demo-reject', { approve: false, demo: true }));
    const expired = await assertSucceeds(getDoc(doc(visitor, 'public_reports', 'demo-approve')));
    assert.equal(expired.data().status, 'EXPIRED');
    assert.equal(expired.data().syntheticLabel, 'TEST ONLY – Simulated incident (DEMO)');
    assert.equal(expired.data().photoPath, undefined);
    const map = await assertSucceeds(getDocs(query(collection(visitor, 'public_reports'),
      where('publicationStatus', '==', 'PUBLISHED'), where('status', '==', 'ACTIVE'), limit(100))));
    assert(!map.docs.some(doc => doc.id === 'demo-approve'));
    await assertSucceeds(decision(reviewer, 'approved'));
    await assertSucceeds(decision(reviewer, 'reject', { approve: false }));
    await assertFails(decision(reviewer, 'reject'));
    const publicDoc = await assertSucceeds(getDoc(doc(visitor, 'public_reports', 'approved')));
    assert.equal(publicDoc.data().publicationStatus, 'PUBLISHED');
    assert.equal(publicDoc.data().photoPath, undefined);
    assert.equal(publicDoc.data().userId, undefined);
    await assertFails(getDoc(doc(visitor, 'report_publication_reviews', 'approved')));
    const voter = as('second');
    const cast = id => setDoc(doc(voter, 'flood_reports', id, 'votes', 'second'),
      { voteType: 'CONFIRM', createdAt: serverTimestamp() });
    const published = doc(reviewer, 'public_reports', 'approved');
    const alert = doc(reviewer, 'alerts', 'report_approved');
    const withdrawal = doc(reviewer, 'report_withdrawals', 'approved');
    await env.withSecurityRulesDisabled(async context => {
      const db = context.firestore();
      await setDoc(doc(db, 'alerts', 'report_approved'), { reportId: 'approved', isActive: true });
      await setDoc(doc(db, 'flood_reports', 'past-lifetime'), fixture);
      await setDoc(doc(db, 'public_reports', 'past-lifetime'), {
        ...publicDoc.data(), publishedAt: Timestamp.fromMillis(Date.now() - 73 * 3600000),
      });
    });
    await assertFails(cast('past-lifetime'));
    await assertFails(setDoc(doc(visitor, 'public_reports', 'approved'), { publicationStatus: 'WITHDRAWN' }, { merge: true }));
    await assertFails(setDoc(published, { publicationStatus: 'WITHDRAWN' }, { merge: true }));
    const withdraw = writeBatch(reviewer);
    withdraw.update(published, { publicationStatus: 'WITHDRAWN' });
    withdraw.update(alert, { isActive: false });
    withdraw.set(withdrawal, { reportId: 'approved', reviewerUid: 'reviewer',
      reason: 'Remove an outdated report from the public feed', withdrawnAt: serverTimestamp() });
    await assertSucceeds(withdraw.commit());
    await assertFails(cast('approved'));
    await assertFails(getDoc(doc(visitor, 'public_reports', 'approved')));
    await assertFails(getDoc(doc(visitor, 'alerts', 'report_approved')));
    assert((await assertSucceeds(getDoc(withdrawal))).exists());
    assert((await assertSucceeds(getDoc(doc(reviewer, 'flood_reports', 'approved')))).exists());
    const outcomes = await Promise.allSettled([
      decision(reviewer, 'race'), decision(as('second'), 'race', { approve: false, reviewer: 'second' }),
    ]);
    assert.equal(outcomes.filter(outcome => outcome.status === 'fulfilled').length, 1);
    await env.withSecurityRulesDisabled(async context => {
      const db = context.firestore();
      assert.equal((await getDoc(doc(db, 'public_reports', 'reject'))).exists(), false);
      assert.equal((await getDoc(doc(db, 'report_publication_reviews', 'reject'))).data().decision, 'REJECTED');
      assert.equal((await getDoc(doc(db, 'public_reports', 'demo-reject'))).exists(), false);
      assert.equal((await getDoc(doc(db, 'alerts', 'report_demo-approve'))).exists(), false);
      const audit = await getDoc(doc(db, 'report_publication_reviews', 'race'));
      const projection = await getDoc(doc(db, 'public_reports', 'race'));
      assert.equal(projection.exists(), audit.data().decision === 'APPROVED');
    });
  } finally {
    await env.cleanup();
  }
});
