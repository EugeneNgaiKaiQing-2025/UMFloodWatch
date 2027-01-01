package com.um.floodwatch.ui.report;

import org.junit.Test;
import static org.junit.Assert.*;

public final class ReportPolicyTest {
    @Test public void verifiedSignedInAccountsCanSubmit() {
        assertTrue(ReportPolicy.canSubmit(true, false, true));
        assertFalse(ReportPolicy.canSubmit(false, false, true));
        assertFalse(ReportPolicy.canSubmit(true, true, true));
        assertFalse(ReportPolicy.canSubmit(true, false, false));
    }

    @Test public void verifiedUmAccountsCanVote() {
        assertTrue(ReportPolicy.canVote(true, false, true, "student@siswa.um.edu.my"));
        assertTrue(ReportPolicy.canVote(true, false, true, "staff@um.edu.my"));
        assertFalse(ReportPolicy.canVote(true, false, true, "visitor@example.com"));
        assertFalse(ReportPolicy.canVote(true, false, true, "student@siswa.um.edu.my.example.com"));
        assertFalse(ReportPolicy.canVote(true, false, false, "student@siswa.um.edu.my"));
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
