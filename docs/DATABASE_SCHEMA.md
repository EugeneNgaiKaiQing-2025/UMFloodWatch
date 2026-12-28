# Database schema and access contract

Updated 28 December 2026. Firestore uses Timestamp for time and GeoPoint for coordinates. Field names match `app/src/main/java/com/um/floodwatch/model` and the tested rules.

## Collections

| Path | Fields and values |
| --- | --- |
| `users/{uid}` | `name`, `role`, `commuteMode`, `subscribedZoneIds`, immutable `createdAt`. Role STUDENT/STAFF/VISITOR. Commute WALKING/DRIVING/MOTORCYCLING. Up to five unique existing zone IDs. |
| `campus_zones/{zoneId}` | `name`, `zoneType`, `location` GeoPoint, pedestrian and vehicle status, `isFloodProne`, optional `latestReportId`, `updatedAt`, optional `expiresAt`. Missing/invalid/stale statuses map UNKNOWN. Clients are read-only. |
| `flood_reports/{reportId}` | Owner-private `userId`, `zoneId`, `incidentType`, `description`, `location` GeoPoint, `photoPath`, `reportedSeverity`, nullable integer `estimatedWaterLevelCm`, nullable `aiSeverity` and `aiSummary`, `verificationStatus`, `status`, `createdAt`, `updatedAt`. |
| `flood_reports/{reportId}/votes/{uid}` | `voteType` CONFIRM/CLEARED and server `createdAt`. Create-only and one per UID. |
| `public_reports/{reportId}` | Minimal projection `zoneId`, `incidentType`, `reportedSeverity`, `createdAt`, `status`, `publicationStatus`, server-maintained `confirmCount`, `clearedCount`, and optional `votesUpdatedAt`. Reporter identity, exact location, private description and photo path are excluded. Clients cannot write aggregate fields. |
| `alerts/{alertId}` | `zoneId`, optional report/alternative references, `title`, `message`, `severity`, `sourceType`, `isActive`, `createdAt`, `expiresAt`. Client read-only. |
| `emergency_contacts/{contactId}` | `departmentName`, `phoneNumber`, `description`. Client read-only. The current M05 screen uses offline literals and linked official sources. |
| `weather_data/{zoneId}` | Existing proposed schema fields are `zoneId`, `rainfallMmLastHour`, `riskLevel`, and `recordedAt`. The app currently fetches Open-Meteo and caches it locally, with no Firestore write. |

## Backend-only local collections

| Path | Purpose and access |
| --- | --- |
| `private_report_assets/{reportId}` | Stores private asset-provider metadata for the emulator-only trusted adapter. No client read/write access. Image bytes stay in ignored local storage by default. An optional authenticated Cloudinary adapter exists but no account is configured. |
| `report_publication_reviews/{reportId}` | Local moderator reason, source URL, and review timestamp recorded by the emulator-only publish action. No client access. |
| `report_resolution_reviews/{reportId}` | Local moderator reason, source, and review timestamp used by the emulator-only resolution endpoint. No client access. |
| `campus_zone_reviews/{reviewId}` | Local moderator source, reason, requested status and expiry for emulator-only zone review. No client access. |

## Shared enums and lifecycle

- Zone type: GATE, FACULTY, COLLEGE, ROAD, WALKWAY.
- Zone status: UNKNOWN, SAFE, CAUTION, UNSAFE.
- Incident type: FLOOD, BLOCKED_ROAD, FALLEN_TREE.
- User-reported severity and alert severity: LOW, MEDIUM, HIGH.
- AI verification: PENDING, ANALYZED, REVIEW_REQUIRED, FAILED.
- Incident status: ACTIVE, RESOLVED. AI or a CLEARED vote cannot resolve an incident.
- Publication status: PUBLISHED for a trusted, minimized public projection.

New client reports must be created by a non-anonymous password user with a verified Auth email on exactly `siswa.um.edu.my` or `um.edu.my`. They begin `verificationStatus=PENDING`, `status=ACTIVE`, `aiSeverity=null`, `aiSummary=null`. The client cannot update or delete a report.

`photoPath` has the proposed format `reports/{uid}/{reportId}/photo.jpg`. The Android app stores the compressed, metadata-stripped original in app-private device storage. When a verified owner explicitly runs the local assessment flow, the emulator-only backend accepts the photo, sanitizes it again, stores a private development copy and writes asset metadata to `private_report_assets`. The default local adapter is machine-local. Optional Cloudinary authenticated storage is implemented behind the backend but has not been configured or account-tested. Photos are never copied into public projections.

The local adapter also exposes authenticated photo retrieval to the owner or a verified UM member only after publication. This endpoint is available only in the Debug Emulator build. It is not a production storage service.

## Access policy

Deny by default. Guests may read permitted signed-in reference/public data but cannot read private reports, create reports, vote, or persist profiles/subscriptions. Registered password users can recover only their own profile and update permitted fields. Subscription writes require verified email. New profile role metadata must match the Auth email domain: `siswa.um.edu.my` is STUDENT, `um.edu.my` is STAFF, and other valid domains are VISITOR. Stored role is not an authorization source. Report and vote writes require a verified password identity on one of the two exact UM domains. Verified visitors cannot report or vote. Users can read an existing own vote when the parent report is active and published, but cannot list the votes subcollection. Clients cannot write authoritative zone status, AI fields, public projections, alert records, contacts, weather data or incident resolution.

Production Firebase rules were deployed after explicit prior approval on 25 December 2026. The current `tools/firestore-tests/firestore.proposed.rules` includes local M01 domain/verification restrictions and a narrowly scoped own-vote get. It differs from the deployed release and has not been deployed. The independent deny-all baseline remains in `tools/firestore-tests/firestore.baseline.rules`. The local adapter requires exact loopback Auth/Firestore Emulator endpoints, uses Emulator Admin SDK access and a separate local moderator token, and requires a publication reason and HTTPS source. Its trusted writes do not change production rules or grant the Android client new Firestore permissions.

## Freshness and privacy

Check `updatedAt`, `expiresAt` and source timestamps before presenting status. Missing, stale or future-dated statuses render UNKNOWN. No empty query, rain heuristic, AI class, report vote or OSM coordinate establishes safety. Restrict personal details, exact coordinates and photos to the owner or an approved trusted processing path.
## M01 account identity addendum · 27 December 2026

- New account categories derive from exact, case-normalized Firebase Auth email domains. `siswa.um.edu.my` is STUDENT, `um.edu.my` is STAFF, other valid email domains are VISITOR, and an anonymous session is GUEST. No manual role selection or UM SSO integration is used.
- Guests do not get a persistent profile or subscription. A registered password user may create/recover only their own profile. Unverified users may update permitted name/commute fields. Subscription updates require verified email.
- Report and vote creation requires a verified password user whose token email domain is exactly `siswa.um.edu.my` or `um.edu.my`. Verified visitors may manage their own profile and subscriptions, and may not report or vote. Staff email conveys no administrative authority.
- New profile role metadata is constrained to the Auth email domain. The stored role is never an authorization source. Existing profile documents and UIDs are preserved without mass migration. Historic role labels are not trusted for permission checks.
- These rules describe the local proposed file. Production retains the previously deployed rules and has not received this refinement.
