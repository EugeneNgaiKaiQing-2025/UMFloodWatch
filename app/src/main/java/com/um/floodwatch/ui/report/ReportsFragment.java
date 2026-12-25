package com.um.floodwatch.ui.report;

import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import com.um.floodwatch.ui.shared.WorkspaceFragment;

public final class ReportsFragment extends WorkspaceFragment {
    @Override
    protected WorkspaceDestination destination() {
        return WorkspaceDestination.REPORTS;
    }
}