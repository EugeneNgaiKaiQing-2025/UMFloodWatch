package com.um.floodwatch.ui.review;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.ListView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.um.floodwatch.MainActivity;
import com.um.floodwatch.R;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class ReportLifecycleInstrumentedTest {
    @Test public void reviewerWithdrawsAndPublicExpiresWhileOpen() throws Exception {
        Bundle args = InstrumentationRegistry.getArguments();
        assumeTrue("true".equals(args.getString("isolatedLifecycle")));
        Instrumentation instrument = InstrumentationRegistry.getInstrumentation();
        FirebaseApp.getInstance().delete();
        FirebaseApp isolated = FirebaseApp.initializeApp(instrument.getTargetContext(), new FirebaseOptions.Builder()
            .setProjectId("umfloodwatch-5b713").setApplicationId("1:0:android:localfixture")
            .setApiKey("local-test-key").build());
        FirebaseAuth auth = FirebaseAuth.getInstance(isolated);
        FirebaseFirestore db = FirebaseFirestore.getInstance(isolated);
        auth.useEmulator("10.0.2.2", 19799);
        db.useEmulator("10.0.2.2", 19780);
        assertEquals("10.0.2.2:19780", db.getFirestoreSettings().getHost());
        assertTrue(!db.getFirestoreSettings().isSslEnabled());
        Tasks.await(auth.signInWithEmailAndPassword(args.getString("email"), args.getString("password")),
            25, TimeUnit.SECONDS);
        ReviewerActivity reviewer = launch(instrument, ReviewerActivity.class);
        MainActivity main = null;
        try {
            waitFor(instrument, 12000, () -> reviewer.findViewById(R.id.manage_published).isShown());
            instrument.runOnMainSync(() -> reviewer.findViewById(R.id.manage_published).performClick());
            waitFor(instrument, 12000, () -> windowView(ListView.class) != null);
            instrument.runOnMainSync(() -> {
                ListView reports = windowView(ListView.class);
                assertNotNull(reports);
                assertEquals(2, reports.getCount());
                assertTrue(reports.performItemClick(reports.getChildAt(0), 0, reports.getItemIdAtPosition(0)));
            });
            waitFor(instrument, 5000, () -> windowView(EditText.class) != null);
            instrument.runOnMainSync(() -> {
                windowView(EditText.class).setText("Withdraw a synthetic acceptance fixture");
                for (View root : WindowInspector.getGlobalWindowViews()) {
                    View button = root.findViewById(android.R.id.button1);
                    if (button != null && button.isShown()) {
                        assertTrue(button.performClick());
                        return;
                    }
                }
                throw new AssertionError("Withdrawal confirmation button was missing.");
            });
            waitFor(instrument, 12000, () -> reviewer.getString(R.string.review_withdrawn).contentEquals(
                ((android.widget.TextView) reviewer.findViewById(R.id.status)).getText()));
            assertEquals("Withdraw a synthetic acceptance fixture",
                Tasks.await(db.collection("report_withdrawals").document("lifecycle-withdraw").get(Source.SERVER),
                    10, TimeUnit.SECONDS).getString("reason"));
            instrument.runOnMainSync(reviewer::finish);
            main = launch(instrument, MainActivity.class);
            MainActivity publicActivity = main;
            instrument.runOnMainSync(() -> publicActivity.openDestination(WorkspaceDestination.REPORTS));
            waitFor(instrument, 12000, () -> publicActivity.findViewById(R.id.tab_public) != null);
            instrument.runOnMainSync(() -> publicActivity.findViewById(R.id.tab_public).performClick());
            RecyclerView feed = publicActivity.findViewById(R.id.report_list);
            waitFor(instrument, 12000, () -> feed.getAdapter() != null && feed.getAdapter().getItemCount() == 1);
            waitFor(instrument, 65000, () -> feed.getAdapter().getItemCount() == 0
                && publicActivity.getString(R.string.report_empty_public).contentEquals(
                    ((android.widget.TextView) publicActivity.findViewById(R.id.feed_message)).getText()));
        } finally {
            if (main != null) instrument.runOnMainSync(main::finish);
            instrument.runOnMainSync(reviewer::finish);
            auth.signOut();
        }
    }

    private static <T extends android.app.Activity> T launch(Instrumentation instrument, Class<T> activity) {
        Intent intent = new Intent(instrument.getTargetContext(), activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return activity.cast(instrument.startActivitySync(intent));
    }

    private static <T extends View> T windowView(Class<T> type) {
        for (View root : WindowInspector.getGlobalWindowViews()) {
            // Dialog windows are peers of the activity window.
            if (root.findViewById(R.id.pending) != null) continue;
            T match = findView(root, type);
            if (match != null) return match;
        }
        return null;
    }

    private static <T extends View> T findView(View view, Class<T> type) {
        if (type.isInstance(view) && view.isShown()) return type.cast(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                T child = findView(group.getChildAt(i), type);
                if (child != null) return child;
            }
        }
        return null;
    }

    private static void waitFor(Instrumentation instrument, long timeoutMs, BooleanSupplier condition) {
        long deadline = SystemClock.uptimeMillis() + timeoutMs;
        AtomicBoolean ready = new AtomicBoolean();
        while (SystemClock.uptimeMillis() < deadline) {
            instrument.runOnMainSync(() -> ready.set(condition.getAsBoolean()));
            if (ready.get()) return;
            SystemClock.sleep(100);
        }
        assertTrue("Expected Reviewer or Public screen state did not appear.", ready.get());
    }
}
