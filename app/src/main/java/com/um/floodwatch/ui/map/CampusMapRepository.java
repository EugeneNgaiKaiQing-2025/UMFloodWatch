package com.um.floodwatch.ui.map;

import android.content.Context;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.QuerySnapshot;
import com.um.floodwatch.model.CampusZone;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class CampusMapRepository {
    private final Context appContext;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public CampusMapRepository(Context context) {
        appContext = context.getApplicationContext();
    }

    public List<CampusMapEntry> loadBundledEntries() throws IOException, JSONException {
        String json;
        try (InputStream in = appContext.getAssets().open("um_campus_zones_review.json");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) > 0) out.write(buffer, 0, count);
            json = out.toString("UTF-8");
        }
        JSONObject root = new JSONObject(json);
        JSONArray zones = root.getJSONArray("campusZones");
        JSONArray landmarks = root.getJSONArray("localLandmarks");
        List<CampusMapEntry> entries = new ArrayList<>();
        for (int i = 0; i < zones.length(); i++) entries.add(readZone(zones.getJSONObject(i)));
        for (int i = 0; i < landmarks.length(); i++) {
            JSONObject item = landmarks.getJSONObject(i);
            entries.add(new CampusMapEntry(item.getString("id"), item.getString("name"),
                "LANDMARK", point(item), CampusMapPolicy.UNKNOWN, CampusMapPolicy.UNKNOWN,
                null, null, null, true, true, item.getString("osmType"),
                String.valueOf(item.getLong("osmId"))));
        }
        return Collections.unmodifiableList(entries);
    }

    private CampusMapEntry readZone(JSONObject item) throws JSONException {
        return new CampusMapEntry(item.getString("id"), item.getString("name"),
            item.getString("zoneType"), point(item),
            item.optString("pedestrianStatus", CampusMapPolicy.UNKNOWN),
            item.optString("vehicleStatus", CampusMapPolicy.UNKNOWN),
            item.optBoolean("isFloodProne", false), null, null, true, false,
            item.optString("osmType", ""),
            item.has("osmId") ? String.valueOf(item.getLong("osmId")) : "",
            item.optString("historicalRiskNote", null),
            readStrings(item.optJSONArray("historicalSourceUrls")),
            readStrings(item.optJSONArray("historicalAffectedAreas")));
    }

    private List<String> readStrings(JSONArray values) {
        if (values == null) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (int i = 0; i < values.length(); i++) {
            String value = values.optString(i, "");
            if (!value.trim().isEmpty()) result.add(value);
        }
        return result;
    }

    private com.google.firebase.firestore.GeoPoint point(JSONObject item) throws JSONException {
        return new com.google.firebase.firestore.GeoPoint(
            item.getDouble("latitude"), item.getDouble("longitude"));
    }

    public ListenerRegistration listenZones(EventListener<QuerySnapshot> listener) {
        return db.collection("campus_zones").limit(200)
            .addSnapshotListener(MetadataChanges.INCLUDE, listener);
    }

    public ListenerRegistration listenPublicReports(EventListener<QuerySnapshot> listener) {
        // Rules require publicationStatus=PUBLISHED. Filter ACTIVE locally to keep the query bounded
        // and compatible with the deployed policy without requiring a composite index.
        return db.collection("public_reports")
            .whereEqualTo("publicationStatus", "PUBLISHED")
            .limit(100)
            .addSnapshotListener(MetadataChanges.INCLUDE, listener);
    }

    public ListenerRegistration listenOwnReports(String uid, EventListener<QuerySnapshot> listener) {
        return db.collection("flood_reports").whereEqualTo("userId", uid).limit(100)
            .addSnapshotListener(MetadataChanges.INCLUDE, listener);
    }

    public ListenerRegistration listenProfile(String uid, EventListener<DocumentSnapshot> listener) {
        return db.collection("users").document(uid)
            .addSnapshotListener(MetadataChanges.INCLUDE, listener);
    }

    public Task<Void> updateSubscriptions(String uid, List<String> zoneIds) {
        return db.collection("users").document(uid)
            .update("subscribedZoneIds", new ArrayList<>(zoneIds));
    }

    public FirebaseAuth auth() { return auth; }
    private static CampusZone readCampusZone(DocumentSnapshot doc) {
        CampusZone zone = doc.toObject(CampusZone.class);
        if (zone != null && com.um.floodwatch.BuildConfig.IS_DEVELOPMENT_BUILD
                && "TEST ONLY".equals(doc.getString("testOnlyRoute.label"))
                && "GATE".equals(zone.zoneType) && "UNKNOWN".equals(zone.pedestrianStatus)
                && "UNKNOWN".equals(zone.vehicleStatus) && doc.getTimestamp("testOnlyRoute.expiresAt") != null) {
            zone.pedestrianStatus = doc.getString("testOnlyRoute.walk");
            zone.vehicleStatus = doc.getString("testOnlyRoute.drive");
            zone.updatedAt = doc.getTimestamp("testOnlyRoute.updatedAt");
            zone.expiresAt = doc.getTimestamp("testOnlyRoute.expiresAt");
        }
        return zone;
    }

    public static CampusMapEntry mergeRemote(CampusMapEntry bundled, DocumentSnapshot doc) {
        CampusZone zone = readCampusZone(doc);
        if (zone == null || zone.location == null) return bundled;
        return new CampusMapEntry(doc.getId(), zone.name == null ? bundled.name : zone.name,
            zone.zoneType == null ? bundled.zoneType : zone.zoneType, zone.location,
            zone.pedestrianStatus, zone.vehicleStatus,
            Boolean.TRUE.equals(bundled.isFloodProne) || Boolean.TRUE.equals(zone.isFloodProne),
            zone.updatedAt,
            zone.expiresAt, false, false, bundled.sourceOsmType, bundled.sourceOsmId,
            zone.historicalRiskNote == null ? bundled.historicalRiskNote : zone.historicalRiskNote,
            zone.historicalSourceUrls == null || zone.historicalSourceUrls.isEmpty()
                ? bundled.historicalSourceUrls : zone.historicalSourceUrls,
            zone.historicalAffectedAreas == null || zone.historicalAffectedAreas.isEmpty()
                ? bundled.historicalAffectedAreas : zone.historicalAffectedAreas);
    }

    public static CampusMapEntry fromRemote(DocumentSnapshot doc) {
        CampusZone zone = readCampusZone(doc);
        if (zone == null || zone.location == null || zone.name == null || zone.zoneType == null) return null;
        return new CampusMapEntry(doc.getId(), zone.name, zone.zoneType, zone.location,
            zone.pedestrianStatus, zone.vehicleStatus, zone.isFloodProne, zone.updatedAt,
            zone.expiresAt, false, false, "", "", zone.historicalRiskNote,
            zone.historicalSourceUrls, zone.historicalAffectedAreas);
    }
}
