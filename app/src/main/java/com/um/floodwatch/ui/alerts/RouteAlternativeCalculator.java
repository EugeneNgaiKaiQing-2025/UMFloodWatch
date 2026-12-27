package com.um.floodwatch.ui.alerts;

import com.um.floodwatch.ui.map.CampusMapEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class RouteAlternativeCalculator {
    public static final class Alternative {
        public final CampusMapEntry gate;
        public final String status;
        public final int activeReports;
        public final String reason;
        Alternative(CampusMapEntry gate, String status, int activeReports, String reason) {
            this.gate=gate; this.status=status; this.activeReports=activeReports; this.reason=reason;
        }
    }
    private RouteAlternativeCalculator() {}

    public static List<Alternative> alternatives(List<CampusMapEntry> zones, String destinationId,
                                                  String travelMode, java.util.Map<String, Integer> activeReports,
                                                  long nowMillis) {
        List<Alternative> values = new ArrayList<>();
        if (zones == null) return values;
        boolean vehicle = "DRIVING".equals(travelMode) || "MOTORCYCLING".equals(travelMode);
        for (CampusMapEntry gate : zones) {
            if (gate.landmark || gate.zoneType == null || !"GATE".equalsIgnoreCase(gate.zoneType)) continue;
            if (gate.id.equals(destinationId)) continue;
            String raw = vehicle ? gate.vehicleStatus : gate.pedestrianStatus;
            String status = "UNKNOWN";
            long statusAt = gate.updatedAt == null ? 0L : gate.updatedAt.toDate().getTime();
            long ageMs = nowMillis - statusAt;
            boolean fresh = statusAt > 0 && ageMs >= 0 && ageMs <= 2L * 60L * 60L * 1000L
                && (gate.expiresAt == null || gate.expiresAt.toDate().getTime() > nowMillis);
            if (fresh && raw != null && (raw.equals("SAFE") || raw.equals("CAUTION") || raw.equals("UNSAFE"))) status = raw;
            int reports = activeReports == null ? 0 : activeReports.getOrDefault(gate.id, 0);
            String reason;
            if ("SAFE".equals(status) && reports == 0) reason = "A recent database status is marked SAFE, but this is not a guarantee. Check the timestamp and local conditions.";
            else if ("CAUTION".equals(status) || reports > 0) reason = "Caution: the status or published report information needs review. Do not enter floodwater.";
            else if ("UNSAFE".equals(status)) reason = "Avoid this gate based on the current database status.";
            else reason = "Condition is UNKNOWN or stale. This gate is listed for reference only and is not recommended as safe.";
            values.add(new Alternative(gate, status, reports, reason));
        }
        values.sort(Comparator.comparingInt(value -> rank(value.status, value.activeReports)));
        return Collections.unmodifiableList(values);
    }

    private static int rank(String status, int reports) {
        if ("SAFE".equals(status) && reports == 0) return 0;
        if ("CAUTION".equals(status) || reports > 0) return 1;
        if ("UNKNOWN".equals(status)) return 2;
        return 3;
    }
}
