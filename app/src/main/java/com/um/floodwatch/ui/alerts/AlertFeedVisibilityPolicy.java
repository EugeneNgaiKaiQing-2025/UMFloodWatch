package com.um.floodwatch.ui.alerts;

import java.util.Set;

public final class AlertFeedVisibilityPolicy {
    private AlertFeedVisibilityPolicy() {}

    public static boolean shouldShowLoading(boolean alertSnapshotLoaded, boolean subscriptionsReady) {
        return !alertSnapshotLoaded || !subscriptionsReady;
    }

    public static boolean shouldShowEmptyState(boolean alertSnapshotLoaded, boolean subscriptionsReady,
                                               boolean hasLoadError, int visibleItemCount) {
        return alertSnapshotLoaded && subscriptionsReady && !hasLoadError && visibleItemCount == 0;
    }

    public static boolean isVisible(AlertListItem item, boolean subscriptionsReady, Set<String> subscriptions) {
        if (!"COMMUNITY_ADVISORY".equals(item.sourceType)) return true;
        return subscriptionsReady && item.zoneId != null && subscriptions.contains(item.zoneId);
    }
}