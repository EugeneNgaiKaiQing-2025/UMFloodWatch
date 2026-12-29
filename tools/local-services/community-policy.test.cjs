const test = require("node:test");
const assert = require("node:assert/strict");
const { SYNTHETIC_LABEL, isFloodLabel, communityStatusForVotes } = require("./community-policy.cjs");

test("one vote stays unverified and independent threshold confirms community status", () => {
  assert.equal(communityStatusForVotes(0, 0, 2, 2), "UNVERIFIED");
  assert.equal(communityStatusForVotes(1, 0, 2, 2), "UNVERIFIED");
  assert.equal(communityStatusForVotes(2, 0, 2, 2), "COMMUNITY_CONFIRMED");
});

test("cleared votes remain community feedback and do not resolve reports", () => {
  assert.equal(communityStatusForVotes(0, 2, 2, 2), "CLEARED_REPORTED");
});

test("balanced and independently threshold-reaching votes surface conflict", () => {
  assert.equal(communityStatusForVotes(1, 1, 2, 2), "CONFLICTING_EVIDENCE");
  assert.equal(communityStatusForVotes(2, 2, 2, 2), "CONFLICTING_EVIDENCE");
});

test("unsupported image classes cannot trigger flood publication", () => {
  assert.equal(isFloodLabel("Flooded Scene"), true);
  assert.equal(isFloodLabel("Non Flooded"), false);
  assert.equal(SYNTHETIC_LABEL, "TEST ONLY – Simulated incident");
});
