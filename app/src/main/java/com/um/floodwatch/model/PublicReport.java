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

    public PublicReport() {}
}