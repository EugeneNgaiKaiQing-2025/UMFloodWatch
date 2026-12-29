package com.um.floodwatch.ui.profile;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.um.floodwatch.R;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertEquals;

/** Exercises the compiled Android plural resource through the real Resources API. */
@RunWith(AndroidJUnit4.class)
public final class ResendCountdownResourceInstrumentedTest {
    @Test
    public void countdownFormattingAtBoundaryValues() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        long[] values = {60L, 30L, 2L, 1L, 0L};
        String[] expected = {
            "Resend available in 60 seconds",
            "Resend available in 30 seconds",
            "Resend available in 2 seconds",
            "Resend available in 1 second",
            "Resend available in 0 seconds"
        };

        for (int i = 0; i < values.length; i++) {
            String rendered = context.getResources().getQuantityString(
                R.plurals.account_resend_countdown,
                (int) values[i],
                values[i]);
            assertEquals("Countdown for " + values[i] + " seconds", expected[i], rendered);
        }
    }
}
