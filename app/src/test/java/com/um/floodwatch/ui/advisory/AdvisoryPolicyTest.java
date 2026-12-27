package com.um.floodwatch.ui.advisory;

import org.junit.Test;
import static org.junit.Assert.*;

public final class AdvisoryPolicyTest {
    @Test public void rainIndicatorsUseDocumentedBoundaries() {
        assertEquals(AdvisoryPolicy.RainIndicator.LOWER, AdvisoryPolicy.rainIndicator(0));
        assertEquals(AdvisoryPolicy.RainIndicator.LOWER, AdvisoryPolicy.rainIndicator(4.99));
        assertEquals(AdvisoryPolicy.RainIndicator.ELEVATED, AdvisoryPolicy.rainIndicator(5));
        assertEquals(AdvisoryPolicy.RainIndicator.ELEVATED, AdvisoryPolicy.rainIndicator(19.99));
        assertEquals(AdvisoryPolicy.RainIndicator.HIGHER, AdvisoryPolicy.rainIndicator(20));
        assertEquals(AdvisoryPolicy.RainIndicator.UNAVAILABLE, AdvisoryPolicy.rainIndicator(Double.NaN));
        assertEquals(AdvisoryPolicy.RainIndicator.UNAVAILABLE, AdvisoryPolicy.rainIndicator(-1));
    }

    @Test public void cacheFreshnessIsBoundedAndMissingCacheIsStale() {
        assertFalse(AdvisoryPolicy.isStale(1000, 1000 + 5 * 60 * 60 * 1000L));
        assertTrue(AdvisoryPolicy.isStale(1000, 1000 + 7 * 60 * 60 * 1000L));
        assertTrue(AdvisoryPolicy.isStale(0, 1000));
    }
}
