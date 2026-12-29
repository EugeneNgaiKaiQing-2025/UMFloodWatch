const { test, before, beforeEach, after } = require("node:test");
const { doc, getDoc, getDocs, collection, setDoc, updateDoc, deleteDoc, serverTimestamp, Timestamp, GeoPoint } = require("firebase/firestore");
const { assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { createEnvironment, verified, guest } = require("./test-support.cjs");

let env;
before(async () => { env = await createEnvironment(); });
after(async () => { if (env) await env.cleanup(); });

function profile(role = "STUDENT") {
  return { name: "Test", role, commuteMode: "WALKING", subscribedZoneIds: [], createdAt: serverTimestamp() };
}

function report(uid = "alice", id = "report2") {
  return {
    userId: uid, zoneId: "zone1", incidentType: "FLOOD",
    description: "Synthetic test", location: new GeoPoint(0, 0),
    photoPath: `reports/${uid}/${id}/photo.jpg`, reportedSeverity: "LOW",
    estimatedWaterLevelCm: null, aiSeverity: null, aiSummary: null,
    verificationStatus: "PENDING", status: "ACTIVE",
    createdAt: serverTimestamp(), updatedAt: serverTimestamp()
  };
}

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    const time = Timestamp.fromMillis(1700000000000);
    await setDoc(doc(db, "campus_zones/zone1"), { name: "Test zone" });
    await setDoc(doc(db, "users/alice"), { ...profile(), createdAt: time });
    await setDoc(doc(db, "flood_reports/report1"), {
      ...report("alice", "report1"), createdAt: time, updatedAt: time
    });
    await setDoc(doc(db, "public_reports/report1"), {
      zoneId: "zone1", incidentType: "FLOOD", reportedSeverity: "LOW",
      createdAt: time, status: "ACTIVE", publicationStatus: "PUBLISHED"
    });
  });
});

test("owner can update permitted profile fields", async () => {
  const db = verified(env, "alice");
  await assertSucceeds(updateDoc(doc(db, "users/alice"), { commuteMode: "DRIVING" }));
});

test("deny cross-user profile access and protected profile changes", async () => {
  const alice = verified(env, "alice");
  const bob = verified(env, "bob");
  await assertFails(getDoc(doc(bob, "users/alice")));
  await assertFails(updateDoc(doc(bob, "users/alice"), { name: "Other" }));
  await assertFails(updateDoc(doc(alice, "users/alice"), { role: "STAFF" }));
  await assertFails(updateDoc(doc(alice, "users/alice"), { admin: true }));
});

test("guest can read public data but cannot write a profile", async () => {
  const db = guest(env);
  await assertSucceeds(getDoc(doc(db, "campus_zones/zone1")));
  await assertSucceeds(getDoc(doc(db, "public_reports/report1")));
  await assertFails(setDoc(doc(db, "users/guest"), profile()));
  await assertFails(getDoc(doc(db, "flood_reports/report1")));
});

test("verified reporter can create a pending report", async () => {
  const db = verified(env, "alice");
  await assertSucceeds(setDoc(doc(db, "flood_reports/report2"), report()));
});

test("deny forged identity, AI fields and direct resolution", async () => {
  const db = verified(env, "alice");
  await assertFails(setDoc(doc(db, "flood_reports/forged"), report("bob", "forged")));
  await assertFails(setDoc(doc(db, "flood_reports/report2"), { ...report(), aiSeverity: "HIGH" }));
  await assertFails(setDoc(doc(db, "flood_reports/report2"), { ...report(), status: "RESOLVED" }));
  await assertFails(updateDoc(doc(db, "flood_reports/report1"), { status: "RESOLVED" }));
});

test("deny access to another user's private report", async () => {
  await assertFails(getDoc(doc(verified(env, "bob"), "flood_reports/report1")));
  await assertSucceeds(getDoc(doc(verified(env, "alice"), "flood_reports/report1")));
});

test("deny authoritative writes even for a self-declared staff user", async () => {
  const db = verified(env, "alice");
  for (const path of ["campus_zones/zone1", "alerts/alert1", "public_reports/report1", "weather_data/zone1", "emergency_contacts/contact1"]) {
    await assertFails(setDoc(doc(db, path), { status: "SAFE" }));
  }
});

test("allow one vote and deny duplicate, forged and deleted votes", async () => {
  await assertFails(setDoc(doc(verified(env, "alice"), "flood_reports/report1/votes/alice"), {
    voteType: "CONFIRM", createdAt: serverTimestamp()
  }));
  const db = verified(env, "bob");
  const vote = { voteType: "CONFIRM", createdAt: serverTimestamp() };
  const own = doc(db, "flood_reports/report1/votes/bob");
  await assertSucceeds(setDoc(own, vote));
  await assertSucceeds(getDoc(own));
  await assertFails(getDoc(doc(db, "flood_reports/report1/votes/alice")));
  await assertFails(getDocs(collection(db, "flood_reports/report1/votes")));
  await assertFails(setDoc(own, { ...vote, voteType: "CLEARED" }));
  await assertFails(setDoc(doc(db, "flood_reports/report1/votes/alice"), vote));
  await assertFails(deleteDoc(own));
});
test("registered user creates their own validated profile", async () => {
  const db = verified(env, "bob");
  await assertSucceeds(setDoc(doc(db, "users/bob"), profile()));
  await assertFails(setDoc(doc(db, "users/other"), profile()));
});

test("unverified and anonymous users cannot submit reports", async () => {
  const unverified = env.authenticatedContext("unverified", {
    email: "unverified@siswa.um.edu.my", email_verified: false, firebase: { sign_in_provider: "password" }
  }).firestore();
  await assertFails(setDoc(doc(unverified, "flood_reports/report2"), report("unverified")));
  await assertFails(setDoc(doc(guest(env), "flood_reports/report2"), report("guest")));
});

test("reject extra report fields and invalid initial verification", async () => {
  const db = verified(env, "alice");
  await assertFails(setDoc(doc(db, "flood_reports/report2"), { ...report(), extra: true }));
  await assertFails(setDoc(doc(db, "flood_reports/report2"), { ...report(), verificationStatus: "ANALYZED" }));
});
test("verified visitor profile is self-owned and role-bound but cannot report or vote", async () => {
  const visitor = verified(env, "visitor", "visitor@gmail.com");
  await assertSucceeds(setDoc(doc(visitor, "users/visitor"), profile("VISITOR")));
  await assertFails(setDoc(doc(visitor, "users/visitor-wrong-role"), profile("STUDENT")));
  await assertSucceeds(updateDoc(doc(visitor, "users/visitor"), { subscribedZoneIds: ["zone1"] }));
  await assertFails(setDoc(doc(visitor, "flood_reports/visitor-report"), report("visitor", "visitor-report")));
  await assertFails(setDoc(doc(visitor, "flood_reports/report1/votes/visitor"), {
    voteType: "CONFIRM", createdAt: serverTimestamp()
  }));
});

test("verified staff has UM reporting permission and cannot claim another category", async () => {
  const staff = verified(env, "staff", "staff@um.edu.my");
  await assertSucceeds(setDoc(doc(staff, "users/staff"), profile("STAFF")));
  await assertFails(setDoc(doc(staff, "users/staff-wrong-role"), profile("STUDENT")));
  await assertSucceeds(setDoc(doc(staff, "flood_reports/staff-report"), report("staff", "staff-report")));
});

test("unverified UM account can recover profile but cannot subscribe, report or vote", async () => {
  const user = env.authenticatedContext("pending", {
    email: "pending@siswa.um.edu.my",
    email_verified: false,
    firebase: { sign_in_provider: "password" }
  }).firestore();
  await assertSucceeds(setDoc(doc(user, "users/pending"), profile("STUDENT")));
  await assertSucceeds(updateDoc(doc(user, "users/pending"), { commuteMode: "DRIVING" }));
  await assertFails(updateDoc(doc(user, "users/pending"), { subscribedZoneIds: ["zone1"] }));
  await assertFails(setDoc(doc(user, "flood_reports/pending-report"), report("pending", "pending-report")));
  await assertFails(setDoc(doc(user, "flood_reports/report1/votes/pending"), {
    voteType: "CONFIRM", createdAt: serverTimestamp()
  }));
});

test("email-domain lookalikes do not receive UM member permissions", async () => {
  for (const [uid, email] of [
    ["suffix", "student@siswa.um.edu.my.example.com"],
    ["fake", "staff@fakeum.edu.my"],
    ["outer", "staff@um.edu.my.example.com"]
  ]) {
    const user = verified(env, uid, email);
    await assertSucceeds(setDoc(doc(user, "users/" + uid), profile("VISITOR")));
    await assertFails(setDoc(doc(user, "flood_reports/" + uid + "-report"), report(uid, uid + "-report")));
  }
});
