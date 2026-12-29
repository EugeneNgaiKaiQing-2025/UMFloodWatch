package com.um.floodwatch.ui.advisory;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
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
    private static final String PREFS = "weather_cache_v2";
    private static final String CACHE_JSON = "response";
    private static final String CACHE_TIME = "fetched_at";
    private static final String BASE_URL = "https://api.open-meteo.com/v1/forecast?latitude=3.1219&longitude=101.653&current=precipitation,rain&hourly=precipitation,rain&past_days=1&forecast_days=2&timezone=Asia%2FKuala_Lumpur";
    private final Context context;

    public WeatherRepository(Context context) { this.context = context.getApplicationContext(); }

    public void load(boolean force, Callback callback) {
        WORKER.execute(() -> {
            SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long cachedAt = preferences.getLong(CACHE_TIME, 0);
            String cached = preferences.getString(CACHE_JSON, null);
            long age = System.currentTimeMillis() - cachedAt;
            if (!force && cached != null && cachedAt > 0 && age >= 0 && age < 60L * 60L * 1000L) {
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

    static WeatherResult parse(String json, long fetchedAt) throws JSONException, ParseException {
        JSONObject root = new JSONObject(json);
        JSONObject current = root.getJSONObject("current");
        JSONObject hourly = root.getJSONObject("hourly");
        JSONArray times = hourly.getJSONArray("time");
        JSONArray precip = hourly.getJSONArray("precipitation");
        String currentTime = current.getString("time");
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("Asia/Kuala_Lumpur"));
        format.setLenient(false);
        long modelTime = format.parse(currentTime).getTime();
        int currentIndex = -1;
        for (int i = 0; i < times.length(); i++) {
            if (format.parse(times.getString(i)).getTime() <= modelTime) currentIndex = i;
            else break;
        }
        if (currentIndex < 23 || currentIndex + 12 >= times.length() || times.length() != precip.length())
            throw new JSONException("Incomplete weather window");
        double last24 = 0;
        for (int i = Math.max(0, currentIndex - 23); i <= currentIndex && i < precip.length(); i++) {
            if (!precip.isNull(i)) last24 += precip.getDouble(i);
        }
        double next12 = 0;
        for (int i = currentIndex + 1; i <= currentIndex + 12 && i < precip.length(); i++) {
            long expected = modelTime - Math.floorMod(modelTime, 3600000L) + (i - currentIndex) * 3600000L;
            if (format.parse(times.getString(i)).getTime() != expected || precip.isNull(i)
                    || precip.getDouble(i) < 0) throw new JSONException("Incomplete forecast");
            next12 += precip.getDouble(i);
        }
        double peak3Hour = 0;
        int forecastEnd = Math.min(precip.length(), currentIndex + 13);
        for (int start = currentIndex + 1; start < forecastEnd; start++) {
            double window = 0;
            for (int offset = 0; offset < 3 && start + offset < forecastEnd; offset++) {
                if (!precip.isNull(start + offset)) window += precip.getDouble(start + offset);
            }
            peak3Hour = Math.max(peak3Hour, window);
        }
        int interval = current.getInt("interval");
        if (interval <= 0 || interval > 3600) throw new JSONException("Invalid interval");
        // Open-Meteo current amounts cover the supplied interval. Convert to hourly equivalents.
        double currentRain = current.optDouble("rain", Double.NaN) * 3600 / interval;
        double currentPrecip = current.getDouble("precipitation") * 3600 / interval;
        if (currentPrecip < 0 || currentRain < 0) throw new JSONException("Invalid precipitation");
        return new WeatherResult(currentTime, currentPrecip, currentRain, last24, next12, peak3Hour,
            Math.min(modelTime, fetchedAt), modelTime > fetchedAt + 900000L, true, root.optDouble("latitude", 3.1219),
            root.optDouble("longitude", 101.653), false, null);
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
        public final double forecast3HourPeakMm;
        public final long fetchedAt;
        public final boolean stale;
        public final boolean available;
        public final double latitude;
        public final double longitude;
        public final boolean simulated;
        public final String simulationName;

        public WeatherResult(String observedAt, double currentPrecipitationMm, double currentRainMm,
                      double past24HourMm, double forecast12HourMm, long fetchedAt,
                      boolean stale, boolean available, double latitude, double longitude) {
            this(observedAt, currentPrecipitationMm, currentRainMm, past24HourMm, forecast12HourMm,
                Double.NaN, fetchedAt, stale, available, latitude, longitude, false, null);
        }

        public WeatherResult(String observedAt, double currentPrecipitationMm, double currentRainMm,
                      double past24HourMm, double forecast12HourMm, double forecast3HourPeakMm,
                      long fetchedAt, boolean stale, boolean available, double latitude, double longitude,
                      boolean simulated, String simulationName) {
            this.observedAt=observedAt; this.currentPrecipitationMm=currentPrecipitationMm;
            this.currentRainMm=currentRainMm; this.past24HourMm=past24HourMm;
            this.forecast12HourMm=forecast12HourMm; this.forecast3HourPeakMm=forecast3HourPeakMm;
            this.fetchedAt=fetchedAt; this.stale=stale; this.available=available;
            this.latitude=latitude; this.longitude=longitude;
            this.simulated=simulated; this.simulationName=simulationName;
        }

        public static WeatherResult simulated(String scenario, double currentMmPerHour,
                                               double forecast12HourMm, double peak3HourMm) {
            long now = System.currentTimeMillis();
            return new WeatherResult("DEV simulation", currentMmPerHour, currentMmPerHour,
                Double.NaN, forecast12HourMm, peak3HourMm, now, false, true,
                3.1219, 101.653, true, scenario);
        }

        static WeatherResult unavailable() {
            return new WeatherResult("", Double.NaN, Double.NaN, Double.NaN, Double.NaN,
                Double.NaN, 0, true, false, 3.1219, 101.653, false, null);
        }

        WeatherResult asCached(long now) {
            return new WeatherResult(observedAt, currentPrecipitationMm, currentRainMm, past24HourMm,
                forecast12HourMm, forecast3HourPeakMm, fetchedAt,
                true, available, latitude, longitude, false, null);
        }
    }
}
