const { test } = require('node:test');
const assert = require('node:assert/strict');
const { initializeApp, deleteApp } = require('firebase/app');
const { initializeAuth, inMemoryPersistence, connectAuthEmulator, createUserWithEmailAndPassword,
  signInAnonymously, sendEmailVerification, applyActionCode, reload, signOut, deleteUser } = require('firebase/auth');
const { getFirestore, connectFirestoreEmulator, doc, setDoc, getDoc, getDocs, collection,
  query, where, limit, GeoPoint, serverTimestamp, updateDoc, terminate } = require('firebase/firestore');

async function seed(projectId, path, fields) {
  const response = await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
    method: 'PATCH', headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
    body: JSON.stringify({ fields })
  });
  assert.equal(response.ok, true, `emulator-only seed failed for ${path}`);
}

async function verifyEmail(auth, user, email, projectId) {
  await sendEmailVerification(user);
  const codes = await (await fetch(`http://127.0.0.1:9099/emulator/v1/projects/${projectId}/oobCodes`)).json();
  const code = codes.oobCodes.find(item => item.email === email && item.requestType === 'VERIFY_EMAIL');
  assert.ok(code, 'Auth emulator should expose synthetic verification code');
  await applyActionCode(auth, code.oobCode);
  await reload(user);
  assert.equal(user.emailVerified, true);
  await user.getIdToken(true);
}

test('M03 report lifecycle, privacy, owner vote read and duplicate-vote denial against local emulators', async () => {
  const projectId = 'umfloodwatch-5b713';
  const app = initializeApp({ projectId, apiKey: 'local-test-key' }, 'm03-' + Date.now());
  const auth = initializeAuth(app, { persistence: inMemoryPersistence });
  connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true });
  const db = getFirestore(app);
  connectFirestoreEmulator(db, '127.0.0.1', 8080);
  const voterApp = initializeApp({ projectId, apiKey: 'local-test-key' }, 'm03-voter-' + Date.now());
  const voterAuth = initializeAuth(voterApp, { persistence: inMemoryPersistence });
  connectAuthEmulator(voterAuth, 'http://127.0.0.1:9099', { disableWarnings: true });
  const voterDb = getFirestore(voterApp);
  connectFirestoreEmulator(voterDb, '127.0.0.1', 8080);
  const email = `m03-${Date.now()}@siswa.um.edu.my`;
  const zoneId = 'm03-synthetic-zone';
  const reportId = 'm03-synthetic-report';
  const createdUsers = [];
  try {
    await seed(projectId, `campus_zones/${zoneId}`, {
      name: { stringValue: 'Synthetic test zone' }, zoneType: { stringValue: 'GATE' },
      location: { geoPointValue: { latitude: 3.12, longitude: 101.65 } },
      pedestrianStatus: { stringValue: 'UNKNOWN' }, vehicleStatus: { stringValue: 'UNKNOWN' }
    });
    const { user } = await createUserWithEmailAndPassword(auth, email, 'TestPass123');
    createdUsers.push(user);
    await verifyEmail(auth, user, email, projectId);
    const privateRef = doc(db, 'flood_reports', reportId);
    const draft = { userId: user.uid, zoneId, incidentType: 'FLOOD', description: 'Synthetic water observation',
      location: new GeoPoint(3.12, 101.65), photoPath: `reports/${user.uid}/${reportId}/photo.jpg`,
      reportedSeverity: 'MEDIUM', estimatedWaterLevelCm: 15, aiSeverity: null, aiSummary: null,
      verificationStatus: 'PENDING', status: 'ACTIVE', createdAt: serverTimestamp(), updatedAt: serverTimestamp() };
    await setDoc(privateRef, draft);
    const stored = (await getDoc(privateRef)).data();
    assert.equal(stored.userId, user.uid);
    assert.equal(stored.verificationStatus, 'PENDING');
    assert.equal(stored.status, 'ACTIVE');
    assert.equal(stored.aiSeverity, null);
    assert.equal(stored.aiSummary, null);
    await assert.rejects(updateDoc(privateRef, { verificationStatus: 'ANALYZED' }));

    await seed(projectId, `public_reports/${reportId}`, {
      zoneId: { stringValue: zoneId }, incidentType: { stringValue: 'FLOOD' },
      reportedSeverity: { stringValue: 'MEDIUM' }, createdAt: { timestampValue: new Date().toISOString() },
      status: { stringValue: 'ACTIVE' }, publicationStatus: { stringValue: 'PUBLISHED' }
    });
    const publicQuery = query(collection(db, 'public_reports'), where('zoneId', '==', zoneId),
      where('publicationStatus', '==', 'PUBLISHED'), limit(100));
    const published = await getDocs(publicQuery);
    assert.equal(published.size, 1);
    const publicData = published.docs[0].data();
    assert.equal(publicData.description, undefined);
    assert.equal(publicData.photoPath, undefined);
    assert.equal(publicData.userId, undefined);

    const voteRef = doc(db, 'flood_reports', reportId, 'votes', user.uid);
    await assert.rejects(setDoc(voteRef, { voteType: 'CONFIRM', createdAt: serverTimestamp() }), undefined,
      'the report owner cannot count as an independent community vote');
    const { user: voter } = await createUserWithEmailAndPassword(voterAuth,
      `m03-voter-${Date.now()}@siswa.um.edu.my`, 'TestPass123');
    createdUsers.push(voter);
    await verifyEmail(voterAuth, voter, voter.email, projectId);
    const independentVoteRef = doc(voterDb, 'flood_reports', reportId, 'votes', voter.uid);
    await setDoc(independentVoteRef, { voteType: 'CONFIRM', createdAt: serverTimestamp() });
    assert.equal((await getDoc(independentVoteRef)).data().voteType, 'CONFIRM');
    await assert.rejects(setDoc(independentVoteRef, { voteType: 'CLEARED', createdAt: serverTimestamp() }));
    await assert.rejects(getDocs(collection(voterDb, 'flood_reports', reportId, 'votes')));
    assert.equal((await getDoc(privateRef)).data().status, 'ACTIVE', 'a vote must not resolve an incident');

    await signOut(auth);
    await signInAnonymously(auth);
    createdUsers.push(auth.currentUser);
    await assert.rejects(getDoc(privateRef));
    await assert.rejects(setDoc(doc(db, 'flood_reports', reportId, 'votes', auth.currentUser.uid), {
      voteType: 'CONFIRM', createdAt: serverTimestamp()
    }));
    assert.equal((await getDoc(doc(db, 'public_reports', reportId))).exists(), true);
  } finally {
    for (const user of createdUsers) if (user) await deleteUser(user).catch(() => {});
    for (const path of [`flood_reports/${reportId}/votes/${createdUsers[1]?.uid || 'unused'}`,
      `public_reports/${reportId}`, `flood_reports/${reportId}`, `campus_zones/${zoneId}`]) {
      await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/${path}`, {
        method: 'DELETE', headers: { Authorization: 'Bearer owner' }
      }).catch(() => {});
    }
    await terminate(db);
    await deleteApp(app);
    await terminate(voterDb);
    await deleteApp(voterApp);
  }
});
