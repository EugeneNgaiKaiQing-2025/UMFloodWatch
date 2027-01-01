package com.um.floodwatch.ui.report;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.um.floodwatch.R;
import com.um.floodwatch.auth.AccountClassification;
import com.um.floodwatch.ui.advisory.LocalAssessmentClient;
import com.um.floodwatch.databinding.FragmentReportIncidentBinding;
import com.um.floodwatch.model.CampusZone;
import com.um.floodwatch.ui.navigation.NavigationHost;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ReportIncidentFragment extends Fragment {
    private static final String STATE_ZONE = "draft_zone";
    private static final String STATE_TYPE = "draft_type";
    private static final String STATE_SEVERITY = "draft_severity";
    private static final String STATE_DESCRIPTION = "draft_description";
    private static final String STATE_DEMO = "draft_demo";
    private static final String STATE_WATER = "draft_water";
    private static final String STATE_PHOTO = "draft_photo";
    private static final String STATE_REPORT_ID = "draft_report_id";
    private FragmentReportIncidentBinding binding;
    private final ReportRepository repository = new ReportRepository();
    private LocalPhotoStorage photoStorage;
    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private ListenerRegistration zoneListener;
    private final List<CampusZone> zones = new ArrayList<>();
    private final Map<String, CampusZone> zonesByLabel = new HashMap<>();
    private final Map<String, String> zoneIdsByLabel = new HashMap<>();
    private String selectedZoneId;
    private Uri selectedPhoto;
    private File cameraFile;
    private boolean submitting;
    private String visitorDemoUid;
    private String pendingReportId;
    private GeoPoint currentLocation;
    private long currentLocationCapturedAtMs;
    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> locationPermissionLauncher;

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
        binding = FragmentReportIncidentBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        galleryLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) setPhoto(uri);
        });
        cameraLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
            if (saved && cameraFile != null) setPhoto(Uri.fromFile(cameraFile));
            else if (cameraFile != null) cameraFile.delete();
        });
        locationPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (granted) readCurrentLocation();
            else if (binding != null) binding.locationSummary.setText(R.string.report_location_permission_needed);
        });
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        photoStorage = new LocalPhotoStorage(requireContext());
        setupDropdowns();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        updateEligibility(user);
        binding.galleryButton.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        binding.cameraButton.setOnClickListener(v -> capturePhoto());
        binding.removePhoto.setOnClickListener(v -> clearPhoto());
        binding.useLocation.setOnClickListener(v -> requestLocation());
        binding.zoneInput.setOnItemClickListener((parent, child, position, id) -> {
            CampusZone zone = selectedZone();
            if (zone != null) {
                selectedZoneId = zoneIdsByLabel.get(binding.zoneInput.getText().toString());
                binding.locationSummary.setText(R.string.report_location_zone_selected);
            }
        });
        binding.typeInput.setOnItemClickListener((parent, child, position, id) -> {
            binding.waterLevelLayout.setVisibility("FLOOD".equals(binding.typeInput.getText().toString()) ? View.VISIBLE : View.GONE);
            if (binding.waterLevelLayout.getVisibility() == View.GONE) binding.waterLevelInput.setText("");
        });
        binding.submitReport.setOnClickListener(v -> submit());
        if (state != null) {
            selectedZoneId = state.getString(STATE_ZONE);
            binding.typeInput.setText(state.getString(STATE_TYPE, "FLOOD"), false);
            binding.severityInput.setText(state.getString(STATE_SEVERITY, "MEDIUM"), false);
            pendingReportId = state.getString(STATE_REPORT_ID);
            binding.descriptionInput.setText(state.getString(STATE_DESCRIPTION, ""));
            binding.demoReport.setChecked(LocalAssessmentClient.sharedEnabled() && state.getBoolean(STATE_DEMO));
            binding.waterLevelInput.setText(state.getString(STATE_WATER, ""));
            String photo = state.getString(STATE_PHOTO);
            if (photo != null) setPhoto(Uri.parse(photo));
        }
        loadZones();
    }

    private void setupDropdowns() {
        binding.typeInput.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, new String[]{"FLOOD", "BLOCKED_ROAD", "FALLEN_TREE"}));
        binding.severityInput.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, new String[]{"LOW", "MEDIUM", "HIGH"}));
        binding.typeInput.setText(getString(R.string.report_default_incident_type), false);
        binding.severityInput.setText(getString(R.string.report_default_severity), false);
        binding.waterLevelLayout.setVisibility(View.VISIBLE);
    }

    private void updateEligibility(FirebaseUser user) {
        visitorDemoUid = null;
        binding.demoReport.setVisibility(View.GONE);
        binding.demoReport.setEnabled(!submitting);
        if (user == null || user.isAnonymous()) {
            binding.eligibilityMessage.setText(R.string.report_not_signed_in);
            binding.submitReport.setEnabled(false);
        } else if (!user.isEmailVerified()) {
            binding.eligibilityMessage.setText(R.string.report_email_unverified);
            binding.submitReport.setEnabled(false);
        } else if (!LocalAssessmentClient.sharedEnabled() && !isUm(user)) {
            binding.eligibilityMessage.setText(R.string.report_um_member_required);
            binding.submitReport.setEnabled(false);
        } else {
            binding.eligibilityMessage.setText(R.string.report_privacy_note);
            binding.submitReport.setEnabled(!submitting);
            if (LocalAssessmentClient.sharedEnabled() && isUm(user)) {
                binding.demoReport.setVisibility(View.VISIBLE);
            } else if (LocalAssessmentClient.sharedEnabled()) {
                FragmentReportIncidentBinding view = binding;
                String uid = user.getUid();
                repository.hasVisitorDemoGrant(uid).addOnSuccessListener(allowed -> {
                    FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
                    if (!allowed || binding != view || current == null || !uid.equals(current.getUid())) return;
                    visitorDemoUid = uid;
                    view.demoReport.setVisibility(View.VISIBLE);
                    view.demoReport.setEnabled(!submitting);
                    view.eligibilityMessage.setText(R.string.report_visitor_demo_granted);
                });
            }
        }
    }

    private boolean isUm(FirebaseUser user) {
        return AccountClassification.hasVerifiedUmIdentity(user.getEmail(), user.isEmailVerified(), user.isAnonymous());
    }

    private void loadZones() {
        binding.eligibilityMessage.setText(R.string.report_zone_loading);
        zoneListener = repository.listenZones((snapshot, error) -> {
            if (!isAdded() || binding == null) return;
            if (error != null || snapshot == null) {
                binding.eligibilityMessage.setText(R.string.report_zone_unavailable);
                return;
            }
            zones.clear();
            zonesByLabel.clear();
            zoneIdsByLabel.clear();
            List<String> labels = new ArrayList<>();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                CampusZone zone = document.toObject(CampusZone.class);
                if (zone == null || zone.name == null || zone.location == null) continue;
                String label = zone.name + " · " + document.getId();
                zones.add(zone);
                zonesByLabel.put(label, zone);
                zoneIdsByLabel.put(label, document.getId());
                labels.add(label);
                if (document.getId().equals(selectedZoneId)) binding.zoneInput.setText(label, false);
            }
            binding.zoneInput.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, labels));
            if (labels.isEmpty()) binding.eligibilityMessage.setText(R.string.report_zone_unavailable);
            else updateEligibility(FirebaseAuth.getInstance().getCurrentUser());
        });
    }

    private CampusZone selectedZone() {
        return zonesByLabel.get(binding.zoneInput.getText().toString());
    }

    private void requestLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            readCurrentLocation();
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void readCurrentLocation() {
        try {
            LocationManager manager = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
            Location latest = null;
            if (manager != null) {
                for (String provider : manager.getProviders(true)) {
                    Location candidate = manager.getLastKnownLocation(provider);
                    if (candidate != null && (latest == null || candidate.getTime() > latest.getTime())) latest = candidate;
                }
            }
            long ageMs = latest == null ? Long.MAX_VALUE : System.currentTimeMillis() - latest.getTime();
            if (latest == null || ageMs < 0 || ageMs > 10L * 60L * 1000L || latest.getAccuracy() > 500f) {
                currentLocation = null;
                binding.locationSummary.setText(R.string.report_gps_stale);
                return;
            }
            currentLocation = new GeoPoint(latest.getLatitude(), latest.getLongitude());
            binding.locationSummary.setText(getString(R.string.report_gps_captured, latest.getLatitude(), latest.getLongitude()));
        } catch (SecurityException error) {
            currentLocation = null;
            binding.locationSummary.setText(R.string.report_location_permission_needed);
        }
    }

    private GeoPoint chooseReportLocation(CampusZone zone) {
        boolean freshLocation = currentLocation != null
            && System.currentTimeMillis() - currentLocationCapturedAtMs <= 10L * 60L * 1000L;
        if (!freshLocation) return zone.location;
        float[] distance = new float[1];
        Location.distanceBetween(currentLocation.getLatitude(), currentLocation.getLongitude(),
            zone.location.getLatitude(), zone.location.getLongitude(), distance);
        if (distance[0] <= 10000f) return currentLocation;
        binding.locationSummary.setText(R.string.report_gps_outside_zone);
        return zone.location;
    }
    private void capturePhoto() {
        try {
            cameraFile = photoStorage.createCameraFile();
            Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".files", cameraFile);
            cameraLauncher.launch(uri);
        } catch (IOException | IllegalArgumentException error) {
            binding.submissionMessage.setText(R.string.report_photo_failed);
        }
    }

    private void setPhoto(Uri uri) {
        selectedPhoto = uri;
        binding.photoPreview.setImageURI(uri);
        binding.photoPreview.setVisibility(View.VISIBLE);
        binding.removePhoto.setVisibility(View.VISIBLE);
        binding.photoStatus.setText(R.string.report_photo_preview);
    }

    private void clearPhoto() {
        selectedPhoto = null;
        if (cameraFile != null && cameraFile.exists()) cameraFile.delete();
        binding.photoPreview.setImageDrawable(null);
        binding.photoPreview.setVisibility(View.GONE);
        binding.removePhoto.setVisibility(View.GONE);
        binding.photoStatus.setText("");
    }

    private void submit() {
        if (submitting) { binding.submissionMessage.setText(R.string.report_duplicate_in_progress); return; }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !ReportPolicy.canSubmit(true, user.isAnonymous(), user.isEmailVerified())
                || (!LocalAssessmentClient.sharedEnabled() && !isUm(user))) {
            updateEligibility(user);
            return;
        }
        CampusZone zone = selectedZone();
        if (zone == null) {
            binding.submissionMessage.setText(R.string.report_validation_required);
            return;
        }
        String type = binding.typeInput.getText().toString();
        String severity = binding.severityInput.getText().toString();
        String description = binding.descriptionInput.getText() == null ? "" : binding.descriptionInput.getText().toString();
        boolean visitorDemo = user.getUid().equals(visitorDemoUid);
        boolean demo = LocalAssessmentClient.sharedEnabled() && (isUm(user) || visitorDemo)
            && binding.demoReport.isChecked();
        String waterText = binding.waterLevelInput.getText() == null ? "" : binding.waterLevelInput.getText().toString().trim();
        String error = ReportPolicy.validate(selectedZoneId, type, severity, description, waterText, selectedPhoto != null);
        if (error != null) { binding.submissionMessage.setText(error); return; }
        Long waterLevel = "FLOOD".equals(type) && !waterText.isEmpty() ? Long.valueOf(waterText) : null;
        String uid = user.getUid();
        String zoneId = selectedZoneId;
        final GeoPoint location = chooseReportLocation(zone);
        Uri image = selectedPhoto;
        submitting = true;
        setLoading(true);
        if (demo && visitorDemo) {
            repository.nextVisitorDemoSlot(uid).addOnCompleteListener(task -> {
                if (binding == null) return;
                if (task.isSuccessful() && task.getResult() != null) {
                    pendingReportId = task.getResult();
                    storeAndSubmit(user, uid, zoneId, type, severity, description, waterLevel, location, image, true);
                    return;
                }
                submitting = false;
                setLoading(false);
                binding.submissionMessage.setText(task.isSuccessful()
                    ? R.string.report_visitor_demo_limit : R.string.report_submission_failed);
            });
            return;
        }
        if (pendingReportId != null && pendingReportId.startsWith("vd-")) pendingReportId = null;
        repository.findRecentMine(uid).addOnSuccessListener(snapshot -> {
            long cutoff = System.currentTimeMillis() - 5L * 60L * 1000L;
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                com.google.firebase.Timestamp created = document.getTimestamp("createdAt");
                if (!document.getId().equals(pendingReportId) && zoneId.equals(document.getString("zoneId"))
                    && type.equals(document.getString("incidentType")) && "ACTIVE".equals(document.getString("status"))
                    && demo == Boolean.TRUE.equals(document.getBoolean("isSyntheticDemo"))
                    && created != null && created.toDate().getTime() >= cutoff) {
                    submitting = false;
                    setLoading(false);
                    binding.submissionMessage.setText(R.string.report_possible_duplicate);
                    return;
                }
            }
            storeAndSubmit(user, uid, zoneId, type, severity, description, waterLevel, location, image, demo);
        }).addOnFailureListener(failure -> {
            submitting = false;
            setLoading(false);
            binding.submissionMessage.setText(R.string.report_submission_failed);
        });
    }

    private void storeAndSubmit(FirebaseUser user, String uid, String zoneId, String type,
                                String severity, String description, Long waterLevel,
                                GeoPoint location, Uri image, boolean demo) {
        if (pendingReportId == null) pendingReportId = repository.newReportId();
        String reportId = pendingReportId;
        imageExecutor.execute(() -> {
            try {
                String photoPath = photoStorage.store(image, uid, reportId);
                if (!isAdded()) { photoStorage.delete(uid, reportId); return; }
                requireActivity().runOnUiThread(() -> repository.submit(reportId, uid, zoneId, type, description,
                    location, photoPath, severity, waterLevel, demo).addOnSuccessListener(id -> {
                        if (binding == null) return;
                        submitting = false;
                        setLoading(false);
                        pendingReportId = null;
                        binding.submissionMessage.setText(getString(R.string.report_submission_success, id));
                        new LocalAssessmentClient().assess(user, id, photoStorage.fileFor(uid, id), outcome -> {
                            if (binding != null) binding.submissionMessage.setText(getString(R.string.report_submission_assessment_format, getString(R.string.report_submission_success, id), outcome.summary));
                        });
                        clearPhoto();
                        binding.descriptionInput.setText("");
                        binding.demoReport.setChecked(false);
                        binding.waterLevelInput.setText("");
                        ((NavigationHost) requireActivity()).openDestination(WorkspaceDestination.REPORTS);
                    }).addOnFailureListener(failure -> {
                        submitting = false;
                        setLoading(false);
                        photoStorage.delete(uid, reportId);
                        binding.submissionMessage.setText(R.string.report_submission_failed);
                    }));
            } catch (IOException | RuntimeException failure) {
                if (isAdded()) requireActivity().runOnUiThread(() -> {
                    submitting = false;
                    setLoading(false);
                    binding.submissionMessage.setText(R.string.report_photo_failed);
                });
            }
        });
    }
    private void setLoading(boolean loading) {
        if (binding == null) return;
        binding.submissionProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.submitReport.setEnabled(!loading);
        binding.cameraButton.setEnabled(!loading);
        binding.galleryButton.setEnabled(!loading);
        binding.demoReport.setEnabled(!loading);
    }

    @Override public void onSaveInstanceState(@NonNull Bundle state) {
        if (binding != null) {
            CampusZone zone = selectedZone();
            state.putString(STATE_ZONE, selectedZoneId);
            state.putString(STATE_TYPE, binding.typeInput.getText().toString());
            state.putString(STATE_SEVERITY, binding.severityInput.getText().toString());
            state.putString(STATE_DESCRIPTION, binding.descriptionInput.getText() == null ? "" : binding.descriptionInput.getText().toString());
            state.putBoolean(STATE_DEMO, binding.demoReport.isChecked());
            state.putString(STATE_WATER, binding.waterLevelInput.getText() == null ? "" : binding.waterLevelInput.getText().toString());
            if (selectedPhoto != null) state.putString(STATE_PHOTO, selectedPhoto.toString());
            if (pendingReportId != null) state.putString(STATE_REPORT_ID, pendingReportId);
        }
        super.onSaveInstanceState(state);
    }

    @Override public void onDestroyView() {
        visitorDemoUid = null;
        if (zoneListener != null) zoneListener.remove();
        binding = null;
        super.onDestroyView();
    }

    @Override public void onDestroy() {
        imageExecutor.shutdown();
        super.onDestroy();
    }
}
