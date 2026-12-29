const { test } = require('node:test');
const assert = require('node:assert/strict');
const { initializeApp, deleteApp } = require('firebase/app');
const { initializeAuth, inMemoryPersistence, connectAuthEmulator, createUserWithEmailAndPassword,
  signInAnonymously, signOut, sendEmailVerification, applyActionCode, reload, deleteUser } = require('firebase/auth');
const { getFirestore, connectFirestoreEmulator, doc, setDoc, getDoc, updateDoc,
  collection, getDocs, query, where, limit, serverTimestamp, terminate } = require('firebase/firestore');

async function verifyEmail(auth, user, email, projectId) {
  await sendEmailVerification(user);
  const response = await fetch('http://127.0.0.1:9099/emulator/v1/projects/' + projectId + '/oobCodes');
  const codes = await response.json();
  const code = codes.oobCodes.find(item => item.email === email && item.requestType === 'VERIFY_EMAIL');
  assert.ok(code, 'Auth Emulator should expose the synthetic verification code');
  await applyActionCode(auth, code.oobCode);
  await reload(user);
  assert.equal(user.emailVerified, true);
  await user.getIdToken(true);
}
test('M02 map queries, subscriptions and guest restrictions against local emulators', async () => {
  const projectId = 'umfloodwatch-5b713';
  const app = initializeApp({ projectId, apiKey: 'local-test-key' }, 'm02-' + Date.now());
  const auth = initializeAuth(app, { persistence: inMemoryPersistence });
  connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true });
  const db = getFirestore(app);
  connectFirestoreEmulator(db, '127.0.0.1', 8080);
  const zoneId = 'gate-pj';
  const existingDemoReportId = 'J9FrwhdINc5vUJ87NEch';
  let registeredUser = null;
  let profilePath = null;
  try {
    const zoneRef = doc(db, 'campus_zones', zoneId);
    await signInAnonymously(auth);
    assert.equal((await getDoc(zoneRef)).exists(), true, 'importer should seed the local campus zone');
    assert.equal((await getDoc(zoneRef)).data().pedestrianStatus, 'UNKNOWN');
    const publicQuery = query(collection(db, 'public_reports'),
      where('publicationStatus', '==', 'PUBLISHED'), where('zoneId', '==', 'gate-kl'), limit(100));
    const published = await getDocs(publicQuery);
    assert.equal(published.size, 1, 'the existing authorized synthetic demo should be the only published KL Gate report');
    assert.equal(published.docs[0].id, existingDemoReportId);
    await assert.rejects(updateDoc(zoneRef, { pedestrianStatus: 'SAFE' }));
    await assert.rejects(setDoc(doc(db, 'users', auth.currentUser.uid), {
      name: 'Synthetic guest', role: 'VISITOR', commuteMode: 'WALKING',
      subscribedZoneIds: [], createdAt: serverTimestamp()
    }));
    await signOut(auth);

    const email = `m02-${Date.now()}@example.com`;
    const { user } = await createUserWithEmailAndPassword(auth, email, 'TestPass123');
    registeredUser = user;
    const profileRef = doc(db, 'users', user.uid);
    profilePath = `users/${user.uid}`;
    await setDoc(profileRef, { name: 'Synthetic M02 User', role: 'VISITOR', commuteMode: 'WALKING',
      subscribedZoneIds: [], createdAt: serverTimestamp() });
    await verifyEmail(auth, user, email, projectId);
    await updateDoc(profileRef, { subscribedZoneIds: [zoneId] });
    assert.deepEqual((await getDoc(profileRef)).data().subscribedZoneIds, [zoneId]);
    await updateDoc(profileRef, { commuteMode: 'MOTORCYCLING' });
    assert.equal((await getDoc(profileRef)).data().commuteMode, 'MOTORCYCLING');
    await updateDoc(profileRef, { subscribedZoneIds: [] });
    assert.deepEqual((await getDoc(profileRef)).data().subscribedZoneIds, []);
    await assert.rejects(updateDoc(zoneRef, { vehicleStatus: 'UNSAFE' }));
  } finally {
    await terminate(db);
    if (profilePath) {
      await fetch(`http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents/${profilePath}`, {
        method: 'DELETE', headers: { Authorization: 'Bearer owner' }
      });
    }
    if (registeredUser && auth.currentUser && auth.currentUser.uid === registeredUser.uid) {
      await deleteUser(registeredUser);
    }
    await deleteApp(app);
  }
});
