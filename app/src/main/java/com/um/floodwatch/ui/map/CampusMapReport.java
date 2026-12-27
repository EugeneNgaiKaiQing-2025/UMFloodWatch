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

    public CampusMapReport(String id, String zoneId, String incidentType, String severity,
                           String verificationStatus, String status, Timestamp createdAt,
                           boolean privateToOwner) {
        this.id = id;
        this.zoneId = zoneId;
        this.incidentType = incidentType;
        this.severity = severity;
        this.verificationStatus = verificationStatus;
        this.status = status;
        this.createdAt = createdAt;
        this.privateToOwner = privateToOwner;
    }
}