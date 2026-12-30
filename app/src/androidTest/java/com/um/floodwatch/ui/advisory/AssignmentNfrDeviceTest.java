package com.um.floodwatch.ui.advisory;

import android.content.Context;
import android.content.Intent;
import android.graphics.RectF;
import android.os.SystemClock;
import android.net.ConnectivityManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.um.floodwatch.BuildConfig;
import com.um.floodwatch.MainActivity;
import com.um.floodwatch.R;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import java.lang.reflect.Field;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Test;
import org.maplibre.android.maps.MapLibreMap;
import static org.junit.Assert.*;

public class AssignmentNfrDeviceTest {
    private static final String ZONE = "gate-kl";
    private static final String ALERT = "NFR TEST ONLY active warning";

    @Test public void onlineMapAndAlerts() throws Exception {
        Assume.assumeTrue(BuildConfig.IS_DEVELOPMENT_BUILD);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            Tasks.await(auth.signInAnonymously(), 20, TimeUnit.SECONDS);
        }
        long mapStart = SystemClock.elapsedRealtime();
        long mapMs;
        long alertsMs;
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            mapMs = await(scenario, mapStart, AssignmentNfrDeviceTest::unsafeMarker);
            long alertsStart = SystemClock.elapsedRealtime();
            scenario.onActivity(activity -> activity.openDestination(WorkspaceDestination.ALERTS));
            alertsMs = await(scenario, alertsStart, activity -> hasVisibleText(
                activity.findViewById(R.id.alerts_list), ALERT));
        }
        System.out.println("NFR01 mapMs=" + mapMs + " alertsMs=" + alertsMs);
        assertTrue("Map rendered after " + mapMs + " ms", mapMs <= 3000);
        assertTrue("Alerts rendered after " + alertsMs + " ms", alertsMs <= 3000);
    }

    @Test public void offlineLastKnownStateAndContacts() throws Exception {
        Assume.assumeTrue(BuildConfig.IS_DEVELOPMENT_BUILD);
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertNotNull("The online test must cache the signed-in session and map first",
            FirebaseAuth.getInstance().getCurrentUser());
        ConnectivityManager connectivity = context.getSystemService(ConnectivityManager.class);
        assertNotNull(connectivity);
        assertNull("Disconnect the AVD before opening the app", connectivity.getActiveNetwork());
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                 new Intent(context, MainActivity.class))) {
            long mapMs = await(scenario, SystemClock.elapsedRealtime(), activity ->
                unsafeMarker(activity) && hasVisibleText(activity.getWindow().getDecorView(),
                    activity.getString(R.string.map_offline)));
            scenario.onActivity(activity -> {
                activity.openDestination(WorkspaceDestination.ALERTS);
                activity.findViewById(R.id.tab_contacts).performClick();
            });
            long contactsMs = await(scenario, SystemClock.elapsedRealtime(), activity ->
                hasVisibleText(activity.findViewById(R.id.contact_list),
                    activity.getString(R.string.contact_security)) &&
                hasVisibleText(activity.findViewById(R.id.contact_list),
                    activity.getString(R.string.contact_facilities)));
            System.out.println("NFR02 cachedUnsafeMarkerMs=" + mapMs
                + " contactsMs=" + contactsMs + " zone=" + ZONE);
            assertNull("AVD reconnected during offline verification", connectivity.getActiveNetwork());
        }
    }

    private static long await(ActivityScenario<MainActivity> scenario, long start,
                              Predicate<MainActivity> ready) {
        do {
            AtomicBoolean result = new AtomicBoolean();
            scenario.onActivity(activity -> result.set(ready.test(activity)));
            if (result.get()) return SystemClock.elapsedRealtime() - start;
            SystemClock.sleep(34);
        } while (SystemClock.elapsedRealtime() - start < 18000);
        throw new AssertionError("Expected content failed to appear within 18 seconds");
    }

    private static boolean unsafeMarker(MainActivity activity) {
        Object fragment = activity.getSupportFragmentManager().findFragmentByTag("MAP");
        View view = activity.findViewById(R.id.campus_map);
        if (fragment == null || view == null || view.getWidth() == 0) return false;
        try {
            Field field = fragment.getClass().getDeclaredField("map");
            field.setAccessible(true);
            MapLibreMap map = (MapLibreMap) field.get(fragment);
            if (map == null || map.getStyle() == null) return false;
            RectF bounds = new RectF(0, 0, view.getWidth(), view.getHeight());
            return map.queryRenderedFeatures(bounds, "um-campus-zone-markers").stream()
                .anyMatch(feature -> ZONE.equals(feature.getStringProperty("id"))
                    && "UNSAFE".equals(feature.getStringProperty("status")));
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static boolean hasVisibleText(View view, String text) {
        if (view == null || !view.isShown()) return false;
        if (view instanceof TextView) {
            return text.contentEquals(((TextView) view).getText());
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                if (hasVisibleText(group.getChildAt(index), text)) return true;
            }
        }
        return false;
    }
}
