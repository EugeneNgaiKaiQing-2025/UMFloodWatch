const { test, before, beforeEach, after } = require("node:test");
const { doc, collection, query, where, limit, getDocs, getDoc, setDoc, updateDoc,
  serverTimestamp, Timestamp, GeoPoint } = require("firebase/firestore");
const { assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { createEnvironment, verified, guest } = require("./test-support.cjs");

let env;
before(async () => { env = await createEnvironment(); });
after(async () => { if (env) await env.cleanup(); });

const time = Timestamp.fromMillis(1700000000000);
const profile = (role = "STUDENT") => ({
  name: "Test", role, commuteMode: "WALKING",
  subscribedZoneIds: [], createdAt: serverTimestamp()
});
const report = (uid, id) => ({
  userId: uid, zoneId: "zone1", incidentType: "FLOOD", description: "Synthetic",
  location: new GeoPoint(3, 101), photoPath: "reports/" + uid + "/" + id + "/photo.jpg",
  reportedSeverity: "LOW", estimatedWaterLevelCm: null, aiSeverity: null,
  aiSummary: null, verificationStatus: "PENDING", status: "ACTIVE",
  createdAt: serverTimestamp(), updatedAt: serverTimestamp()
});

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await setDoc(doc(db, "campus_zones/zone1"), { name: "Test zone" });
    await setDoc(doc(db, "users/alice"), { ...profile(), createdAt: time });
    await setDoc(doc(db, "flood_reports/report1"), {
      ...report("alice", "report1"), createdAt: time, updatedAt: time
    });
    await setDoc(doc(db, "public_reports/report1"), {
      zoneId: "zone1", incidentType: "FLOOD", reportedSeverity: "LOW",
      status: "ACTIVE", publicationStatus: "PUBLISHED", createdAt: time
    });
    await setDoc(doc(db, "public_reports/hidden"), {
      zoneId: "zone1", status: "ACTIVE", publicationStatus: "DRAFT", createdAt: time
    });
  });
});

// Each validation test first proves an allowed operation, so deny-all cannot
// produce a false pass for the negative cases.
test("profile creation validates keys, values and server time", async () => {
  const db = verified(env, "alice2");
  await assertSucceeds(setDoc(doc(db, "users/alice2"), profile()));
  const invalid = [
    { name: 42 }, { role: "ADMIN" }, { commuteMode: "FLYING" },
    { subscribedZoneIds: "zone1" }, { createdAt: time }, { admin: true }
  ];
  for (let i = 0; i < invalid.length; i++) {
    const uid = "invalid" + i;
    await assertFails(setDoc(doc(verified(env, uid), "users/" + uid), { ...profile(), ...invalid[i] }));
  }
});

test("profile updates preserve protected fields and validate values", async () => {
  const db = verified(env, "alice");
  const ref = doc(db, "users/alice");
  await assertSucceeds(updateDoc(ref, { commuteMode: "DRIVING" }));
  for (const patch of [
    { role: "STAFF" }, { createdAt: serverTimestamp() }, { name: 123 },
    { commuteMode: "FLYING" }, { subscribedZoneIds: "zone1" }, { admin: true }
  ]) {
    await assertFails(updateDoc(ref, patch));
  }
  await assertFails(updateDoc(doc(verified(env, "bob"), "users/alice"), { name: "Other" }));
});

test("report creation rejects forged ownership, fields, types and times", async () => {
  const db = verified(env, "alice");
  await assertSucceeds(setDoc(doc(db, "flood_reports/valid"), report("alice", "valid")));
  const invalid = [
    { userId: "bob" }, { zoneId: "missing" }, { location: "3,101" },
    { photoPath: "reports/bob/wrong/photo.jpg" }, { aiSeverity: "HIGH" },
    { aiSummary: "Injected" }, { status: "RESOLVED" }, { verificationStatus: "ANALYZED" },
    { estimatedWaterLevelCm: "10" }, { createdAt: time }, { updatedAt: time }, { extra: true }
  ];
  for (let i = 0; i < invalid.length; i++) {
    const id = "invalid" + i;
    await assertFails(setDoc(doc(db, "flood_reports/" + id), { ...report("alice", id), ...invalid[i] }));
  }
  await assertFails(updateDoc(doc(db, "flood_reports/report1"), { aiSeverity: "HIGH" }));
});

test("votes are create-only, owned and limited to published active reports", async () => {
  await assertFails(setDoc(doc(verified(env, "alice"), "flood_reports/report1/votes/alice"), {
    voteType: "CONFIRM", createdAt: serverTimestamp()
  }));
  const db = verified(env, "bob");
  const vote = { voteType: "CONFIRM", createdAt: serverTimestamp() };
  const own = doc(db, "flood_reports/report1/votes/bob");
  await assertSucceeds(setDoc(own, vote));
  await assertFails(setDoc(own, { ...vote, voteType: "CLEARED" }));
  await assertFails(setDoc(doc(db, "flood_reports/report1/votes/alice"), vote));
  await assertFails(setDoc(doc(db, "flood_reports/missing/votes/bob"), vote));
  await assertFails(setDoc(doc(db, "flood_reports/hidden/votes/bob"), vote));
  await assertFails(setDoc(doc(guest(env), "flood_reports/report1/votes/guest"), vote));
});

test("queries must constrain private ownership and publication", async () => {
  const db = verified(env, "alice");
  await assertSucceeds(getDocs(query(collection(db, "flood_reports"), where("userId", "==", "alice"), limit(10))));
  await assertFails(getDocs(query(collection(db, "flood_reports"), limit(10))));
  await assertSucceeds(getDocs(query(collection(db, "public_reports"), where("publicationStatus", "==", "PUBLISHED"), limit(10))));
  await assertFails(getDocs(query(collection(db, "public_reports"), limit(10))));
});

test("private report get requires a verified password owner", async () => {
  const owner = verified(env, "alice");
  const ref = db => doc(db, "flood_reports/report1");
  await assertSucceeds(getDoc(ref(owner)));
  await assertFails(getDoc(ref(verified(env, "bob"))));
  await assertFails(getDoc(ref(env.unauthenticatedContext().firestore())));
  const anonymous = env.authenticatedContext("alice", {
    email_verified: false, firebase: { sign_in_provider: "anonymous" }
  }).firestore();
  const unverified = env.authenticatedContext("alice", {
    email_verified: false, firebase: { sign_in_provider: "password" }
  }).firestore();
  await assertFails(getDoc(ref(anonymous)));
  await assertFails(getDoc(ref(unverified)));
  await assertFails(getDocs(query(collection(owner, "flood_reports"), limit(10))));
  await assertFails(getDoc(doc(owner, "flood_reports/report1/votes/alice")));
});
test("subscriptions require unique existing zones within the limit", async () => {
  const ref = doc(verified(env, "alice"), "users/alice");
  await assertSucceeds(updateDoc(ref, { subscribedZoneIds: ["zone1"] }));
  for (const ids of [["zone1", "zone1"], ["missing"], [1], ["zone1", "a", "b", "c", "d", "e"]]) {
    await assertFails(updateDoc(ref, { subscribedZoneIds: ids }));
  }
});

test("report accepts integer water depth and rejects negative or fractional depth", async () => {
  const db = verified(env, "alice");
  await assertSucceeds(setDoc(doc(db, "flood_reports/depth"), {
    ...report("alice", "depth"), estimatedWaterLevelCm: 25
  }));
  for (const [id, depth] of [["negative", -1], ["fractional", 2.5]]) {
    await assertFails(setDoc(doc(db, "flood_reports/" + id), {
      ...report("alice", id), estimatedWaterLevelCm: depth
    }));
  }
});

test("votes reject invalid types, timestamps and extra fields", async () => {
  const db = verified(env, "bob");
  const vote = { voteType: "CONFIRM", createdAt: serverTimestamp() };
  await assertSucceeds(setDoc(doc(db, "flood_reports/report1/votes/bob"), vote));
  const invalid = [{ voteType: "RESOLVE" }, { createdAt: time }, { admin: true }];
  for (let i = 0; i < invalid.length; i++) {
    const uid = "invalidVoter" + i;
    await assertFails(setDoc(doc(verified(env, uid), "flood_reports/report1/votes/" + uid), {
      ...vote, ...invalid[i]
    }));
  }
});

test("guests can read active public references but cannot read drafts or inactive alerts", async () => {
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await setDoc(doc(db, "alerts/active"), { isActive: true });
    await setDoc(doc(db, "alerts/inactive"), { isActive: false });
    await setDoc(doc(db, "weather_data/zone1"), { riskLevel: "UNKNOWN" });
    await setDoc(doc(db, "emergency_contacts/contact1"), { departmentName: "Synthetic" });
  });
  const db = guest(env);
  for (const path of ["alerts/active", "weather_data/zone1", "emergency_contacts/contact1", "public_reports/report1"]) {
    await assertSucceeds(getDoc(doc(db, path)));
    await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), path)));
  }
  await assertFails(getDoc(doc(db, "alerts/inactive")));
  await assertFails(getDoc(doc(db, "public_reports/hidden")));
});
test("new profile role must match the exact authenticated email domain", async () => {
  const student = verified(env, "domainStudent", "student@siswa.um.edu.my");
  const staff = verified(env, "domainStaff", "staff@um.edu.my");
  const visitor = verified(env, "domainVisitor", "visitor@gmail.com");
  await assertSucceeds(setDoc(doc(student, "users/domainStudent"), profile("STUDENT")));
  await assertFails(setDoc(doc(student, "users/studentWrong"), profile("STAFF")));
  await assertSucceeds(setDoc(doc(staff, "users/domainStaff"), profile("STAFF")));
  await assertFails(setDoc(doc(staff, "users/staffWrong"), profile("STUDENT")));
  await assertSucceeds(setDoc(doc(visitor, "users/domainVisitor"), profile("VISITOR")));
  await assertFails(setDoc(doc(visitor, "users/visitorWrong"), profile("STAFF")));
});
