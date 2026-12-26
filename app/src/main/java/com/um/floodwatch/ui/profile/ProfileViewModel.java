package com.um.floodwatch.ui.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.um.floodwatch.repository.AccountRepository;

public final class ProfileViewModel extends ViewModel {
    public static final class State {
        public final FirebaseUser user;
        public final DocumentSnapshot profile;
        public final boolean busy;
        public final String message;
        State(FirebaseUser user, DocumentSnapshot profile, boolean busy, String message) {
            this.user = user; this.profile = profile; this.busy = busy; this.message = message;
        }
    }
    private final AccountRepository repo = new AccountRepository();
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private DocumentSnapshot profile;
    private boolean busy;
    private long generation;
    private final FirebaseAuth.AuthStateListener listener = a -> refresh();
    public ProfileViewModel() { repo.auth().addAuthStateListener(listener); }
    public LiveData<State> state() { return state; }
    private void emit(String message) {
        state.setValue(new State(repo.user(), profile, busy, message));
    }
    public void refresh() {
        long g = ++generation;
        FirebaseUser u = repo.user();
        profile = null;
        if (u == null || u.isAnonymous()) { busy = false; emit(null); return; }
        busy = true; emit(null);
        repo.load(u.getUid()).addOnCompleteListener(t -> {
            if (g != generation) return;
            busy = false;
            if (t.isSuccessful()) { profile = t.getResult(); emit(null); }
            else emit(error(t));
        });
    }
    private String error(Task<?> t) {
        Exception e = t.getException();
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) e).getCode();
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                return "Signed in, but profile access is blocked by the current Firestore rules. No profile data was changed.";
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE || code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED)
                return "The database is temporarily unavailable. Check your connection and retry.";
            if (code == FirebaseFirestoreException.Code.UNAUTHENTICATED)
                return "Your session needs refreshing. Sign in again and retry.";
            return "The profile request could not be completed. Please retry.";
        }
        if (e instanceof FirebaseAuthUserCollisionException) return "An account already uses this email. Sign in or reset its password.";
        if (e instanceof FirebaseAuthWeakPasswordException) return "Choose a stronger password with at least 8 characters.";
        if (e instanceof FirebaseAuthInvalidCredentialsException) return "The email or password is invalid.";
        return "The request could not be completed. Check your connection and try again.";
    }
    private void run(Task<?> task, String success, boolean reload) {
        busy = true; emit(null);
        task.addOnCompleteListener(t -> {
            busy = false;
            if (reload && t.isSuccessful()) { refresh(); }
            else emit(t.isSuccessful() ? success : error(t));
        });
    }
    public void register(String name, String role, String email, String password) {
        busy = true; emit(null);
        repo.register(email, password).addOnCompleteListener(t -> {
            if (!t.isSuccessful()) { busy = false; emit(error(t)); return; }
            FirebaseUser u = t.getResult().getUser();
            if (u == null) { busy = false; emit("Account unavailable"); return; }
            createProfile(u, name, role);
        });
    }
    public void recover(String name, String role) {
        FirebaseUser u = repo.user();
        if (u != null && !u.isAnonymous()) createProfile(u, name, role);
    }
    private void createProfile(FirebaseUser u, String name, String role) {
        busy = true; emit(null);
        repo.create(u.getUid(), name, role).addOnCompleteListener(t -> {
            busy = false;
            if (t.isSuccessful()) {
                u.sendEmailVerification().addOnCompleteListener(v -> {
                    refresh();
                    if (!v.isSuccessful()) emit("Profile created. Verification email could not be sent.");
                });
            } else {
                refresh();
                emit("Profile setup failed. Retry profile creation. " + error(t));
            }
        });
    }
    public void login(String email, String password) { run(repo.login(email, password), null, true); }
    public void guest() { run(repo.guest(), null, true); }
    public void logout() { ++generation; repo.logout(); refresh(); }
    public void reset(String email) { run(repo.reset(email), "Reset email sent", false); }
    public void verify() {
        FirebaseUser u = repo.user();
        if (u != null) run(u.sendEmailVerification(), "Verification email sent", false);
    }
    public void reloadUser() {
        FirebaseUser u = repo.user();
        if (u != null && !u.isAnonymous()) u.reload().addOnCompleteListener(t -> {
            if (t.isSuccessful()) u.getIdToken(true).addOnCompleteListener(token -> refresh());
            else emit("Could not refresh account status. Check your connection and retry.");
        });
    }
    public void update(String field, Object value) {
        FirebaseUser u = repo.user();
        if (u != null && !u.isAnonymous()) run(repo.update(u.getUid(), field, value), "Profile saved", true);
    }
    public Task<com.google.firebase.firestore.QuerySnapshot> zones() { return repo.zones(); }
    @Override protected void onCleared() { repo.auth().removeAuthStateListener(listener); }
}
