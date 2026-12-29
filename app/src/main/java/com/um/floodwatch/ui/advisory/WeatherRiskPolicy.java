package com.um.floodwatch.ui.advisory;

import com.um.floodwatch.ui.map.CampusMapEntry;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class WeatherRiskPolicy {
    public enum Level { LOW, ELEVATED, HIGH, UNKNOWN }

    public static final class Assessment {
        public final Level level;
        public final String reason;
        public final String precautions;
        public final int activeReports;
        public final boolean historicalHotspot;
        public final boolean weatherStale;
        public final boolean weatherAvailable;
        public final boolean simulated;
        public final String simulationName;
        public final double currentMmPerHour;
        public final double forecast12HourMm;
        public final double forecast3HourPeakMm;
        public final long fetchedAt;

        Assessment(Level level, String reason, String precautions, int activeReports,
                   boolean historicalHotspot, boolean weatherStale, boolean weatherAvailable,
                   boolean simulated, String simulationName, double currentMmPerHour,
                   double forecast12HourMm, double forecast3HourPeakMm, long fetchedAt) {
            this.level=level; this.reason=reason; this.precautions=precautions;
            this.activeReports=activeReports; this.historicalHotspot=historicalHotspot;
            this.weatherStale=weatherStale; this.weatherAvailable=weatherAvailable;
            this.simulated=simulated; this.simulationName=simulationName;
            this.currentMmPerHour=currentMmPerHour;
            this.forecast12HourMm=forecast12HourMm; this.forecast3HourPeakMm=forecast3HourPeakMm;
            this.fetchedAt=fetchedAt;
        }

        public String routeSummary() {
            return (simulated ? "TEST ONLY · " + simulationName : "Open-Meteo")
                + " · Weather concern " + level + " (heuristic)"
                + (historicalHotspot ? "\nHistorical hotspot" : "")
                + (weatherStale || !weatherAvailable ? "\nWeather unavailable or stale" :
                    "\n" + number(currentMmPerHour, " mm/h equivalent") + " · 12 h forecast " + number(forecast12HourMm, " mm"))
                + "\n" + precautions + "\n" + timestamp(fetchedAt);
        }

        public String summary(String locationName) {
            StringBuilder text = new StringBuilder();
            if (simulated) text.append("TEST ONLY · DEV · ").append(simulationName).append("\n");
            text.append(locationName == null ? "Campus location" : locationName)
                .append(" — weather risk indication: ").append(level).append(" (heuristic)\n")
                .append("Reason: ").append(reason).append("\n")
                .append("Campus precipitation (hourly equivalent) ").append(number(currentMmPerHour, " mm/h"))
                .append("; forecast next 12 h ").append(number(forecast12HourMm, " mm"))
                .append("; peak forecast 3 h ").append(number(forecast3HourPeakMm, " mm"));
            if (historicalHotspot) text.append("\nHistorical hotspot. Current status is assessed separately.");
            if (activeReports > 0) text.append("\nActive published community reports: ").append(activeReports)
                .append("; these remain unverified community information.");
            text.append("\nPrecaution: ").append(precautions)
                .append("\nLast updated: ").append(timestamp(fetchedAt));
            if (simulated) text.append("\nSource: DEV simulation only.");
            else if (!weatherAvailable) text.append("\nWeather source: Open-Meteo unavailable.");
            else {
                text.append("\nSource: Open-Meteo campus grid estimate (CC BY 4.0). Not a gate-level gauge.");
                if (weatherStale) text.append("\nCached or stale weather is excluded from the current risk level.");
            }
            text.append("\nThreshold basis: MetMalaysia thunderstorm reference is >20 mm/h. JPS notes convective rain above 60 mm in 2–4 h may cause flash floods. Demo screening starts at 0.1 mm/h or 5 mm over 12 h. History lowers the forecast trigger to 0.1 mm. Rain at the standard trigger plus active reports raises concern to HIGH. No official warning or gate-level prediction.");
            return text.toString();
        }

        private static String number(double value, String unit) {
            return Double.isNaN(value) || Double.isInfinite(value) ? "unavailable"
                : String.format(Locale.US, "%.1f%s", value, unit);
        }
        private static String timestamp(long millis) {
            if (millis <= 0) return "unavailable";
            SimpleDateFormat format = new SimpleDateFormat("dd MMM yyyy HH:mm 'MYT'", Locale.US);
            format.setTimeZone(TimeZone.getTimeZone("Asia/Kuala_Lumpur"));
            return format.format(new Date(millis));
        }
    }

    private WeatherRiskPolicy() {}

    public static Assessment assess(CampusMapEntry location, WeatherRepository.WeatherResult weather,
                                    int activeReports, long nowMillis) {
        int reports = Math.max(0, activeReports);
        boolean hotspot = location != null && Boolean.TRUE.equals(location.isFloodProne);
        boolean available = weather != null && weather.available;
        boolean stale = available && ((!weather.simulated && weather.fetchedAt > nowMillis) || weather.stale || AdvisoryPolicy.isStale(weather.fetchedAt, nowMillis));
        double current = weather == null ? Double.NaN : finiteOr(weather.currentPrecipitationMm, weather.currentRainMm);
        double forecast12 = weather == null ? Double.NaN : weather.forecast12HourMm;
        double peak3 = weather == null ? Double.NaN : weather.forecast3HourPeakMm;
        available &= Double.isFinite(current) && current >= 0 && Double.isFinite(forecast12) && forecast12 >= 0 && Double.isFinite(peak3) && peak3 >= 0;
        Level level;
        StringBuilder reason = new StringBuilder();
        String precautions;

        if (!available || stale) {
            level = reports > 0 ? Level.ELEVATED : Level.UNKNOWN;
            if (reports > 0) reason.append("Published community report information exists, but it is not official verification. ");
            reason.append(stale ? "Weather data is stale or refresh failed." : "Weather data is unavailable.");
            if (hotspot) reason.append(" Historical flood evidence exists for this location, but no current weather conclusion is available.");
            precautions = "Check current campus notices and recent reports. Treat UNKNOWN as unverified, and do not enter floodwater.";
        } else {
            boolean heavyRate = !Double.isNaN(current) && current > 20.0;
            boolean heavyWindow = !Double.isNaN(peak3) && peak3 > 60.0;
            boolean anyRain = (!Double.isNaN(current) && current >= 0.1)
                || (!Double.isNaN(forecast12) && forecast12 >= 0.1);
            boolean lightBand = (!Double.isNaN(current) && current >= 0.1)
                || (!Double.isNaN(forecast12) && forecast12 >= 5.0);
            if (heavyRate || heavyWindow) level = Level.HIGH;
            else if (lightBand || (hotspot && anyRain)) level = Level.ELEVATED;
            else level = Level.LOW;
            if (heavyRate) reason.append(String.format(Locale.US, "Current rain is %.1f mm/h, above the 20 mm/h MetMalaysia thunderstorm reference. ", current));
            if (heavyWindow) reason.append(String.format(Locale.US, "The model's highest rolling three-hour forecast is %.1f mm, above the 60 mm JPS flash-flood context reference. ", peak3));
            if (reports > 0 && lightBand) level = Level.HIGH;
            if (hotspot && anyRain) reason.append("Rain coincides with a source-backed historical flood-prone location. ");
            if (reports > 0 && level == Level.LOW) level = Level.ELEVATED;
            if (reports > 0) reason.append(reports).append(" unverified community report(s). Check local conditions. ");
            if (reason.length() == 0) {
                if (level == Level.LOW) reason.append("Current and forecast rain remain below the selected demonstration bands.");
                else reason.append("Rain is present or forecast. The light-rain trigger is a demonstration sensitivity band.");
            }
            reason.append(" The campus-wide model estimate cannot establish this location's water level or safety.");
            if (level == Level.HIGH)
                precautions = "Avoid approaching floodwater, never drive or walk through it, and follow current campus instructions. This is a weather advisory, not an official location status.";
            else if (level == Level.ELEVATED)
                precautions = "Use caution, check fresh location reports and official campus notices, and avoid floodwater. This is not a safety classification.";
            else
                precautions = "No rainfall trigger is active at this update. This does not establish that the location is safe.";
        }
        return new Assessment(level, reason.toString(), precautions, reports, hotspot, stale, available,
            weather != null && weather.simulated, weather == null ? null : weather.simulationName,
            current, forecast12, peak3,
            weather == null ? 0 : weather.fetchedAt);
    }

    private static double finiteOr(double first, double fallback) {
        return !Double.isNaN(first) && !Double.isInfinite(first) ? first : fallback;
    }
}
