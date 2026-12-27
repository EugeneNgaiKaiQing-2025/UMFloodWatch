package com.um.floodwatch.repository;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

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

    private DocumentReference profile(String uid) {
        return db.collection("users").document(uid);
    }

    public Task<DocumentSnapshot> load(String uid) {
        return profile(uid).get(Source.SERVER);
    }

    /** Creates a missing profile and leaves every existing profile untouched. */
    public Task<DocumentSnapshot> ensureProfile(String uid, String name, String role) {
        TaskCompletionSource<DocumentSnapshot> result = new TaskCompletionSource<>();
        DocumentReference ref = profile(uid);
        ref.get(Source.SERVER).addOnCompleteListener(read -> {
            if (!read.isSuccessful()) {
                result.setException(read.getException() == null
                    ? new IllegalStateException("Profile could not be loaded.") : read.getException());
                return;
            }
            DocumentSnapshot existing = read.getResult();
            if (existing != null && existing.exists()) {
                result.setResult(existing);
                return;
            }

            Map<String, Object> fields = new HashMap<>();
            fields.put("name", name);
            fields.put("role", role);
            fields.put("commuteMode", "WALKING");
            fields.put("subscribedZoneIds", Collections.emptyList());
            fields.put("createdAt", FieldValue.serverTimestamp());
            ref.set(fields).addOnCompleteListener(write -> {
                if (write.isSuccessful()) {
                    ref.get(Source.SERVER).addOnCompleteListener(created -> {
                        if (created.isSuccessful()) result.setResult(created.getResult());
                        else result.setException(created.getException() == null
                            ? new IllegalStateException("Profile was created but could not be reloaded.") : created.getException());
                    });
                    return;
                }
                // A concurrent recovery may have created the document. Preserve it and report success.
                ref.get(Source.SERVER).addOnCompleteListener(retry -> {
                    if (retry.isSuccessful() && retry.getResult() != null && retry.getResult().exists()) {
                        result.setResult(retry.getResult());
                    } else {
                        result.setException(write.getException() == null
                            ? new IllegalStateException("Profile could not be created.") : write.getException());
                    }
                });
            });
        });
        return result.getTask();
    }

    public Task<Void> update(String uid, String field, Object value) {
        if (!Arrays.asList("name", "commuteMode", "subscribedZoneIds").contains(field)) {
            throw new IllegalArgumentException("Field not editable");
        }
        return profile(uid).update(field, value);
    }

    public Task<QuerySnapshot> zones() {
        return db.collection("campus_zones").get(Source.SERVER);
    }
}