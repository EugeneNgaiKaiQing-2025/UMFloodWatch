package com.um.floodwatch.ui.report;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;
import com.um.floodwatch.model.Vote;
import java.util.HashMap;
import java.util.Map;

public final class ReportRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public ListenerRegistration listenPublic(EventListener<QuerySnapshot> listener) {
        return db.collection("public_reports").whereEqualTo("publicationStatus", "PUBLISHED")
            .limit(100).addSnapshotListener(listener);
    }

    public com.google.android.gms.tasks.Task<QuerySnapshot> findRecentMine(String uid) {
        return db.collection("flood_reports").whereEqualTo("userId", uid).limit(100).get();
    }

    public ListenerRegistration listenMine(String uid, EventListener<QuerySnapshot> listener) {
        return db.collection("flood_reports").whereEqualTo("userId", uid)
            .limit(100).addSnapshotListener(listener);
    }

    public ListenerRegistration listenZones(EventListener<QuerySnapshot> listener) {
        return db.collection("campus_zones").limit(200).addSnapshotListener(listener);
    }

    public String newReportId() { return db.collection("flood_reports").document().getId(); }

    public Task<Boolean> hasVisitorDemoGrant(String uid) {
        return db.collection("visitor_demo_uploaders").document(uid).get(Source.SERVER)
            .onSuccessTask(grant -> {
                Timestamp expires = grant.getTimestamp("expiresAt");
                return Tasks.forResult(expires != null && expires.toDate().getTime() > System.currentTimeMillis());
            });
    }

    public Task<String> nextVisitorDemoSlot(String uid) {
        String prefix = "vd-" + uid + "-";
        Task<DocumentSnapshot> first = db.collection("flood_reports").document(prefix + "1").get(Source.SERVER);
        Task<DocumentSnapshot> second = db.collection("flood_reports").document(prefix + "2").get(Source.SERVER);
        return Tasks.whenAll(first, second).onSuccessTask(unused -> {
            if (!first.getResult().exists()) return Tasks.forResult(first.getResult().getId());
            return Tasks.forResult(second.getResult().exists() ? null : second.getResult().getId());
        });
    }

    public Task<String> submit(String reportId, String uid, String zoneId, String incidentType, String description,
                               com.google.firebase.firestore.GeoPoint location, String photoPath,
                               String severity, Long waterLevelCm, boolean demo) {
        DocumentReference report = db.collection("flood_reports").document(reportId);
        Map<String, Object> fields = new HashMap<>();
        fields.put("userId", uid);
        fields.put("zoneId", zoneId);
        fields.put("incidentType", incidentType);
        fields.put("description", description.trim());
        if (demo) fields.put("isSyntheticDemo", true);
        fields.put("location", location);
        fields.put("photoPath", photoPath);
        fields.put("reportedSeverity", severity);
        fields.put("estimatedWaterLevelCm", waterLevelCm);
        fields.put("aiSeverity", null);
        fields.put("aiSummary", null);
        fields.put("verificationStatus", "PENDING");
        fields.put("status", "ACTIVE");
        fields.put("createdAt", FieldValue.serverTimestamp());
        fields.put("updatedAt", FieldValue.serverTimestamp());
        TaskCompletionSource<String> result = new TaskCompletionSource<>();
        report.set(fields).addOnSuccessListener(unused -> result.setResult(report.getId()))
            .addOnFailureListener(result::setException);
        return result.getTask();
    }

    public Task<Void> vote(String reportId, String uid, String voteType) {
        if (!"CONFIRM".equals(voteType) && !"CLEARED".equals(voteType)) {
            throw new IllegalArgumentException("Unsupported vote type");
        }
        Map<String, Object> fields = new HashMap<>();
        fields.put("voteType", voteType);
        fields.put("createdAt", FieldValue.serverTimestamp());
        return db.collection("flood_reports").document(reportId).collection("votes")
            .document(uid).set(fields);
    }

    public Task<Vote> loadOwnVote(String reportId, String uid) {
        TaskCompletionSource<Vote> result = new TaskCompletionSource<>();
        db.collection("flood_reports").document(reportId).collection("votes").document(uid)
            .get(Source.SERVER).addOnSuccessListener(snapshot -> {
                Vote vote = snapshot.exists() ? snapshot.toObject(Vote.class) : null;
                result.setResult(vote);
            }).addOnFailureListener(result::setException);
        return result.getTask();
    }

    public Task<DocumentSnapshot> loadOwnReport(String reportId) {
        return db.collection("flood_reports").document(reportId).get(Source.SERVER);
    }
}
