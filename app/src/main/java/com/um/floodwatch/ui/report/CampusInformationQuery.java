package com.um.floodwatch.ui.report;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses campus-information questions and applies exact zone/type filters to published reports. */
public final class CampusInformationQuery {
    private static final Pattern ABBREVIATION = Pattern.compile("(?i)\\b(KK(?:1[0-3]|[1-9])|FSKTM)\\b");
    private static final Pattern PARENTHETICAL = Pattern.compile("\\(([^)]*)\\)");

    public enum Recognition { EMPTY, READY, UNRECOGNIZED, AMBIGUOUS }
    public enum EmptyResult { NONE, NO_PUBLISHED_REPORTS, NO_ZONE_MATCHES, NO_BLOCKED_ROADS, NO_ACTIVE_REPORTS }

    public static final class ZoneReference {
        public final String id;
        public final String name;
        public final String zoneType;

        public ZoneReference(String id, String name, String zoneType) {
            this.id = id;
            this.name = name;
            this.zoneType = zoneType;
        }
    }

    public static final class ParsedQuestion {
        public final Recognition recognition;
        public final String normalizedText;
        public final ZoneReference zone;
        public final boolean blockedRoadsOnly;
        public final boolean nearby;
        public final boolean allActiveReports;

        private ParsedQuestion(Recognition recognition, String normalizedText, ZoneReference zone,
                               boolean blockedRoadsOnly, boolean nearby, boolean allActiveReports) {
            this.recognition = recognition;
            this.normalizedText = normalizedText;
            this.zone = zone;
            this.blockedRoadsOnly = blockedRoadsOnly;
            this.nearby = nearby;
            this.allActiveReports = allActiveReports;
        }
    }

    private CampusInformationQuery() {}

    public static ParsedQuestion parse(String question, Collection<ZoneReference> zones) {
        String normalized = normalize(question);
        if (normalized.isEmpty()) return new ParsedQuestion(Recognition.EMPTY, "", null, false, false, false);

        ZoneReference bestZone = null;
        int bestAliasLength = -1;
        boolean ambiguous = false;
        if (zones != null) {
            for (ZoneReference zone : zones) {
                if (zone == null || zone.id == null || zone.id.trim().isEmpty()) continue;
                for (String alias : aliases(zone)) {
                    if (!containsPhrase(normalized, alias)) continue;
                    if (alias.length() > bestAliasLength) {
                        bestAliasLength = alias.length();
                        bestZone = zone;
                        ambiguous = false;
                    } else if (alias.length() == bestAliasLength && bestZone != null
                        && !bestZone.id.equals(zone.id)) {
                        ambiguous = true;
                    }
                }
            }
        }

        if (ambiguous) return new ParsedQuestion(Recognition.AMBIGUOUS, normalized, null, false, false, false);

        boolean blockedRoadsOnly = containsAny(normalized,
            "blocked road", "blocked roads", "road blocked", "roads blocked",
            "road closure", "road closures", "road is blocked", "roads are blocked");
        boolean nearby = containsAny(normalized,
            "nearby", "near me", "around me", "close to me", "closest incidents");
        boolean allActiveReports = containsAny(normalized,
            "all active reports", "all published reports", "show all reports", "show all incidents",
            "show me all reports", "show me all incidents", "all reports", "all incidents",
            "every report", "every incident", "any reports", "any active reports", "any incidents",
            "are there reports", "are there any reports", "active incidents", "latest reports",
            "recent reports", "flood reports", "incident reports", "show reports", "show incidents",
            "what is happening", "what reports", "which reports", "what incidents",
            "what reports are active", "what has been reported", "reports near me");

        if (bestZone == null && !blockedRoadsOnly && !nearby && !allActiveReports) {
            return new ParsedQuestion(Recognition.UNRECOGNIZED, normalized, null, false, false, false);
        }
        return new ParsedQuestion(Recognition.READY, normalized, bestZone,
            blockedRoadsOnly, nearby, allActiveReports);
    }

    public static List<ReportListItem> filterActive(List<ReportListItem> reports, ParsedQuestion question) {
        if (reports == null || question == null || question.recognition != Recognition.READY) {
            return Collections.emptyList();
        }
        List<ReportListItem> matches = new ArrayList<>();
        for (ReportListItem item : reports) {
            if (item == null || !"ACTIVE".equalsIgnoreCase(item.status)) continue;
            if (question.zone != null && !question.zone.id.equals(item.zoneId)) continue;
            if (question.blockedRoadsOnly && !"BLOCKED_ROAD".equalsIgnoreCase(item.incidentType)) continue;
            matches.add(item);
        }
        return matches;
    }

    public static EmptyResult emptyResult(List<ReportListItem> publishedReports, ParsedQuestion question) {
        if (question == null || question.recognition != Recognition.READY) return EmptyResult.NONE;
        if (question.zone != null) return EmptyResult.NO_ZONE_MATCHES;
        if (publishedReports == null || publishedReports.isEmpty()) return EmptyResult.NO_PUBLISHED_REPORTS;
        if (question.blockedRoadsOnly) return EmptyResult.NO_BLOCKED_ROADS;
        return EmptyResult.NO_ACTIVE_REPORTS;
    }

    private static Set<String> aliases(ZoneReference zone) {
        Set<String> result = new LinkedHashSet<>();
        addAlias(result, zone.id);
        addAlias(result, zone.name);

        if (zone.name != null) {
            addAlias(result, PARENTHETICAL.matcher(zone.name).replaceAll(" "));
            Matcher parenthetical = PARENTHETICAL.matcher(zone.name);
            while (parenthetical.find()) addAlias(result, parenthetical.group(1));
        }

        String abbreviationSource = String.valueOf(zone.id) + " " + String.valueOf(zone.name);
        Matcher abbreviation = ABBREVIATION.matcher(abbreviationSource);
        while (abbreviation.find()) addAlias(result, abbreviation.group(1));

        if ("GATE".equalsIgnoreCase(zone.zoneType)) {
            String normalizedId = normalize(zone.id);
            if (normalizedId.startsWith("gate ")) {
                String gateName = normalizedId.substring("gate ".length()).trim();
                if (!gateName.isEmpty()) addAlias(result, gateName + " gate");
            }
            String normalizedName = normalize(zone.name);
            if (normalizedName.endsWith(" gate")) {
                String prefix = normalizedName.substring(0, normalizedName.length() - " gate".length());
                if (prefix.matches("(?:[a-z]\\s+)+[a-z]?")) {
                    addAlias(result, prefix.replace(" ", "") + " gate");
                }
            }
        }
        result.remove("");
        return result;
    }

    private static boolean containsAny(String normalized, String... phrases) {
        for (String phrase : phrases) if (containsPhrase(normalized, normalize(phrase))) return true;
        return false;
    }

    private static boolean containsPhrase(String normalizedText, String normalizedPhrase) {
        if (normalizedText == null || normalizedText.isEmpty() || normalizedPhrase == null || normalizedPhrase.isEmpty()) return false;
        return (" " + normalizedText + " ").contains(" " + normalizedPhrase + " ");
    }

    private static void addAlias(Set<String> aliases, String value) {
        String normalized = normalize(value);
        if (!normalized.isEmpty()) aliases.add(normalized);
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).replace("&", " and ")
            .replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
    }
}
