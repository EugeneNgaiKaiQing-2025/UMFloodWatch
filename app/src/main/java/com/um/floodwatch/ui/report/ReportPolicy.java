package com.um.floodwatch.ui.report;

import com.um.floodwatch.auth.AccountClassification;
import java.util.Arrays;
import java.util.List;

public final class ReportPolicy {
    public static final List<String> INCIDENT_TYPES = Arrays.asList("FLOOD", "BLOCKED_ROAD", "FALLEN_TREE");
    public static final List<String> SEVERITIES = Arrays.asList("LOW", "MEDIUM", "HIGH");

    private ReportPolicy() {}

    public static boolean canSubmit(boolean signedIn, boolean anonymous, boolean emailVerified) {
        return signedIn && !anonymous && emailVerified;
    }

    public static boolean canVote(boolean signedIn, boolean anonymous, boolean emailVerified, String email) {
        return signedIn && AccountClassification.hasVerifiedUmIdentity(email, emailVerified, anonymous);
    }

    public static String validate(String zoneId, String incidentType, String severity,
                                  String description, String waterLevelCm, boolean hasPhoto) {
        if (zoneId == null || zoneId.trim().isEmpty()) return "Select a campus zone.";
        if (!INCIDENT_TYPES.contains(incidentType)) return "Select a valid incident type.";
        if (!SEVERITIES.contains(severity)) return "Select a valid reported severity.";
        String text = description == null ? "" : description.trim();
        if (text.isEmpty() || text.length() > 2000) return "Enter a description between 1 and 2000 characters.";
        if ("FLOOD".equals(incidentType) && waterLevelCm != null && !waterLevelCm.trim().isEmpty()) {
            try {
                int level = Integer.parseInt(waterLevelCm.trim());
                if (level < 0 || level > 300) return "Water level must be between 0 and 300 cm.";
            } catch (NumberFormatException error) {
                return "Enter a whole-number water level in centimetres.";
            }
        }
        if (!"FLOOD".equals(incidentType) && waterLevelCm != null && !waterLevelCm.trim().isEmpty()) {
            return "Water level is only used for flood reports.";
        }
        if (!hasPhoto) return "Choose or capture a photo.";
        return null;
    }
}
