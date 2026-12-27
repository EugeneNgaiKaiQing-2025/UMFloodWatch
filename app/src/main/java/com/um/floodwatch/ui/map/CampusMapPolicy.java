package com.um.floodwatch.ui.map;

import com.um.floodwatch.model.CampusZone;
import java.util.Locale;

public final class CampusMapPolicy {
    public static final String UNKNOWN = "UNKNOWN";
    private CampusMapPolicy() {}

    public static String statusFor(CampusZone zone, String commuteMode, long nowMillis) {
        if (zone == null) return UNKNOWN;
        if (zone.expiresAt != null && zone.expiresAt.toDate().getTime() <= nowMillis) return UNKNOWN;
        String mode = commuteMode == null ? "WALKING" : commuteMode.toUpperCase(Locale.ROOT);
        String status = ("DRIVING".equals(mode) || "MOTORCYCLING".equals(mode))
            ? zone.vehicleStatus : zone.pedestrianStatus;
        if (status == null) return UNKNOWN;
        switch (status.toUpperCase(Locale.ROOT)) {
            case "SAFE": case "CAUTION": case "UNSAFE": return status.toUpperCase(Locale.ROOT);
            default: return UNKNOWN;
        }
    }

    public static String statusFor(CampusMapEntry entry, String commuteMode, long nowMillis) {
        if (entry == null) return UNKNOWN;
        CampusZone zone = new CampusZone();
        zone.pedestrianStatus = entry.pedestrianStatus;
        zone.vehicleStatus = entry.vehicleStatus;
        zone.expiresAt = entry.expiresAt;
        return statusFor(zone, commuteMode, nowMillis);
    }

    public static boolean matchesSearch(String name, String query) {
        if (query == null || query.trim().isEmpty()) return true;
        return name != null && name.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
    }
}