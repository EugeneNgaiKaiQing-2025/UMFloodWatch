package com.um.floodwatch.ui.report;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class CommunityReportLabelsTest {
    @Test public void analyzedUnverifiedStatusIsShownOnce() {
        assertEquals("AI Assessed · Unverified", CommunityReportLabels.combined("ANALYZED", "UNVERIFIED"));
    }

    @Test public void independentConfirmationKeepsBothLabels() {
        assertEquals("AI Assessed · Unverified · Community Confirmed",
            CommunityReportLabels.combined("ANALYZED", "COMMUNITY_CONFIRMED"));
    }

    @Test public void missingAssessmentRemainsUnverified() {
        assertEquals("Unverified", CommunityReportLabels.combined("FAILED", null));
    }

    @Test public void syntheticPublicationModeRestoresMarkerWhenBooleanIsMissing() {
        assertEquals(true, CommunityReportLabels.isSyntheticDemo(false, null, "SYNTHETIC_DEMO", null));
    }

    @Test public void visibleSyntheticTitleRestoresMarkerWhenStructuredFieldsAreMissing() {
        assertEquals(true, CommunityReportLabels.isSyntheticDemo(false, null, null,
            "TEST ONLY – Simulated incident"));
    }

    @Test public void missingSyntheticLabelUsesClearDefault() {
        assertEquals("TEST ONLY – Simulated incident", CommunityReportLabels.syntheticLabel(" "));
    }
}