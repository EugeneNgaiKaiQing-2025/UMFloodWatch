package com.um.floodwatch.ui.review;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public final class ReviewerRepository {
    private static final int PAGE_SIZE = 20;
    private static final long REVIEW_WINDOW_MS = TimeUnit.HOURS.toMillis(24);
    private static final Pattern TEST_LABEL = Pattern.compile(
        "\\b(staging|synthetic|demo|simulated|test)\\b", Pattern.CASE_INSENSITIVE);
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    static final class Page {
        final List<DocumentSnapshot> pending;
        final DocumentSnapshot cursor;

        Page(List<DocumentSnapshot> pending, DocumentSnapshot cursor) {
            this.pending = pending;
            this.cursor = cursor;
        }
    }

    public Task<Boolean> isReviewer(String uid) {
        return db.collection("reviewer_roles").document(uid).get(Source.SERVER)
            .onSuccessTask(doc -> Tasks.forResult(Boolean.TRUE.equals(doc.getBoolean("enabled"))));
    }

    Task<List<DocumentSnapshot>> published() {
        return db.collection("public_reports").whereEqualTo("publicationStatus", "PUBLISHED")
            .orderBy("publishedAt", Query.Direction.DESCENDING).limit(100)
            .get(Source.SERVER).onSuccessTask(snapshot -> Tasks.forResult(snapshot.getDocuments()));
    }

    Task<Void> withdraw(String uid, String id, String reason) {
        DocumentReference projection = db.collection("public_reports").document(id);
        DocumentReference audit = db.collection("report_withdrawals").document(id);
        DocumentReference alert = db.collection("alerts").document("report_" + id);
        return db.runTransaction(transaction -> {
            if (!"PUBLISHED".equals(transaction.get(projection).getString("publicationStatus"))) {
                throw new FirebaseFirestoreException("Report is no longer public.",
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            DocumentSnapshot associatedAlert = transaction.get(alert);
            Map<String, Object> record = new HashMap<>();
            record.put("reportId", id);
            record.put("reviewerUid", uid);
            record.put("reason", reason);
            record.put("withdrawnAt", FieldValue.serverTimestamp());
            transaction.set(audit, record);
            transaction.update(projection, "publicationStatus", "WITHDRAWN");
            if (associatedAlert.exists() && Boolean.TRUE.equals(associatedAlert.getBoolean("isActive"))) {
                transaction.update(alert, "isActive", false);
            }
            return null;
        });
    }

    Task<Page> pending(String uid, DocumentSnapshot cursor) {
        Timestamp oldest = new Timestamp(new Date(System.currentTimeMillis() - REVIEW_WINDOW_MS));
        Query query = db.collection("flood_reports").whereGreaterThan("createdAt", oldest)
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(PAGE_SIZE);
        if (cursor != null) query = query.startAfter(cursor);
        return query.get(Source.SERVER).onSuccessTask(response -> {
            List<DocumentSnapshot> reports = response.getDocuments();
            List<DocumentSnapshot> candidates = new ArrayList<>();
            List<Task<DocumentSnapshot>> decisions = new ArrayList<>();
            for (DocumentSnapshot report : reports) {
                if (!eligible(report, uid)) continue;
                candidates.add(report);
                decisions.add(decision(report.getId()).get(Source.SERVER));
            }
            DocumentSnapshot next = reports.size() == PAGE_SIZE ? reports.get(PAGE_SIZE - 1) : null;
            return Tasks.whenAllSuccess(decisions).onSuccessTask(results -> {
                List<DocumentSnapshot> open = new ArrayList<>();
                for (int i = 0; i < results.size(); i++) {
                    if (!((DocumentSnapshot) results.get(i)).exists()) open.add(candidates.get(i));
                }
                return Tasks.forResult(new Page(open, next));
            });
        });
    }

    Task<Void> decide(String uid, String id, boolean approved, String reason, String source) {
        DocumentReference report = db.collection("flood_reports").document(id);
        DocumentReference audit = decision(id);
        return db.runTransaction(transaction -> {
            DocumentSnapshot current = transaction.get(report);
            if (transaction.get(audit).exists() || !eligible(current, uid)) {
                throw new FirebaseFirestoreException("Report is no longer pending.",
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            boolean demo = isDemo(current);
            Map<String, Object> record = new HashMap<>();
            record.put("reportId", id);
            record.put("reviewerUid", uid);
            record.put("decision", approved ? "APPROVED" : "REJECTED");
            record.put("reason", reason);
            record.put("sourceUrl", approved && !demo ? source : "");
            record.put("reviewedAt", FieldValue.serverTimestamp());
            transaction.set(audit, record);
            if (approved) {
                Map<String, Object> projection = new HashMap<>();
                for (String field : new String[]{"zoneId", "incidentType", "reportedSeverity", "createdAt"}) {
                    projection.put(field, current.get(field));
                }
                projection.put("status", demo ? "EXPIRED" : "ACTIVE");
                projection.put("publicationStatus", "PUBLISHED");
                projection.put("publicationMode", demo ? "SYNTHETIC_DEMO" : "MANUAL_REVIEW");
                projection.put("communityStatus", demo ? "EXPIRED" : "UNVERIFIED");
                if (demo) {
                    projection.put("isSyntheticDemo", true);
                    projection.put("syntheticLabel", "TEST ONLY – Simulated incident (DEMO)");
                }
                projection.put("confirmCount", 0);
                projection.put("clearedCount", 0);
                projection.put("publishedAt", FieldValue.serverTimestamp());
                transaction.set(db.collection("public_reports").document(id), projection);
            }
            return null;
        });
    }

    private DocumentReference decision(String id) {
        return db.collection("report_publication_reviews").document(id);
    }

    static boolean isDemo(DocumentSnapshot report) {
        return Boolean.TRUE.equals(report.getBoolean("isSyntheticDemo"));
    }

    private boolean eligible(DocumentSnapshot doc, String uid) {
        if (!doc.exists() || !"ACTIVE".equals(doc.getString("status"))
                || uid.equals(doc.getString("userId"))) return false;
        Timestamp created = doc.getTimestamp("createdAt");
        String description = doc.getString("description");
        if (created == null || description == null || (!isDemo(doc) && TEST_LABEL.matcher(description).find())) return false;
        long age = System.currentTimeMillis() - created.toDate().getTime();
        return age >= 0 && age < REVIEW_WINDOW_MS;
    }
}
