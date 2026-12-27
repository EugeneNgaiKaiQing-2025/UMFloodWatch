# Integration contract

Updated 27 December 2026. The user currently owns M01–M05. Prior Developer A/Developer B responsibilities are historical. Preserve previous teammate work and recorded contributions.

## Architecture and screen boundaries

`MainActivity` owns Map, Reports, Incident, Alerts and Profile destinations. Pass Firestore document IDs between screens. Avoid putting private report content, user identifiers or photo bytes into navigation arguments. Keep writes in repositories and validation policies.

| Module | Reads | Writes | Boundary |
| --- | --- | --- | --- |
| M01 Auth/profile | `users/{uid}`, permitted zone references | Own profile fields only | Firebase Authentication establishes identity. New profile category follows exact email domain. Stored role is metadata and never grants authority. |
| M02 map | `campus_zones`, published `public_reports`, own subscriptions | None to authoritative risk data | Missing, stale and unrecognized conditions render UNKNOWN. Bundled coordinates are references only. |
| M03 reporting | Zones, own `flood_reports`, published public reports and own vote | New owner-private report and one vote at own path | New report starts PENDING and ACTIVE with null AI fields. Local photo path is development-only. |
| M04 AI/advisory | Owner report/photo in local emulator adapter; public reports; Open-Meteo | Emulator adapter updates only verification status, summary and null AI severity | No production model service, public publisher, authoritative zone write or incident resolution. |
| M05 alerts | Active alerts, zones, public active reports, own subscription profile | Local read/unread preferences only | Android notification is foreground-only. `ACTION_DIAL` leaves confirmation to the user. |

## Shared paths and values

- `users/{uid}` contains `name`, `role`, `commuteMode`, `subscribedZoneIds`, `createdAt`. Roles are STUDENT, STAFF or VISITOR. Commute values are WALKING, DRIVING or MOTORCYCLING. A maximum of five unique existing zone IDs is allowed.
- `campus_zones/{zoneId}` is authoritative reference/status data. Zone status values are UNKNOWN, SAFE, CAUTION or UNSAFE. Clients are read-only.
- `flood_reports/{reportId}` is private to the owner. Incident types are FLOOD, BLOCKED_ROAD and FALLEN_TREE. Reported severity is LOW, MEDIUM or HIGH. `estimatedWaterLevelCm` is optional and applies only to FLOOD. `verificationStatus` is PENDING, ANALYZED, REVIEW_REQUIRED or FAILED. Incident `status` is ACTIVE or RESOLVED.
- `flood_reports/{reportId}/votes/{uid}` uses one create-only vote, CONFIRM or CLEARED. A vote is feedback, never an incident resolution.
- `public_reports/{reportId}` is a minimized published projection. It omits reporter identity, private description, exact location and photo path. Only a future trusted publisher may create it.
- `alerts/{alertId}` has source, zone, optional report and alternative zone references, expiry and active state. Clients do not create official alerts.
- `emergency_contacts/{contactId}` and `weather_data/{zoneId}` are authoritative shared collections, read-only to clients. Current Open-Meteo weather is fetched and cached locally rather than written to `weather_data`.

Full fields and local rules are in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md). The Firestore Emulator test contract is in `tools/firestore-tests`.

## Report and AI lifecycle

1. A verified UM student or staff password account chooses a zone/type/severity, enters a description, and captures/selects a photo.
2. The app corrects supported EXIF orientation, removes metadata by JPEG re-encoding, and caps the development image at 2 MB in app-private files.
3. The app creates the owner's `flood_reports/{reportId}` document with a matching private `photoPath`, PENDING, ACTIVE, null `aiSeverity` and `aiSummary`, and server timestamps. Duplicate in-flight submissions are stopped and recent similar owner reports are warned about.
4. In emulator mode only, the trusted local adapter checks the verified token, owner UID and report state, sends bytes to the local model, and writes only `verificationStatus`, `aiSummary`, null `aiSeverity` and `updatedAt`.
5. AI can produce ANALYZED or REVIEW_REQUIRED, or FAILED on service errors. It cannot estimate water depth, publish reports, resolve incidents or set zone status.
6. A future reviewed trusted process would create a sanitized `public_reports` projection and maintain incident/zone status independently. That process is not implemented or deployed.

A local image path and model service do not provide cross-device production photo access. Do not interpret a private report as published.

## Rule and query boundary

The deployed production rules are from the previously approved release. The local proposed rules add M01 profile/domain and verification restrictions plus a narrowly scoped get of an existing own vote for an active published report, with no list, update or delete. This newer source has passed local rules tests but has not been deployed.

Private list reads require owner-constrained queries and a limit of 1–100. Public report queries constrain `publicationStatus == PUBLISHED` and are bounded. Alerts are bounded and filtered for active/expiry state in the app. No client can mutate AI fields, authoritative campus status, public projection, official alerts, contacts, weather or resolution status.

## Notification and alternatives boundary

Firestore alert records are visible in-app. Android notifications are local, foreground-only, preference-filtered, and require OS permission. No FCM registration, sender backend or background delivery exists. Gate alternatives rank current status and published report counts; they do not calculate road geometry, turn-by-turn directions, travel time or a guaranteed safe route. Stale, future-dated, missing and unknown zone states remain UNKNOWN.

## Unresolved dependencies

- Private cloud photo storage with controlled access and an authorized upload/signing boundary
- Production trusted AI moderation and sanitized public publication
- Human/trusted incident resolution and authoritative zone-status ownership
- FCM token handling and a trusted remote sender
- Field verification of campus entrances, risk data and emergency contacts
- UM-specific validation of the selected flood-image model
- Controlled client/UI load testing and fuller offline cache tests

No billing, production rules deployment or production dataset write is included in the current Phase 6–10 work.
## M01 account identity and permission addendum · 27 December 2026

`AccountClassification` is the client display/category source. Firestore independently evaluates Auth provider, `request.auth.token.email`, and `email_verified`. New profile roles must match an exact primary UM domain or VISITOR. `role` remains descriptive and immutable to clients. A missing profile can be recovered on the same UID without replacing an existing profile. Unverified password users can recover and update permitted basic fields. Verified email is required for subscription writes. Reporting and voting require a verified UM student/staff account. Guests have no persistent profile or subscriptions. Existing legacy profiles remain intact and are not mass migrated.

The local proposed rules include the M01 contract above and differ from production. No deployment was made. Production alignment requires separate review and approval.
