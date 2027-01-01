package com.um.floodwatch.ui.report;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseUser;
import com.um.floodwatch.BuildConfig;
import com.um.floodwatch.ui.advisory.LocalAssessmentClient;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class LocalBackendClient {
    public interface Completion { void onResult(boolean success); }
    public interface PhotoCallback { void onResult(Bitmap bitmap); }

    private static final ExecutorService WORKER = Executors.newCachedThreadPool();
    private static final String ENDPOINT = "http://10.0.2.2:8787/v1/";
    private static final int MAX_PHOTO_BYTES = 2 * 1024 * 1024;

    public void aggregateVotes(FirebaseUser user, String reportId, Completion callback) {
        if (!isAvailable(user) || !safeId(reportId)) { callback.onResult(false); return; }
        WORKER.execute(() -> {
            boolean success = false;
            HttpURLConnection connection = null;
            try {
                String token = Tasks.await(user.getIdToken(false)).getToken();
                if (token == null) throw new IOException("Missing session token");
                connection = (HttpURLConnection) new URL(ENDPOINT + "reports/" + reportId + "/aggregate-votes").openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("Authorization", "Bearer " + token);
                success = connection.getResponseCode() >= 200 && connection.getResponseCode() < 300;
            } catch (Exception ignored) {
                success = false;
            } finally {
                if (connection != null) connection.disconnect();
            }
            boolean result = success;
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(result));
        });
    }

    public void loadPhoto(FirebaseUser user, String reportId, PhotoCallback callback) {
        if (!isAvailable(user) && !LocalAssessmentClient.sharedEnabled()) { callback.onResult(null); return; }
        readPhoto(user, reportId, LocalAssessmentClient.reportsEndpoint(), callback);
    }

    public void loadReviewerPhoto(FirebaseUser user, String reportId, PhotoCallback callback) {
        if (!LocalAssessmentClient.sharedEnabled()) { callback.onResult(null); return; }
        readPhoto(user, reportId, BuildConfig.SHARED_REPORT_ORIGIN + "/v1/reviewer/reports/", callback);
    }

    private void readPhoto(FirebaseUser user, String reportId, String endpoint, PhotoCallback callback) {
        if (user == null
                || user.isAnonymous() || !safeId(reportId)) { callback.onResult(null); return; }
        WORKER.execute(() -> {
            Bitmap bitmap = null;
            HttpURLConnection connection = null;
            try {
                String token = Tasks.await(user.getIdToken(false)).getToken();
                if (token == null) throw new IOException("Missing session token");
                connection = (HttpURLConnection) new URL(endpoint + reportId + "/photo").openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(20000);
                connection.setRequestProperty("Authorization", "Bearer " + token);
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK
                        || !"image/jpeg".equalsIgnoreCase(connection.getContentType())) throw new IOException("Photo unavailable");
                try (InputStream input = connection.getInputStream(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = input.read(buffer)) >= 0) {
                        if (bytes.size() + count > MAX_PHOTO_BYTES) throw new IOException("Photo too large");
                        bytes.write(buffer, 0, count);
                    }
                    byte[] image = bytes.toByteArray();
                    bitmap = BitmapFactory.decodeByteArray(image, 0, image.length);
                }
            } catch (Exception ignored) {
                bitmap = null;
            } finally {
                if (connection != null) connection.disconnect();
            }
            Bitmap result = bitmap;
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(result));
        });
    }

    private boolean isAvailable(FirebaseUser user) {
        if (!BuildConfig.DEBUG || !BuildConfig.USE_FIREBASE_EMULATORS || user == null || user.isAnonymous()) return false;
        String email = user.getEmail();
        if (!user.isEmailVerified() || email == null) return false;
        String normalized = email.trim().toLowerCase(java.util.Locale.ROOT);
        return normalized.endsWith("@um.edu.my") || normalized.endsWith("@siswa.um.edu.my");
    }

    private boolean safeId(String value) {
        return value != null && value.matches("[A-Za-z0-9_-]{1,128}");
    }
}
