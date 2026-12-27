package com.um.floodwatch.ui.report;

import org.junit.Test;
import static org.junit.Assert.*;

public final class ReportPolicyTest {
    @Test public void onlyVerifiedPasswordAccountsCanSubmit() {
        assertTrue(ReportPolicy.canSubmit(true, false, true, "student@siswa.um.edu.my"));
        assertFalse(ReportPolicy.canSubmit(false, false, true, "student@siswa.um.edu.my"));
        assertFalse(ReportPolicy.canSubmit(true, true, true, "student@siswa.um.edu.my"));
        assertFalse(ReportPolicy.canSubmit(true, false, false, "student@siswa.um.edu.my"));
        assertTrue(ReportPolicy.canSubmit(true, false, true, "staff@um.edu.my"));
        assertFalse(ReportPolicy.canSubmit(true, false, true, "visitor@gmail.com"));
        assertFalse(ReportPolicy.canSubmit(true, false, true, "student@siswa.um.edu.my.example.com"));
    }

    @Test public void validatesEnumsDescriptionPhotoAndRelevantWaterLevel() {
        assertNull(ReportPolicy.validate("zone-a", "FLOOD", "MEDIUM", "Water on path", "25", true));
        assertNull(ReportPolicy.validate("zone-a", "FLOOD", "LOW", "Standing water", "", true));
        assertNull(ReportPolicy.validate("zone-a", "BLOCKED_ROAD", "HIGH", "Road is blocked", "", true));
        assertNotNull(ReportPolicy.validate("", "FLOOD", "LOW", "Water", "", true));
        assertNotNull(ReportPolicy.validate("zone-a", "OTHER", "LOW", "Water", "", true));
        assertNotNull(ReportPolicy.validate("zone-a", "FLOOD", "URGENT", "Water", "", true));
        assertNotNull(ReportPolicy.validate("zone-a", "FLOOD", "LOW", "  ", "", true));
        assertNotNull(ReportPolicy.validate("zone-a", "FLOOD", "LOW", "Water", "301", true));
        assertNotNull(ReportPolicy.validate("zone-a", "FLOOD", "LOW", "Water", "2.4", true));
        assertNotNull(ReportPolicy.validate("zone-a", "FALLEN_TREE", "LOW", "Tree", "20", true));
        assertNotNull(ReportPolicy.validate("zone-a", "FLOOD", "LOW", "Water", "", false));
    }
}
