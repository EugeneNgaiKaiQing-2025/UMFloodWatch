package com.um.floodwatch.ui.alerts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.HashSet;
import org.junit.Test;

public final class AlertFeedVisibilityPolicyTest {
    @Test public void subscriptionWaitDoesNotShowEmptyState() {
        assertTrue(AlertFeedVisibilityPolicy.shouldShowLoading(true, false));
        assertFalse(AlertFeedVisibilityPolicy.shouldShowEmptyState(true, false, false, 0));
    }

    @Test public void resolvedSnapshotWithNoVisibleAlertsShowsEmptyState() {
        assertFalse(AlertFeedVisibilityPolicy.shouldShowLoading(true, true));
        assertTrue(AlertFeedVisibilityPolicy.shouldShowEmptyState(true, true, false, 0));
    }

    @Test public void visibleSubscribedAdvisoryDoesNotLeaveEmptyStateBehind() {
        AlertListItem advisory = item("COMMUNITY_ADVISORY", "zone-kk10");
        HashSet<String> subscriptions = new HashSet<>(Collections.singleton("zone-kk10"));
        assertTrue(AlertFeedVisibilityPolicy.isVisible(advisory, true, subscriptions));
        assertFalse(AlertFeedVisibilityPolicy.shouldShowEmptyState(true, true, false, 1));
    }

    @Test public void loadFailureIsNeverPresentedAsEmptyData() {
        assertFalse(AlertFeedVisibilityPolicy.shouldShowEmptyState(true, true, true, 0));
    }

    @Test public void ordinaryAlertDoesNotRequireZoneSubscription() {
        assertTrue(AlertFeedVisibilityPolicy.isVisible(item("OFFICIAL", "zone-kk10"), true, Collections.emptySet()));
    }

    private AlertListItem item(String source, String zoneId) {
        return new AlertListItem("alert-1", zoneId, "Alert", "Message", "UNKNOWN", source, null,
            null, null, "UNVERIFIED", false, null);
    }
}