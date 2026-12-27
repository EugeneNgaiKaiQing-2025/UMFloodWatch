const { readFileSync } = require("node:fs");
const { join } = require("node:path");
const { initializeTestEnvironment } = require("@firebase/rules-unit-testing");

async function createEnvironment(suite = "policy") {
  const ruleFiles = { baseline: "firestore.baseline.rules", policy: "firestore.proposed.rules" };
  if (!Object.hasOwn(ruleFiles, suite)) throw new Error("Unknown test suite");
  if (!process.env.FIRESTORE_EMULATOR_HOST) {
    throw new Error("Run through the local Firestore emulator");
  }
  return initializeTestEnvironment({
    projectId: "demo-umfloodwatch",
    firestore: {
      rules: readFileSync(join(__dirname, ruleFiles[suite]), "utf8")
    }
  });
}

function verified(env, uid, email = uid + "@siswa.um.edu.my") {
  return env.authenticatedContext(uid, {
    email,
    email_verified: true,
    firebase: { sign_in_provider: "password" }
  }).firestore();
}

function guest(env) {
  return env.authenticatedContext("guest", {
    firebase: { sign_in_provider: "anonymous" }
  }).firestore();
}

module.exports = { createEnvironment, verified, guest };