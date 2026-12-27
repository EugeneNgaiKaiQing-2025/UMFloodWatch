package com.um.floodwatch.ui.advisory;

import android.content.Context;
import android.content.SharedPreferences;
import com.um.floodwatch.R;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class WeatherRepository {
    public interface Callback { void onResult(WeatherResult result); }
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final String PREFS = "weather_cache";
    private static final String CACHE_JSON = "response";
    private static final String CACHE_TIME = "fetched_at";
    private static final String BASE_URL = "https://api.open-meteo.com/v1/forecast?latitude=3.1219&longitude=101.653&current=precipitation,rain&hourly=precipitation,rain&past_days=1&forecast_days=1&timezone=Asia%2FKuala_Lumpur";
    private final Context context;

    public WeatherRepository(Context context) { this.context = context.getApplicationContext(); }

    public void load(boolean force, Callback callback) {
        WORKER.execute(() -> {
            SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long cachedAt = preferences.getLong(CACHE_TIME, 0);
            String cached = preferences.getString(CACHE_JSON, null);
            long age = System.currentTimeMillis() - cachedAt;
            if (!force && cached != null && cachedAt > 0 && age < 60L * 60L * 1000L) {
                try {
                    post(callback, parse(cached, cachedAt));
                    return;
                } catch (JSONException | ParseException invalidCache) {
                    preferences.edit().remove(CACHE_JSON).remove(CACHE_TIME).apply();
                    cached = null;
                }
            }
            try {
                String response = request();
                long fetched = System.currentTimeMillis();
                WeatherResult result = parse(response, fetched);
                preferences.edit().putString(CACHE_JSON, response).putLong(CACHE_TIME, fetched).apply();
                post(callback, result);
            } catch (IOException | JSONException | ParseException failure) {
                if (cached != null) {
                    try { post(callback, parse(cached, cachedAt).asCached(System.currentTimeMillis())); }
                    catch (JSONException | ParseException invalidCache) { post(callback, WeatherResult.unavailable()); }
                } else post(callback, WeatherResult.unavailable());
            }
        });
    }

    private String request() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(BASE_URL).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new IOException("Weather service returned HTTP " + status);
            try (InputStream input = connection.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = input.read(buffer)) >= 0) output.write(buffer, 0, count);
                return output.toString(StandardCharsets.UTF_8.name());
            }
        } finally {
            connection.disconnect();
        }
    }

    private WeatherResult parse(String json, long fetchedAt) throws JSONException, ParseException {
        JSONObject root = new JSONObject(json);
        JSONObject current = root.getJSONObject("current");
        JSONObject hourly = root.getJSONObject("hourly");
        JSONArray times = hourly.getJSONArray("time");
        JSONArray precip = hourly.getJSONArray("precipitation");
        String nowText = root.optString("current", "");
        String currentTime = current.optString("time", nowText);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("Asia/Kuala_Lumpur"));
        Date now = currentTime.isEmpty() ? new Date() : format.parse(currentTime);
        int currentIndex = 0;
        long smallestDelta = Long.MAX_VALUE;
        for (int i = 0; i < times.length(); i++) {
            Date hour = format.parse(times.getString(i));
            long delta = Math.abs(hour.getTime() - now.getTime());
            if (delta < smallestDelta) { smallestDelta = delta; currentIndex = i; }
        }
        double last24 = 0;
        for (int i = Math.max(0, currentIndex - 23); i <= currentIndex && i < precip.length(); i++) {
            if (!precip.isNull(i)) last24 += precip.getDouble(i);
        }
        double next12 = 0;
        for (int i = currentIndex + 1; i <= currentIndex + 12 && i < precip.length(); i++) {
            if (!precip.isNull(i)) next12 += precip.getDouble(i);
        }
        double currentRain = current.optDouble("rain", Double.NaN);
        double currentPrecip = current.optDouble("precipitation", Double.NaN);
        return new WeatherResult(currentTime, currentPrecip, currentRain, last24, next12, fetchedAt,
            false, true, root.optDouble("latitude", 3.1219), root.optDouble("longitude", 101.653));
    }

    private void post(Callback callback, WeatherResult result) {
        android.os.Handler main = new android.os.Handler(context.getMainLooper());
        main.post(() -> callback.onResult(result));
    }

    public static final class WeatherResult {
        public final String observedAt;
        public final double currentPrecipitationMm;
        public final double currentRainMm;
        public final double past24HourMm;
        public final double forecast12HourMm;
        public final long fetchedAt;
        public final boolean stale;
        public final boolean available;
        public final double latitude;
        public final double longitude;

        WeatherResult(String observedAt, double currentPrecipitationMm, double currentRainMm,
                      double past24HourMm, double forecast12HourMm, long fetchedAt,
                      boolean stale, boolean available, double latitude, double longitude) {
            this.observedAt=observedAt; this.currentPrecipitationMm=currentPrecipitationMm;
            this.currentRainMm=currentRainMm; this.past24HourMm=past24HourMm;
            this.forecast12HourMm=forecast12HourMm; this.fetchedAt=fetchedAt;
            this.stale=stale; this.available=available; this.latitude=latitude; this.longitude=longitude;
        }
        static WeatherResult unavailable() { return new WeatherResult("", Double.NaN, Double.NaN, Double.NaN, Double.NaN, 0, true, false, 3.1219, 101.653); }
        WeatherResult asCached(long now) { return new WeatherResult(observedAt, currentPrecipitationMm, currentRainMm, past24HourMm, forecast12HourMm, fetchedAt, AdvisoryPolicy.isStale(fetchedAt, now), available, latitude, longitude); }
        public String displayText(Context context) {
            if (!available) return context.getString(R.string.weather_unavailable);
            String current = Double.isNaN(currentPrecipitationMm) ? "not available" : String.format(Locale.US, "%.1f mm/h", currentPrecipitationMm);
            String rain = Double.isNaN(currentRainMm) ? "not available" : String.format(Locale.US, "%.1f mm/h", currentRainMm);
            String text = "Current precipitation: " + current + "\nCurrent rain: " + rain
                + "\nPrevious 24-hour model precipitation total: " + String.format(Locale.US, "%.1f mm", past24HourMm)
                + "\nNext 12-hour forecast precipitation: " + String.format(Locale.US, "%.1f mm", forecast12HourMm)
                + "\n" + AdvisoryPolicy.describe(AdvisoryPolicy.rainIndicator(forecast12HourMm))
                + "\nModel timestamp: " + observedAt + " (Asia/Kuala_Lumpur)\nFetched: " + new Date(fetchedAt);
            if (stale) text += "\n" + context.getString(R.string.weather_stale);
            return text + "\n\n" + context.getString(R.string.weather_risk_note) + "\nSource: Open-Meteo (CC BY 4.0).";
        }
    }
}
