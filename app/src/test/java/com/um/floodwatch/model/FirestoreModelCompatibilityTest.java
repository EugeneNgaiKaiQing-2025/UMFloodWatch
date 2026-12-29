package com.um.floodwatch.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.util.CustomClassMapper;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

// Uses the SDK mapper directly for a JVM round trip. This internal SDK API may
// need updating when the Firebase BoM changes. No network or credentials are used.
@RunWith(Parameterized.class)
public class FirestoreModelCompatibilityTest {
    private final String modelName;
    private final Map<String, Object> expected;

    public FirestoreModelCompatibilityTest(String modelName, Map<String, Object> expected) {
        this.modelName = modelName;
        this.expected = expected;
    }

    private static Map<String, Object> fields(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            result.put((String) pairs[i], pairs[i + 1]);
        }
        return result;
    }

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> cases() {
        Timestamp time = new Timestamp(1700000000L, 0);
        GeoPoint point = new GeoPoint(3.0, 101.0);
        return Arrays.asList(new Object[][] {
            {"User", fields("name", "Test", "role", "STUDENT", "commuteMode", "WALKING",
                "subscribedZoneIds", List.of("zone1"), "createdAt", time)},
            {"CampusZone", fields("name", "Test zone", "zoneType", "ROAD", "location", point,
                "pedestrianStatus", "UNKNOWN", "vehicleStatus", "CAUTION", "isFloodProne", true,
                "historicalRiskNote", "Historical reference only", "historicalSourceUrls",
                List.of("https://myum.um.edu.my/news/flood-awareness"),
                "historicalAffectedAreas", List.of("Faculty of Law frontage", "Jambatan Lingkungan Budi"),
                "latestReportId", null, "updatedAt", time, "expiresAt", null)},
            {"FloodReport", fields("userId", "alice", "zoneId", "zone1", "incidentType", "FLOOD",
                "description", "Synthetic", "location", point, "photoPath", "reports/alice/report1/photo.jpg",
                "reportedSeverity", "LOW", "estimatedWaterLevelCm", null, "aiSeverity", null,
                "aiSummary", "AI assessed and unverified", "aiAssessment", fields("modelLabel", "Flooded Scene",
                    "confidence", 0.86d, "modelId", "prithivMLmods/Flood-Image-Detection",
                    "modelVersion", "1fb5408", "assessedAt", time, "status", "ANALYZED"),
                "isSyntheticDemo", true, "syntheticLabel", "TEST ONLY – Simulated incident",
                "verificationStatus", "ANALYZED", "status", "ACTIVE",
                "createdAt", time, "updatedAt", time)},
            {"Vote", fields("voteType", "CONFIRM", "createdAt", time)},
            {"PublicReport", fields("zoneId", "zone1", "incidentType", "FLOOD", "reportedSeverity", "LOW",
                "createdAt", time, "status", "ACTIVE", "publicationStatus", "PUBLISHED", "confirmCount", 1L,
                "clearedCount", 0L, "votesUpdatedAt", time, "communityStatus", "COMMUNITY_CONFIRMED",
                "isSyntheticDemo", true, "syntheticLabel", "TEST ONLY – Simulated incident",
                "aiAssessmentStatus", "ANALYZED", "aiModelLabel", "Flooded Scene", "aiModelId", "prithivMLmods/Flood-Image-Detection",
                "aiConfidence", 0.86d, "aiModelVersion", "1fb5408", "aiAssessedAt", time,
                "aiAssessmentSummary", "AI assessed; unverified", "aiAssessmentNotice", "AI is assistive only")},
            {"Alert", fields("zoneId", "zone1", "reportId", null, "title", "Test", "message", "Synthetic",
                "severity", "LOW", "sourceType", "COMMUNITY_REPORT", "alternativeZoneId", null,
                "isActive", true, "createdAt", time, "expiresAt", time, "communityStatus", "UNVERIFIED",
                "isSyntheticDemo", true, "syntheticLabel", "TEST ONLY – Simulated incident")},
            {"EmergencyContact", fields("departmentName", "Test", "phoneNumber", "000", "description", "Synthetic")},
            {"WeatherData", fields("zoneId", "zone1", "rainfallMmLastHour", 1.5d,
                "riskLevel", "UNKNOWN", "recordedAt", time)}
        });
    }

    @Test
    public void mapsSchemaFieldsInBothDirections() throws Exception {
        Class<?> modelClass = Class.forName("com.um.floodwatch.model." + modelName);
        assertNotNull(modelClass.getConstructor());
        Object decoded = CustomClassMapper.convertToCustomClass(expected, modelClass, null);
        assertNotNull(decoded);
        Object encoded = CustomClassMapper.convertToPlainJavaTypes(decoded);
        assertEquals(expected, encoded);
    }
}
