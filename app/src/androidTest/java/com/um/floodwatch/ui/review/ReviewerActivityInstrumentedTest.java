package com.um.floodwatch.ui.review;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.um.floodwatch.BuildConfig;
import com.um.floodwatch.R;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class ReviewerActivityInstrumentedTest {
    @Test public void appointedReviewerOpensPendingQueue() throws Exception {
        String email = InstrumentationRegistry.getArguments().getString("reviewerEmail");
        String password = InstrumentationRegistry.getArguments().getString("reviewerPassword");
        assumeTrue(BuildConfig.USE_FIREBASE_EMULATORS && email != null && password != null);
        Instrumentation instrument = InstrumentationRegistry.getInstrumentation();
        FirebaseAuth auth = FirebaseAuth.getInstance();
        String authPort = InstrumentationRegistry.getArguments().getString("reviewerAuthPort");
        String firestorePort = InstrumentationRegistry.getArguments().getString("reviewerFirestorePort");
        if (authPort != null && firestorePort != null) {
            auth.useEmulator("10.0.2.2", Integer.parseInt(authPort));
            FirebaseFirestore.getInstance().useEmulator("10.0.2.2", Integer.parseInt(firestorePort));
        }
        Tasks.await(auth.signInWithEmailAndPassword(email, password), 15, TimeUnit.SECONDS);
        Intent launch = new Intent(instrument.getTargetContext(), ReviewerActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ReviewerActivity activity = (ReviewerActivity) instrument.startActivitySync(launch);
        try {
            ListView list = activity.findViewById(R.id.pending);
            waitFor(instrument, () -> list.getCount() >= 1);
            instrument.runOnMainSync(() -> list.performItemClick(list.getChildAt(0), 0, list.getItemIdAtPosition(0)));
            waitFor(instrument, () -> activity.findViewById(R.id.detail).getVisibility() == View.VISIBLE);
            waitFor(instrument, () -> ((TextView) activity.findViewById(R.id.approve)).getText()
                .toString().equals(activity.getString(R.string.review_demo_approve)));
            instrument.runOnMainSync(() -> {
                assertEquals(View.GONE, activity.findViewById(R.id.source_layout).getVisibility());
                assertTrue(!activity.findViewById(R.id.approve).isEnabled());
            });
            assertTrue(Tasks.await(FirebaseFirestore.getInstance().collection("reviewer_roles")
                .document(auth.getUid()).get(Source.SERVER), 10, TimeUnit.SECONDS).exists());
            assertEquals(activity.getString(R.string.review_detail), ((TextView) activity.findViewById(R.id.title)).getText().toString());
        } finally {
            instrument.runOnMainSync(activity::finish);
            auth.signOut();
        }
    }

    private static void waitFor(Instrumentation instrument, BooleanSupplier condition) {
        long deadline = SystemClock.uptimeMillis() + 12000;
        AtomicBoolean ready = new AtomicBoolean();
        while (SystemClock.uptimeMillis() < deadline) {
            instrument.runOnMainSync(() -> ready.set(condition.getAsBoolean()));
            if (ready.get()) return;
            SystemClock.sleep(100);
        }
        assertTrue("Timed out waiting for reviewer UI.", ready.get());
    }
}
