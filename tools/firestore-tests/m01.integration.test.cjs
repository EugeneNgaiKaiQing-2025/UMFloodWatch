const { test } = require('node:test');
const assert = require('node:assert/strict');
const { initializeApp, deleteApp } = require('firebase/app');
const { initializeAuth, inMemoryPersistence, connectAuthEmulator, createUserWithEmailAndPassword,
  signInWithEmailAndPassword, signInAnonymously, signOut, sendPasswordResetEmail,
  sendEmailVerification, applyActionCode, reload } = require('firebase/auth');
const { getFirestore, connectFirestoreEmulator, doc, setDoc, getDoc, updateDoc,
  serverTimestamp, terminate } = require('firebase/firestore');

test('M01 auth and profile against local emulators', async () => {
  const projectId = 'umfloodwatch-5b713';
  const app = initializeApp({ projectId, apiKey: 'local-test-key' }, 'm01-' + Date.now());
  const auth = initializeAuth(app, { persistence: inMemoryPersistence });
  connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true });
  const db = getFirestore(app);
  connectFirestoreEmulator(db, '127.0.0.1', 8080);
  const email = 'm01-' + Date.now() + '@siswa.um.edu.my', password = 'TestPass123';
  try {
    await assert.rejects(createUserWithEmailAndPassword(auth, 'invalid', password));
    const { user } = await createUserWithEmailAndPassword(auth, email, password);
    const ref = doc(db, 'users', user.uid);
    const profile = { name: 'Test User', role: 'STUDENT', commuteMode: 'WALKING',
      subscribedZoneIds: [], createdAt: serverTimestamp() };
    await assert.rejects(setDoc(ref, { ...profile, admin: true }));
    await setDoc(ref, profile);
    assert.equal((await getDoc(ref)).data().role, 'STUDENT');
    await updateDoc(ref, { name: 'Updated User', commuteMode: 'DRIVING' });
    await assert.rejects(updateDoc(ref, { role: 'STAFF' }));
    const zoneId = 'm01-test-zone';
    const url = 'http://127.0.0.1:8080/v1/projects/' + projectId + '/databases/(default)/documents/campus_zones/' + zoneId;
    const seeded = await fetch(url, { method: 'PATCH', headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
      body: JSON.stringify({ fields: { name: { stringValue: 'Synthetic test zone' } } }) });
    assert.equal(seeded.ok, true);
    await assert.rejects(updateDoc(ref, { subscribedZoneIds: [zoneId] }));
    await sendEmailVerification(user);
    const codes = await (await fetch('http://127.0.0.1:9099/emulator/v1/projects/' + projectId + '/oobCodes')).json();
    const verification = codes.oobCodes.find(c => c.email === email && c.requestType === 'VERIFY_EMAIL');
    assert.ok(verification);
    await applyActionCode(auth, verification.oobCode);
    await reload(user);
    assert.equal(user.emailVerified, true);
    await user.getIdToken(true);
    await updateDoc(ref, { subscribedZoneIds: [zoneId] });
    assert.deepEqual((await getDoc(ref)).data().subscribedZoneIds, [zoneId]);
    await updateDoc(ref, { subscribedZoneIds: [] });
    await signOut(auth);
    await assert.rejects(signInWithEmailAndPassword(auth, email, 'wrong-password'));
    await signInWithEmailAndPassword(auth, email, password);
    assert.equal((await getDoc(ref)).data().name, "Updated User");
    assert.equal((await getDoc(ref)).data().commuteMode, "DRIVING");
    await signOut(auth);
    await assert.rejects(createUserWithEmailAndPassword(auth, email, password));
    await sendPasswordResetEmail(auth, email);
    await signInAnonymously(auth);
    await assert.rejects(getDoc(ref));
    await assert.rejects(setDoc(doc(db, 'users', auth.currentUser.uid), profile));
    await signOut(auth);
  } finally { await terminate(db); await deleteApp(app); }
});
