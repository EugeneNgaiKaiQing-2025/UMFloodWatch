package com.um.floodwatch.model;

import static org.junit.Assert.assertEquals;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.util.CustomClassMapper;
import org.junit.Test;

public class FirestoreOptionalFieldsTest {
    @Test
    public void reportPreservesAssessmentAndWaterDepth() {
        FloodReport report = new FloodReport();
        report.estimatedWaterLevelCm = 25L;
        report.aiSeverity = "MEDIUM";
        report.aiSummary = "Synthetic assessment";
        Object encoded = CustomClassMapper.convertToPlainJavaTypes(report);
        FloodReport decoded = CustomClassMapper.convertToCustomClass(encoded, FloodReport.class, null);
        assertEquals(Long.valueOf(25), decoded.estimatedWaterLevelCm);
        assertEquals("MEDIUM", decoded.aiSeverity);
        assertEquals("Synthetic assessment", decoded.aiSummary);
    }

    @Test
    public void optionalReferencesAndTimesRoundTrip() {
        Timestamp time = new Timestamp(1700000000L, 0);
        CampusZone zone = new CampusZone();
        zone.isFloodProne = false;
        zone.latestReportId = "report1";
        zone.expiresAt = time;
        CampusZone decodedZone = CustomClassMapper.convertToCustomClass(
            CustomClassMapper.convertToPlainJavaTypes(zone), CampusZone.class, null);
        assertEquals(Boolean.FALSE, decodedZone.isFloodProne);
        assertEquals("report1", decodedZone.latestReportId);
        assertEquals(time, decodedZone.expiresAt);

        Alert alert = new Alert();
        alert.isActive = true;
        alert.reportId = "report1";
        alert.alternativeZoneId = "zone2";
        Alert decodedAlert = CustomClassMapper.convertToCustomClass(
            CustomClassMapper.convertToPlainJavaTypes(alert), Alert.class, null);
        assertEquals(Boolean.TRUE, decodedAlert.isActive);
        assertEquals("report1", decodedAlert.reportId);
        assertEquals("zone2", decodedAlert.alternativeZoneId);
    }
}