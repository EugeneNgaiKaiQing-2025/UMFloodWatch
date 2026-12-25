package com.um.floodwatch.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;

public class FloodReport {
    public String userId;
    public String zoneId;
    public String incidentType;
    public String description;
    public GeoPoint location;
    public String photoPath;
    public String reportedSeverity;
    public Long estimatedWaterLevelCm;
    public String aiSeverity;
    public String aiSummary;
    public String verificationStatus;
    public String status;
    public Timestamp createdAt;
    public Timestamp updatedAt;

    public FloodReport() {}
}