package com.um.floodwatch.ui.report;

import android.os.Handler;
import android.os.Looper;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import java.util.concurrent.TimeUnit;

public final class PublicReportVisibility {
    private static final long LIFETIME_MS = TimeUnit.DAYS.toMillis(3);

    private PublicReportVisibility() {}

    public static boolean isVisible(DocumentSnapshot report) {
        return deadline(report) > System.currentTimeMillis();
    }

    private static long deadline(DocumentSnapshot report) {
        if (!"ACTIVE".equals(report.getString("status"))
                || Boolean.TRUE.equals(report.getBoolean("isSyntheticDemo"))) return 0;
        Timestamp published = report.getTimestamp("publishedAt");
        if (published == null) published = report.getTimestamp("createdAt");
        return published == null ? 0 : published.toDate().getTime() + LIFETIME_MS;
    }

    public static ListenerRegistration listen(FirebaseFirestore db, EventListener<QuerySnapshot> listener) {
        Query query = db.collection("public_reports").whereEqualTo("publicationStatus", "PUBLISHED")
            .orderBy("publishedAt", Query.Direction.DESCENDING).limit(100);
        Handler handler = new Handler(Looper.getMainLooper());
        final class Expiry implements Runnable {
            QuerySnapshot snapshot;
            long next = Long.MAX_VALUE;

            @Override public void run() {
                if (snapshot == null) return;
                if (System.currentTimeMillis() >= next) refresh();
                else schedule();
            }

            void refresh() {
                listener.onEvent(snapshot, null);
                long now = System.currentTimeMillis();
                next = Long.MAX_VALUE;
                for (DocumentSnapshot report : snapshot.getDocuments()) {
                    long deadline = deadline(report);
                    if (deadline > now) next = Math.min(next, deadline);
                }
                schedule();
            }

            void schedule() {
                if (next != Long.MAX_VALUE) {
                    handler.postDelayed(this, Math.max(1, Math.min(next - System.currentTimeMillis(), 15000)));
                }
            }
        }
        Expiry expiry = new Expiry();
        ListenerRegistration registration = query.addSnapshotListener(
            com.google.firebase.firestore.MetadataChanges.INCLUDE, (snapshot, error) -> {
                handler.removeCallbacks(expiry);
                expiry.snapshot = snapshot;
                if (error != null || snapshot == null) listener.onEvent(snapshot, error);
                else expiry.refresh();
            });
        return () -> {
            registration.remove();
            handler.removeCallbacks(expiry);
            expiry.snapshot = null;
        };
    }
}
