package com.um.floodwatch.ui.profile;

import android.app.Application;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.um.floodwatch.auth.AccountClassification;
import com.um.floodwatch.repository.AccountRepository;

public final class ProfileViewModel extends AndroidViewModel {
    private static final long VERIFICATION_COOLDOWN_MS = 60_000L;

    public static final class State {
        public final FirebaseUser user;
        public final DocumentSnapshot profile;
        public final boolean busy;
        public final String message;
        public final long verificationCooldownUntilMs;

        State(FirebaseUser user, DocumentSnapshot profile, boolean busy, String message, long cooldownUntilMs) {
            this.user = user;
            this.profile = profile;
            this.busy = busy;
            this.message = message;
            this.verificationCooldownUntilMs = cooldownUntilMs;
        }
    }

    private final AccountRepository repo = new AccountRepository();
    private final SharedPreferences preferences;
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private DocumentSnapshot profile;
    private boolean busy;
    private long generation;
    private final FirebaseAuth.AuthStateListener listener = auth -> refresh();

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        preferences = application.getSharedPreferences("m01_account_preferences", Application.MODE_PRIVATE);
        repo.auth().addAuthStateListener(listener);
    }

    public LiveData<State> state() { return state; }

    private long cooldownUntil(FirebaseUser user) {
        if (user == null) return 0L;
        long sentAt = preferences.getLong("verification_sent_" + user.getUid(), 0L);
        return sentAt == 0L ? 0L : sentAt + VERIFICATION_COOLDOWN_MS;
    }

    public long cooldownRemainingMs() {
        State current = state.getValue();
        long until = current == null ? cooldownUntil(repo.user()) : current.verificationCooldownUntilMs;
        return Math.max(0L, until - System.currentTimeMillis());
    }

    private void emit(String message) {
        FirebaseUser user = repo.user();
        state.setValue(new State(user, profile, busy, message, cooldownUntil(user)));
    }

    public void refresh() { refresh(null); }

    private void refresh(String message) {
        long request = ++generation;
        FirebaseUser user = repo.user();
        profile = null;
        if (user == null || user.isAnonymous()) {
            busy = false;
            emit(message);
            return;
        }
        busy = true;
        emit(message);
        repo.load(user.getUid()).addOnCompleteListener(task -> {
            if (request != generation) return;
            busy = false;
            if (task.isSuccessful()) {
                profile = task.getResult();
                emit(message);
            } else {
                emit(error(task));
            }
        });
    }

    private String error(Task<?> task) {
        Exception exception = task.getException();
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) exception).getCode();
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Your account is signed in, but profile access is currently unavailable. No profile data was changed.";
            }
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE
                || code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED) {
                return "The service is temporarily unavailable. Check your connection and retry.";
            }
            if (code == FirebaseFirestoreException.Code.UNAUTHENTICATED) {
                return "Your session needs refreshing. Sign in again and retry.";
            }
            return "The profile request could not be completed. Please retry.";
        }
        if (exception instanceof FirebaseAuthUserCollisionException) {
            return "An account already uses this email. Sign in or reset its password.";
        }
        if (exception instanceof FirebaseAuthWeakPasswordException) {
            return "Choose a stronger password with at least 8 characters.";
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return "The email or password is invalid.";
        }
        return "The request could not be completed. Check your connection and try again.";
    }

    private void run(Task<?> task, String success, boolean reloadProfile) {
        busy = true;
        emit(null);
        task.addOnCompleteListener(done -> {
            busy = false;
            if (done.isSuccessful()) {
                if (reloadProfile) refresh(success);
                else emit(success);
            } else {
                emit(error(done));
            }
        });
    }

    public void register(String name, String email, String password) {
        final String normalizedEmail;
        final AccountClassification.Category category;
        try {
            normalizedEmail = AccountClassification.normalizeEmail(email);
            category = AccountClassification.classify(normalizedEmail);
        } catch (IllegalArgumentException invalid) {
            emit("Enter a valid email address.");
            return;
        }
        busy = true;
        emit(null);
        repo.register(normalizedEmail, password).addOnCompleteListener(created -> {
            if (!created.isSuccessful()) {
                busy = false;
                emit(error(created));
                return;
            }
            FirebaseUser user = created.getResult() == null ? null : created.getResult().getUser();
            if (user == null) {
                busy = false;
                emit("The new account could not be opened. Sign in with the same email to recover it.");
                return;
            }
            ensureProfileAndSendVerification(user, name, category);
        });
    }

    public void recover(String name) {
        FirebaseUser user = repo.user();
        if (user == null || user.isAnonymous()) return;
        AccountClassification.Category category;
        try {
            category = AccountClassification.classify(user.getEmail());
        } catch (IllegalArgumentException invalid) {
            emit("The account email could not be classified. Sign in again and check the email address.");
            return;
        }
        ensureProfileAndSendVerification(user, name, category);
    }

    private void ensureProfileAndSendVerification(FirebaseUser user, String name,
                                                   AccountClassification.Category category) {
        busy = true;
        emit(null);
        repo.ensureProfile(user.getUid(), name, category.name()).addOnCompleteListener(profileTask -> {
            if (!profileTask.isSuccessful()) {
                busy = false;
                refresh("Your account exists, but its profile is not ready. Retry profile recovery.");
                return;
            }
            if (user.isEmailVerified()) {
                busy = false;
                refresh("Profile ready. Existing profile data was preserved.");
            } else {
                sendVerification(user, true);
            }
        });
    }

    public void login(String email, String password) {
        if (!AccountClassification.isValidEmail(email)) {
            emit("Enter a valid email address.");
            return;
        }
        run(repo.login(AccountClassification.normalizeEmail(email), password), null, true);
    }

    public void guest() { run(repo.guest(), null, true); }
    public void logout() { ++generation; repo.logout(); profile = null; refresh(); }

    public void reset(String email) {
        if (!AccountClassification.isValidEmail(email)) {
            emit("Enter a valid email address.");
            return;
        }
        run(repo.reset(AccountClassification.normalizeEmail(email)),
            "If an account uses this email, a password reset message has been sent.", false);
    }

    public void resendVerification() {
        FirebaseUser user = repo.user();
        if (user == null || user.isAnonymous() || user.isEmailVerified()) return;
        long remaining = cooldownRemainingMs();
        if (remaining > 0L) {
            emit("Please wait before requesting another verification email.");
            return;
        }
        sendVerification(user, false);
    }

    private void sendVerification(FirebaseUser user, boolean firstMessage) {
        busy = true;
        emit(null);
        user.sendEmailVerification().addOnCompleteListener(sent -> {
            busy = false;
            if (sent.isSuccessful()) {
                preferences.edit().putLong("verification_sent_" + user.getUid(),
                    System.currentTimeMillis()).apply();
                refresh(firstMessage
                    ? "Verification email sent. Open the message and follow its link."
                    : "Verification email sent. Check your inbox and spam folder.");
            } else {
                refresh("The verification message could not be sent. Check your connection and try again.");
            }
        });
    }

    public void checkVerification() {
        FirebaseUser user = repo.user();
        if (user == null || user.isAnonymous()) return;
        busy = true;
        emit(null);
        user.reload().addOnCompleteListener(reloaded -> {
            if (!reloaded.isSuccessful()) {
                busy = false;
                emit("Could not refresh verification status. Check your connection and try again.");
                return;
            }
            user.getIdToken(true).addOnCompleteListener(token -> {
                busy = false;
                if (!token.isSuccessful()) {
                    emit("Could not refresh your sign-in session. Try again when online.");
                    return;
                }
                refresh(user.isEmailVerified()
                    ? "Email verification confirmed."
                    : "The email is still unverified. Open the latest verification message and try again.");
            });
        });
    }

    public void reloadUser() { checkVerification(); }

    public void update(String field, Object value) {
        FirebaseUser user = repo.user();
        if (user != null && !user.isAnonymous()) {
            run(repo.update(user.getUid(), field, value), "Profile saved.", true);
        }
    }

    public Task<com.google.firebase.firestore.QuerySnapshot> zones() { return repo.zones(); }

    @Override protected void onCleared() {
        repo.auth().removeAuthStateListener(listener);
        super.onCleared();
    }
}