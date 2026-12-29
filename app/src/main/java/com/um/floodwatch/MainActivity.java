package com.um.floodwatch;

import android.os.Bundle;
import android.view.View;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import com.um.floodwatch.databinding.ActivityMainBinding;
import com.um.floodwatch.ui.navigation.NavigationHost;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;

public final class MainActivity extends AppCompatActivity implements NavigationHost {
    public static final String EXTRA_OPEN_ALERTS = "open_alerts";
    private static final String STATE_DESTINATION = "selected_destination";
    private ActivityMainBinding binding;
    private WorkspaceDestination selected = WorkspaceDestination.MAP;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.appHeader.developmentBadge.setVisibility(
            BuildConfig.IS_DEVELOPMENT_BUILD ? View.VISIBLE : View.GONE);
        WindowCompat.getInsetsController(getWindow(), binding.getRoot())
            .setAppearanceLightNavigationBars(getResources().getBoolean(R.bool.light_system_bars));
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        if (savedInstanceState != null) {
            WorkspaceDestination restored = WorkspaceDestination.fromItemId(
                savedInstanceState.getInt(STATE_DESTINATION, R.id.nav_map));
            if (restored != null) selected = restored;
        }
        if (getIntent().getBooleanExtra(EXTRA_OPEN_ALERTS, false)) selected = WorkspaceDestination.ALERTS;
        binding.navigationBar.bottomNavigation.setSaveEnabled(false);
        binding.navigationBar.bottomNavigation.setSelectedItemId(selected.itemId);
        binding.navigationBar.bottomNavigation.getMenu().findItem(R.id.nav_incident)
            .setContentDescription(getString(R.string.nav_incident));
        showDestination(selected);
        binding.navigationBar.bottomNavigation.setOnItemSelectedListener(item -> {
            WorkspaceDestination destination = WorkspaceDestination.fromItemId(item.getItemId());
            if (destination == null || getSupportFragmentManager().isStateSaved()) return false;
            showDestination(destination);
            return true;
        });
        binding.navigationBar.bottomNavigation.setOnItemReselectedListener(item -> {});
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (selected != WorkspaceDestination.MAP) {
                    openDestination(WorkspaceDestination.MAP);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    public void openDestination(@NonNull WorkspaceDestination destination) {
        if (!getSupportFragmentManager().isStateSaved()) {
            binding.navigationBar.bottomNavigation.setSelectedItemId(destination.itemId);
        }
    }

    private void showDestination(WorkspaceDestination destination) {
        FragmentManager manager = getSupportFragmentManager();
        Fragment current = manager.getPrimaryNavigationFragment();
        if (current != null && destination.name().equals(current.getTag())) {
            selected = destination;
            return;
        }
        Fragment target = manager.findFragmentByTag(destination.name());
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        if (current != null) {
            transaction.hide(current).setMaxLifecycle(current, androidx.lifecycle.Lifecycle.State.STARTED);
        }
        if (target == null) {
            target = destination.createFragment();
            transaction.add(R.id.workspace_container, target, destination.name());
        } else {
            transaction.show(target).setMaxLifecycle(target, androidx.lifecycle.Lifecycle.State.RESUMED);
        }
        transaction.setPrimaryNavigationFragment(target).commitNow();
        selected = destination;
    }

    @Override
    protected void onNewIntent(@NonNull android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getBooleanExtra(EXTRA_OPEN_ALERTS, false)) openDestination(WorkspaceDestination.ALERTS);
    }
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(STATE_DESTINATION, selected.itemId);
        super.onSaveInstanceState(outState);
    }
}
