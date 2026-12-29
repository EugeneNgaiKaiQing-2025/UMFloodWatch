package com.um.floodwatch.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;
import java.util.Map;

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
    public Map<String, Object> aiAssessment;
    public Boolean isSyntheticDemo;
    public String syntheticLabel;
    public String verificationStatus;
    public String status;
    public Timestamp createdAt;
    public Timestamp updatedAt;

    public FloodReport() {}
}
