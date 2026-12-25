package com.um.floodwatch.ui.alerts;

import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import com.um.floodwatch.ui.shared.WorkspaceFragment;

public final class AlertsFragment extends WorkspaceFragment {
    @Override
    protected WorkspaceDestination destination() {
        return WorkspaceDestination.ALERTS;
    }
}