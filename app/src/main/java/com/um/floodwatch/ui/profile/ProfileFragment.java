package com.um.floodwatch.ui.profile;

import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import com.um.floodwatch.ui.shared.WorkspaceFragment;

public final class ProfileFragment extends WorkspaceFragment {
    @Override
    protected WorkspaceDestination destination() {
        return WorkspaceDestination.PROFILE;
    }
}