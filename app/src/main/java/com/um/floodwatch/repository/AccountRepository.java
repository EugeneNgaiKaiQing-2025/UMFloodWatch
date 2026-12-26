package com.um.floodwatch.repository;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.*;
import java.util.*;

public final class AccountRepository {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public FirebaseAuth auth() { return auth; }
    public FirebaseUser user() { return auth.getCurrentUser(); }
    public Task<AuthResult> register(String email, String password) {
        return auth.createUserWithEmailAndPassword(email, password);
    }
    public Task<AuthResult> login(String email, String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }
    public Task<AuthResult> guest() { return auth.signInAnonymously(); }
    public Task<Void> reset(String email) { return auth.sendPasswordResetEmail(email); }
    public void logout() { auth.signOut(); }
    private DocumentReference profile(String uid) { return db.collection("users").document(uid); }
    public Task<DocumentSnapshot> load(String uid) { return profile(uid).get(Source.SERVER); }
    public Task<Void> create(String uid, String name, String role) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("name", name);
        fields.put("role", role);
        fields.put("commuteMode", "WALKING");
        fields.put("subscribedZoneIds", Collections.emptyList());
        fields.put("createdAt", FieldValue.serverTimestamp());
        return profile(uid).set(fields);
    }
    public Task<Void> update(String uid, String field, Object value) {
        if (!Arrays.asList("name", "commuteMode", "subscribedZoneIds").contains(field))
            throw new IllegalArgumentException("Field not editable");
        return profile(uid).update(field, value);
    }
    public Task<QuerySnapshot> zones() { return db.collection("campus_zones").get(Source.SERVER); }
}
