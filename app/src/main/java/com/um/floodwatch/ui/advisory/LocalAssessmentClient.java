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
    private static final String ENDPOINT = "http://10.0.2.2:8787/v1/reports/";

    public static final class Outcome {
        public final boolean completed;
        public final String status;
        public final String summary;
        private Outcome(boolean completed, String status, String summary) { this.completed=completed; this.status=status; this.summary=summary; }
        public static Outcome unavailable() { return new Outcome(false, "PENDING", "Local AI service is unavailable. The report remains pending review."); }
    }

    public void assess(FirebaseUser user, String reportId, File photo, Callback callback) {
        if (!BuildConfig.DEBUG || !BuildConfig.USE_FIREBASE_EMULATORS || user == null || photo == null || !photo.isFile()) {
            callback.onResult(Outcome.unavailable());
            return;
        }
        WORKER.execute(() -> {
            Outcome outcome;
            try {
                String token = Tasks.await(user.getIdToken(false)).getToken();
                if (token == null) throw new IOException("No current user token");
                HttpURLConnection connection = (HttpURLConnection) new URL(ENDPOINT + reportId + "/photo").openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(120000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Authorization", "Bearer " + token);
                connection.setRequestProperty("Content-Type", "image/jpeg");
                connection.setFixedLengthStreamingMode(photo.length());
                try (OutputStream output = connection.getOutputStream(); FileInputStream input = new FileInputStream(photo)) {
                    byte[] buffer = new byte[8192]; int count;
                    while ((count = input.read(buffer)) >= 0) output.write(buffer, 0, count);
                }
                int code = connection.getResponseCode();
                InputStream response = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                String body;
                try (InputStream input = response; ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                    if (input == null) throw new IOException("Local AI backend returned no response");
                    byte[] buffer = new byte[4096]; int count;
                    while ((count = input.read(buffer)) >= 0) bytes.write(buffer, 0, count);
                    body = bytes.toString("UTF-8");
                } finally { connection.disconnect(); }
                if (code < 200 || code >= 300) throw new IOException("Local AI backend unavailable");
                JSONObject json = new JSONObject(body);
                outcome = new Outcome(true, json.optString("verificationStatus", "REVIEW_REQUIRED"),
                    json.optString("aiSummary", "Local model returned an assessment without a summary."));
            } catch (Exception failure) {
                outcome = Outcome.unavailable();
            }
            Outcome finished = outcome;
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(finished));
        });
    }
}
