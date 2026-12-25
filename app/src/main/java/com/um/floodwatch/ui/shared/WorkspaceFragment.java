package com.um.floodwatch.ui.shared;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.FragmentWorkspaceBinding;
import com.um.floodwatch.ui.navigation.NavigationHost;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;

public abstract class WorkspaceFragment extends Fragment {
    private FragmentWorkspaceBinding binding;

    protected abstract WorkspaceDestination destination();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWorkspaceBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        WorkspaceDestination page = destination();
        binding.screenEyebrow.setText(page.eyebrow);
        binding.screenTitle.setText(page.title);
        ViewCompat.setAccessibilityHeading(binding.screenTitle, true);
        binding.screenSubtitle.setText(page.subtitle);
        binding.cardTitle.setText(page.cardTitle);
        binding.cardBody.setText(page.cardBody);
        boolean map = page == WorkspaceDestination.MAP;
        binding.artwork.setImageResource(map ? R.drawable.illustration_map : R.drawable.illustration_workspace);
        binding.artworkIcon.setVisibility(map ? View.GONE : View.VISIBLE);
        binding.artworkIcon.setImageResource(page.icon);

        WorkspaceDestination target;
        int action;
        if (page == WorkspaceDestination.MAP) {
            target = WorkspaceDestination.REPORTS;
            action = R.string.action_reports;
        } else if (page == WorkspaceDestination.REPORTS) {
            target = WorkspaceDestination.INCIDENT;
            action = R.string.action_incident;
        } else if (page == WorkspaceDestination.INCIDENT) {
            target = WorkspaceDestination.REPORTS;
            action = R.string.action_reports;
        } else {
            target = WorkspaceDestination.MAP;
            action = R.string.action_map;
        }
        binding.actionButton.setText(action);
        binding.actionButton.setOnClickListener(v ->
            ((NavigationHost) requireActivity()).openDestination(target));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}