package com.um.floodwatch.ui.report;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.um.floodwatch.BuildConfig;
import com.um.floodwatch.MainActivity;
import com.um.floodwatch.R;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class CommunityVoteInstrumentedTest {
    @Test public void usePublicVoteCard() throws Exception {
        Bundle args = InstrumentationRegistry.getArguments();
        String mode = args.getString("voteMode");
        assumeTrue(BuildConfig.USE_FIREBASE_EMULATORS && mode != null);
        Instrumentation instrument = InstrumentationRegistry.getInstrumentation();
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.useEmulator("10.0.2.2", Integer.parseInt(args.getString("authPort")));
        FirebaseFirestore.getInstance().useEmulator("10.0.2.2", Integer.parseInt(args.getString("firestorePort")));
        Tasks.await(auth.signInWithEmailAndPassword(args.getString("email"), args.getString("password")),
            15, TimeUnit.SECONDS);
        Intent launch = new Intent(instrument.getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        MainActivity activity = (MainActivity) instrument.startActivitySync(launch);
        try {
            instrument.runOnMainSync(() -> activity.openDestination(WorkspaceDestination.REPORTS));
            waitFor(instrument, () -> activity.findViewById(R.id.tab_public) != null);
            instrument.runOnMainSync(() -> activity.findViewById(R.id.tab_public).performClick());
            RecyclerView list = activity.findViewById(R.id.report_list);
            waitFor(instrument, () -> list.getAdapter() != null && list.getAdapter().getItemCount() == 1
                && list.findViewHolderForAdapterPosition(0) != null);
            if ("totals".equals(mode)) {
                String expected = activity.getString(R.string.report_vote_summary_format, 1, 1);
                waitFor(instrument, () -> {
                    RecyclerView.ViewHolder card = list.findViewHolderForAdapterPosition(0);
                    if (card == null) return false;
                    TextView summary = card.itemView.findViewById(R.id.vote_summary);
                    return expected.contentEquals(summary.getText());
                });
            } else {
                instrument.runOnMainSync(() -> {
                    View active = list.findViewHolderForAdapterPosition(0).itemView;
                    View confirm = active.findViewById(R.id.confirm_button);
                    View cleared = active.findViewById(R.id.cleared_button);
                    assertTrue(confirm.isShown() && cleared.isShown());
                    assertTrue(("confirm".equals(mode) ? confirm : cleared).performClick());
                });
                instrument.waitForIdleSync();
                SystemClock.sleep(1500);
            }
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
        assertTrue("Expected report card state didn't appear.", ready.get());
    }
}
