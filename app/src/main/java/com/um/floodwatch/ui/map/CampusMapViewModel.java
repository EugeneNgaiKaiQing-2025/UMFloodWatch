package com.um.floodwatch.ui.map;

import android.app.Application;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.um.floodwatch.auth.AccountClassification;
import com.um.floodwatch.ui.report.CommunityReportLabels;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONException;

public final class CampusMapViewModel extends AndroidViewModel {
    public static final class State {
        public final List<CampusMapEntry> entries;
        public final List<CampusMapReport> reports;
        public final List<CampusMapReport> ownReports;
        public final List<String> subscriptions;
        public final String savedCommuteMode;
        public final boolean profileLoaded;
        public final boolean profileResolved;
        public final boolean registeredAccount;
        public final boolean busy;
        public final String message;
        public final long lastServerSyncMillis;
        public final boolean showingCachedData;

        State(List<CampusMapEntry> entries, List<CampusMapReport> reports,
              List<CampusMapReport> ownReports, List<String> subscriptions,
              String savedCommuteMode, boolean profileLoaded, boolean profileResolved,
              boolean registeredAccount, boolean busy, String message,
              long lastServerSyncMillis, boolean showingCachedData) {
            this.entries = entries;
            this.reports = reports;
            this.ownReports = ownReports;
            this.subscriptions = subscriptions;
            this.savedCommuteMode = savedCommuteMode;
            this.profileLoaded = profileLoaded;
            this.profileResolved = profileResolved;
            this.registeredAccount = registeredAccount;
            this.busy = busy;
            this.message = message;
            this.lastServerSyncMillis = lastServerSyncMillis;
            this.showingCachedData = showingCachedData;
        }
    }

    private final CampusMapRepository repository;
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private final Map<String, CampusMapEntry> entries = new LinkedHashMap<>();
    private final Map<String, CampusMapEntry> bundledEntries = new LinkedHashMap<>();
    private final List<CampusMapReport> reports = new ArrayList<>();
    private final List<CampusMapReport> ownReports = new ArrayList<>();
    private final List<String> subscriptions = new ArrayList<>();
    private final SharedPreferences preferences;
    private ListenerRegistration zonesListener;
    private ListenerRegistration reportsListener;
    private ListenerRegistration ownReportsListener;
    private ListenerRegistration profileListener;
    private FirebaseUser currentUser;
    private String savedCommuteMode = "WALKING";
    private boolean profileLoaded;
    private boolean profileResolved;
    private boolean busy;
    private boolean showingCachedData;
    private String message;
    private long lastServerSyncMillis;
    private final FirebaseAuth.AuthStateListener authListener = auth -> bindUser(auth.getCurrentUser());

    public CampusMapViewModel(@NonNull Application application) {
        super(application);
        repository = new CampusMapRepository(application);
        preferences = application.getSharedPreferences("campus_map_cache", 0);
        lastServerSyncMillis = preferences.getLong("last_server_sync", 0L);
        try {
            for (CampusMapEntry entry : repository.loadBundledEntries()) {
                entries.put(entry.id, entry);
                bundledEntries.put(entry.id, entry);
            }
        } catch (IOException | JSONException error) {
            message = "Campus reference locations could not be loaded.";
        }
        emit();
        repository.auth().addAuthStateListener(authListener);
        bindUser(repository.auth().getCurrentUser());
    }

    public LiveData<State> state() { return state; }

    private void bindUser(FirebaseUser user) {
        currentUser = user;
        remove(profileListener);
        remove(reportsListener);
        remove(ownReportsListener);
        profileListener = null;
        reportsListener = null;
        ownReportsListener = null;
        profileLoaded = false;
        profileResolved = user == null || user.isAnonymous();
        subscriptions.clear();
        savedCommuteMode = "WALKING";
        reports.clear();
        ownReports.clear();
        if (user == null) {
            remove(zonesListener);
            zonesListener = null;
            emit();
            return;
        }
        if (zonesListener == null) {
            zonesListener = repository.listenZones((snapshot, error) -> {
                if (error != null) { handleReadError(error, "Campus zones"); return; }
                if (snapshot == null) return;
                for (DocumentChange change : snapshot.getDocumentChanges()) {
                    DocumentSnapshot document = change.getDocument();
                    CampusMapEntry remote = change.getType() == DocumentChange.Type.REMOVED
                        ? null : bundledEntries.containsKey(document.getId())
                            ? CampusMapRepository.mergeRemote(bundledEntries.get(document.getId()), document)
                            : CampusMapRepository.fromRemote(document);
                    if (remote != null) entries.put(remote.id, remote);
                    else restoreBundledEntry(document.getId());
                }
                noteSnapshot(snapshot.getMetadata().isFromCache());
                message = null;
                emit();
            });
        }
        // Published projections are readable by signed-in guests under the deployed rules.
        reportsListener = repository.listenPublicReports((snapshot, error) -> {
            if (error != null) { handleReadError(error, "Published reports"); return; }
            if (snapshot == null) return;
            reports.clear();
            for (DocumentSnapshot document : snapshot.getDocuments()) {
                if ("ACTIVE".equals(document.getString("status"))
                        && !Boolean.TRUE.equals(document.getBoolean("isSyntheticDemo"))) {
                    reports.add(toReport(document, false));
                }
            }
            noteSnapshot(snapshot.getMetadata().isFromCache());
            emit();
        });
        if (!user.isAnonymous()) {
            profileListener = repository.listenProfile(user.getUid(), (document, error) -> {
                if (error != null) {
                    profileResolved = true;
                    handleReadError(error, "Profile preferences");
                    return;
                }
                profileResolved = true;
                if (document == null || !document.exists()) {
                    profileLoaded = false;
                    emit();
                    return;
                }
                profileLoaded = true;
                String mode = document.getString("commuteMode");
                if (mode != null) savedCommuteMode = mode;
                subscriptions.clear();
                List<?> values = document.get("subscribedZoneIds") instanceof List
                    ? (List<?>) document.get("subscribedZoneIds") : Collections.emptyList();
                for (Object value : values) if (value instanceof String) subscriptions.add((String) value);
                noteSnapshot(document.getMetadata().isFromCache());
                message = null;
                emit();
            });
            if (AccountClassification.hasVerifiedUmIdentity(user.getEmail(), user.isEmailVerified(), user.isAnonymous())) {
                ownReportsListener = repository.listenOwnReports(user.getUid(), (snapshot, error) -> {
                    if (error != null) { handleReadError(error, "Your reports"); return; }
                    if (snapshot == null) return;
                    ownReports.clear();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        if ("ACTIVE".equals(document.getString("status"))
                                && !Boolean.TRUE.equals(document.getBoolean("isSyntheticDemo"))) {
                            ownReports.add(toReport(document, true));
                        }
                    }
                    noteSnapshot(snapshot.getMetadata().isFromCache());
                    emit();
                });
            }
        }
        emit();
    }

    private void restoreBundledEntry(String id) {
        CampusMapEntry bundled = bundledEntries.get(id);
        if (bundled == null) entries.remove(id);
        else entries.put(id, bundled);
    }
    private CampusMapReport toReport(DocumentSnapshot document, boolean privateToOwner) {
        Map<?, ?> assessment = document.get("aiAssessment") instanceof Map
            ? (Map<?, ?>) document.get("aiAssessment") : Collections.emptyMap();
        Double confidence = document.getDouble("aiConfidence");
        if (confidence == null && assessment.get("confidence") instanceof Number)
            confidence = ((Number) assessment.get("confidence")).doubleValue();
        String syntheticLabel = document.getString("syntheticLabel");
        boolean syntheticDemo = CommunityReportLabels.isSyntheticDemo(document.getBoolean("isSyntheticDemo"),
            syntheticLabel, document.getString("publicationMode"), document.getString("title"));
        return new CampusMapReport(document.getId(), document.getString("zoneId"),
            document.getString("incidentType"), document.getString("reportedSeverity"),
            document.getString("verificationStatus"), document.getString("status"),
            document.getTimestamp("createdAt"), privateToOwner, document.getString("communityStatus"),
            syntheticDemo, syntheticDemo ? CommunityReportLabels.syntheticLabel(syntheticLabel) : syntheticLabel,
            document.getString("aiAssessmentStatus") == null
                ? (String) assessment.get("status") : document.getString("aiAssessmentStatus"),
            document.getString("aiModelLabel") == null ? (String) assessment.get("modelLabel") : document.getString("aiModelLabel"),
            confidence,
            document.getString("aiModelVersion") == null ? (String) assessment.get("modelVersion") : document.getString("aiModelVersion"),
            document.getString("aiAssessmentSummary") == null ? document.getString("aiSummary") : document.getString("aiAssessmentSummary"));
    }

    private void noteSnapshot(boolean fromCache) {
        showingCachedData = fromCache;
        if (!fromCache) {
            lastServerSyncMillis = System.currentTimeMillis();
            preferences.edit().putLong("last_server_sync", lastServerSyncMillis).apply();
        }
    }

    private void handleReadError(FirebaseFirestoreException error, String source) {
        if (error.getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            message = source + " are not available for this account.";
        } else if (error.getCode() == FirebaseFirestoreException.Code.UNAVAILABLE
                || error.getCode() == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED) {
            showingCachedData = true;
            message = "Offline. Showing saved campus references and any cached data.";
        } else {
            message = "Some live campus data could not be refreshed.";
        }
        emit();
    }

    public void toggleSubscription(String zoneId, boolean subscribe) {
        if (currentUser == null || currentUser.isAnonymous()) {
            message = "Sign in with an email account to manage campus subscriptions.";
            emit();
            return;
        }
        CampusMapEntry entry = entries.get(zoneId);
        if (entry == null || entry.localOnly || !profileLoaded) {
            message = "This zone is not yet available in the shared campus database.";
            emit();
            return;
        }
        if (subscribe && subscriptions.size() >= 5 && !subscriptions.contains(zoneId)) {
            message = "You can subscribe to up to five campus zones.";
            emit();
            return;
        }
        List<String> updated = new ArrayList<>(subscriptions);
        if (subscribe && !updated.contains(zoneId)) updated.add(zoneId);
        if (!subscribe) updated.remove(zoneId);
        busy = true;
        message = null;
        emit();
        repository.updateSubscriptions(currentUser.getUid(), updated).addOnCompleteListener(task -> {
            busy = false;
            if (task.isSuccessful()) message = subscribe ? "Campus zone subscribed." : "Subscription removed.";
            else if (task.getException() instanceof FirebaseFirestoreException
                    && ((FirebaseFirestoreException) task.getException()).getCode()
                    == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                message = "Subscription could not be saved. Sign in and check that this zone is shared.";
            } else message = "Subscription could not be saved. Check your connection and try again.";
            emit();
        });
    }

    public void clearMessage() { message = null; emit(); }

    private void emit() {
        state.setValue(new State(new ArrayList<>(entries.values()), new ArrayList<>(reports),
            new ArrayList<>(ownReports), new ArrayList<>(subscriptions), savedCommuteMode,
            profileLoaded, profileResolved, currentUser != null && !currentUser.isAnonymous(),
            busy, message, lastServerSyncMillis, showingCachedData));
    }

    private static void remove(ListenerRegistration registration) {
        if (registration != null) registration.remove();
    }

    @Override protected void onCleared() {
        repository.auth().removeAuthStateListener(authListener);
        remove(zonesListener);
        remove(reportsListener);
        remove(ownReportsListener);
        remove(profileListener);
        super.onCleared();
    }
}
