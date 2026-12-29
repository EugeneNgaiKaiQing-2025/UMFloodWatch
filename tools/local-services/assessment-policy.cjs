function cleanLabel(value) {
  if (typeof value !== "string") return null;
  const label = value.replace(/[\x00-\x1f\x7f]/g, "").trim();
  return label.length > 0 && label.length <= 80 ? label : null;
}

function cleanVersion(value) {
  if (typeof value !== "string") return "unknown";
  return value.replace(/[^A-Za-z0-9._-]/g, "").slice(0, 100) || "unknown";
}

function cleanModelId(value) {
  if (typeof value !== "string") return "unknown";
  return value.replace(/[^A-Za-z0-9._/-]/g, "").slice(0, 150) || "unknown";
}

function assessModelResult(label, confidence, minimumConfidence = 0.70, modelVersion = "unknown", modelId = "unknown") {
  const modelLabel = cleanLabel(label);
  const version = cleanVersion(modelVersion);
  const model = cleanModelId(modelId);
  const validConfidence = Number.isFinite(confidence) && confidence >= 0 && confidence <= 1;
  const flood = modelLabel === "Flooded Scene" || modelLabel === "Flood" || modelLabel === "flooded";
  const nonFlood = modelLabel === "Non Flooded" || modelLabel === "Non-Flooded" || modelLabel === "non_flooded";
  if (!validConfidence || (!flood && !nonFlood) || !Number.isFinite(minimumConfidence)
      || minimumConfidence < 0 || minimumConfidence > 1) {
    return { verificationStatus: "FAILED", modelLabel, confidence: validConfidence ? confidence : null,
      modelId: model,
      modelVersion: version, aiSeverity: null,
      aiSummary: "The local image model returned an invalid or unsupported result. The report remains unverified and requires review." };
  }
  if (nonFlood) {
    return { verificationStatus: "REVIEW_REQUIRED", modelLabel, confidence, modelId: model, modelVersion: version, aiSeverity: null,
      aiSummary: "The model did not classify this image as a flooded scene. The report is held for human review. A single image cannot verify location, does not establish road safety, and does not resolve the incident." };
  }
  const percent = Math.round(confidence * 100);
  if (confidence < minimumConfidence) {
    return { verificationStatus: "REVIEW_REQUIRED", modelLabel, confidence, modelId: model, modelVersion: version, aiSeverity: null,
      aiSummary: "Inconclusive local image assessment: the model predicted visual evidence consistent with flooding (" + percent + "% confidence). The report is held for human review. This image cannot verify location, depth, current conditions, or safety." };
  }
  return { verificationStatus: "ANALYZED", modelLabel, confidence, modelId: model, modelVersion: version, aiSeverity: null,
    aiSummary: "AI assessed: the model predicted visual evidence consistent with flooding (" + percent + "% confidence). This is an unverified community assessment. It does not estimate water depth, verify location, does not establish road safety, and does not resolve the incident." };
}

module.exports = { assessModelResult };
