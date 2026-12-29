package com.um.floodwatch.ui.report;

public final class CommunityReportLabels {
    private static final String DEFAULT_SYNTHETIC_LABEL = "TEST ONLY – Simulated incident";

    private CommunityReportLabels() {}

    public static boolean isSyntheticDemo(Boolean flag, String syntheticLabel, String publicationMode, String title) {
        return Boolean.TRUE.equals(flag) || "SYNTHETIC_DEMO".equals(publicationMode)
            || hasText(syntheticLabel) || (title != null && title.trim().startsWith("TEST ONLY –"));
    }

    public static String syntheticLabel(String label) {
        return hasText(label) ? label.trim() : DEFAULT_SYNTHETIC_LABEL;
    }

    public static String assessment(String status) {
        if ("ANALYZED".equals(status)) return "AI Assessed · Unverified";
        if (status == null || status.isEmpty() || "PENDING".equals(status) || "FAILED".equals(status)
                || "REVIEW_REQUIRED".equals(status)) return "Unverified";
        return title(status);
    }

    public static String community(String status) {
        if ("COMMUNITY_CONFIRMED".equals(status)) return "Community Confirmed";
        if ("CLEARED_REPORTED".equals(status)) return "Cleared Reported";
        if ("CONFLICTING_EVIDENCE".equals(status)) return "Conflicting Evidence";
        if ("EXPIRED".equals(status)) return "Expired";
        if ("RESOLVED".equals(status)) return "Resolved";
        return "Unverified";
    }

    public static String combined(String assessmentStatus, String communityStatus) {
        String assessment = assessment(assessmentStatus);
        if (communityStatus == null || communityStatus.isEmpty()
                || "UNVERIFIED".equals(communityStatus)) return assessment;
        return assessment + " · " + community(communityStatus);
    }

    private static String title(String value) {
        StringBuilder label = new StringBuilder();
        for (String part : value.toLowerCase(java.util.Locale.ROOT).split("_")) {
            if (part.isEmpty()) continue;
            if (label.length() > 0) label.append(' ');
            label.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return label.toString();
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
