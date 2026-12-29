const SYNTHETIC_LABEL = "TEST ONLY – Simulated incident";
function isFloodLabel(label) {
  return label === "Flooded Scene" || label === "Flood" || label === "flooded";
}
function communityStatusForVotes(confirmCount, clearedCount, confirmThreshold = 3, clearedThreshold = 3) {
  if (!Number.isInteger(confirmCount) || confirmCount < 0
      || !Number.isInteger(clearedCount) || clearedCount < 0
      || !Number.isInteger(confirmThreshold) || confirmThreshold < 2
      || !Number.isInteger(clearedThreshold) || clearedThreshold < 2) {
    throw new TypeError("Vote counts must be non-negative integers and demonstration thresholds must be at least two.");
  }
  if (confirmCount > 0 && clearedCount > 0
      && ((confirmCount >= confirmThreshold && clearedCount >= clearedThreshold) || confirmCount === clearedCount)) {
    return "CONFLICTING_EVIDENCE";
  }
  if (confirmCount >= confirmThreshold && confirmCount > clearedCount) return "COMMUNITY_CONFIRMED";
  if (clearedCount >= clearedThreshold && clearedCount > confirmCount) return "CLEARED_REPORTED";
  return "UNVERIFIED";
}
module.exports = { SYNTHETIC_LABEL, isFloodLabel, communityStatusForVotes };
