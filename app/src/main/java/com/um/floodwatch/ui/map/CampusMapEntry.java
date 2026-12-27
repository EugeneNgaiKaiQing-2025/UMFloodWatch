package com.um.floodwatch.ui.map;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;

public final class CampusMapEntry {
    public final String id;
    public final String name;
    public final String zoneType;
    public final GeoPoint location;
    public final String pedestrianStatus;
    public final String vehicleStatus;
    public final Boolean isFloodProne;
    public final Timestamp updatedAt;
    public final Timestamp expiresAt;
    public final boolean localOnly;
    public final boolean landmark;
    public final String sourceOsmType;
    public final String sourceOsmId;

    public CampusMapEntry(String id, String name, String zoneType, GeoPoint location,
                          String pedestrianStatus, String vehicleStatus, Boolean isFloodProne,
                          Timestamp updatedAt, Timestamp expiresAt, boolean localOnly,
                          boolean landmark, String sourceOsmType, String sourceOsmId) {
        this.id=id; this.name=name; this.zoneType=zoneType; this.location=location;
        this.pedestrianStatus=pedestrianStatus; this.vehicleStatus=vehicleStatus;
        this.isFloodProne=isFloodProne; this.updatedAt=updatedAt; this.expiresAt=expiresAt;
        this.localOnly=localOnly; this.landmark=landmark;
        this.sourceOsmType=sourceOsmType; this.sourceOsmId=sourceOsmId;
    }

    public CampusMapEntry withRemoteZone(com.um.floodwatch.model.CampusZone zone) {
        return new CampusMapEntry(id, zone.name == null ? name : zone.name,
            zone.zoneType == null ? zoneType : zone.zoneType,
            zone.location == null ? location : zone.location,
            zone.pedestrianStatus, zone.vehicleStatus, zone.isFloodProne,
            zone.updatedAt, zone.expiresAt, false, false, sourceOsmType, sourceOsmId);
    }
}