package com.um.floodwatch.ui.alerts;

import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

public final class AlertRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    public ListenerRegistration listenActive(EventListener<QuerySnapshot> listener) {
        return db.collection("alerts").whereEqualTo("isActive", true).limit(100).addSnapshotListener(listener);
    }
    public ListenerRegistration listenZones(EventListener<QuerySnapshot> listener) {
        return db.collection("campus_zones").limit(200).addSnapshotListener(listener);
    }
    public ListenerRegistration listenPublicReports(EventListener<QuerySnapshot> listener) {
        return db.collection("public_reports").whereEqualTo("publicationStatus", "PUBLISHED").limit(100).addSnapshotListener(listener);
    }
}
