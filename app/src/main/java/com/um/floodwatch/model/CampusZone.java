package com.um.floodwatch.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;
import java.util.List;

public class CampusZone {
    public String name;
    public String zoneType;
    public GeoPoint location;
    public String pedestrianStatus;
    public String vehicleStatus;
    public Boolean isFloodProne;
    public String historicalRiskNote;
    public List<String> historicalSourceUrls;
    public List<String> historicalAffectedAreas;
    public String latestReportId;
    public Timestamp updatedAt;
    public Timestamp expiresAt;

    public CampusZone() {}
}