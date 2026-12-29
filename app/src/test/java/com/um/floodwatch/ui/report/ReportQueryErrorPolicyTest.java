package com.um.floodwatch.ui.report;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class ReportQueryErrorPolicyTest {
    @Test public void permissionErrorsAreNotReportedAsNetworkFailures() {
        assertEquals(ReportQueryErrorPolicy.Category.ACCESS_DENIED,
            ReportQueryErrorPolicy.classify("PERMISSION_DENIED"));
        assertEquals(ReportQueryErrorPolicy.Category.ACCESS_DENIED,
            ReportQueryErrorPolicy.classify("UNAUTHENTICATED"));
    }

    @Test public void transientAndServiceErrorsHaveSeparateCategory() {
        assertEquals(ReportQueryErrorPolicy.Category.NETWORK_OR_SERVICE,
            ReportQueryErrorPolicy.classify("UNAVAILABLE"));
        assertEquals(ReportQueryErrorPolicy.Category.NETWORK_OR_SERVICE,
            ReportQueryErrorPolicy.classify("DEADLINE_EXCEEDED"));
    }
}
