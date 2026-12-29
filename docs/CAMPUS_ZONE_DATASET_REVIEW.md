# UM campus map starter dataset review

## Review state

Prepared 26 December 2026 from the bundled review asset. Place names were compared with the Universiti Malaya campus map in the [2025/2026 UM guidebook](https://medicine.um.edu.my/pdf/handbook_ug/GB_MBBS_2025_15102024.pdf#page=76) and corresponding OpenStreetMap objects from the snapshot recorded below. The KK1 display label was subsequently changed on 28 December 2026 at the user’s direction and has not been independently validated. This is a source and schema review. On-campus entrance-point accuracy, naming preferences and suitability for operational use still require UM/team review. No human field verification is claimed.

## Sources and coordinate interpretation

- OpenStreetMap snapshot: 2026-12-26T05:54:49Z. Each object link below resolves to its current OSM page and can change after the snapshot.
- Source data attribution is © OpenStreetMap contributors and is available under the [ODbL](https://www.openstreetmap.org/copyright).
- Ways and relations use the Overpass out-center point. These are useful map reference points and may be the geometric center of a building or road segment. They are not surveyed pedestrian or vehicle entrance coordinates. Node coordinates are exact OSM node points, whose on-site meaning still requires review.
- The UM map identifies PJ Gate, KL Gate, Damansara Gate, faculties, residential colleges and the Main Library/DTC campus area. It labels Pantai Baru Road beside KL Gate. The reviewed source did not confirm a distinct Pantai Gate, so no separate gate or guessed point was added. This preserves the distinction between that road and KL Gate.
- The campus camera center is the center of UM boundary relation [4046604](https://www.openstreetmap.org/relation/4046604), not a gate or an assessed risk location.

## Campus zone references

All starter statuses are UNKNOWN. Every isFloodProne value is false because this review did not find an approved historical hotspot designation. False means “no verified hotspot flag in this starter dataset”. It does not mean safe, dry, or free of past flooding.

| ID | Name | Type | Latitude, longitude | OSM source |
| --- | --- | --- | --- | --- |
| gate-pj | P.J. Gate | GATE | 3.1157800, 101.6510941 | [way 992786252](https://www.openstreetmap.org/way/992786252) |
| gate-kl | KL Gate | GATE | 3.1187642, 101.6630241 | [way 992786254](https://www.openstreetmap.org/way/992786254) |
| gate-damansara | Damansara Gate | GATE | 3.1359957, 101.6577003 | [node 5382882088](https://www.openstreetmap.org/node/5382882088) |
| faculty-fsktm | Faculty of Computer Science & Information Technology (FSKTM) | FACULTY | 3.1284075, 101.6504943 | [way 992791286](https://www.openstreetmap.org/way/992791286) |
| college-kk1 | Kolej Kediaman Tunku Abdul Rahman (KK1) | COLLEGE | 3.1174119, 101.6593829 | [way 1007653223](https://www.openstreetmap.org/way/1007653223) |
| college-kk2 | Kolej Kediaman Tuanku Bahiyah (KK2) | COLLEGE | 3.1176356, 101.6572283 | [way 1007727371](https://www.openstreetmap.org/way/1007727371) |
| college-kk3 | Kolej Kediaman Tuanku Kurshiah (KK3) | COLLEGE | 3.1240943, 101.6504647 | [way 1021004515](https://www.openstreetmap.org/way/1021004515) |
| college-kk4 | Kolej Kediaman Bestari (KK4) | COLLEGE | 3.1250431, 101.6493967 | [relation 18004465](https://www.openstreetmap.org/relation/18004465) |
| college-kk5 | Kolej Kediaman Dayasari (KK5) | COLLEGE | 3.1275159, 101.6585124 | [way 996047856](https://www.openstreetmap.org/way/996047856) |
| college-kk6 | Kolej Kediaman Ibnu Sina (KK6) | COLLEGE | 3.1150023, 101.6550284 | [relation 13372647](https://www.openstreetmap.org/relation/13372647) |
| college-kk7 | Kolej Kediaman Za'ba (KK7) | COLLEGE | 3.1262029, 101.6506193 | [way 1162441098](https://www.openstreetmap.org/way/1162441098) |
| college-kk8 | Kolej Kediaman Kinabalu (KK8) | COLLEGE | 3.1298951, 101.6493220 | [relation 16850845](https://www.openstreetmap.org/relation/16850845) |
| college-kk9 | Kolej Kediaman Tun Syed Zahiruddin (KK9) | COLLEGE | 3.1211905, 101.6454484 | [relation 17087779](https://www.openstreetmap.org/relation/17087779) |
| college-kk10 | Kolej Kediaman Tun Ahmad Zaidi (KK10) | COLLEGE | 3.1311017, 101.6503828 | [way 1031055118](https://www.openstreetmap.org/way/1031055118) |
| college-kk11 | Kolej Kediaman Raja Ungku Aziz (KK11) | COLLEGE | 3.1295165, 101.6608715 | [way 996669810](https://www.openstreetmap.org/way/996669810) |
| college-kk12 | Kolej Kediaman Raja Dr. Nazrin Shah (KK12) | COLLEGE | 3.1254031, 101.6606876 | [way 992786250](https://www.openstreetmap.org/way/992786250) |
| college-kk13 | Kolej Kediaman Ke-13 Universiti Malaya (KK13) | COLLEGE | 3.1203465, 101.6402973 | [relation 14114109](https://www.openstreetmap.org/relation/14114109) |
| road-pantai-baharu-kl-gate | Jalan Pantai Baharu (KL Gate access) | ROAD | 3.1183154, 101.6637808 | [way 1216196188](https://www.openstreetmap.org/way/1216196188) |

KK1 retains OSM way 1007653223 and its existing document ID. Only the display name changed. The requested label is not asserted as an independently verified official name.

## Local landmarks

These three reference landmarks are bundled for map browsing and are not Firestore campus-zone documents. Their displayed status remains UNKNOWN.

| ID | Name | Category | Latitude, longitude | OSM source |
| --- | --- | --- | --- | --- |
| landmark-main-library | Main Library (Perpustakaan Utama) | LIBRARY | 3.1203572, 101.6540619 | [way 263611204](https://www.openstreetmap.org/way/263611204) |
| landmark-dtc | Dewan Tunku Canselor (DTC) | HALL | 3.1214642, 101.6565565 | [way 278144675](https://www.openstreetmap.org/way/278144675) |
| landmark-varsity-lake | Varsity Lake (Tasik Varsiti) | LAKE | 3.1192400, 101.6574797 | [way 278003936](https://www.openstreetmap.org/way/278003936) |

## Data meaning and application behavior

- The asset contains 18 campus-zone references and 3 local landmarks. It contains no reports, alert conditions, incident history, photographs or synthetic current hazards.
- Firestore documents can replace a bundled zone only when a valid shared zone document is returned. A removed or invalid remote document falls back to the bundled reference and its UNKNOWN statuses.
- Walking uses pedestrianStatus. Driving and motorcycling use vehicleStatus. Missing, unrecognized and expired status values render as UNKNOWN.
- Historical hotspot flags use a separate outlined map ring and are described as past-risk metadata. Published active community reports use a separate marker and keep their reported type/severity distinct from authoritative zone status. The public projection does not expose verification state, so the map labels it as a community report whose verification is not shown. A report marker is positioned at the associated zone reference point because the shared public schema does not provide a public precise location.
- Local bundled zones cannot be subscribed to until an authoritative Firestore zone with that ID exists. Signed-in users can subscribe only to shared zones under the existing profile rule. Guests receive read-only map access.
- Firestore offline persistence preserves cached documents when available. The bundled list works on first launch without network. Online map style and vector tiles are not bundled, and no bulk tile download is performed.

## Safe import and approval boundary

The importer defaults to a dry-run summary. npm run test:m02 applies only to the configured local Auth and Firestore Emulator, refuses a non-local emulator endpoint, creates missing test documents only, and never overwrites an existing document. All imported statuses remain UNKNOWN.

No campus documents were uploaded to production. The production campus_zones collection was not changed by Phase 5. Review and explicit approval are still required before any production import. Any future import must use the reviewed IDs and coordinates, preserve UNKNOWN statuses, and have a separate rollback/data-change plan.

## Map renderer attribution

The map uses MapLibre Native Android and the OpenFreeMap Liberty style. Attribution is displayed on the map as OpenFreeMap, OpenMapTiles and OpenStreetMap. The OpenFreeMap [mobile quick-start](https://openfreemap.org/quick_start/) documents MapLibre Native support and the Liberty style URL.
