const { test, before, after } = require("node:test");
const { doc, getDoc, setDoc } = require("firebase/firestore");
const { assertFails } = require("@firebase/rules-unit-testing");
const { createEnvironment, verified, guest } = require("./test-support.cjs");

let env;
before(async () => { env = await createEnvironment("baseline"); });
after(async () => { if (env) await env.cleanup(); });

test("deny unauthenticated reads", async () => {
  const db = env.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(db, "campus_zones", "zone1")));
});

test("deny client profile creation in the starter", async () => {
  const db = verified(env, "alice");
  await assertFails(setDoc(doc(db, "users", "alice"), { name: "Test" }));
});

test("deny guest and registered writes to authoritative data", async () => {
  for (const db of [guest(env), verified(env, "alice")]) {
    for (const path of ["campus_zones/zone1", "alerts/alert1", "public_reports/report1", "weather_data/zone1", "emergency_contacts/contact1"]) {
      await assertFails(setDoc(doc(db, path), { status: "SAFE" }));
    }
  }
});

test("deny private report reads and vote writes", async () => {
  const db = verified(env, "alice");
  await assertFails(getDoc(doc(db, "flood_reports", "report1")));
  await assertFails(setDoc(doc(db, "flood_reports/report1/votes/alice"), { voteType: "CONFIRM" }));
});