package com.um.floodwatch.ui.map;

import com.google.firebase.Timestamp;

public final class CampusMapReport {
    public final String id;
    public final String zoneId;
    public final String incidentType;
    public final String severity;
    public final String verificationStatus;
    public final String status;
    public final Timestamp createdAt;
    public final boolean privateToOwner;
    public final String communityStatus;
    public final boolean syntheticDemo;
    public final String syntheticLabel;
    public final String aiAssessmentStatus;
    public final String aiModelLabel;
    public final Double aiConfidence;
    public final String aiModelVersion;
    public final String aiAssessmentSummary;

    public CampusMapReport(String id, String zoneId, String incidentType, String severity,
                           String verificationStatus, String status, Timestamp createdAt,
                           boolean privateToOwner, String communityStatus, boolean syntheticDemo,
                           String syntheticLabel, String aiAssessmentStatus, String aiModelLabel,
                           Double aiConfidence, String aiModelVersion, String aiAssessmentSummary) {
        this.id = id;
        this.zoneId = zoneId;
        this.incidentType = incidentType;
        this.severity = severity;
        this.verificationStatus = verificationStatus;
        this.status = status;
        this.createdAt = createdAt;
        this.privateToOwner = privateToOwner;
        this.communityStatus = communityStatus;
        this.syntheticDemo = syntheticDemo;
        this.syntheticLabel = syntheticLabel;
        this.aiAssessmentStatus = aiAssessmentStatus;
        this.aiModelLabel = aiModelLabel;
        this.aiConfidence = aiConfidence;
        this.aiModelVersion = aiModelVersion;
        this.aiAssessmentSummary = aiAssessmentSummary;
    }
}
