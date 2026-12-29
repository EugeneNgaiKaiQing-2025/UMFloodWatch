package com.um.floodwatch.ui.report;

import com.google.firebase.Timestamp;

public final class ReportListItem {
    public final String id;
    public final String zoneId;
    public final String zoneName;
    public final String incidentType;
    public final String severity;
    public final String status;
    public final String verificationStatus;
    public final Timestamp createdAt;
    public final String description;
    public final boolean publicProjection;
    public final int confirmCount;
    public final int clearedCount;
    public final boolean voteTotalsAvailable;
    public final String communityStatus;
    public final boolean syntheticDemo;
    public final String syntheticLabel;
    public final String aiAssessmentStatus;
    public final String aiModelLabel;
    public final Double aiConfidence;
    public final String aiModelVersion;
    public final String aiSummary;

    public ReportListItem(String id, String zoneId, String zoneName, String incidentType,
                          String severity, String status, String verificationStatus,
                          Timestamp createdAt, String description, boolean publicProjection,
                          int confirmCount, int clearedCount, boolean voteTotalsAvailable,
                          String communityStatus, boolean syntheticDemo, String syntheticLabel,
                          String aiAssessmentStatus, String aiModelLabel, Double aiConfidence,
                          String aiModelVersion, String aiSummary) {
        this.id = id;
        this.zoneId = zoneId;
        this.zoneName = zoneName;
        this.incidentType = incidentType;
        this.severity = severity;
        this.status = status;
        this.verificationStatus = verificationStatus;
        this.createdAt = createdAt;
        this.description = description;
        this.publicProjection = publicProjection;
        this.confirmCount = confirmCount;
        this.clearedCount = clearedCount;
        this.voteTotalsAvailable = voteTotalsAvailable;
        this.communityStatus = communityStatus;
        this.syntheticDemo = syntheticDemo;
        this.syntheticLabel = syntheticLabel;
        this.aiAssessmentStatus = aiAssessmentStatus;
        this.aiModelLabel = aiModelLabel;
        this.aiConfidence = aiConfidence;
        this.aiModelVersion = aiModelVersion;
        this.aiSummary = aiSummary;
    }
}
