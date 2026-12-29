package com.um.floodwatch.model;

import com.google.firebase.Timestamp;

public class PublicReport {
    public String zoneId;
    public String incidentType;
    public String reportedSeverity;
    public Timestamp createdAt;
    public String status;
    public String publicationStatus;
    public Long confirmCount;
    public Long clearedCount;
    public Timestamp votesUpdatedAt;
    public String communityStatus;
    public Boolean isSyntheticDemo;
    public String syntheticLabel;
    public String aiAssessmentStatus;
    public String aiModelLabel;
    public String aiModelId;
    public Double aiConfidence;
    public String aiModelVersion;
    public Timestamp aiAssessedAt;
    public String aiAssessmentSummary;
    public String aiAssessmentNotice;

    public PublicReport() {}
}
