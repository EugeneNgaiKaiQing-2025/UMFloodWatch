package com.um.floodwatch.ui.advisory;

public final class WeatherScenarioStore {
    public enum Scenario { LIVE, DRY, LIGHT_RAIN, HEAVY_RAIN }
    private static volatile Scenario selected = Scenario.LIVE;

    private WeatherScenarioStore() {}

    public static Scenario selected() { return selected; }
    public static void select(Scenario scenario) { selected = scenario == null ? Scenario.LIVE : scenario; }

    public static WeatherRepository.WeatherResult apply(WeatherRepository.WeatherResult observed) {
        switch (selected) {
            case DRY:
                return WeatherRepository.WeatherResult.simulated("Dry", 0.0, 0.0, 0.0);
            case LIGHT_RAIN:
                return WeatherRepository.WeatherResult.simulated("Light rain", 1.0, 8.0, 3.0);
            case HEAVY_RAIN:
                return WeatherRepository.WeatherResult.simulated("Heavy rain", 23.0, 80.0, 65.0);
            case LIVE:
            default:
                return observed;
        }
    }
}