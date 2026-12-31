package com.um.floodwatch.ui.map;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import org.maplibre.android.style.layers.PropertyFactory;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.FragmentCampusMapBinding;
import com.um.floodwatch.ui.navigation.NavigationHost;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import com.um.floodwatch.ui.report.CommunityReportLabels;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.maplibre.geojson.Point;
import com.google.gson.JsonObject;

public final class MapFragment extends Fragment {
    private static final double CAMPUS_LATITUDE = 3.1243148;
    // Midpoint of the reviewed PJ and KL Gate longitudes for the overview camera.
    private static final double CAMPUS_LONGITUDE = (101.6510941 + 101.6630241) / 2;
    private static final double OVERVIEW_ZOOM = 13.35;
    private static final String CAMPUS_ONLY_STYLE =
        "{\"version\":8,\"sources\":{},\"layers\":[{\"id\":\"campus-background\","
        + "\"type\":\"background\",\"paint\":{\"background-color\":\"%s\"}}]}";
    private static final String STYLE_LIBERTY = "https://tiles.openfreemap.org/styles/liberty";
    private static final String STYLE_DARK = "https://tiles.openfreemap.org/styles/dark";
    private static final String ZONE_SOURCE = "um-campus-zones";
    private static final String REPORT_SOURCE = "um-campus-reports";
    private static final String LOCATION_SOURCE = "um-device-location";
    private static final String ZONE_LAYER = "um-campus-zone-markers";
    private static final String ZONE_LABEL_LAYER = "um-campus-zone-labels";
    private static final String ZONE_HOTSPOT_LAYER = "um-campus-historical-hotspots";
    private static final String REPORT_LAYER = "um-campus-report-markers";
    private static final String REPORT_LABEL_LAYER = "um-campus-report-labels";
    private static final String LOCATION_LAYER = "um-device-location-marker";

    private FragmentCampusMapBinding binding;
    private CampusMapViewModel viewModel;
    private MapLibreMap map;
    private boolean styleReady;
    private boolean campusStyleRequested;
    private boolean modeInitialized;
    private boolean legendExpanded = true;
    private String commuteMode = "WALKING";
    private String searchQuery = "";
    private String lastShownMessage;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private final List<CampusMapEntry> visibleEntries = new ArrayList<>();
    private final List<CampusMapReport> visibleReports = new ArrayList<>();

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
        registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
            if (granted) locateDevice();
            else showMessage(getString(R.string.map_location_permission_denied));
        });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        MapLibre.getInstance(requireContext());
        binding = FragmentCampusMapBinding.inflate(inflater, container, false);
        binding.campusMap.onCreate(savedInstanceState);
        return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this,
            new ViewModelProvider.AndroidViewModelFactory(requireActivity().getApplication()))
            .get(CampusMapViewModel.class);
        setupControls();
        binding.campusMap.getMapAsync(mapLibreMap -> {
            if (!isAdded() || binding == null) return;
            map = mapLibreMap;
            map.setCameraPosition(new CameraPosition.Builder()
                .target(new LatLng(CAMPUS_LATITUDE, CAMPUS_LONGITUDE)).zoom(OVERVIEW_ZOOM).build());
            FragmentCampusMapBinding currentBinding = binding;
            if (!hasValidatedNetwork()) {
                loadCampusOnlyStyle(currentBinding);
            } else {
                Runnable useCampusStyle = () -> {
                    if (binding == currentBinding && !styleReady && !campusStyleRequested) {
                        loadCampusOnlyStyle(currentBinding);
                    }
                };
                currentBinding.campusMap.addOnDidFailLoadingMapListener(error ->
                    currentBinding.campusMap.post(useCampusStyle));
                // Keep campus markers usable even if the remote basemap stalls.
                currentBinding.campusMap.postDelayed(useCampusStyle, 1000);
                map.setStyle(isNightMode() ? STYLE_DARK : STYLE_LIBERTY, style -> {
                    if (!campusStyleRequested) activateStyle(currentBinding, style);
                });
            }
            map.addOnMapClickListener(this::onMapClicked);
        });
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
    }

    private void loadCampusOnlyStyle(FragmentCampusMapBinding currentBinding) {
        campusStyleRequested = true;
        String background = isNightMode() ? "#202D3A" : "#E8EFF6";
        map.setStyle(new Style.Builder().fromJson(String.format(Locale.ROOT, CAMPUS_ONLY_STYLE, background)),
            style -> activateStyle(currentBinding, style));
    }

    private void activateStyle(FragmentCampusMapBinding currentBinding, Style style) {
        if (binding != currentBinding) return;
        styleReady = true;
        installSourcesAndLayers(style);
        render(viewModel.state().getValue());
    }

    private void setupControls() {
        boolean landscape = getResources().getConfiguration().orientation
            == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        legendExpanded = !landscape;
        binding.legendCard.setVisibility(landscape ? View.GONE : View.VISIBLE);
        binding.compactLegendButton.setVisibility(landscape ? View.VISIBLE : View.GONE);
        binding.legendItems.setVisibility(legendExpanded ? View.VISIBLE : View.GONE);
        binding.recenterButton.setOnClickListener(v -> recenterCampus());
        binding.locationButton.setOnClickListener(v -> requestLocation());
        binding.listButton.setOnClickListener(v -> showLocationList());
        binding.legendToggle.setOnClickListener(v -> {
            legendExpanded = !legendExpanded;
            binding.legendItems.setVisibility(legendExpanded ? View.VISIBLE : View.GONE);
        });
        binding.compactLegendButton.setOnClickListener(v -> showCompactLegend());
        binding.attribution.setContentDescription(getString(R.string.map_attribution_accessibility));
        binding.attribution.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW,
            Uri.parse("https://www.openstreetmap.org/copyright"))));
        binding.commuteGroup.check(R.id.walking_button);
        binding.commuteGroup.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (!checked) return;
            if (checkedId == R.id.driving_button) commuteMode = "DRIVING";
            else if (checkedId == R.id.motorcycling_button) commuteMode = "MOTORCYCLING";
            else commuteMode = "WALKING";
            render(viewModel == null ? null : viewModel.state().getValue());
        });
        TextInputEditText search = binding.searchInput;
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim();
                render(viewModel == null ? null : viewModel.state().getValue());
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
    }

    private boolean isNightMode() {
        int mode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private void installSourcesAndLayers(Style style) {
        if (style.getSource(ZONE_SOURCE) == null)
            style.addSource(new GeoJsonSource(ZONE_SOURCE, FeatureCollection.fromFeatures(new Feature[0])));
        if (style.getSource(REPORT_SOURCE) == null)
            style.addSource(new GeoJsonSource(REPORT_SOURCE, FeatureCollection.fromFeatures(new Feature[0])));
        if (style.getSource(LOCATION_SOURCE) == null)
            style.addSource(new GeoJsonSource(LOCATION_SOURCE, FeatureCollection.fromFeatures(new Feature[0])));
        if (style.getLayer(ZONE_LAYER) == null) {
            style.addLayer(new CircleLayer(ZONE_LAYER, ZONE_SOURCE).withProperties(
                PropertyFactory.circleColor(Expression.get("color")),
                PropertyFactory.circleRadius(Expression.get("radius")),
                PropertyFactory.circleStrokeWidth(2.5f),
                PropertyFactory.circleStrokeColor("#FFFFFF")));
        }
        if (style.getLayer(ZONE_HOTSPOT_LAYER) == null) {
            CircleLayer hotspotRing = new CircleLayer(ZONE_HOTSPOT_LAYER, ZONE_SOURCE)
                .withProperties(PropertyFactory.circleColor("#3949AB"),
                    PropertyFactory.circleOpacity(0f), PropertyFactory.circleRadius(18f),
                    PropertyFactory.circleStrokeWidth(3f),
                    PropertyFactory.circleStrokeColor("#3949AB"));
            hotspotRing.setFilter(Expression.eq(Expression.get("hotspot"), Expression.literal(true)));
            style.addLayer(hotspotRing);
        }
        if (!campusStyleRequested && style.getLayer(ZONE_LABEL_LAYER) == null) {
            style.addLayer(new SymbolLayer(ZONE_LABEL_LAYER, ZONE_SOURCE).withProperties(
                PropertyFactory.textField(Expression.get("label")),
                PropertyFactory.textSize(10f), PropertyFactory.textOffset(new Float[] {0f, 1.3f}),
                PropertyFactory.textColor(isNightMode() ? "#FFFFFF" : "#263238"),
                PropertyFactory.textHaloColor(isNightMode() ? "#263238" : "#FFFFFF"),
                PropertyFactory.textHaloWidth(1.5f)));
        }
        if (style.getLayer(REPORT_LAYER) == null) {
            style.addLayer(new CircleLayer(REPORT_LAYER, REPORT_SOURCE).withProperties(
                PropertyFactory.circleColor(Expression.get("color")),
                PropertyFactory.circleRadius(12f), PropertyFactory.circleStrokeWidth(2.5f),
                PropertyFactory.circleStrokeColor("#FFFFFF")));
        }
        if (!campusStyleRequested && style.getLayer(REPORT_LABEL_LAYER) == null) {
            style.addLayer(new SymbolLayer(REPORT_LABEL_LAYER, REPORT_SOURCE).withProperties(
                PropertyFactory.textField(Expression.get("markerText")), PropertyFactory.textSize(11f),
                PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textHaloWidth(0f)));
        }
        if (style.getLayer(LOCATION_LAYER) == null) {
            style.addLayer(new CircleLayer(LOCATION_LAYER, LOCATION_SOURCE).withProperties(
                PropertyFactory.circleColor("#1565C0"), PropertyFactory.circleRadius(8f),
                PropertyFactory.circleStrokeWidth(3f), PropertyFactory.circleStrokeColor("#FFFFFF")));
        }
    }

    private void render(CampusMapViewModel.State state) {
        if (binding == null || state == null) return;
        if (!modeInitialized && (!state.registeredAccount || state.profileResolved)) {
            modeInitialized = true;
            commuteMode = state.profileLoaded && validMode(state.savedCommuteMode)
                ? state.savedCommuteMode : "WALKING";
            int id = "DRIVING".equals(commuteMode) ? R.id.driving_button
                : "MOTORCYCLING".equals(commuteMode) ? R.id.motorcycling_button : R.id.walking_button;
            if (binding.commuteGroup.getCheckedButtonId() != id) binding.commuteGroup.check(id);
        }
        updateNotice(state);
        if (!styleReady || map == null) return;
        visibleEntries.clear();
        visibleReports.clear();
        List<Feature> zoneFeatures = new ArrayList<>();
        for (CampusMapEntry entry : state.entries) {
            if (entry.location == null || !CampusMapPolicy.matchesSearch(entry.name, searchQuery)) continue;
            String status = entry.landmark ? CampusMapPolicy.UNKNOWN
                : CampusMapPolicy.statusFor(entry, commuteMode, System.currentTimeMillis());
            String color = entry.landmark ? "#52647A" : statusColor(status);
            JsonObject props = new JsonObject();
            props.addProperty("id", entry.id); props.addProperty("name", entry.name);
            props.addProperty("label", shortLabel(entry)); props.addProperty("status", status);
            props.addProperty("color", color); props.addProperty("radius", entry.landmark ? 5f : 8f);
            props.addProperty("landmark", entry.landmark);
            props.addProperty("hotspot", Boolean.TRUE.equals(entry.isFloodProne));
            zoneFeatures.add(Feature.fromGeometry(Point.fromLngLat(entry.location.getLongitude(),
                entry.location.getLatitude()), props));
            visibleEntries.add(entry);
        }
        List<Feature> reportFeatures = new ArrayList<>();
        addReportFeatures(reportFeatures, state.reports, state.entries, state, false);
        addReportFeatures(reportFeatures, state.ownReports, state.entries, state, true);
        GeoJsonSource zoneSource = map.getStyle().getSourceAs(ZONE_SOURCE);
        GeoJsonSource reportSource = map.getStyle().getSourceAs(REPORT_SOURCE);
        if (zoneSource != null) zoneSource.setGeoJson(FeatureCollection.fromFeatures(zoneFeatures.toArray(new Feature[0])));
        if (reportSource != null) reportSource.setGeoJson(FeatureCollection.fromFeatures(reportFeatures.toArray(new Feature[0])));
        if (state.message != null && !state.message.equals(lastShownMessage)) {
            lastShownMessage = state.message;
            showMessage(state.message);
        } else if (state.message == null) lastShownMessage = null;
    }

    private void addReportFeatures(List<Feature> output, List<CampusMapReport> source,
                                   List<CampusMapEntry> entries, CampusMapViewModel.State state,
                                   boolean privateToOwner) {
        for (CampusMapReport report : source) {
            CampusMapEntry zone = findEntry(entries, report.zoneId);
            if (zone == null || zone.location == null
                    || !CampusMapPolicy.matchesSearch(zone.name, searchQuery)) continue;
            JsonObject props = new JsonObject();
            props.addProperty("id", report.id); props.addProperty("zoneId", report.zoneId);
            props.addProperty("private", privateToOwner);
            props.addProperty("color", privateToOwner ? "#EF6C00" : "#7B1FA2");
            props.addProperty("markerText", report.syntheticDemo ? "TEST" : "!");
            props.addProperty("syntheticDemo", report.syntheticDemo);
            output.add(Feature.fromGeometry(Point.fromLngLat(zone.location.getLongitude(),
                zone.location.getLatitude()), props));
            visibleReports.add(report);
        }
    }

    private void showCompactLegend() {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.map_legend)
            .setMessage(R.string.map_legend_dialog)
            .setPositiveButton(android.R.string.ok, null)
            .show();
    }
    private void updateNotice(CampusMapViewModel.State state) {
        boolean online = hasValidatedNetwork();
        if (!online) {
            binding.dataNoticeText.setText(R.string.map_offline);
        } else if (state.showingCachedData) {
            binding.dataNoticeText.setText(R.string.map_cached_data);
        } else if (state.lastServerSyncMillis > 0) {
            String time = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                .format(new Date(state.lastServerSyncMillis));
            binding.dataNoticeText.setText(getString(R.string.map_last_sync, time));
        } else {
            binding.dataNoticeText.setText(R.string.map_no_sync);
        }
        binding.dataNotice.setVisibility(View.VISIBLE);
    }

    private boolean hasValidatedNetwork() {
        ConnectivityManager manager = (ConnectivityManager) requireContext()
            .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) return false;
        android.net.Network network = manager.getActiveNetwork();
        NetworkCapabilities capabilities = network == null ? null : manager.getNetworkCapabilities(network);
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private boolean onMapClicked(@NonNull LatLng point) {
        if (map == null) return false;
        android.graphics.PointF tap = map.getProjection().toScreenLocation(point);
        float limit = 30f * getResources().getDisplayMetrics().density;
        for (CampusMapReport report : visibleReports) {
            CampusMapEntry entry = findEntry(viewModel.state().getValue().entries, report.zoneId);
            if (entry != null && isNear(tap, entry.location, limit)) {
                showReportSheet(report, entry); return true;
            }
        }
        CampusMapViewModel.State state = viewModel.state().getValue();
        if (state == null) return false;
        CampusMapEntry best = null;
        float bestDistance = limit;
        for (CampusMapEntry entry : visibleEntries) {
            android.graphics.PointF marker = map.getProjection().toScreenLocation(
                new LatLng(entry.location.getLatitude(), entry.location.getLongitude()));
            float distance = (float) Math.hypot(marker.x - tap.x, marker.y - tap.y);
            if (distance < bestDistance) { best = entry; bestDistance = distance; }
        }
        if (best == null) return false;
        showZoneSheet(best, state);
        return true;
    }

    private boolean isNear(android.graphics.PointF tap, com.google.firebase.firestore.GeoPoint location,
                           float limit) {
        android.graphics.PointF marker = map.getProjection().toScreenLocation(
            new LatLng(location.getLatitude(), location.getLongitude()));
        return Math.hypot(marker.x - tap.x, marker.y - tap.y) <= limit;
    }

    private void showZoneSheet(CampusMapEntry entry, CampusMapViewModel.State state) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        LinearLayout content = sheetContainer();
        addSheetText(content, entry.name, 22, true);
        if (com.um.floodwatch.BuildConfig.IS_DEVELOPMENT_BUILD && "GATE".equals(entry.zoneType))
            addSheetText(content, "TEST ONLY · Gate conditions for rehearsal", 14, true);
        String status = entry.landmark ? CampusMapPolicy.UNKNOWN
            : CampusMapPolicy.statusFor(entry, commuteMode, System.currentTimeMillis());
        addSheetText(content, getString(R.string.map_status_format, commuteLabel(), statusLabel(status)), 16, true);
        addSheetText(content, entry.localOnly ? getString(R.string.map_source_local)
            : getString(R.string.map_source_live), 13, false);
        if (entry.updatedAt == null) addSheetText(content, getString(R.string.map_not_updated), 13, false);
        else addSheetText(content, getString(R.string.map_updated_at,
            DateFormat.getDateTimeInstance().format(entry.updatedAt.toDate())), 13, false);
        if (Boolean.TRUE.equals(entry.isFloodProne)) {
            addSheetText(content, getString(R.string.map_historical_hotspot), 14, true);
            if (entry.historicalRiskNote != null && !entry.historicalRiskNote.trim().isEmpty())
                addSheetText(content, entry.historicalRiskNote, 13, false);
            if (!entry.historicalAffectedAreas.isEmpty())
                addSheetText(content, getString(R.string.map_historical_related_areas,
                    android.text.TextUtils.join(", ", entry.historicalAffectedAreas)), 13, false);
            for (String source : entry.historicalSourceUrls) addSheetUrl(content, source);
        } else if (!entry.landmark) addSheetText(content, getString(R.string.map_no_hotspot), 13, false);
        int activeReports = countReports(state.reports, entry.id);
        int ownReports = countReports(state.ownReports, entry.id);
        if (activeReports > 0) addSheetText(content, getString(R.string.map_reports_active, activeReports), 14, true);
        if (ownReports > 0) addSheetText(content, getString(R.string.map_reports_private, ownReports), 14, true);
        CampusMapReport latest = latestReport(state.reports, entry.id);
        if (latest != null) {
            addSheetText(content, getString(R.string.map_latest_community_report,
                readableIncident(latest.incidentType), latest.severity == null ? "UNKNOWN" : latest.severity), 14, true);
            if (latest.syntheticDemo) addSheetText(content, latest.syntheticLabel == null
                ? "TEST ONLY – Simulated incident" : latest.syntheticLabel, 14, true);
            addSheetText(content, CommunityReportLabels.combined(latest.aiAssessmentStatus, latest.communityStatus), 13, false);
            if (latest.aiModelLabel != null) addSheetText(content, "Model: " + latest.aiModelLabel
                + (latest.aiConfidence == null ? "" : " (" + Math.round(latest.aiConfidence * 100) + "% confidence)"), 13, false);
            if (latest.createdAt != null) addSheetText(content, DateFormat.getDateTimeInstance()
                .format(latest.createdAt.toDate()), 13, false);
        }

        if (entry.localOnly) addSheetText(content, getString(R.string.map_local_subscribe), 13, false);
        else if (currentUserIsGuest()) addSheetText(content, getString(R.string.map_guest_subscribe), 13, false);
        else {
            boolean subscribed = state.subscriptions.contains(entry.id);
            MaterialButton subscribe = new MaterialButton(requireContext());
            subscribe.setText(subscribed ? R.string.map_unsubscribe : R.string.map_subscribe);
            subscribe.setOnClickListener(v -> {
                viewModel.toggleSubscription(entry.id, !subscribed);
                dialog.dismiss();
            });
            content.addView(subscribe, matchWrap());
        }
        MaterialButton profile = new MaterialButton(requireContext());
        profile.setText(R.string.map_open_profile);
        profile.setOnClickListener(v -> {
            dialog.dismiss();
            ((NavigationHost) requireActivity()).openDestination(WorkspaceDestination.PROFILE);
        });
        content.addView(profile, matchWrap());
        android.widget.ScrollView scroll = new android.widget.ScrollView(requireContext());
        scroll.addView(content);
        dialog.setContentView(scroll);
        dialog.show();
    }

    private void showReportSheet(CampusMapReport report, CampusMapEntry entry) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        LinearLayout content = sheetContainer();
        String type = readableIncident(report.incidentType);
        addSheetText(content, type, 22, true);
        addSheetText(content, getString(R.string.map_report_label, type,
            report.severity == null ? "not provided" : report.severity), 15, true);
        if (report.syntheticDemo) addSheetText(content, report.syntheticLabel == null
            ? "TEST ONLY – Simulated incident" : report.syntheticLabel, 15, true);
        addSheetText(content, report.privateToOwner ? getString(R.string.map_owner_report_label, type,
            report.verificationStatus == null ? "pending review" : report.verificationStatus)
            : getString(R.string.map_report_unverified), 13, false);
        if (report.privateToOwner) addSheetText(content,
            CommunityReportLabels.assessment(report.aiAssessmentStatus), 13, false);
        else addSheetText(content, CommunityReportLabels.combined(report.aiAssessmentStatus, report.communityStatus), 13, false);
        if (report.aiModelLabel != null) addSheetText(content, "Model: " + report.aiModelLabel
            + (report.aiConfidence == null ? "" : " (" + Math.round(report.aiConfidence * 100) + "% confidence)"), 13, false);
        if (report.aiAssessmentSummary != null) addSheetText(content, report.aiAssessmentSummary, 13, false);
        addSheetText(content, entry.name, 14, false);
        if (Boolean.TRUE.equals(entry.isFloodProne)) {
            MaterialButton history = new MaterialButton(requireContext());
            history.setText(R.string.map_history_button);
            history.setOnClickListener(v -> {
                dialog.dismiss();
                showZoneSheet(entry, viewModel.state().getValue());
            });
            content.addView(history);
        }
        if (report.createdAt != null) addSheetText(content,
            DateFormat.getDateTimeInstance().format(report.createdAt.toDate()), 13, false);
        dialog.setContentView(content);
        dialog.show();
    }

    private void showLocationList() {
        CampusMapViewModel.State state = viewModel.state().getValue();
        if (state == null) return;
        List<CampusMapEntry> entries = new ArrayList<>();
        for (CampusMapEntry entry : state.entries) {
            if (CampusMapPolicy.matchesSearch(entry.name, searchQuery)) entries.add(entry);
        }
        entries.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        if (entries.isEmpty()) {
            showMessage(getString(R.string.map_first_launch_offline)); return;
        }
        String[] labels = new String[entries.size()];
        for (int i = 0; i < entries.size(); i++) {
            CampusMapEntry entry = entries.get(i);
            labels[i] = entry.name + (Boolean.TRUE.equals(entry.isFloodProne) ? " · Historical hotspot" : "")
                + (entry.landmark ? " · landmark" : " · "
                + statusLabel(CampusMapPolicy.statusFor(entry, commuteMode, System.currentTimeMillis())));
        }
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.map_browse_list)
            .setItems(labels, (dialog, which) -> {
                CampusMapEntry selected = entries.get(which);
                if (map != null) map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(selected.location.getLatitude(), selected.location.getLongitude()), 16.0), 350);
                showZoneSheet(selected, state);
            }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void requestLocation() {
        boolean fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            locationPermissionLauncher.launch(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION});
            return;
        }
        locateDevice();
    }

    private void locateDevice() {
        if (binding == null) return;
        locationManager = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) { showMessage(getString(R.string.map_location_unavailable)); return; }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
                locationManager.getCurrentLocation(provider, null, ContextCompat.getMainExecutor(requireContext()),
                    location -> showDeviceLocation(location));
            } else {
                String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
                locationListener = new LocationListener() {
                    @Override public void onLocationChanged(@NonNull Location location) {
                        if (locationManager != null && locationListener != null) {
                            locationManager.removeUpdates(locationListener);
                            locationListener = null;
                        }
                        showDeviceLocation(location);
                    }
                };
                locationManager.requestLocationUpdates(provider, 0L, 0f, locationListener, Looper.getMainLooper());
                Location cached = locationManager.getLastKnownLocation(provider);
                if (cached != null) showDeviceLocation(cached);
            }
        } catch (SecurityException | IllegalArgumentException error) {
            showMessage(getString(R.string.map_location_unavailable));
        }
    }

    private void showDeviceLocation(Location location) {
        if (location == null || map == null || !styleReady) {
            if (isAdded()) showMessage(getString(R.string.map_location_unavailable));
            return;
        }
        GeoJsonSource source = map.getStyle().getSourceAs(LOCATION_SOURCE);
        if (source != null) {
            Feature feature = Feature.fromGeometry(Point.fromLngLat(location.getLongitude(), location.getLatitude()));
            source.setGeoJson(FeatureCollection.fromFeatures(new Feature[] {feature}));
        }
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(
            new LatLng(location.getLatitude(), location.getLongitude()), 16.0), 450);
    }

    private void recenterCampus() {
        if (map != null) map.animateCamera(CameraUpdateFactory.newLatLngZoom(
            new LatLng(CAMPUS_LATITUDE, CAMPUS_LONGITUDE), OVERVIEW_ZOOM), 450);
    }

    private String commuteLabel() {
        return "DRIVING".equals(commuteMode) ? getString(R.string.commute_driving)
            : "MOTORCYCLING".equals(commuteMode) ? getString(R.string.commute_motorcycling)
            : getString(R.string.commute_walking);
    }

    private String statusLabel(String status) {
        if ("SAFE".equals(status)) return getString(R.string.status_safe);
        if ("CAUTION".equals(status)) return getString(R.string.status_caution);
        if ("UNSAFE".equals(status)) return getString(R.string.status_unsafe);
        return getString(R.string.status_unknown);
    }

    private String statusColor(String status) {
        if ("SAFE".equals(status)) return "#2E7D32";
        if ("CAUTION".equals(status)) return "#EF6C00";
        if ("UNSAFE".equals(status)) return "#C62828";
        return "#757575";
    }

    private String shortLabel(CampusMapEntry entry) {
        if (entry.zoneType != null && entry.zoneType.equals("COLLEGE")) {
            int start = entry.name.lastIndexOf("(KK");
            if (start >= 0) return entry.name.substring(start + 1, entry.name.length() - 1);
        }
        if (entry.id.equals("faculty-fsktm")) return "FSKTM";
        if (entry.id.equals("gate-pj")) return "P.J. Gate";
        if (entry.id.equals("gate-kl")) return Boolean.TRUE.equals(entry.isFloodProne) ? "KL Gate · Historical hotspot" : "KL Gate";
        if (entry.id.equals("gate-damansara")) return "Damansara Gate";
        return entry.name;
    }

    private String readableIncident(String type) {
        if ("BLOCKED_ROAD".equals(type)) return "Roadblock report";
        if ("FALLEN_TREE".equals(type)) return "Fallen tree report";
        if ("FLOOD".equals(type)) return "Flood report";
        return type == null ? "Campus report" : type.replace('_', ' ');
    }

    private LinearLayout sheetContainer() {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int horizontal = dp(22);
        layout.setPadding(horizontal, dp(18), horizontal, dp(24));
        return layout;
    }

    private void addSheetText(LinearLayout parent, String text, int sizeSp, boolean emphasized) {
        TextView view = new TextView(requireContext());
        view.setText(text); view.setTextSize(sizeSp);
        view.setTextColor(ContextCompat.getColor(requireContext(), emphasized ? R.color.ui_text : R.color.ui_muted));
        if (emphasized) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        view.setPadding(0, dp(5), 0, dp(5));
        parent.addView(view, matchWrap());
    }

    private void addSheetUrl(LinearLayout parent, String url) {
        TextView view = new TextView(requireContext());

        view.setTextSize(12);
        view.setAutoLinkMask(android.text.util.Linkify.WEB_URLS);
        view.setText(url);
        view.setLinksClickable(true);
        view.setPadding(0, dp(4), 0, dp(4));
        parent.addView(view, matchWrap());
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private boolean currentUserIsGuest() {
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        return user == null || user.isAnonymous();
    }
    private int countReports(List<CampusMapReport> reports, String zoneId) {
        int count = 0;
        for (CampusMapReport report : reports) if (zoneId.equals(report.zoneId)) count++;
        return count;
    }
    private CampusMapReport latestReport(List<CampusMapReport> reports, String zoneId) {
        CampusMapReport latest = null;
        for (CampusMapReport report : reports) {
            if (!zoneId.equals(report.zoneId) || !"ACTIVE".equals(report.status)) continue;
            if (latest == null || (report.createdAt != null && (latest.createdAt == null
                    || report.createdAt.compareTo(latest.createdAt) > 0))) latest = report;
        }
        return latest;
    }
    private CampusMapEntry findEntry(List<CampusMapEntry> entries, String id) {
        if (id == null) return null;
        for (CampusMapEntry entry : entries) if (id.equals(entry.id)) return entry;
        return null;
    }
    private boolean validMode(String mode) {
        return "WALKING".equals(mode) || "DRIVING".equals(mode) || "MOTORCYCLING".equals(mode);
    }
    private void showMessage(String message) {
        if (binding != null && isAdded()) Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override public void onStart() {
        super.onStart();
        if (binding == null) return;
        binding.campusMap.onStart();
        connectivityManager = (ConnectivityManager) requireContext()
            .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null && networkCallback == null) {
            networkCallback = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(@NonNull android.net.Network network) {
                    refreshNetworkNotice();
                }
                @Override public void onLost(@NonNull android.net.Network network) {
                    refreshNetworkNotice();
                }
                @Override public void onCapabilitiesChanged(@NonNull android.net.Network network,
                        @NonNull NetworkCapabilities capabilities) {
                    refreshNetworkNotice();
                }
            };
            connectivityManager.registerDefaultNetworkCallback(networkCallback);
        }
        refreshNetworkNotice();
    }

    private void refreshNetworkNotice() {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (binding != null && viewModel != null) updateNotice(viewModel.state().getValue());
        });
    }
    @Override public void onResume() { super.onResume(); if (binding != null) binding.campusMap.onResume(); }
    @Override public void onPause() {
        if (locationManager != null && locationListener != null) {
            try { locationManager.removeUpdates(locationListener); } catch (SecurityException ignored) { }
            locationListener = null;
        }
        if (binding != null) binding.campusMap.onPause();
        super.onPause();
    }
    @Override public void onStop() {
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
            networkCallback = null;
        }
        if (binding != null) binding.campusMap.onStop();
        super.onStop();
    }
    @Override public void onLowMemory() { super.onLowMemory(); if (binding != null) binding.campusMap.onLowMemory(); }
    @Override public void onSaveInstanceState(@NonNull Bundle outState) {
        if (binding != null) binding.campusMap.onSaveInstanceState(outState);
        super.onSaveInstanceState(outState);
    }
    @Override public void onDestroyView() {
        if (binding != null) {
            binding.campusMap.onDestroy();
            binding = null;
        }
        map = null; styleReady = false;
        campusStyleRequested = false;
        super.onDestroyView();
    }
}
