package com.um.floodwatch.ui.advisory;

import android.os.Handler;
import android.os.Looper;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseUser;
import com.um.floodwatch.BuildConfig;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public final class LocalAssessmentClient {
    public interface Callback { void onResult(Outcome outcome); }
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final String EMULATOR_REPORTS = "http://10.0.2.2:8787/v1/reports/";

    public static boolean sharedEnabled() {
        return !BuildConfig.USE_FIREBASE_EMULATORS && !BuildConfig.SHARED_REPORT_ORIGIN.isEmpty();
    }

    public static String reportsEndpoint() {
        return sharedEnabled() ? BuildConfig.SHARED_REPORT_ORIGIN + "/v1/reports/" : EMULATOR_REPORTS;
    }

    public static final class Outcome {
        public final boolean completed;
        public final String status;
        public final String summary;

        private Outcome(boolean completed, String status, String summary) {
            this.completed = completed;
            this.status = status;
            this.summary = summary;
        }

        public static Outcome unavailable() {
            return new Outcome(false, "PENDING", sharedEnabled()
                ? "Private analysis is unavailable. No public report was created."
                : "Local AI service is unavailable. The report remains pending review.");
        }
    }

    public void assess(FirebaseUser user, String reportId, File photo, Callback callback) {
        if ((!sharedEnabled() && (!BuildConfig.DEBUG || !BuildConfig.USE_FIREBASE_EMULATORS))
                || photo == null || !photo.isFile()) {
            callback.onResult(Outcome.unavailable());
            return;
        }
        request(user, reportId, photo, callback);
    }

    public void loadPrivateAssessment(FirebaseUser user, String reportId, Callback callback) {
        if (!sharedEnabled()) {
            callback.onResult(Outcome.unavailable());
            return;
        }
        request(user, reportId, null, callback);
    }

    private void request(FirebaseUser user, String reportId, File photo, Callback callback) {
        if (user == null || user.isAnonymous() || reportId == null || !reportId.matches("[A-Za-z0-9_-]{1,128}")) {
            callback.onResult(Outcome.unavailable());
            return;
        }
        WORKER.execute(() -> {
            Outcome outcome;
            HttpURLConnection connection = null;
            try {
                String token = Tasks.await(user.getIdToken(false)).getToken();
                if (token == null) throw new IOException("No current user token");
                String action = photo == null ? "/assessment" : "/photo";
                connection = (HttpURLConnection) new URL(reportsEndpoint() + reportId + action).openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setRequestMethod(photo == null ? "GET" : "POST");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(photo == null ? 20000 : 120000);
                connection.setRequestProperty("Authorization", "Bearer " + token);
                if (photo != null) sendPhoto(connection, photo);
                int status = connection.getResponseCode();
                if (status == 404 && photo == null) {
                    outcome = new Outcome(false, "NOT_FOUND", "No private analysis is available for this report.");
                } else {
                    if (status < 200 || status >= 300) throw new IOException("Assessment service rejected the request");
                    outcome = readOutcome(connection);
                }
            } catch (Exception failure) {
                outcome = Outcome.unavailable();
            } finally {
                if (connection != null) connection.disconnect();
            }
            Outcome finished = outcome;
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(finished));
        });
    }

    private static void sendPhoto(HttpURLConnection connection, File photo) throws IOException {
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "image/jpeg");
        connection.setFixedLengthStreamingMode(photo.length());
        try (OutputStream output = connection.getOutputStream(); InputStream input = new FileInputStream(photo)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) >= 0) output.write(buffer, 0, count);
        }
    }

    private static Outcome readOutcome(HttpURLConnection connection) throws Exception {
        JSONObject result;
        try (InputStream input = connection.getInputStream(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) >= 0) {
                if (bytes.size() + count > 16384) throw new IOException("Assessment response too large");
                bytes.write(buffer, 0, count);
            }
            result = new JSONObject(bytes.toString("UTF-8"));
        }
        if (!sharedEnabled()) {
            return new Outcome(true, result.optString("verificationStatus", "REVIEW_REQUIRED"),
                result.optString("aiSummary", "Local model returned an assessment without a summary."));
        }
        String label = result.optString("label");
        if (!"OWNER_ONLY".equals(result.optString("visibility")) || !"COMPLETE".equals(result.optString("status"))
                || !label.matches("FLOODED_ROAD|WET_OR_PUDDLE|DRY_ROAD|UNRELATED|UNCERTAIN")) {
            throw new IOException("Invalid private assessment");
        }
        return new Outcome(true, "COMPLETE", "Private AI assessment: " + label.replace('_', ' ')
            + ". This does not establish road safety.");
    }
}
