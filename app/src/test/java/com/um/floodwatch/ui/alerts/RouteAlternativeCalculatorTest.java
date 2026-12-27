package com.um.floodwatch.ui.alerts;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;
import com.um.floodwatch.ui.map.CampusMapEntry;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public final class RouteAlternativeCalculatorTest {
    @Test public void unknownAndStaleGatesNeverBecomeSafeRecommendations() {
        long now = 1_800_000_000_000L;
        CampusMapEntry destination = gate("dest", "SAFE", "SAFE", new Timestamp(new java.util.Date(now)));
        CampusMapEntry unknown = gate("unknown", "UNKNOWN", "UNKNOWN", null);
        CampusMapEntry futureSafe = gate("future", "SAFE", "SAFE", new Timestamp(new java.util.Date(now + 60_000L)));
        CampusMapEntry staleSafe = gate("stale", "SAFE", "SAFE", new Timestamp(new java.util.Date(now - 3 * 60 * 60 * 1000L)));
        List<RouteAlternativeCalculator.Alternative> result = RouteAlternativeCalculator.alternatives(
            Arrays.asList(destination, unknown, futureSafe, staleSafe), "dest", "WALKING", Collections.emptyMap(), now);
        assertEquals(3, result.size());
        for (RouteAlternativeCalculator.Alternative alternative : result) {
            assertEquals("UNKNOWN", alternative.status);
            assertTrue(alternative.reason.contains("not recommended as safe"));
        }
    }

    @Test public void modeSelectsTheAppropriateFreshStatusAndActiveReportsReduceConfidence() {
        long now = 1_800_000_000_000L;
        CampusMapEntry gate = gate("candidate", "SAFE", "UNSAFE", new Timestamp(new java.util.Date(now - 10_000)));
        java.util.Map<String, Integer> reports = new java.util.HashMap<>();
        reports.put("candidate", 1);
        RouteAlternativeCalculator.Alternative walking = RouteAlternativeCalculator.alternatives(
            Collections.singletonList(gate), "other", "WALKING", reports, now).get(0);
        RouteAlternativeCalculator.Alternative driving = RouteAlternativeCalculator.alternatives(
            Collections.singletonList(gate), "other", "DRIVING", Collections.emptyMap(), now).get(0);
        assertEquals("SAFE", walking.status);
        assertTrue(walking.reason.contains("Caution"));
        assertEquals("UNSAFE", driving.status);
        assertTrue(driving.reason.contains("Avoid"));
    }

    private CampusMapEntry gate(String id, String walking, String vehicle, Timestamp updated) {
        return new CampusMapEntry(id, id, "GATE", new GeoPoint(3.1, 101.6), walking, vehicle,
            false, updated, null, false, false, "", "");
    }
}
