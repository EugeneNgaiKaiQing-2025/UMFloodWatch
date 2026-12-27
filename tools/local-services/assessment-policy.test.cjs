const test = require("node:test");
const assert = require("node:assert/strict");
const { assessModelResult } = require("./assessment-policy.cjs");

test("high-confidence flood image produces an assessment without AI severity", () => {
  const result = assessModelResult("Flooded Scene", 0.91);
  assert.equal(result.verificationStatus, "ANALYZED");
  assert.equal(result.aiSeverity, null);
  assert.match(result.aiSummary, /does not estimate water depth/);
  assert.match(result.aiSummary, /does not resolve the incident/);
});

test("high-confidence non-flood image remains an assessment, not a safety signal", () => {
  const result = assessModelResult("Non Flooded", 0.88);
  assert.equal(result.verificationStatus, "ANALYZED");
  assert.equal(result.aiSeverity, null);
  assert.match(result.aiSummary, /does not establish road safety/);
});

test("low-confidence prediction requires review", () => {
  const result = assessModelResult("Flooded Scene", 0.54);
  assert.equal(result.verificationStatus, "REVIEW_REQUIRED");
  assert.equal(result.aiSeverity, null);
});

test("invalid output fails closed", () => {
  for (const value of [NaN, -0.1, 1.1]) {
    const result = assessModelResult("Flooded Scene", value);
    assert.equal(result.verificationStatus, "FAILED");
    assert.equal(result.aiSeverity, null);
  }
  assert.equal(assessModelResult("other", 0.9).verificationStatus, "FAILED");
});
