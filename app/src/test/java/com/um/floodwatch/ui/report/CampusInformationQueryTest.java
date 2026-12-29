package com.um.floodwatch.ui.report;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public final class CampusInformationQueryTest {
    private List<CampusInformationQuery.ZoneReference> zones() {
        List<CampusInformationQuery.ZoneReference> zones = new ArrayList<>();
        zones.add(new CampusInformationQuery.ZoneReference("gate-kl", "KL Gate", "GATE"));
        zones.add(new CampusInformationQuery.ZoneReference("gate-pj", "P.J. Gate", "GATE"));
        zones.add(new CampusInformationQuery.ZoneReference("gate-damansara", "Damansara Gate", "GATE"));
        zones.add(new CampusInformationQuery.ZoneReference("faculty-fsktm",
            "Faculty of Computer Science & Information Technology (FSKTM)", "FACULTY"));
        for (int number = 1; number <= 13; number++) {
            zones.add(new CampusInformationQuery.ZoneReference("college-kk" + number,
                "Kolej Kediaman Test (KK" + number + ")", "COLLEGE"));
        }
        return zones;
    }

    private CampusInformationQuery.ParsedQuestion parse(String text) {
        return CampusInformationQuery.parse(text, zones());
    }

    @Test public void parsesGateAliasesFullNamesIdsAndWhitespaceWithoutCaseSensitivity() {
        assertEquals("gate-kl", parse("  kl gate  ").zone.id);
        assertEquals("gate-pj", parse("PJ Gate").zone.id);
        assertEquals("gate-damansara", parse("is Damansara Gate flooded?").zone.id);
        assertEquals("faculty-fsktm", parse("fsktm").zone.id);
        assertEquals("faculty-fsktm", parse("Any reports at Faculty of Computer Science & Information Technology (FSKTM)?").zone.id);
        assertEquals("gate-kl", parse("gate-kl").zone.id);
    }

    @Test public void kkAbbreviationsAndIdsUseWholeTokenMatching() {
        for (int number = 1; number <= 13; number++) {
            assertEquals("college-kk" + number, parse("KK" + number).zone.id);
            assertEquals("college-kk" + number, parse("college-kk" + number).zone.id);
        }
        assertEquals("college-kk1", parse("How are reports at KK1?").zone.id);
        assertEquals("college-kk10", parse("How are reports at KK10?").zone.id);
        assertEquals("college-kk11", parse("kk11").zone.id);
        assertFalse(parse("KK10").zone.id.equals("college-kk1"));
    }

    @Test public void recognizesIntentAndSeparatesEmptyFromUnrecognizedInput() {
        assertEquals(CampusInformationQuery.Recognition.EMPTY, parse("  \t ").recognition);
        assertEquals(CampusInformationQuery.Recognition.UNRECOGNIZED, parse("abcdefg").recognition);
        assertTrue(parse("Are there any reports at KL Gate?").zone != null);
        assertTrue(parse("Any active incident reports?").allActiveReports);
        assertTrue(parse("Blocked roads").blockedRoadsOnly);
        assertTrue(parse("Nearby incidents").nearby);
        assertTrue(parse("Show all reports").allActiveReports);
    }

    @Test public void filteringReplacesResultsAndExcludesInactiveOrOtherZones() {
        List<ReportListItem> reports = Arrays.asList(
            item("kl-1", "gate-kl", "FLOOD", "ACTIVE"),
            item("fsktm-1", "faculty-fsktm", "FLOOD", "ACTIVE"),
            item("kk10-1", "college-kk10", "FLOOD", "ACTIVE"),
            item("kl-road", "gate-kl", "BLOCKED_ROAD", "ACTIVE"),
            item("kl-expired", "gate-kl", "FLOOD", "EXPIRED"));

        assertEquals(Arrays.asList("kl-1", "kl-road"), ids(CampusInformationQuery.filterActive(reports, parse("KL Gate"))));
        assertEquals(Arrays.asList("fsktm-1"), ids(CampusInformationQuery.filterActive(reports, parse("FSKTM"))));
        assertEquals(Arrays.asList("kk10-1"), ids(CampusInformationQuery.filterActive(reports, parse("KK10"))));
        assertEquals(Arrays.asList("kl-road"), ids(CampusInformationQuery.filterActive(reports, parse("Blocked roads"))));
        assertEquals(Arrays.asList("kl-1", "fsktm-1", "kk10-1", "kl-road"),
            ids(CampusInformationQuery.filterActive(reports, parse("Show all reports"))));
        assertTrue(CampusInformationQuery.filterActive(reports, parse("abcdefg")).isEmpty());
        assertNull(parse("abcdefg").zone);
    }

    @Test public void emptyDataStatesRemainDistinctFromEmptyAndUnrecognizedQuestions() {
        CampusInformationQuery.ParsedQuestion all = parse("Show all reports");
        CampusInformationQuery.ParsedQuestion zone = parse("KK10");
        CampusInformationQuery.ParsedQuestion roads = parse("Blocked roads");
        assertEquals(CampusInformationQuery.EmptyResult.NO_PUBLISHED_REPORTS,
            CampusInformationQuery.emptyResult(Collections.emptyList(), all));
        assertEquals(CampusInformationQuery.EmptyResult.NO_ZONE_MATCHES,
            CampusInformationQuery.emptyResult(Arrays.asList(item("other", "gate-kl", "FLOOD", "ACTIVE")), zone));
        assertEquals(CampusInformationQuery.EmptyResult.NO_ZONE_MATCHES,
            CampusInformationQuery.emptyResult(Collections.emptyList(), zone));
        assertEquals(CampusInformationQuery.EmptyResult.NO_BLOCKED_ROADS,
            CampusInformationQuery.emptyResult(Arrays.asList(item("flood", "gate-kl", "FLOOD", "ACTIVE")), roads));
        assertEquals(CampusInformationQuery.EmptyResult.NO_ACTIVE_REPORTS,
            CampusInformationQuery.emptyResult(Arrays.asList(item("old", "gate-kl", "FLOOD", "EXPIRED")), all));
        assertEquals(CampusInformationQuery.EmptyResult.NONE,
            CampusInformationQuery.emptyResult(Collections.emptyList(), parse("  ")));
        assertEquals(CampusInformationQuery.EmptyResult.NONE,
            CampusInformationQuery.emptyResult(Collections.emptyList(), parse("abcdefg")));
    }

    private ReportListItem item(String id, String zoneId, String type, String status) {
        return new ReportListItem(id, zoneId, zoneId, type, "MEDIUM", status, "UNVERIFIED",
            null, null, true, 0, 0, true, "UNVERIFIED", false, null, null, null, null, null, null);
    }

    private List<String> ids(List<ReportListItem> items) {
        List<String> ids = new ArrayList<>();
        for (ReportListItem item : items) ids.add(item.id);
        return ids;
    }
}
