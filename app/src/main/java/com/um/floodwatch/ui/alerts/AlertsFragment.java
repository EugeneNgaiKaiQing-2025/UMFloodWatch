package com.um.floodwatch.ui.alerts;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.um.floodwatch.MainActivity;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.FragmentAlertsBinding;
import com.um.floodwatch.ui.map.CampusMapEntry;
import com.um.floodwatch.ui.map.CampusMapRepository;
import com.um.floodwatch.ui.report.CommunityReportLabels;
import com.um.floodwatch.ui.navigation.NavigationHost;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AlertsFragment extends Fragment {
    private static final String CHANNEL_ID = "campus_alerts";
    private static final String STATE_SELECTED_PANEL_ID = "selected_alerts_panel_id";
    private FragmentAlertsBinding binding;
    private int selectedPanelId = R.id.tab_alerts;
    private final AlertRepository repository = new AlertRepository();
    private final List<AlertListItem> activeAlerts = new ArrayList<>();
    private final List<CampusMapEntry> campusZones = new ArrayList<>();
    private final Map<String, String> zoneNames = new HashMap<>();
    private final Map<String, Integer> reportCounts = new HashMap<>();
    private final Set<String> subscriptions = new HashSet<>();
    private final Set<String> notifiedIds = new HashSet<>();
    private AlertListAdapter alertAdapter;
    private ListenerRegistration alertListener;
    private ListenerRegistration zoneListener;
    private ListenerRegistration reportListener;
    private ListenerRegistration profileListener;
    private boolean firstSnapshot = true;
    private boolean subscriptionsReady;
    private boolean alertSnapshotLoaded;
    private boolean alertsLoadFailed;
    private boolean subscriptionLoadFailed;
    private ActivityResultLauncher<String> notificationPermission;
    private com.um.floodwatch.ui.advisory.WeatherRepository.WeatherResult routeWeatherResult;

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        binding = FragmentAlertsBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        notificationPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> updateNotificationPermissionUi());
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        alertAdapter = new AlertListAdapter(this::showDetails);
        binding.alertsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.alertsList.setAdapter(alertAdapter);
        int initialPanelId = state == null ? R.id.tab_alerts
            : state.getInt(STATE_SELECTED_PANEL_ID, R.id.tab_alerts);
        if (!isPanelId(initialPanelId)) initialPanelId = R.id.tab_alerts;
        selectedPanelId = initialPanelId;
        binding.alertsTabs.check(initialPanelId);
        binding.alertsTabs.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (!checked) return;
            showPanel(checkedId);
        });
        showPanel(initialPanelId);
        binding.notificationPermissionButton.setOnClickListener(v -> requestNotificationPermission());
        binding.alertsRetryButton.setOnClickListener(v -> attachListeners());
        binding.openMapButton.setOnClickListener(v -> ((NavigationHost) requireActivity()).openDestination(WorkspaceDestination.MAP));
        setupRoutes();
        buildContacts();
        createNotificationChannel();
        updateNotificationPermissionUi();
        loadBundledZones();
        loadRouteWeather();
    }

    @Override public void onResume() {
        super.onResume();
        renderRoutes();
        attachListeners();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle outState) {
        if (binding != null) {
            int checkedPanelId = binding.alertsTabs.getCheckedButtonId();
            if (isPanelId(checkedPanelId)) selectedPanelId = checkedPanelId;
        }
        outState.putInt(STATE_SELECTED_PANEL_ID, selectedPanelId);
        super.onSaveInstanceState(outState);
    }

    @Override public void onPause() {
        detachListeners();
        super.onPause();
    }

    private void attachListeners() {
        detachListeners();
        activeAlerts.clear();
        subscriptions.clear();
        alertSnapshotLoaded = false;
        alertsLoadFailed = false;
        subscriptionLoadFailed = false;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            alertSnapshotLoaded = true;
            subscriptionsReady = true;
            renderAlerts();
            return;
        }
        binding.alertsProgress.setVisibility(selectedPanelId == R.id.tab_alerts ? View.VISIBLE : View.GONE);
        firstSnapshot = true;
        subscriptionsReady = user.isAnonymous();
        notifiedIds.clear();
        renderAlerts();
        Set<String> stored = requireContext().getSharedPreferences("alert_notice_state", Context.MODE_PRIVATE)
            .getStringSet("notified_" + user.getUid(), Collections.emptySet());
        notifiedIds.addAll(stored);
        alertListener = repository.listenActive((snapshot, error) -> {
            if (!isAdded() || binding == null) return;
            alertSnapshotLoaded = true;
            if (error != null || snapshot == null) {
                alertsLoadFailed = true;
                activeAlerts.clear();
                renderAlerts();
                return;
            }
            alertsLoadFailed = false;
            List<AlertListItem> previous = new ArrayList<>(activeAlerts);
            activeAlerts.clear();
            for (QueryDocumentSnapshot document : snapshot) {
                AlertListItem item = mapAlert(document);
                if (item.expiresAt != null && item.expiresAt.toDate().getTime() <= System.currentTimeMillis()) continue;
                activeAlerts.add(item);
            }
            activeAlerts.sort((left, right) -> Long.compare(time(right.createdAt), time(left.createdAt)));
            if (firstSnapshot) {
                for (AlertListItem item : activeAlerts) notifiedIds.add(item.id);
                firstSnapshot = false;
                persistNotified(user.getUid());
            } else {
                for (AlertListItem item : activeAlerts) {
                    boolean existed = false;
                    for (AlertListItem old : previous) if (old.id.equals(item.id)) { existed = true; break; }
                    boolean subscribed = item.zoneId == null || subscriptions.contains(item.zoneId);
                    if (!existed && !notifiedIds.contains(item.id) && subscriptionsReady && subscribed) postLocalNotification(item);
                }
            }
            renderAlerts();
        });
        zoneListener = repository.listenZones((snapshot, error) -> {
            if (!isAdded() || snapshot == null) return;
            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                CampusMapEntry bundled = findCampusZone(doc.getId());
                CampusMapEntry entry = bundled == null ? CampusMapRepository.fromRemote(doc)
                    : CampusMapRepository.mergeRemote(bundled, doc);
                if (entry != null) {
                    replaceZone(entry);
                    zoneNames.put(entry.id, entry.name);
                }
            }
            setupDestinationChoices();
            renderRoutes();
            renderAlerts();
        });
        reportListener = repository.listenPublicReports((snapshot, error) -> {
            if (!isAdded() || snapshot == null) return;
            reportCounts.clear();
            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                if ("ACTIVE".equals(doc.getString("status"))) {
                    String zoneId = doc.getString("zoneId");
                    if (zoneId != null) reportCounts.put(zoneId, reportCounts.getOrDefault(zoneId, 0) + 1);
                }
            }
            renderRoutes();
        });
        if (!user.isAnonymous()) {
            profileListener = FirebaseFirestore.getInstance().collection("users").document(user.getUid())
                .addSnapshotListener((snapshot, error) -> {
                    if (!isAdded() || binding == null) return;
                    if (snapshot == null || error != null) {
                        subscriptionLoadFailed = true;
                        subscriptionsReady = true;
                        renderAlerts();
                        return;
                    }
                    subscriptionLoadFailed = false;
                    subscriptions.clear();
                    List<?> values = (List<?>) snapshot.get("subscribedZoneIds");
                    if (values != null) for (Object item : values) if (item instanceof String) subscriptions.add((String) item);
                    subscriptionsReady = true;
                    renderAlerts();
                    notifyPendingSubscribedAlerts();
                });
        }
    }

    private void detachListeners() {
        if (alertListener != null) alertListener.remove();
        if (zoneListener != null) zoneListener.remove();
        if (reportListener != null) reportListener.remove();
        if (profileListener != null) profileListener.remove();
        alertListener = null; zoneListener = null; reportListener = null; profileListener = null;
    }

    private AlertListItem mapAlert(DocumentSnapshot document) {
        String title = document.getString("title");
        String syntheticLabel = document.getString("syntheticLabel");
        boolean syntheticDemo = CommunityReportLabels.isSyntheticDemo(document.getBoolean("isSyntheticDemo"),
            syntheticLabel, document.getString("publicationMode"), title);
        return new AlertListItem(document.getId(), document.getString("zoneId"), title,
            document.getString("message"), document.getString("severity"), document.getString("sourceType"),
            document.getString("alternativeZoneId"), document.getTimestamp("createdAt"), document.getTimestamp("expiresAt"),
            document.getString("communityStatus"), syntheticDemo,
            syntheticDemo ? CommunityReportLabels.syntheticLabel(syntheticLabel) : syntheticLabel);
    }

    private long time(Timestamp value) { return value == null ? 0 : value.getSeconds(); }

    private void renderAlerts() {
        if (binding == null) return;
        boolean signedOut = FirebaseAuth.getInstance().getCurrentUser() == null;
        Set<String> read = requireContext().getSharedPreferences("alert_read_state", Context.MODE_PRIVATE)
            .getStringSet("read_" + currentUid(), Collections.emptySet());
        List<AlertListItem> visible = new ArrayList<>();
        for (AlertListItem item : activeAlerts) {
            if (!signedOut && AlertFeedVisibilityPolicy.isVisible(item, subscriptionsReady, subscriptions)) visible.add(item);
        }
        alertAdapter.submit(visible, read, zoneNames);
        boolean loading = AlertFeedVisibilityPolicy.shouldShowLoading(alertSnapshotLoaded, subscriptionsReady);
        boolean failed = alertsLoadFailed || subscriptionLoadFailed;
        boolean selected = selectedPanelId == R.id.tab_alerts;
        binding.alertsProgress.setVisibility(selected && loading ? View.VISIBLE : View.GONE);
        binding.alertsRetryButton.setVisibility(selected && failed ? View.VISIBLE : View.GONE);
        binding.alertsMessage.setVisibility(selected ? View.VISIBLE : View.GONE);
        if (signedOut) binding.alertsMessage.setText(R.string.alerts_guest_note);
        else if (loading) binding.alertsMessage.setText(R.string.alerts_loading);
        else if (failed) binding.alertsMessage.setText(R.string.alerts_load_error);
        else if (AlertFeedVisibilityPolicy.shouldShowEmptyState(alertSnapshotLoaded, subscriptionsReady, failed, visible.size()))
            binding.alertsMessage.setText(R.string.alerts_empty);
        else binding.alertsMessage.setText(R.string.alerts_sources_note);
    }

    private String currentUid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? "guest" : user.getUid();
    }

    private boolean isPanelId(int id) {
        return id == R.id.tab_alerts || id == R.id.tab_routes || id == R.id.tab_contacts;
    }

    private void showPanel(int id) {
        if (binding == null || !isPanelId(id)) return;
        selectedPanelId = id;
        boolean alerts = id == R.id.tab_alerts;
        boolean routes = id == R.id.tab_routes;
        binding.alertsList.setVisibility(alerts ? View.VISIBLE : View.GONE);
        binding.alertsMessage.setVisibility(alerts ? View.VISIBLE : View.GONE);
        binding.alertsRetryButton.setVisibility(View.GONE);
        if (!alerts) binding.alertsProgress.setVisibility(View.GONE);
        binding.routesPanel.setVisibility(routes ? View.VISIBLE : View.GONE);
        binding.contactsPanel.setVisibility(id == R.id.tab_contacts ? View.VISIBLE : View.GONE);
        if (alerts) renderAlerts(); else if (routes) renderRoutes();
    }

    private void showDetails(AlertListItem item) {
        markRead(item.id);
        String zone = zoneNames.getOrDefault(item.zoneId, item.zoneId == null
            ? getString(R.string.alert_campus_wide) : item.zoneId);
        String severity = item.severity == null ? getString(R.string.status_unknown) : item.severity;
        String source = item.sourceType == null ? getString(R.string.alert_source_unavailable) : item.sourceType;
        String created = item.createdAt == null ? getString(R.string.report_time_unavailable) : item.createdAt.toDate().toString();
        String expires = item.expiresAt == null ? getString(R.string.alert_expiry_unavailable) : item.expiresAt.toDate().toString();
        String message = item.message == null ? getString(R.string.alert_details_unavailable) : item.message;
        String body = getString(R.string.alert_details_format, zone, severity, source, created, expires, message);
        String title = item.syntheticDemo ? CommunityReportLabels.syntheticLabel(item.syntheticLabel)
            : item.title == null ? getString(R.string.alert_default_title) : item.title;
        new AlertDialog.Builder(requireContext()).setTitle(title)
            .setMessage(body).setPositiveButton(android.R.string.ok, null).show();
    }

    private void markRead(String id) {
        String key = "read_" + currentUid();
        Set<String> read = new HashSet<>(requireContext().getSharedPreferences("alert_read_state", Context.MODE_PRIVATE)
            .getStringSet(key, Collections.emptySet()));
        read.add(id);
        requireContext().getSharedPreferences("alert_read_state", Context.MODE_PRIVATE).edit().putStringSet(key, read).apply();
        renderAlerts();
    }

    private void setupRoutes() {
        binding.travelMode.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1,
            new String[]{getString(R.string.route_mode_walking), getString(R.string.route_mode_driving),
                getString(R.string.route_mode_motorcycling)}));
        binding.travelMode.setText(getString(R.string.route_mode_walking), false);
        binding.travelMode.setOnItemClickListener((parent, child, position, id) -> renderRoutes());
        binding.destinationGate.setOnItemClickListener((parent, child, position, id) -> renderRoutes());
    }

    private void loadBundledZones() {
        try {
            for (CampusMapEntry entry : new CampusMapRepository(requireContext()).loadBundledEntries()) {
                if (entry.landmark) continue;
                replaceZone(entry);
                zoneNames.put(entry.id, entry.name);
            }
            setupDestinationChoices();
            renderRoutes();
        } catch (Exception ignored) {
            binding.routesNotice.setText(R.string.routes_empty);
        }
    }

    private CampusMapEntry findCampusZone(String id) {
        for (CampusMapEntry entry : campusZones) if (id.equals(entry.id)) return entry;
        return null;
    }

    private void replaceZone(CampusMapEntry value) {
        for (int i = 0; i < campusZones.size(); i++) {
            if (campusZones.get(i).id.equals(value.id)) { campusZones.set(i, value); return; }
        }
        campusZones.add(value);
    }

    private void loadRouteWeather() {
        if (binding == null) return;
        new com.um.floodwatch.ui.advisory.WeatherRepository(requireContext()).load(false, result -> {
            if (binding == null || !isAdded()) return;
            routeWeatherResult = result;
            renderRoutes();
        });
    }

    private void setupDestinationChoices() {
        List<String> labels = new ArrayList<>();
        for (CampusMapEntry zone : campusZones) if ("GATE".equalsIgnoreCase(zone.zoneType)) labels.add(zone.name + " · " + zone.id);
        binding.destinationGate.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, labels));
        if (binding.destinationGate.getText().length() == 0 && !labels.isEmpty()) binding.destinationGate.setText(labels.get(0), false);
    }

    private void renderRoutes() {
        if (binding == null) return;
        String selected = binding.destinationGate.getText().toString();
        String destinationId = null;
        for (CampusMapEntry zone : campusZones) if ((zone.name + " · " + zone.id).equals(selected)) { destinationId = zone.id; break; }
        String selectedMode = binding.travelMode.getText().toString();
        String mode = getString(R.string.route_mode_driving).equals(selectedMode) ? "DRIVING"
            : getString(R.string.route_mode_motorcycling).equals(selectedMode) ? "MOTORCYCLING" : "WALKING";
        List<RouteAlternativeCalculator.Alternative> alternatives = RouteAlternativeCalculator.alternatives(
            campusZones, destinationId, mode, reportCounts, System.currentTimeMillis(),
            com.um.floodwatch.BuildConfig.IS_DEVELOPMENT_BUILD
                ? com.um.floodwatch.ui.advisory.WeatherScenarioStore.apply(routeWeatherResult) : routeWeatherResult);
        binding.routeList.removeAllViews();
        if (alternatives.isEmpty()) {
            binding.routesNotice.setText(R.string.routes_empty);
            return;
        }
        boolean safeAlternative = false;
        for (RouteAlternativeCalculator.Alternative alternative : alternatives) {
            if ("SAFE".equals(alternative.status) && alternative.activeReports == 0) safeAlternative = true;
            com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(requireContext());
            card.setRadius(18f); card.setCardElevation(0f); card.setStrokeWidth(1);
            LinearLayout content = new LinearLayout(requireContext()); content.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (16 * getResources().getDisplayMetrics().density); content.setPadding(pad, pad, pad, pad);
            TextView title = new TextView(requireContext()); title.setText(getString(R.string.route_gate_status_format, alternative.gate.name, alternative.status));
            title.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
            TextView reason = new TextView(requireContext()); reason.setText(getString(R.string.route_reason_count_format, alternative.reason, getResources().getQuantityString(R.plurals.routes_active_report_count, alternative.activeReports, alternative.activeReports)));
            reason.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
            TextView weatherContext = new TextView(requireContext());
            weatherContext.setText(alternative.weatherRisk.routeSummary());
            weatherContext.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodySmall);
            content.addView(title); content.addView(reason); content.addView(weatherContext); card.addView(content);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = pad / 2; binding.routeList.addView(card, params);
        }
        binding.routesNotice.setText(com.um.floodwatch.BuildConfig.IS_DEVELOPMENT_BUILD
            ? R.string.routes_test_only : safeAlternative ? R.string.routes_unknown_notice : R.string.routes_no_fresh_safe);
    }

    private void buildContacts() {
        addContact(getString(R.string.contact_security), "03-7967 7777", getString(R.string.contact_security_description), "https://portal.um.edu.my/info/emergency-hotline");
        addContact(getString(R.string.contact_security_hotline), "03-7967 7070", getString(R.string.contact_security_description), "https://registrar.um.edu.my/security-office");
        addContact(getString(R.string.contact_facilities), "03-7967 3999", getString(R.string.contact_facilities_description), "https://jpphb.um.edu.my/contact-us");
        addContact(getString(R.string.contact_clinic), "03-7967 3212", getString(R.string.contact_clinic_description), "https://portal.um.edu.my/info/emergency-hotline");
        addContact(getString(R.string.contact_ummc), "03-7949 2898", getString(R.string.contact_ummc_description), "https://portal.um.edu.my/info/emergency-hotline");
        addContact(getString(R.string.contact_ummc), "03-7949 2190", getString(R.string.contact_ummc_description), "https://portal.um.edu.my/info/emergency-hotline");
        addContact(getString(R.string.contact_emergency), "999", getString(R.string.contact_emergency_description), "https://www.malaysia.gov.my/en/topics/mers-999-emergency-line");
        TextView note = new TextView(requireContext()); note.setText(R.string.contact_dial_note); note.setPadding(0, 12, 0, 12);
        binding.contactList.addView(note);
    }

    private void addContact(String name, String number, String description, String source) {
        com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(requireContext());
        card.setRadius(18f); card.setCardElevation(0f); card.setStrokeWidth(1);
        LinearLayout content = new LinearLayout(requireContext()); content.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density); content.setPadding(pad, pad, pad, pad);
        TextView heading = new TextView(requireContext()); heading.setText(name); heading.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        TextView phone = new TextView(requireContext()); phone.setText(number); phone.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge);
        TextView details = new TextView(requireContext()); details.setText(description); details.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        TextView sourceView = new TextView(requireContext());
        String sourceLabel = getString(R.string.contact_source_checked, "2026-12-28");
        android.text.SpannableString sourceText = new android.text.SpannableString(sourceLabel);
        sourceText.setSpan(new android.text.style.URLSpan(source), 0, sourceText.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sourceView.setText(sourceText); sourceView.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
        sourceView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodySmall);
        com.google.android.material.button.MaterialButton call = new com.google.android.material.button.MaterialButton(requireContext());
        call.setText(R.string.contact_call);
        call.setOnClickListener(v -> {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number.replace(" ", "")));
            if (dial.resolveActivity(requireContext().getPackageManager()) != null) startActivity(dial);
        });
        content.addView(heading); content.addView(phone); content.addView(details); content.addView(sourceView); content.addView(call);
        card.addView(content);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = pad / 2; binding.contactList.addView(card, params);
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, getString(R.string.alerts_notification_channel), NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(getString(R.string.alerts_notification_channel_description));
        NotificationManager manager = (NotificationManager) requireContext().getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.createNotificationChannel(channel);
    }

    private void updateNotificationPermissionUi() {
        if (binding == null) return;
        boolean granted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        binding.notificationPermissionButton.setVisibility(granted ? View.GONE : View.VISIBLE);
        binding.notificationNote.setText(granted ? R.string.alerts_sources_note : R.string.alerts_permission_denied);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        else updateNotificationPermissionUi();
    }

    private void postLocalNotification(AlertListItem item) {
        if (item.syntheticDemo) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        boolean permitted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        if (!permitted) return;
        Intent intent = new Intent(requireContext(), MainActivity.class).putExtra(MainActivity.EXTRA_OPEN_ALERTS, true);
        PendingIntent pending = PendingIntent.getActivity(requireContext(), item.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            NotificationCompat.Builder notification = new NotificationCompat.Builder(requireContext(), CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alerts).setContentTitle(item.title == null ? getString(R.string.alerts_local_notification_title) : item.title)
                .setContentText(item.message == null ? getString(R.string.alert_default_notification_text) : item.message).setStyle(new NotificationCompat.BigTextStyle().bigText(item.message))
                .setContentIntent(pending).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT);
            NotificationManagerCompat.from(requireContext()).notify(item.id.hashCode(), notification.build());
            notifiedIds.add(item.id); persistNotified(user.getUid());
        } catch (SecurityException ignored) {
            binding.notificationNote.setText(R.string.alerts_permission_denied);
        }
    }

    private void notifyPendingSubscribedAlerts() {
        if (!subscriptionsReady) return;
        for (AlertListItem item : new ArrayList<>(activeAlerts)) {
            boolean subscribed = item.zoneId == null || subscriptions.contains(item.zoneId);
            if (!notifiedIds.contains(item.id) && subscribed
                    && (!"COMMUNITY_ADVISORY".equals(item.sourceType) || item.zoneId != null)) {
                postLocalNotification(item);
            }
        }
    }
    private void persistNotified(String uid) {
        Set<String> bounded = new HashSet<>(notifiedIds);
        while (bounded.size() > 100) bounded.remove(bounded.iterator().next());
        notifiedIds.clear(); notifiedIds.addAll(bounded);
        requireContext().getSharedPreferences("alert_notice_state", Context.MODE_PRIVATE).edit()
            .putStringSet("notified_" + uid, bounded).apply();
    }

    @Override public void onDestroyView() {
        detachListeners();
        routeWeatherResult = null;
        binding = null;
        super.onDestroyView();
    }
}
