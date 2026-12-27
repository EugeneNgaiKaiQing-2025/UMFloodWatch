function assessModelResult(label, confidence) {
  if (!Number.isFinite(confidence) || confidence < 0 || confidence > 1) {
    return { verificationStatus: "FAILED", aiSeverity: null,
      aiSummary: "The local image model returned an invalid result. No conclusion was recorded." };
  }
  const flooded = label === "Flooded Scene" || label === "Flood" || label === "flooded";
  const nonFlooded = label === "Non Flooded" || label === "Non-Flooded" || label === "non_flooded";
  if (!flooded && !nonFlooded) {
    return { verificationStatus: "FAILED", aiSeverity: null,
      aiSummary: "The local image model returned an unsupported label. No conclusion was recorded." };
  }
  const percent = Math.round(confidence * 100);
  const assessment = flooded ? "visual evidence consistent with flooding" : "a non-flooded image class";
  const status = confidence < 0.70 ? "REVIEW_REQUIRED" : "ANALYZED";
  const prefix = confidence < 0.70 ? "Inconclusive local image assessment" : "Local image assessment";
  return { verificationStatus: status, aiSeverity: null,
    aiSummary: `${prefix}: the model predicted ${assessment} (${percent}% confidence). This single-image assessment does not estimate water depth, does not verify the incident location, does not establish road safety, and does not resolve the incident.` };
}

module.exports = { assessModelResult };
