package com.um.floodwatch.model;

import com.google.firebase.Timestamp;

public class Alert {
    public String zoneId;
    public String reportId;
    public String title;
    public String message;
    public String severity;
    public String sourceType;
    public String communityStatus;
    public Boolean isSyntheticDemo;
    public String syntheticLabel;
    public String alternativeZoneId;
    public Boolean isActive;
    public Timestamp createdAt;
    public Timestamp expiresAt;

    public Alert() {}
}
