package com.um.floodwatch.ui.advisory;

import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import com.um.floodwatch.*;
import com.um.floodwatch.ui.navigation.WorkspaceDestination;
import org.json.*;
import org.junit.Test;
import org.maplibre.android.maps.MapLibreMap;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;

public class Phase12DeviceTest {
    @Test public void lateNightForecastAndMissingHours() throws Exception {
        JSONArray times = new JSONArray(), mm = new JSONArray();
        for (int i=0;i<36;i++) {
            times.put(String.format(java.util.Locale.US,"2026-10-%02dT%02d:00",10+i/24,i%24));
            mm.put(i>23 ? 1 : 0);
        }
        JSONObject input = new JSONObject().put("current", new JSONObject()
            .put("time","2026-10-10T23:45").put("interval",900).put("precipitation",0.5))
            .put("hourly",new JSONObject().put("time",times).put("precipitation",mm));
        WeatherRepository.WeatherResult result=WeatherRepository.parse(input.toString(),System.currentTimeMillis());
        assertEquals(2,result.currentPrecipitationMm,0);
        assertEquals(12,result.forecast12HourMm,0);
        assertEquals(3,result.forecast3HourPeakMm,0);
        mm.remove(35);
        try { WeatherRepository.parse(input.toString(),0); fail("Short window"); }
        catch (JSONException expected) { assertTrue(expected.getMessage().contains("Incomplete")); }
    }

    private String content(View v) {
        if (v instanceof TextView) return ((TextView)v).getText().toString();
        StringBuilder result=new StringBuilder();
        if (v instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++) result.append(content(group.getChildAt(i)));
        }
        return result.toString();
    }

    @Test public void renderedHotspot() throws Exception {
        org.junit.Assume.assumeTrue(BuildConfig.IS_DEVELOPMENT_BUILD);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            AtomicBoolean seen=new AtomicBoolean();
            for(int i=0;i<35 && !seen.get();i++) {
                Thread.sleep(800);
                scenario.onActivity(a->{
                    Object fragment=a.getSupportFragmentManager().findFragmentByTag("MAP");
                    if(fragment==null)return;
                    try {
                        java.lang.reflect.Field field=fragment.getClass().getDeclaredField("map");
                        field.setAccessible(true);
                        MapLibreMap map=(MapLibreMap)field.get(fragment);
                        if(map==null || map.getStyle()==null)return;
                        View v=a.findViewById(R.id.campus_map);
                        for(org.maplibre.geojson.Feature f:map.queryRenderedFeatures(
                            new RectF(0,0,v.getWidth(),v.getHeight()),"um-campus-historical-hotspots"))
                            if("gate-kl".equals(f.getStringProperty("id")) && f.getBooleanProperty("hotspot")) seen.set(true);
                    } catch(ReflectiveOperationException ex){ throw new AssertionError(ex); }
                });
            }
            assertTrue("KL Gate ring outside rendered viewport",seen.get());
        }
    }

    @Test public void buttonsAndRoutes() throws Exception {
        org.junit.Assume.assumeTrue(BuildConfig.IS_DEVELOPMENT_BUILD);
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a->a.openDestination(WorkspaceDestination.REPORTS));
            Thread.sleep(1200);
            scenario.onActivity(a->a.findViewById(R.id.tab_advisory).performClick());
            int[] buttons={R.id.weather_scenario_dry,R.id.weather_scenario_light,R.id.weather_scenario_heavy};
            String[] names={"Dry","Light rain","Heavy rain"};
            for(int i=0;i<3;i++){
                final int index=i;
                scenario.onActivity(a->{
                    View b=a.findViewById(buttons[index]);
                    assertTrue(b.isShown());
                    b.performClick();
                    String summary=content(a.findViewById(R.id.weather_summary));
                    assertTrue(summary,summary.contains("TEST ONLY") && summary.contains(names[index]) && summary.contains("KL Gate"));
                });
            }
            scenario.onActivity(a->a.openDestination(WorkspaceDestination.ALERTS));
            Thread.sleep(1800);
            scenario.onActivity(a->{
                a.findViewById(R.id.tab_routes).performClick();
                String routes=content(a.findViewById(R.id.route_list));
                assertTrue(routes,routes.contains("Heavy rain") && routes.contains("HIGH") && routes.contains("Historical hotspot"));
                a.openDestination(WorkspaceDestination.REPORTS);
            });
            Thread.sleep(600);
            scenario.onActivity(a->{
                a.findViewById(R.id.weather_scenario_live).performClick();
                assertFalse(content(a.findViewById(R.id.weather_summary)).contains("TEST ONLY · DEV"));
            });
        } finally { WeatherScenarioStore.select(WeatherScenarioStore.Scenario.LIVE); }
    }
}
