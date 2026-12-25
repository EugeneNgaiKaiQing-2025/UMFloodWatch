package com.um.floodwatch.ui.map;

import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import com.um.floodwatch.ui.shared.WorkspaceFragment;

public final class MapFragment extends WorkspaceFragment {
    @Override
    protected WorkspaceDestination destination() {
        return WorkspaceDestination.MAP;
    }
}