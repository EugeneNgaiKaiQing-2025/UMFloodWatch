package com.um.floodwatch.ui.advisory;

public final class AdvisoryPolicy {
    public enum RainIndicator { LOWER, ELEVATED, HIGHER, UNAVAILABLE }
    private AdvisoryPolicy() {}

    public static RainIndicator rainIndicator(double forecast12HourMm) {
        if (Double.isNaN(forecast12HourMm) || forecast12HourMm < 0) return RainIndicator.UNAVAILABLE;
        if (forecast12HourMm >= 20.0) return RainIndicator.HIGHER;
        if (forecast12HourMm >= 5.0) return RainIndicator.ELEVATED;
        return RainIndicator.LOWER;
    }

    public static boolean isStale(long fetchedAtMillis, long nowMillis) {
        return fetchedAtMillis <= 0 || nowMillis - fetchedAtMillis > 6L * 60L * 60L * 1000L;
    }

    public static String describe(RainIndicator indicator) {
        switch (indicator) {
            case HIGHER: return "Higher rainfall indicator";
            case ELEVATED: return "Elevated rainfall indicator";
            case LOWER: return "Lower rainfall indicator";
            default: return "Rainfall indicator unavailable";
        }
    }
}
