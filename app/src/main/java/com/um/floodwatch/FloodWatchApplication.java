package com.um.floodwatch;

import android.annotation.SuppressLint;
import android.app.Application;
import android.util.Log;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public final class FloodWatchApplication extends Application {
    private static final String FIREBASE_PROJECT_ID = "umfloodwatch-5b713";
    private static final String DEV_FIREBASE_APP_ID = "1:000000000000:android:umfloodwatchdev";
    private static final String DEV_FIREBASE_API_KEY = "local-test-key";
    private static final String TAG = "UMFloodWatchApp";

    @SuppressLint("LogNotTimber")
    @Override public void onCreate() {
        super.onCreate();
        if (!BuildConfig.IS_DEVELOPMENT_BUILD) return;

        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseOptions options = new FirebaseOptions.Builder()
                .setApplicationId(DEV_FIREBASE_APP_ID)
                .setApiKey(DEV_FIREBASE_API_KEY)
                .setProjectId(FIREBASE_PROJECT_ID)
                .build();
            FirebaseApp.initializeApp(this, options);
        }

        FirebaseApp app = FirebaseApp.getInstance();
        if (!FIREBASE_PROJECT_ID.equals(app.getOptions().getProjectId())) {
            throw new IllegalStateException("Development build has an unexpected Firebase project configuration.");
        }
        FirebaseAuth.getInstance(app).useEmulator("10.0.2.2", 9099);
        FirebaseFirestore.getInstance(app).useEmulator("10.0.2.2", 8080);
        Log.i(TAG, "Development build uses local Auth and Firestore emulators for " + FIREBASE_PROJECT_ID);
    }
}
