package com.um.floodwatch.ui.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;
import com.um.floodwatch.model.CampusZone;
import org.junit.Test;

public final class CampusMapPolicyTest {
    private CampusZone zone(String pedestrian, String vehicle, long expiresAtMillis) {
        CampusZone zone = new CampusZone();
        zone.name = "Test zone";
        zone.location = new GeoPoint(3.1, 101.6);
        zone.pedestrianStatus = pedestrian;
        zone.vehicleStatus = vehicle;
        zone.expiresAt = expiresAtMillis < 0 ? null : new Timestamp(new java.util.Date(expiresAtMillis));
        return zone;
    }

    @Test public void walkingUsesPedestrianStatus() {
        assertEquals("CAUTION", CampusMapPolicy.statusFor(zone("caution", "SAFE", -1), "WALKING", 1000));
    }

    @Test public void drivingAndMotorcyclingUseVehicleStatus() {
        CampusZone zone = zone("SAFE", "UNSAFE", -1);
        assertEquals("UNSAFE", CampusMapPolicy.statusFor(zone, "DRIVING", 1000));
        assertEquals("UNSAFE", CampusMapPolicy.statusFor(zone, "MOTORCYCLING", 1000));
    }

    @Test public void missingInvalidAndExpiredStatusesRemainUnknown() {
        assertEquals("UNKNOWN", CampusMapPolicy.statusFor((CampusZone) null, "WALKING", 1000));
        assertEquals("UNKNOWN", CampusMapPolicy.statusFor(zone(null, "SAFE", -1), "WALKING", 1000));
        assertEquals("UNKNOWN", CampusMapPolicy.statusFor(zone("DANGER", "SAFE", -1), "WALKING", 1000));
        assertEquals("UNKNOWN", CampusMapPolicy.statusFor(zone("SAFE", "SAFE", 999), "WALKING", 1000));
    }

    @Test public void searchMatchesCaseInsensitivelyAndAllowsBlankQuery() {
        assertTrue(CampusMapPolicy.matchesSearch("KL Gate", "kl"));
        assertTrue(CampusMapPolicy.matchesSearch("KL Gate", "  "));
        assertFalse(CampusMapPolicy.matchesSearch("KL Gate", "library"));
    }
}