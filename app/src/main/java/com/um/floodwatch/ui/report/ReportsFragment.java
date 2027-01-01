package com.um.floodwatch.ui.report;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.FragmentReportsBinding;
import com.um.floodwatch.model.CampusZone;
import com.um.floodwatch.model.PublicReport;
import com.um.floodwatch.ui.map.CampusMapEntry;
import com.um.floodwatch.ui.map.CampusMapRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ReportsFragment extends Fragment {
    private static final String STATE_SELECTED_TAB = "reports_selected_tab";
    private static final String STATE_ADVISORY_QUESTION = "reports_advisory_question";

    private FragmentReportsBinding binding;
    private final ReportRepository repository = new ReportRepository();
    private final List<ReportListItem> publicItems = new ArrayList<>();
    private final List<ReportListItem> ownItems = new ArrayList<>();
    private final Map<String, String> zoneNames = new HashMap<>();
    private final Map<String, String> bundledZoneNames = new HashMap<>();
    private final Map<String, CampusMapEntry> zoneLocations = new HashMap<>();
    private ListenerRegistration publicReportListener;
    private ListenerRegistration mineReportListener;
    private ListenerRegistration zoneListener;
    private FirebaseAuth auth;
    private FirebaseAuth.AuthStateListener authStateListener;
    private ReportFeedAdapter adapter;
    private boolean showingMine;
    private boolean showingAdvisory;
    private boolean updatingSpinners;
    private boolean publicReportsLoading = true;
    private boolean publicReportsLoaded;
    private FirebaseFirestoreException publicReportsError;
    private boolean ownReportsLoading;
    private boolean ownReportsLoaded;
    private FirebaseFirestoreException ownReportsError;
    private long viewGeneration;
    private long publicListenerGeneration;
    private long mineListenerGeneration;
    private long zoneListenerGeneration;
    private String attachedMineUid;
    private String lastAdvisoryQuestion = "";
    private Location currentLocation;
    private com.um.floodwatch.ui.advisory.WeatherRepository.WeatherResult observedWeatherResult;
    private String selectedWeatherZoneId = "gate-kl";

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        binding = FragmentReportsBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        viewGeneration++;
        if (state != null) selectedWeatherZoneId = state.getString("weatherZone", selectedWeatherZoneId);
        if (state != null) lastAdvisoryQuestion = state.getString(STATE_ADVISORY_QUESTION, lastAdvisoryQuestion);
        adapter = new ReportFeedAdapter(new ReportFeedAdapter.Actions() {
            @Override public void onDetails(ReportListItem item) { showDetails(item); }
            @Override public void onVote(ReportListItem item, String voteType) { submitVote(item, voteType); }
        });
        binding.reportList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.reportList.setAdapter(adapter);
        setupFilters();
        int selectedTab = state == null ? R.id.tab_public : state.getInt(STATE_SELECTED_TAB, R.id.tab_public);
        if (selectedTab != R.id.tab_public && selectedTab != R.id.tab_mine && selectedTab != R.id.tab_advisory) {
            selectedTab = R.id.tab_public;
        }
        binding.reportsTabs.check(selectedTab);
        applySelectedTab(selectedTab);
        binding.reportsTabs.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (!checked) return;
            applySelectedTab(checkedId);
            if (showingMine) startMineReportListener();
            else stopMineReportListener();
            renderFeed();
            renderAdvisoryAnswer();
        });
        binding.askButton.setOnClickListener(v -> answerQuestion());
        binding.quickSearchKlGate.setOnClickListener(v -> runQuickSearch(R.string.advisory_quick_kl_gate));
        binding.quickSearchPjGate.setOnClickListener(v -> runQuickSearch(R.string.advisory_quick_pj_gate));
        binding.quickSearchFsktm.setOnClickListener(v -> runQuickSearch(R.string.advisory_quick_fsktm));
        binding.quickSearchNearby.setOnClickListener(v -> runQuickSearch(R.string.advisory_quick_nearby));
        binding.quickSearchAllReports.setOnClickListener(v -> runQuickSearch(R.string.advisory_quick_all_reports));
        binding.weatherRefresh.setOnClickListener(v -> loadWeather(true));
        setupWeatherControls();
        loadBundledZones();
        startZonesListener();
        auth = FirebaseAuth.getInstance();
        authStateListener = firebaseAuth -> {
            if (binding == null) return;
            restartPublicReportListener();
            if (showingMine) startMineReportListener();
            else stopMineReportListener();
        };
        auth.addAuthStateListener(authStateListener);
        if (lastAdvisoryQuestion.isEmpty()) binding.advisoryAnswer.setText(R.string.advisory_enter_question);
        else binding.questionInput.setText(lastAdvisoryQuestion);
        renderAdvisoryAnswer();
        loadWeather(false);
    }

    private void applySelectedTab(int checkedId) {
        if (binding == null) return;
        showingMine = checkedId == R.id.tab_mine;
        showingAdvisory = checkedId == R.id.tab_advisory;
        int feedVisibility = showingAdvisory ? View.GONE : View.VISIBLE;
        binding.filterRow.setVisibility(feedVisibility);
        binding.filterRow2.setVisibility(feedVisibility);
        binding.sortFilter.setVisibility(feedVisibility);
        binding.reportList.setVisibility(feedVisibility);
        binding.feedMessage.setVisibility(feedVisibility);
        binding.feedProgress.setVisibility(feedVisibility);
        binding.advisoryPanel.setVisibility(showingAdvisory ? View.VISIBLE : View.GONE);
    }

    private void setupFilters() {
        bindSpinner(binding.typeFilter, new String[]{"All types", "FLOOD", "BLOCKED_ROAD", "FALLEN_TREE"});
        bindSpinner(binding.statusFilter, new String[]{"All status", "ACTIVE", "EXPIRED", "RESOLVED"});
        bindSpinner(binding.sortFilter, new String[]{"Most recent", "Nearest first"});
        bindSpinner(binding.severityFilter, new String[]{"All severity", "LOW", "MEDIUM", "HIGH"});
        bindSpinner(binding.zoneFilter, new String[]{"All zones"});
        AdapterView.OnItemSelectedListener changed = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { if (!updatingSpinners) renderFeed(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        binding.typeFilter.setOnItemSelectedListener(changed);
        binding.statusFilter.setOnItemSelectedListener(changed);
        binding.sortFilter.setOnItemSelectedListener(changed);
        binding.severityFilter.setOnItemSelectedListener(changed);
        binding.zoneFilter.setOnItemSelectedListener(changed);
    }

    private void bindSpinner(android.widget.Spinner spinner, String[] values) {
        spinner.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, values));
    }

    private void startZonesListener() {
        if (zoneListener != null) return;
        long expectedView = viewGeneration;
        long request = ++zoneListenerGeneration;
        zoneListener = repository.listenZones((snapshot, error) -> {
            if (!isAdded() || binding == null || expectedView != viewGeneration
                || request != zoneListenerGeneration || error != null || snapshot == null) return;
            Map<String, String> remoteNames = new HashMap<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                CampusZone zone = document.toObject(CampusZone.class);
                if (zone != null && zone.name != null && !zone.name.trim().isEmpty()) {
                    remoteNames.put(document.getId(), zone.name.trim());
                }
            }
            zoneNames.clear();
            zoneNames.putAll(bundledZoneNames);
            zoneNames.putAll(remoteNames);
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                CampusMapEntry bundled = zoneLocations.get(document.getId());
                CampusMapEntry remote = bundled == null ? CampusMapRepository.fromRemote(document)
                    : CampusMapRepository.mergeRemote(bundled, document);
                if (remote != null) zoneLocations.put(document.getId(), remote);
            }
            updateWeatherLocationChoices();
            refreshZoneDisplayNames(publicItems);
            refreshZoneDisplayNames(ownItems);
            updateZoneFilter();
            renderFeed();
            renderAdvisoryAnswer();
        });
    }

    private void loadBundledZones() {
        try {
            for (CampusMapEntry entry : new CampusMapRepository(requireContext()).loadBundledEntries()) {
                if (!entry.landmark) {
                    zoneLocations.put(entry.id, entry);
                    bundledZoneNames.put(entry.id, entry.name);
                    zoneNames.putIfAbsent(entry.id, entry.name);
                }
            }
        } catch (Exception ignored) {
            // The feed can still display zone IDs if bundled references are unavailable.
        }
        updateWeatherLocationChoices();
    }

    private void refreshZoneDisplayNames(List<ReportListItem> items) {
        for (int index = 0; index < items.size(); index++) {
            ReportListItem item = items.get(index);
            String currentName = item.zoneId == null ? null : zoneNames.get(item.zoneId);
            if (currentName == null || currentName.equals(item.zoneName)) continue;
            items.set(index, new ReportListItem(item.id, item.zoneId, currentName, item.incidentType,
                item.severity, item.status, item.verificationStatus, item.createdAt, item.description,
                item.publicProjection, item.confirmCount, item.clearedCount, item.voteTotalsAvailable,
                item.communityStatus, item.syntheticDemo, item.syntheticLabel, item.aiAssessmentStatus,
                item.aiModelLabel, item.aiConfidence, item.aiModelVersion, item.aiSummary));
        }
    }

    private void updateZoneFilter() {
        if (binding == null) return;
        updatingSpinners = true;
        String current = binding.zoneFilter.getSelectedItem() == null ? "All zones" : String.valueOf(binding.zoneFilter.getSelectedItem());
        List<String> values = new ArrayList<>();
        values.add("All zones");
        List<Map.Entry<String, String>> zones = new ArrayList<>(zoneNames.entrySet());
        zones.sort((left, right) -> String.CASE_INSENSITIVE_ORDER.compare(left.getValue(), right.getValue()));
        for (Map.Entry<String, String> entry : zones) {
            values.add(entry.getValue());
        }
        binding.zoneFilter.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, values));
        int index = values.indexOf(current);
        if (index >= 0) binding.zoneFilter.setSelection(index, false);
        updatingSpinners = false;
    }

    private List<CampusInformationQuery.ZoneReference> zoneReferences() {
        List<CampusInformationQuery.ZoneReference> zones = new ArrayList<>();
        for (Map.Entry<String, String> zone : zoneNames.entrySet()) {
            CampusMapEntry entry = zoneLocations.get(zone.getKey());
            zones.add(new CampusInformationQuery.ZoneReference(zone.getKey(), zone.getValue(),
                entry == null ? null : entry.zoneType));
        }
        return zones;
    }

    private void restartPublicReportListener() {
        stopPublicReportListener();
        startPublicReportListener();
    }

    private void startPublicReportListener() {
        if (binding == null || publicReportListener != null) return;
        long expectedView = viewGeneration;
        long request = ++publicListenerGeneration;
        publicReportsLoading = true;
        publicReportsLoaded = false;
        publicReportsError = null;
        renderFeed();
        renderAdvisoryAnswer();
        publicReportListener = repository.listenPublic((snapshot, error) -> {
            if (!isAdded() || binding == null || expectedView != viewGeneration
                || request != publicListenerGeneration) return;
            if (error != null) {
                publicReportsLoading = false;
                publicReportsLoaded = false;
                publicReportsError = error;
                renderFeed();
                renderAdvisoryAnswer();
                return;
            }
            if (snapshot == null) return;
            List<ReportListItem> incoming = new ArrayList<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                if (PublicReportVisibility.isVisible(document)) incoming.add(mapReport(document, false));
            }
            // Replace the cache atomically from this current listener snapshot. Never retain a prior query result.
            publicItems.clear();
            publicItems.addAll(incoming);
            publicReportsLoading = false;
            publicReportsLoaded = true;
            publicReportsError = null;
            renderFeed();
            renderAdvisoryAnswer();
        });
    }

    private void stopPublicReportListener() {
        publicListenerGeneration++;
        if (publicReportListener != null) publicReportListener.remove();
        publicReportListener = null;
        publicReportsLoading = false;
        publicReportsLoaded = false;
        publicReportsError = null;
    }

    private void startMineReportListener() {
        if (binding == null) return;
        FirebaseUser user = auth == null ? null : auth.getCurrentUser();
        if (user == null || user.isAnonymous()) {
            stopMineReportListener();
            ownReportsLoaded = true;
            ownReportsError = null;
            renderFeed();
            return;
        }
        String uid = user.getUid();
        if (mineReportListener != null && uid.equals(attachedMineUid)) return;
        stopMineReportListener();
        attachedMineUid = uid;
        ownReportsLoading = true;
        ownReportsLoaded = false;
        ownReportsError = null;
        long expectedView = viewGeneration;
        long request = ++mineListenerGeneration;
        renderFeed();
        mineReportListener = repository.listenMine(uid, (snapshot, error) -> {
            if (!isAdded() || binding == null || expectedView != viewGeneration
                || request != mineListenerGeneration || !showingMine
                || auth == null || auth.getCurrentUser() == null
                || !uid.equals(auth.getCurrentUser().getUid())) return;
            ownReportsLoading = false;
            if (error != null) {
                ownReportsLoaded = false;
                ownReportsError = error;
                renderFeed();
                return;
            }
            if (snapshot == null) return;
            List<ReportListItem> incoming = new ArrayList<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) incoming.add(mapReport(document, true));
            ownItems.clear();
            ownItems.addAll(incoming);
            ownReportsLoaded = true;
            ownReportsError = null;
            renderFeed();
        });
    }

    private void stopMineReportListener() {
        mineListenerGeneration++;
        if (mineReportListener != null) mineReportListener.remove();
        mineReportListener = null;
        attachedMineUid = null;
        ownReportsLoading = false;
        ownReportsLoaded = false;
        ownReportsError = null;
        ownItems.clear();
    }

    private ReportListItem mapReport(DocumentSnapshot doc, boolean mine) {
        String zoneId = doc.getString("zoneId");
        String type = value(doc.getString("incidentType"), "UNKNOWN");
        String severity = value(doc.getString("reportedSeverity"), "UNKNOWN");
        String status = value(doc.getString("status"), "UNKNOWN");
        String verification = doc.getString("verificationStatus");
        Long confirmCount = doc.getLong("confirmCount");
        Long clearedCount = doc.getLong("clearedCount");
        Map<?, ?> assessment = doc.get("aiAssessment") instanceof Map
            ? (Map<?, ?>) doc.get("aiAssessment") : Collections.emptyMap();
        String assessmentStatus = value(doc.getString("aiAssessmentStatus"),
            value((String) assessment.get("status"), verification));
        String modelLabel = value(doc.getString("aiModelLabel"), (String) assessment.get("modelLabel"));
        Double confidence = doc.getDouble("aiConfidence");
        if (confidence == null && assessment.get("confidence") instanceof Number)
            confidence = ((Number) assessment.get("confidence")).doubleValue();
        String modelVersion = value(doc.getString("aiModelVersion"), (String) assessment.get("modelVersion"));
        String summary = value(doc.getString("aiAssessmentSummary"), doc.getString("aiSummary"));
        Boolean synthetic = doc.getBoolean("isSyntheticDemo");
        String syntheticLabel = doc.getString("syntheticLabel");
        boolean syntheticDemo = CommunityReportLabels.isSyntheticDemo(synthetic, syntheticLabel,
            doc.getString("publicationMode"), doc.getString("title"));
        return new ReportListItem(doc.getId(), zoneId, zoneNames.getOrDefault(zoneId, value(zoneId, "Unknown zone")),
            type, severity, status, verification, doc.getTimestamp("createdAt"),
            mine ? doc.getString("description") : null, !mine,
            confirmCount == null ? 0 : confirmCount.intValue(), clearedCount == null ? 0 : clearedCount.intValue(),
            doc.getTimestamp("votesUpdatedAt") != null, doc.getString("communityStatus"),
            syntheticDemo, syntheticDemo ? CommunityReportLabels.syntheticLabel(syntheticLabel) : syntheticLabel, assessmentStatus,
            modelLabel, confidence, modelVersion, summary);
    }

    private String value(String current, String fallback) { return current == null ? fallback : current; }

    private void renderFeed() {
        if (binding == null || showingAdvisory) return;
        FirebaseUser user = auth == null ? null : auth.getCurrentUser();
        boolean loading = showingMine ? ownReportsLoading : publicReportsLoading;
        boolean loaded = showingMine ? ownReportsLoaded : publicReportsLoaded;
        FirebaseFirestoreException error = showingMine ? ownReportsError : publicReportsError;
        if (showingMine && (user == null || user.isAnonymous()) && !loading && error == null) {
            binding.feedProgress.setVisibility(View.GONE);
            binding.feedMessage.setText(R.string.report_guest_feed);
            adapter.submit(Collections.emptyList(), user == null ? null : user.getUid(), false);
            return;
        }
        if (loading || !loaded && error == null) {
            binding.feedProgress.setVisibility(View.VISIBLE);
            binding.feedMessage.setText(R.string.report_feed_loading);
            adapter.submit(Collections.emptyList(), user == null ? null : user.getUid(), false);
            return;
        }
        binding.feedProgress.setVisibility(View.GONE);
        if (error != null) {
            binding.feedMessage.setText(isAccessError(error)
                ? R.string.report_feed_access_denied : R.string.report_feed_network_error);
            adapter.submit(Collections.emptyList(), user == null ? null : user.getUid(), false);
            return;
        }
        List<ReportListItem> source = showingMine ? ownItems : publicItems;
        List<ReportListItem> visible = new ArrayList<>();
        String type = String.valueOf(binding.typeFilter.getSelectedItem());
        String status = String.valueOf(binding.statusFilter.getSelectedItem());
        String severity = String.valueOf(binding.severityFilter.getSelectedItem());
        String zone = String.valueOf(binding.zoneFilter.getSelectedItem());
        for (ReportListItem item : source) {
            if (!"All types".equals(type) && !type.equals(item.incidentType)) continue;
            if (!"All status".equals(status) && !status.equals(item.status)) continue;
            if (!"All severity".equals(severity) && !severity.equals(item.severity)) continue;
            if (!"All zones".equals(zone) && !zone.equals(item.zoneName)) continue;
            visible.add(item);
        }
        String sort = String.valueOf(binding.sortFilter.getSelectedItem());
        if ("Nearest first".equals(sort)) {
            currentLocation = getLastKnownLocation();
            if (currentLocation == null) {
                binding.feedMessage.setText(R.string.report_nearest_unavailable);
                visible.sort(recentComparator());
            } else {
                visible.sort(Comparator.comparingDouble(this::distanceTo));
            }
        } else {
            visible.sort(recentComparator());
            if (source.isEmpty()) binding.feedMessage.setText(showingMine ? R.string.report_empty_mine : R.string.report_empty_public);
            else binding.feedMessage.setText("");
        }
        if (visible.isEmpty() && !source.isEmpty()) binding.feedMessage.setText(R.string.report_empty_public);
        boolean canVote = user != null && ReportPolicy.canVote(true, user.isAnonymous(), user.isEmailVerified(), user.getEmail());
        adapter.submit(visible, user == null ? null : user.getUid(), canVote && !showingMine);
    }

    private boolean isAccessError(FirebaseFirestoreException error) {
        return error != null && ReportQueryErrorPolicy.classify(error.getCode().name())
            == ReportQueryErrorPolicy.Category.ACCESS_DENIED;
    }

    private Comparator<ReportListItem> recentComparator() {
        return (left, right) -> Long.compare(timestamp(right), timestamp(left));
    }

    private long timestamp(ReportListItem item) { return item.createdAt == null ? 0 : item.createdAt.getSeconds(); }

    private double distanceTo(ReportListItem item) {
        CampusMapEntry entry = zoneLocations.get(item.zoneId);
        if (entry == null || currentLocation == null) return Double.MAX_VALUE;
        float[] result = new float[1];
        Location.distanceBetween(currentLocation.getLatitude(), currentLocation.getLongitude(),
            entry.location.getLatitude(), entry.location.getLongitude(), result);
        return result[0];
    }

    private Location getLastKnownLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
            && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null;
        LocationManager manager = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) return null;
        Location best = null;
        for (String provider : manager.getProviders(true)) {
            try {
                Location candidate = manager.getLastKnownLocation(provider);
                if (candidate != null && (best == null || candidate.getTime() > best.getTime())) best = candidate;
            } catch (SecurityException ignored) { return null; }
        }
        return best;
    }

    private void showDetails(ReportListItem item) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String localVote = user == null ? "Not signed in" : getVoteStore().getString(user.getUid() + "_" + item.id, "Not recorded on this device");
        if (item.publicProjection && user != null && ReportPolicy.canVote(true, user.isAnonymous(), user.isEmailVerified(), user.getEmail())) {
            repository.loadOwnVote(item.id, user.getUid()).addOnSuccessListener(vote -> {
                if (vote != null && vote.voteType != null) {
                    getVoteStore().edit().putString(user.getUid() + "_" + item.id, vote.voteType).apply();
                    showDetails(item, vote.voteType);
                } else showDetails(item, localVote);
            }).addOnFailureListener(error -> showDetails(item, localVote));
        } else showDetails(item, localVote);
    }

    private void showDetails(ReportListItem item, String yourVote) {
        String time = item.createdAt == null ? "Time unavailable" : item.createdAt.toDate().toString();
        String body = "Zone: " + item.zoneName + "\nIncident: " + item.incidentType + "\nReported severity: " + item.severity
            + "\nStatus: " + item.status + "\nReported: " + time + "\nYour vote on this device/account: " + yourVote
            + (item.syntheticDemo ? "\n" + value(item.syntheticLabel, "TEST ONLY – Simulated incident") : "")
            + "\nAssessment: " + CommunityReportLabels.assessment(item.aiAssessmentStatus)
            + (item.aiModelLabel == null ? "" : "\nModel label: " + item.aiModelLabel)
            + (item.aiConfidence == null ? "" : "\nModel confidence: " + Math.round(item.aiConfidence * 100) + "%")
            + (item.aiModelVersion == null ? "" : "\nModel version: " + item.aiModelVersion)
            + (item.aiSummary == null ? "" : "\n\n" + item.aiSummary)
            + (item.communityStatus == null || "UNVERIFIED".equals(item.communityStatus) ? ""
                : "\nCommunity status: " + CommunityReportLabels.community(item.communityStatus))
            + ("CLEARED_REPORTED".equals(item.communityStatus) ? "\nCommunity cleared votes do not establish that the location is safe." : "")
            + (item.publicProjection ? "\n\nCommunity report. This is not official UM verification." : "");
        if (item.publicProjection) body += "\nConfirmations: " + item.confirmCount + " · Cleared reports: " + item.clearedCount;
        body += "\n\n" + (item.publicProjection ? getString(R.string.report_public_notice) : getString(R.string.report_pending_notice));
        if (!item.publicProjection && item.description != null) body += "\n\nDescription: " + item.description;
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
            .setTitle(R.string.report_detail_title).setMessage(body).setPositiveButton(android.R.string.ok, null);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        boolean sharedAssessment = com.um.floodwatch.ui.advisory.LocalAssessmentClient.sharedEnabled();
        if (!item.publicProjection && user != null && !user.isAnonymous() && sharedAssessment) {
            builder.setNeutralButton("Private photo analysis", (dialog, which) -> {
                com.um.floodwatch.ui.advisory.LocalAssessmentClient client = new com.um.floodwatch.ui.advisory.LocalAssessmentClient();
                client.loadPrivateAssessment(user, item.id, outcome -> {
                    if (!isCurrentAnalysisUser(user)) return;
                    if ("NOT_FOUND".equals(outcome.status)) {
                        LocalPhotoStorage storage = new LocalPhotoStorage(requireContext());
                        java.io.File photo = storage.fileFor(user.getUid(), item.id);
                        if (photo.isFile()) {
                            client.assess(user, item.id, photo, result -> showPrivateAnalysis(user, result));
                            return;
                        }
                    }
                    showPrivateAnalysis(user, outcome);
                });
            });
        } else if (!item.publicProjection && user != null && !user.isAnonymous()
            && ("PENDING".equals(item.verificationStatus) || "FAILED".equals(item.verificationStatus))) {
            builder.setNeutralButton("Run local AI assessment", (dialog, which) -> {
                LocalPhotoStorage storage = new LocalPhotoStorage(requireContext());
                new com.um.floodwatch.ui.advisory.LocalAssessmentClient().assess(user, item.id,
                    storage.fileFor(user.getUid(), item.id), outcome -> {
                        if (isAdded()) android.widget.Toast.makeText(requireContext(), outcome.summary,
                            android.widget.Toast.LENGTH_LONG).show();
                    });
            });
        }
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (((com.um.floodwatch.BuildConfig.DEBUG && com.um.floodwatch.BuildConfig.USE_FIREBASE_EMULATORS)
                || (sharedAssessment && !item.publicProjection))
            && currentUser != null && !currentUser.isAnonymous()) {
            builder.setNegativeButton(R.string.report_photo_view, (dialog, which) -> showPhoto(item, currentUser));
        }
        builder.show();
    }

    private boolean isCurrentAnalysisUser(FirebaseUser expected) {
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        return isAdded() && current != null && expected.getUid().equals(current.getUid());
    }

    private void showPrivateAnalysis(FirebaseUser user, com.um.floodwatch.ui.advisory.LocalAssessmentClient.Outcome outcome) {
        if (!isCurrentAnalysisUser(user)) return;
        new AlertDialog.Builder(requireContext()).setTitle("Private photo analysis")
            .setMessage(outcome.summary).setPositiveButton(android.R.string.ok, null).show();
    }

    private void showPhoto(ReportListItem item, FirebaseUser user) {
        new LocalBackendClient().loadPhoto(user, item.id, bitmap -> {
            if (!isCurrentAnalysisUser(user)) { if (bitmap != null) bitmap.recycle(); return; }
            if (bitmap == null) {
                android.widget.Toast.makeText(requireContext(), R.string.report_photo_unavailable, android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            android.widget.ImageView image = new android.widget.ImageView(requireContext());
            int size = (int) (320 * getResources().getDisplayMetrics().density);
            image.setLayoutParams(new android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, size));
            image.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
            image.setAdjustViewBounds(true);
            image.setContentDescription(getString(R.string.report_photo_accessibility));
            image.setImageBitmap(bitmap);
            new AlertDialog.Builder(requireContext()).setTitle(R.string.report_photo_view)
                .setView(image).setMessage(R.string.report_photo_accessibility)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> bitmap.recycle()).show();
        });
    }

    private void submitVote(ReportListItem item, String voteType) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous()) {
            binding.feedMessage.setText(R.string.report_not_signed_in);
            return;
        }
        if (!ReportPolicy.canVote(true, user.isAnonymous(), user.isEmailVerified(), user.getEmail())) {
            binding.feedMessage.setText(user.isEmailVerified()
                ? R.string.report_um_member_required : R.string.report_email_unverified);
            return;
        }
        repository.vote(item.id, user.getUid(), voteType).addOnSuccessListener(unused -> {
            getVoteStore().edit().putString(user.getUid() + "_" + item.id, voteType).apply();
            if (com.um.floodwatch.BuildConfig.DEBUG && com.um.floodwatch.BuildConfig.USE_FIREBASE_EMULATORS) {
                new LocalBackendClient().aggregateVotes(user, item.id, ignored -> {});
            }
            if (binding != null) android.widget.Toast.makeText(requireContext(), getString(R.string.report_vote_success, voteType), android.widget.Toast.LENGTH_LONG).show();
        }).addOnFailureListener(error -> {
            if (binding != null) android.widget.Toast.makeText(requireContext(), R.string.report_vote_failed, android.widget.Toast.LENGTH_LONG).show();
        });
    }

    private SharedPreferences getVoteStore() { return requireContext().getSharedPreferences("local_vote_feedback", Context.MODE_PRIVATE); }

    private void answerQuestion() {
        if (binding == null) return;
        String question = binding.questionInput.getText() == null ? "" : binding.questionInput.getText().toString();
        answerQuestion(question);
        InputMethodManager keyboard = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null && binding.questionInput.getWindowToken() != null) keyboard.hideSoftInputFromWindow(binding.questionInput.getWindowToken(), 0);
    }

    private void answerQuestion(String question) {
        lastAdvisoryQuestion = question == null ? "" : question.trim();
        renderAdvisoryAnswer();
    }

    private void runQuickSearch(int queryResource) {
        if (binding == null) return;
        String query = getString(queryResource);
        binding.questionInput.setText(query);
        answerQuestion(query);
    }

    private void renderAdvisoryAnswer() {
        renderWeatherSummary();
        if (binding == null) return;
        CampusInformationQuery.ParsedQuestion query = CampusInformationQuery.parse(lastAdvisoryQuestion, zoneReferences());
        if (query.recognition == CampusInformationQuery.Recognition.EMPTY) {
            binding.advisoryAnswer.setText(R.string.advisory_enter_question);
            return;
        }
        if (query.recognition == CampusInformationQuery.Recognition.UNRECOGNIZED) {
            binding.advisoryAnswer.setText(R.string.advisory_unrecognized);
            return;
        }
        if (query.recognition == CampusInformationQuery.Recognition.AMBIGUOUS) {
            binding.advisoryAnswer.setText(R.string.advisory_ambiguous_zone);
            return;
        }
        if (publicReportsError != null) {
            binding.advisoryAnswer.setText(isAccessError(publicReportsError)
                ? R.string.advisory_access_unavailable : R.string.advisory_network_failure);
            return;
        }
        if (publicReportsLoading || !publicReportsLoaded) {
            binding.advisoryAnswer.setText(R.string.advisory_loading);
            return;
        }

        List<ReportListItem> matches = CampusInformationQuery.filterActive(publicItems, query);
        if (matches.isEmpty()) {
            switch (CampusInformationQuery.emptyResult(publicItems, query)) {
                case NO_PUBLISHED_REPORTS:
                    binding.advisoryAnswer.setText(R.string.advisory_no_published_reports);
                    break;
                case NO_ZONE_MATCHES:
                    binding.advisoryAnswer.setText(getString(R.string.advisory_no_zone_reports, query.zone.name));
                    break;
                case NO_BLOCKED_ROADS:
                    binding.advisoryAnswer.setText(R.string.advisory_no_blocked_road_reports);
                    break;
                case NO_ACTIVE_REPORTS:
                default:
                    binding.advisoryAnswer.setText(R.string.advisory_no_active_reports);
                    break;
            }
            return;
        }
        if (query.nearby) {
            currentLocation = getLastKnownLocation();
            if (currentLocation == null) {
                binding.advisoryAnswer.setText(R.string.advisory_nearby_location_unavailable);
                return;
            }
            matches = nearestReports(matches);
            if (matches.isEmpty() && !publicItems.isEmpty()) {
                binding.advisoryAnswer.setText(R.string.advisory_nearby_unavailable);
                return;
            }
        }

        StringBuilder answer = new StringBuilder(getString(R.string.advisory_data_based)).append("\n\n");
        if (query.nearby) answer.append(getString(R.string.advisory_nearby_basis)).append("\n\n");
        for (ReportListItem item : matches) {
            String time = item.createdAt == null ? getString(R.string.report_time_unavailable)
                : android.text.format.DateUtils.getRelativeTimeSpanString(item.createdAt.toDate().getTime()).toString();
            answer.append("• ").append(item.zoneName == null ? getString(R.string.advisory_unknown_zone) : item.zoneName)
                .append(" — ").append(item.incidentType == null ? "incident" : item.incidentType.replace('_', ' '))
                .append(", reported ").append(time).append(".\n");
        }
        answer.append("\n").append(getString(R.string.advisory_unverified_notice));
        binding.advisoryAnswer.setText(answer.toString());
    }

    private List<ReportListItem> nearestReports(List<ReportListItem> reports) {
        List<ReportListItem> sorted = new ArrayList<>();
        for (ReportListItem report : reports) {
            CampusMapEntry entry = zoneLocations.get(report.zoneId);
            if (entry != null && entry.location != null) sorted.add(report);
        }
        sorted.sort(Comparator.comparingDouble(this::distanceTo));
        if (sorted.size() > 5) return new ArrayList<>(sorted.subList(0, 5));
        return sorted;
    }

    @Override public void onResume() {
        super.onResume();
        renderWeatherSummary();
    }

    private void setupWeatherControls() {
        if (!com.um.floodwatch.BuildConfig.IS_DEVELOPMENT_BUILD) return;
        binding.weatherLocation.setOnClickListener(v -> binding.weatherLocation.showDropDown());
        binding.weatherDevControls.setVisibility(View.VISIBLE);
        com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario selected =
            com.um.floodwatch.ui.advisory.WeatherScenarioStore.selected();
        int checkedId = selected == com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario.DRY
            ? R.id.weather_scenario_dry
            : selected == com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario.LIGHT_RAIN
                ? R.id.weather_scenario_light
                : selected == com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario.HEAVY_RAIN
                    ? R.id.weather_scenario_heavy : R.id.weather_scenario_live;
        binding.weatherScenarioGroup.check(checkedId);
        binding.weatherScenarioGroup.addOnButtonCheckedListener((group, checkedIdValue, checked) -> {
            if (!checked) return;
            com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario scenario;
            if (checkedIdValue == R.id.weather_scenario_dry)
                scenario = com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario.DRY;
            else if (checkedIdValue == R.id.weather_scenario_light)
                scenario = com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario.LIGHT_RAIN;
            else if (checkedIdValue == R.id.weather_scenario_heavy)
                scenario = com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario.HEAVY_RAIN;
            else scenario = com.um.floodwatch.ui.advisory.WeatherScenarioStore.Scenario.LIVE;
            com.um.floodwatch.ui.advisory.WeatherScenarioStore.select(scenario);
            renderWeatherSummary();
        });
        binding.weatherLocation.setOnItemClickListener((parent, itemView, position, id) -> {
            String selectedText = String.valueOf(parent.getItemAtPosition(position));
            int separator = selectedText.lastIndexOf(" · ");
            if (separator >= 0) selectedWeatherZoneId = selectedText.substring(separator + 3);
            renderWeatherSummary();
        });
    }

    private void updateWeatherLocationChoices() {
        if (binding == null || !com.um.floodwatch.BuildConfig.IS_DEVELOPMENT_BUILD) return;
        List<CampusMapEntry> entries = new ArrayList<>(zoneLocations.values());
        entries.sort((left, right) -> String.CASE_INSENSITIVE_ORDER.compare(left.name, right.name));
        List<String> labels = new ArrayList<>();
        for (CampusMapEntry entry : entries)
            labels.add(getString(R.string.weather_location_option, entry.name, entry.id));
        binding.weatherLocation.setAdapter(new ArrayAdapter<>(requireContext(),
            android.R.layout.simple_list_item_1, labels));
        CampusMapEntry selected = zoneLocations.get(selectedWeatherZoneId);
        if (selected == null && !entries.isEmpty()) {
            selected = entries.get(0);
            selectedWeatherZoneId = selected.id;
        }
        if (selected != null) binding.weatherLocation.setText(
            getString(R.string.weather_location_option, selected.name, selected.id), false);
    }

    private int activePublicReportsFor(String zoneId) {
        if (!publicReportsLoaded || publicReportsError != null) return 0;
        int count = 0;
        for (ReportListItem item : publicItems)
            if (zoneId != null && zoneId.equals(item.zoneId) && "ACTIVE".equals(item.status)) count++;
        return count;
    }

    private void renderWeatherSummary() {
        if (binding == null) return;
        CampusMapEntry location = zoneLocations.get(selectedWeatherZoneId);
        com.um.floodwatch.ui.advisory.WeatherRepository.WeatherResult effective =
            com.um.floodwatch.BuildConfig.IS_DEVELOPMENT_BUILD
                ? com.um.floodwatch.ui.advisory.WeatherScenarioStore.apply(observedWeatherResult)
                : observedWeatherResult;
        com.um.floodwatch.ui.advisory.WeatherRiskPolicy.Assessment assessment =
            com.um.floodwatch.ui.advisory.WeatherRiskPolicy.assess(location, effective,
                location == null ? 0 : activePublicReportsFor(location.id), System.currentTimeMillis());
        String summary = assessment.summary(location == null ? "Selected campus location" : location.name);
        binding.weatherSummary.setText(summary);
        for (ReportListItem item : publicItems) {
            if (item.syntheticDemo && selectedWeatherZoneId.equals(item.zoneId) && "ACTIVE".equals(item.status)) {
                binding.weatherSummary.append("\nTEST ONLY · Includes simulated community data.");
                break;
            }
        }
        if (!publicReportsLoaded) binding.weatherSummary.append("\nCommunity data pending or unavailable.");
    }

    private void loadWeather(boolean force) {
        if (binding == null) return;
        long expectedView = viewGeneration;
        binding.weatherSummary.setText(R.string.weather_loading);
        new com.um.floodwatch.ui.advisory.WeatherRepository(requireContext()).load(force, result -> {
            if (binding == null || !isAdded() || expectedView != viewGeneration) return;
            observedWeatherResult = result;
            renderWeatherSummary();
        });
    }

    @Override public void onSaveInstanceState(@NonNull Bundle outState) {
        if (binding != null) {
            outState.putString("weatherZone", selectedWeatherZoneId);
            outState.putInt(STATE_SELECTED_TAB, binding.reportsTabs.getCheckedButtonId());
            CharSequence input = binding.questionInput.getText();
            outState.putString(STATE_ADVISORY_QUESTION, input == null ? lastAdvisoryQuestion : input.toString());
        } else {
            outState.putInt(STATE_SELECTED_TAB, showingMine ? R.id.tab_mine
                : showingAdvisory ? R.id.tab_advisory : R.id.tab_public);
            outState.putString(STATE_ADVISORY_QUESTION, lastAdvisoryQuestion);
        }
        super.onSaveInstanceState(outState);
    }

    @Override public void onDestroyView() {
        viewGeneration++;
        stopPublicReportListener();
        stopMineReportListener();
        publicItems.clear();
        if (zoneListener != null) zoneListener.remove();
        zoneListener = null;
        zoneListenerGeneration++;
        if (auth != null && authStateListener != null) auth.removeAuthStateListener(authStateListener);
        authStateListener = null;
        auth = null;
        adapter = null;
        binding = null;
        super.onDestroyView();
    }
}
