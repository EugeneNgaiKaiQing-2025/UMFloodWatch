package com.um.floodwatch.ui.alerts;

import com.google.firebase.Timestamp;

public final class AlertListItem {
    public final String id;
    public final String zoneId;
    public final String title;
    public final String message;
    public final String severity;
    public final String sourceType;
    public final String alternativeZoneId;
    public final Timestamp createdAt;
    public final Timestamp expiresAt;
    public final String communityStatus;
    public final boolean syntheticDemo;
    public final String syntheticLabel;

    public AlertListItem(String id, String zoneId, String title, String message, String severity,
                         String sourceType, String alternativeZoneId, Timestamp createdAt, Timestamp expiresAt,
                         String communityStatus, boolean syntheticDemo, String syntheticLabel) {
        this.id=id; this.zoneId=zoneId; this.title=title; this.message=message;
        this.severity=severity; this.sourceType=sourceType; this.alternativeZoneId=alternativeZoneId;
        this.createdAt=createdAt; this.expiresAt=expiresAt;
        this.communityStatus=communityStatus; this.syntheticDemo=syntheticDemo; this.syntheticLabel=syntheticLabel;
    }
}
