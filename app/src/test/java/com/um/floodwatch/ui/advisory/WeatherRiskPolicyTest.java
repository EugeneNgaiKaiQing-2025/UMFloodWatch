package com.um.floodwatch.ui.advisory;

import com.google.firebase.firestore.GeoPoint;
import com.um.floodwatch.ui.map.CampusMapEntry;
import org.junit.Test;
import static org.junit.Assert.*;

public final class WeatherRiskPolicyTest {
    @Test public void dryLightAndHeavyWeatherHaveDistinctHeuristicResults() {
        assertEquals(WeatherRiskPolicy.Level.LOW, assess(zone(true), simulated("Dry", 0, 0, 0), 0).level);
        assertEquals(WeatherRiskPolicy.Level.ELEVATED, assess(zone(true), simulated("Light rain", 1, 8, 3), 0).level);
        assertEquals(WeatherRiskPolicy.Level.HIGH, assess(zone(true), simulated("Heavy rain", 23, 80, 65), 0).level);
    }

    @Test public void heavyRainIsIndicatedForHistoricalAndNonHistoricalZonesWithoutChangingZoneStatus() {
        CampusMapEntry hotspot = zone(true);
        CampusMapEntry ordinary = zone(false);
        assertEquals(WeatherRiskPolicy.Level.HIGH, assess(hotspot, simulated("Heavy rain", 23, 80, 65), 0).level);
        WeatherRiskPolicy.Assessment ordinaryAssessment = assess(ordinary, simulated("Heavy rain", 23, 80, 65), 0);
        assertEquals(WeatherRiskPolicy.Level.HIGH, ordinaryAssessment.level);
        assertFalse(ordinaryAssessment.historicalHotspot);
        assertEquals("UNKNOWN", ordinary.pedestrianStatus);
        assertFalse(ordinaryAssessment.summary(ordinary.name).contains("SAFE"));
    }

    @Test public void staleAndMissingWeatherDoNotProduceLowOrSafeConclusions() {
        long now = System.currentTimeMillis();
        WeatherRepository.WeatherResult stale = new WeatherRepository.WeatherResult("old",
            0, 0, 0, 0, now - 7L * 60 * 60 * 1000, true, true, 3.12, 101.65);
        assertEquals(WeatherRiskPolicy.Level.UNKNOWN,
            WeatherRiskPolicy.assess(zone(true), stale, 0, now).level);
        assertEquals(WeatherRiskPolicy.Level.UNKNOWN,
            WeatherRiskPolicy.assess(zone(false), null, 0, now).level);
    }

    @Test public void activeReportRemainsVisibleWhenWeatherIsUnavailable() {
        WeatherRiskPolicy.Assessment value =
            WeatherRiskPolicy.assess(zone(false), null, 1, System.currentTimeMillis());
        assertEquals(WeatherRiskPolicy.Level.ELEVATED, value.level);
        assertTrue(value.reason.contains("community report"));
        assertTrue(value.precautions.contains("not"));
    }

    @Test public void activeCommunityReportsIncreaseCautionWithoutResolvingTheIncident() {
        WeatherRiskPolicy.Assessment value =
            WeatherRiskPolicy.assess(zone(false), simulated("Dry", 0, 0, 0), 2, System.currentTimeMillis());
        assertEquals(WeatherRiskPolicy.Level.ELEVATED, value.level);
        assertEquals(2, value.activeReports);
        assertTrue(value.reason.contains("unverified"));
        assertTrue(value.precautions.contains("not a safety classification"));
    }

    @Test public void devSimulationOverlaysRatherThanMutatesLiveWeather() {
        long now = System.currentTimeMillis();
        WeatherRepository.WeatherResult live = new WeatherRepository.WeatherResult("live", 0.2, 0.1,
            1.0, 2.0, now, false, true, 3.12, 101.65);
        WeatherScenarioStore.select(WeatherScenarioStore.Scenario.HEAVY_RAIN);
        WeatherRepository.WeatherResult effective = WeatherScenarioStore.apply(live);
        WeatherScenarioStore.select(WeatherScenarioStore.Scenario.LIVE);
        assertFalse(live.simulated);
        assertEquals(0.1, live.currentRainMm, 0.0);
        assertTrue(effective.simulated);
        assertEquals("Heavy rain", effective.simulationName);
    }

    @Test public void historyAndReportsAffectTheSameForecastDifferently() {
        WeatherRepository.WeatherResult trace = simulated("Trace", 0, 1, 1);
        assertEquals(WeatherRiskPolicy.Level.LOW, assess(zone(false),trace,0).level);
        assertEquals(WeatherRiskPolicy.Level.ELEVATED, assess(zone(true),trace,0).level);
        assertEquals(WeatherRiskPolicy.Level.HIGH, assess(zone(false),simulated("Light",1,8,3),1).level);
        assertEquals(WeatherRiskPolicy.Level.HIGH, assess(zone(false),simulated("Storm",0,65,61),0).level);
    }
    @Test public void simulationButtonsAndRoutesAgree() {
        try {
            for (WeatherScenarioStore.Scenario scenario : WeatherScenarioStore.Scenario.values()) {
                WeatherScenarioStore.select(scenario);
                WeatherRepository.WeatherResult w = WeatherScenarioStore.apply(null);
                if (scenario == WeatherScenarioStore.Scenario.LIVE) assertNull(w);
                else assertTrue(assess(zone(true),w,0).routeSummary().contains("TEST ONLY"));
            }
        } finally { WeatherScenarioStore.select(WeatherScenarioStore.Scenario.LIVE); }
    }

    private WeatherRiskPolicy.Assessment assess(CampusMapEntry zone,
            WeatherRepository.WeatherResult weather, int reports) {
        return WeatherRiskPolicy.assess(zone, weather, reports, System.currentTimeMillis());
    }

    private WeatherRepository.WeatherResult simulated(String name, double current, double next12, double peak3) {
        return WeatherRepository.WeatherResult.simulated(name, current, next12, peak3);
    }

    private CampusMapEntry zone(boolean hotspot) {
        return new CampusMapEntry("zone", "Test zone", "GATE", new GeoPoint(3.12, 101.65),
            "UNKNOWN", "UNKNOWN", hotspot, null, null, false, false, "", "");
    }
}
