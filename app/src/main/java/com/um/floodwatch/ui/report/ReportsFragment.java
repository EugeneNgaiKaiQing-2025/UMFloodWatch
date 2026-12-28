package com.um.floodwatch.ui.report;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.text.TextUtils;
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
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.um.floodwatch.R;
import com.um.floodwatch.databinding.FragmentReportsBinding;
import com.um.floodwatch.model.CampusZone;
import com.um.floodwatch.model.PublicReport;
import com.um.floodwatch.model.Vote;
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
    private FragmentReportsBinding binding;
    private final ReportRepository repository = new ReportRepository();
    private final List<ReportListItem> publicItems = new ArrayList<>();
    private final List<ReportListItem> ownItems = new ArrayList<>();
    private final Map<String, String> zoneNames = new HashMap<>();
    private final Map<String, CampusMapEntry> zoneLocations = new HashMap<>();
    private final List<String> zoneIds = new ArrayList<>();
    private ListenerRegistration reportListener;
    private ListenerRegistration zoneListener;
    private ReportFeedAdapter adapter;
    private boolean showingMine;
    private boolean showingAdvisory;
    private boolean updatingSpinners;
    private Location currentLocation;

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        binding = FragmentReportsBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        adapter = new ReportFeedAdapter(new ReportFeedAdapter.Actions() {
            @Override public void onDetails(ReportListItem item) { showDetails(item); }
            @Override public void onVote(ReportListItem item, String voteType) { submitVote(item, voteType); }
        });
        binding.reportList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.reportList.setAdapter(adapter);
        setupFilters();
        binding.reportsTabs.check(R.id.tab_public);
        binding.reportsTabs.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (!checked) return;
            showingMine = checkedId == R.id.tab_mine;
            showingAdvisory = checkedId == R.id.tab_advisory;
            binding.filterRow.setVisibility(showingAdvisory ? View.GONE : View.VISIBLE);
            binding.filterRow2.setVisibility(showingAdvisory ? View.GONE : View.VISIBLE);
            binding.reportList.setVisibility(showingAdvisory ? View.GONE : View.VISIBLE);
            binding.feedMessage.setVisibility(showingAdvisory ? View.GONE : View.VISIBLE);
            binding.feedProgress.setVisibility(showingAdvisory ? View.GONE : View.VISIBLE);
            binding.advisoryPanel.setVisibility(showingAdvisory ? View.VISIBLE : View.GONE);
            if (!showingAdvisory) startReportListener();
        });
        binding.askButton.setOnClickListener(v -> answerQuestion());
        binding.weatherRefresh.setOnClickListener(v -> loadWeather(true));
        loadBundledZones();
        startZonesListener();
        startReportListener();
        loadWeather(false);
    }

    private void setupFilters() {
        bindSpinner(binding.typeFilter, new String[]{"All types", "FLOOD", "BLOCKED_ROAD", "FALLEN_TREE"});
        bindSpinner(binding.statusFilter, new String[]{"All status", "ACTIVE", "RESOLVED"});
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
        zoneListener = repository.listenZones((snapshot, error) -> {
            if (!isAdded() || binding == null || snapshot == null) return;
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                CampusZone zone = document.toObject(CampusZone.class);
                if (zone != null && zone.name != null) zoneNames.put(document.getId(), zone.name);
            }
            updateZoneFilter();
            renderFeed();
        });
    }

    private void loadBundledZones() {
        try {
            for (CampusMapEntry entry : new CampusMapRepository(requireContext()).loadBundledEntries()) {
                if (!entry.landmark) {
                    zoneLocations.put(entry.id, entry);
                    zoneNames.putIfAbsent(entry.id, entry.name);
                }
            }
        } catch (Exception ignored) {
            // The feed can still display zone IDs if bundled references are unavailable.
        }
    }

    private void updateZoneFilter() {
        updatingSpinners = true;
        String current = binding.zoneFilter.getSelectedItem() == null ? "All zones" : String.valueOf(binding.zoneFilter.getSelectedItem());
        List<String> values = new ArrayList<>();
        values.add("All zones");
        zoneIds.clear();
        for (Map.Entry<String, String> entry : zoneNames.entrySet()) {
            values.add(entry.getValue());
            zoneIds.add(entry.getKey());
        }
        Collections.sort(values.subList(1, values.size()), String.CASE_INSENSITIVE_ORDER);
        binding.zoneFilter.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, values));
        int index = values.indexOf(current);
        if (index >= 0) binding.zoneFilter.setSelection(index, false);
        updatingSpinners = false;
    }

    private void startReportListener() {
        if (reportListener != null) reportListener.remove();
        publicItems.clear();
        ownItems.clear();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            binding.feedProgress.setVisibility(View.GONE);
            binding.feedMessage.setText(R.string.report_guest_feed);
            renderFeed();
            return;
        }
        binding.feedProgress.setVisibility(View.VISIBLE);
        EventListener<QuerySnapshot> listener = (snapshot, error) -> {
            if (!isAdded() || binding == null) return;
            binding.feedProgress.setVisibility(View.GONE);
            if (error != null) {
                binding.feedMessage.setText(R.string.report_submission_failed);
                renderFeed();
                return;
            }
            if (snapshot == null) return;
            List<ReportListItem> target = showingMine ? ownItems : publicItems;
            target.clear();
            for (DocumentSnapshot document : snapshot.getDocuments()) target.add(mapReport(document, showingMine));
            renderFeed();
        };
        reportListener = showingMine ? repository.listenMine(user.getUid(), listener) : repository.listenPublic(listener);
    }

    private ReportListItem mapReport(DocumentSnapshot doc, boolean mine) {
        String zoneId = doc.getString("zoneId");
        String type = value(doc.getString("incidentType"), "UNKNOWN");
        String severity = value(doc.getString("reportedSeverity"), "UNKNOWN");
        String status = value(doc.getString("status"), "UNKNOWN");
        String verification = doc.getString("verificationStatus");
        Long confirmCount = doc.getLong("confirmCount");
        Long clearedCount = doc.getLong("clearedCount");
        return new ReportListItem(doc.getId(), zoneId, zoneNames.getOrDefault(zoneId, value(zoneId, "Unknown zone")),
            type, severity, status, verification, doc.getTimestamp("createdAt"),
            mine ? doc.getString("description") : null, !mine,
            confirmCount == null ? 0 : confirmCount.intValue(), clearedCount == null ? 0 : clearedCount.intValue(),
            doc.getTimestamp("votesUpdatedAt") != null);
    }

    private String value(String current, String fallback) { return current == null ? fallback : current; }

    private void renderFeed() {
        if (binding == null || showingAdvisory) return;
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
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        boolean canVote = user != null && ReportPolicy.canSubmit(true, user.isAnonymous(), user.isEmailVerified(), user.getEmail());
        adapter.submit(visible, user == null ? null : user.getUid(), canVote && !showingMine);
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
        if (item.publicProjection && user != null && ReportPolicy.canSubmit(true, user.isAnonymous(), user.isEmailVerified(), user.getEmail())) {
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
            + "\nAI assessment: " + value(item.verificationStatus, "Not assessed or not included in the public projection")
            + "\n\n" + (item.publicProjection ? getString(R.string.report_public_notice) : getString(R.string.report_pending_notice));
        if (!item.publicProjection && item.description != null) body += "\n\nDescription: " + item.description;
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
            .setTitle(R.string.report_detail_title).setMessage(body).setPositiveButton(android.R.string.ok, null);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (!item.publicProjection && user != null && !user.isAnonymous()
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
        if (com.um.floodwatch.BuildConfig.DEBUG && com.um.floodwatch.BuildConfig.USE_FIREBASE_EMULATORS
            && currentUser != null && !currentUser.isAnonymous()) {
            builder.setNegativeButton(R.string.report_photo_view, (dialog, which) -> showPhoto(item, currentUser));
        }
        builder.show();
    }

    private void showPhoto(ReportListItem item, FirebaseUser user) {
        new LocalBackendClient().loadPhoto(user, item.id, bitmap -> {
            if (!isAdded()) { if (bitmap != null) bitmap.recycle(); return; }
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
        if (!ReportPolicy.canSubmit(true, user.isAnonymous(), user.isEmailVerified(), user.getEmail())) {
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
        String question = binding.questionInput.getText() == null ? "" : binding.questionInput.getText().toString().trim();
        if (TextUtils.isEmpty(question)) { binding.advisoryAnswer.setText(R.string.advisory_no_data); return; }
        String lower = question.toLowerCase(Locale.ROOT);
        List<ReportListItem> candidates = new ArrayList<>(publicItems);
        String zoneMatch = null;
        for (Map.Entry<String, String> zone : zoneNames.entrySet()) {
            if (lower.contains(zone.getValue().toLowerCase(Locale.ROOT))) { zoneMatch = zone.getValue(); break; }
        }
        String typeMatch = lower.contains("blocked road") || lower.contains("blocked roads") ? "BLOCKED_ROAD" : null;
        StringBuilder answer = new StringBuilder();
        answer.append(getString(R.string.advisory_data_based)).append("\n\n");
        int count = 0;
        for (ReportListItem item : candidates) {
            if (!"ACTIVE".equals(item.status)) continue;
            if (zoneMatch != null && !zoneMatch.equals(item.zoneName)) continue;
            if (typeMatch != null && !typeMatch.equals(item.incidentType)) continue;
            count++;
            String time = item.createdAt == null ? "time unavailable" : android.text.format.DateUtils.getRelativeTimeSpanString(item.createdAt.toDate().getTime()).toString();
            answer.append("• ").append(item.zoneName).append(" — ").append(item.incidentType.replace('_', ' '))
                .append(", reported ").append(time).append(".\n");
        }
        if (count == 0) answer.append(getString(R.string.advisory_no_data));
        else answer.append("\nA published community report is not a verified road condition.");
        binding.advisoryAnswer.setText(answer.toString());
        InputMethodManager keyboard = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null && binding.questionInput.getWindowToken() != null) keyboard.hideSoftInputFromWindow(binding.questionInput.getWindowToken(), 0);
    }

    private void loadWeather(boolean force) {
        binding.weatherSummary.setText(R.string.weather_loading);
        new com.um.floodwatch.ui.advisory.WeatherRepository(requireContext()).load(force, result -> {
            if (binding == null || !isAdded()) return;
            binding.weatherSummary.setText(result.displayText(requireContext()));
        });
    }

    @Override public void onDestroyView() {
        if (reportListener != null) reportListener.remove();
        if (zoneListener != null) zoneListener.remove();
        binding = null;
        super.onDestroyView();
    }
}
