# Integration contract

## Shared Demo v1.1.3

The shared APK uses Firebase Authentication and Firestore for identity, reports, subscriptions and public summaries. It sends photos over HTTPS to the Cloudflare Worker. The Worker checks the Firebase identity and report ownership, sanitizes photos, calls Gemma 4, and retains photos and results in private KV for 24 hours.

Verified UM and Visitor accounts upload photos for their own formal reports. An explicitly granted Visitor can also submit up to two DEMO reports. The appointed UM Reviewer uses the app to approve or reject with a private audit record. Approval writes a minimized summary for Public. A DEMO approval creates an expired TEST ONLY summary without a map marker or alert. The `QA-113 ` private acceptance prefix permits rejection only. The original photo and AI assessment remain private. Automated publication is disabled. [Worker guide](../tools/shared-demo-worker/README.md) · [Reviewer workflow](REVIEWER_APP_HANDOFF.md) · [Production rules](firebase/production.rules) · [Verification results](SHARED_DEMO_TESTING.md)

## Public report lifecycle in v1.1.4

The 1.1.4 app uses one submission form. Verified UM and Visitor accounts submit into the same review queue. Reviewers publish checked reports manually. Previously marked synthetic fixtures retain their existing classification. The QA prefix remains eligible for private rejection.

The Public feed and public Map layer show active reports for 72 hours from publication. The app calculates the deadline from the server's `publishedAt` timestamp and refreshes as deadlines pass. Firestore denies further voting at the deadline, and the manual tally applies the same window. Archived records remain available for review. The public query uses the composite index in [production indexes](firebase/production.indexes.json).

An appointed Reviewer can choose **Manage published reports → Withdraw from Public** and enter a reason. The transaction withdraws the public projection, deactivates its linked report alert when present and creates a private `report_withdrawals` audit record. The original submission and earlier review decision remain available as history.

## Historical local DEV contract

The remaining sections describe the earlier Emulator-based implementation.

Updated 28 December 2026. The user currently owns M01–M05. Prior Developer A/Developer B responsibilities are historical. Preserve previous teammate work and recorded contributions.

## Architecture and screen boundaries

`MainActivity` owns Map, Reports, Incident, Alerts and Profile destinations. Pass Firestore document IDs between screens. Avoid putting private report content, user identifiers or photo bytes into navigation arguments. Keep writes in repositories and validation policies.

| Module | Reads | Writes | Boundary |
| --- | --- | --- | --- |
| M01 Auth/profile | `users/{uid}`, permitted zone references | Own profile fields only | Firebase Authentication establishes identity. New profile category follows exact email domain. Stored role is metadata and never grants authority. |
| M02 map | `campus_zones`, published `public_reports`, own subscriptions | None to authoritative risk data | Missing, stale and unrecognized conditions render UNKNOWN. Bundled coordinates are references only. |
| M03 reporting | Zones, own `flood_reports`, published public reports and own vote | New owner-private report and one vote at own path | New report starts PENDING and ACTIVE with null AI fields. Photo is stored app-private first. The Emulator build can submit it to the local adapter. Votes are create-only and report owners cannot vote on their own reports. |
| M04 AI/advisory | Owner report/photo in local emulator adapter; public reports; Open-Meteo | Emulator adapter persists structured assessment and may automatically create a sanitized community projection plus `COMMUNITY_ADVISORY`. Local moderator token retains exception publication, synthetic-demo marking, resolution and zone review. | No production model service, trusted production publisher, moderator identity system, production incident resolution or production zone writer. AI cannot set severity, resolve, set SAFE or change authoritative zone statuses. |
| M05 alerts | Active alerts, zones, public active reports, own subscription profile | Local read/unread preferences only | Android notification is foreground-only. `ACTION_DIAL` leaves confirmation to the user. |

## Shared paths and values

- `users/{uid}` contains `name`, `role`, `commuteMode`, `subscribedZoneIds`, `createdAt`. Roles are STUDENT, STAFF or VISITOR. Commute values are WALKING, DRIVING or MOTORCYCLING. A maximum of five unique existing zone IDs is allowed.
- `campus_zones/{zoneId}` is authoritative reference/status data. Zone status values are UNKNOWN, SAFE, CAUTION or UNSAFE. Clients are read-only.
- `flood_reports/{reportId}` is private to the owner. Incident types are FLOOD, BLOCKED_ROAD and FALLEN_TREE. Reported severity is LOW, MEDIUM or HIGH and remains separate from AI output. `estimatedWaterLevelCm` is optional and applies only to FLOOD. `aiAssessment` stores modelLabel, confidence, modelId, modelVersion, assessedAt and status. Incident `status` is ACTIVE, EXPIRED or RESOLVED.
- `flood_reports/{reportId}/votes/{uid}` uses one create-only vote, CONFIRM or CLEARED. The reporter is ineligible. Counts are recomputed by the trusted local adapter. Votes never resolve incidents or establish safety.
- `public_reports/{reportId}` is a minimized community projection. It omits reporter identity, private description, exact location and photo path. Only a trusted backend can create it. Publication is not official UM verification.
- `public_reports/{reportId}` may also contain server-maintained `confirmCount`, `clearedCount`, and `votesUpdatedAt`. Client writes to these totals are forbidden. The local Emulator adapter recomputes totals from create-only votes after a verified member requests aggregation.
- `alerts/{alertId}` has source, zone, optional report and alternative zone references, expiry and active state. Clients do not create official alerts.
- `emergency_contacts/{contactId}` and `weather_data/{zoneId}` are authoritative shared collections, read-only to clients. Current Open-Meteo weather is fetched and cached locally rather than written to `weather_data`.

Full fields and local rules are in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md). The Firestore Emulator test contract is in `tools/firestore-tests`.

## Report and AI lifecycle

1. A verified UM student or staff password account chooses a valid zone/type/severity, enters a description, and captures/selects a photo.
2. The app corrects supported EXIF orientation, removes metadata by JPEG re-encoding, and caps the development image at 2 MB in app-private files.
3. The app creates the owner's `flood_reports/{reportId}` document with a matching private `photoPath`, PENDING, ACTIVE, null `aiSeverity` and `aiSummary`, and server timestamps. Duplicate in-flight submissions are stopped and recent similar owner reports are warned about.
4. In Emulator mode only, the user explicitly starts assessment from the owner report detail. The Android client sends the private JPEG and Firebase ID token to the local adapter. The adapter checks the verified token, owner UID, report schema and zone, strips image metadata, stores a private development copy and calls the pinned CPU model.
5. The private report receives structured model output and a bounded summary. User-reported severity remains unchanged, `aiSeverity` remains null, and no water depth, location validation or safety conclusion is inferred. Flood labels at the configurable local demonstration threshold can trigger automatic publication. The current threshold is not calibrated for production.
6. A successful eligible AI result transactionally creates one sanitized `public_reports` projection, one expiring `COMMUNITY_ADVISORY` and one idempotency record. Low-confidence, non-flood, unsupported and failed assessments stay private for exception handling. Publication is community-visible and unverified, not official UM verification.
7. Independent verified UM members can create one CONFIRM or CLEARED vote each. The reporter cannot vote. Local configurable demonstration thresholds update community status to COMMUNITY_CONFIRMED, CLEARED_REPORTED or CONFLICTING_EVIDENCE. No vote or threshold changes campus zone status or resolves the report. Stale reports expire. A shell-token-protected manual exception action remains available with reason/source checks.
8. Synthetic demo marking is restricted to the local moderator token and Emulator backend. The exact label `TEST ONLY – Simulated incident` is propagated to public reports, map marker details and community advisories. No source URL is stored for this marker and the Android client cannot create it.

A local image path and model service do not provide cross-device production photo access. The optional private Cloudinary adapter has only mock-HTTP test coverage and is not configured. Do not interpret an AI-assessed private report as published.

## Emulator-only trusted backend endpoints

`tools/local-services/server.cjs` refuses startup unless Firestore is exactly `127.0.0.1:8080` and Auth is exactly `127.0.0.1:9099`. Its model URL must also be HTTP loopback, and the server binds only to `127.0.0.1`. The Android Emulator reaches it through `10.0.2.2:8787`. The Android client calls the report-photo POST and GET routes and the vote-aggregation route only in a Debug build with Firebase Emulator routing enabled.

| Route | Caller and effect |
| --- | --- |
| `POST /v1/reports/{reportId}/photo` | Verified owner token. Accepts a bounded JPEG, strips metadata, stores a private development copy, invokes the local model and persists structured assessment fields. An eligible flood result can automatically create an idempotent sanitized projection and community advisory. `aiSeverity` remains null. |
| `GET /v1/reports/{reportId}/photo` | Verified owner, or verified UM member after publication. Returns private no-store bytes through the adapter. Anonymous users and other callers are denied. |
| `POST /v1/reports/{reportId}/aggregate-votes` | Verified UM member with an existing create-only vote on an active published report. Recomputes the public count fields through the Emulator Admin SDK. |
| `POST /v1/moderation/reports/{reportId}/publish` | Local operator with `FLOODWATCH_LOCAL_MODERATOR_TOKEN`, a review reason and HTTPS source. Creates a minimized public projection, private publication-review record and matching expiring local alert. |
| `POST /v1/moderation/reports/{reportId}/publish-demo` | Local moderator token only. Marks an Emulator report with the exact synthetic label and creates or updates its public projection and advisory without fabricating a source URL. |
| `POST /v1/moderation/expire-stale` | Local moderator token. Marks stale active reports EXPIRED, deactivates their advisory and leaves campus zone status untouched. |
| `POST /v1/moderation/reports/{reportId}/resolve` | Local operator token plus a review reason and HTTPS source. Resolves the source report and deactivates its local alert. |
| `POST /v1/moderation/zones/{zoneId}/status` | Local operator token plus review reason/source/expiry. Accepts UNKNOWN, CAUTION or UNSAFE, and refuses SAFE. |

The token and Emulator Admin access are server-process-only. The client has neither. This is a testable local workflow, not deployed moderation or production authority.

## Rule and query boundary

The deployed production rules are from the previously approved release. The local proposed rules add M01 profile/domain and verification restrictions plus a narrowly scoped get of an existing own vote for an active published report, with no list, update or delete. This newer source has passed local rules tests but has not been deployed.

Private list reads require owner-constrained queries and a limit of 1–100. Public report queries constrain `publicationStatus == PUBLISHED` and are bounded. Alerts are bounded and filtered for active/expiry state in the app. No client can mutate AI fields, authoritative campus status, public projection or vote totals, official alerts, contacts, weather or resolution status. The development backend's server credentials are not shipped in the APK and its Admin writes are restricted to Emulator use.

## Notification and alternatives boundary

Firestore alert records are visible in-app. Community advisory cards are filtered to the signed-in user's subscribed zone IDs. Android notifications are local, foreground-only, subscription-filtered, and require OS permission. Synthetic advisories never produce OS notifications. No FCM registration, sender backend or background delivery exists. Gate alternatives rank current status and published report counts; they do not calculate road geometry, turn-by-turn directions, travel time or a guaranteed safe route. Stale, future-dated, missing and unknown zone states remain UNKNOWN.

## Unresolved dependencies

- Production private photo storage with controlled access and an authorized upload/signing boundary
- Production trusted AI moderation and sanitized public publication. The implemented local moderation workflow is Emulator-only and uses a development token rather than institutional moderator identity.
- Human/trusted incident resolution and authoritative zone-status ownership
- FCM token handling and a trusted remote sender
- Field verification of campus entrances, risk data and emergency contacts
- UM-specific validation of the selected flood-image model
- Controlled client/UI load testing and fuller offline cache tests

No billing, production rules deployment or production dataset write is included in the current Phase 6–10 work. The local Firestore index manifest is empty because the current query shapes use single-field filters; this manifest was not deployed.
## M01 account identity and permission addendum · 27 December 2026

`AccountClassification` is the client display/category source. Firestore independently evaluates Auth provider, `request.auth.token.email`, and `email_verified`. New profile roles must match an exact primary UM domain or VISITOR. `role` remains descriptive and immutable to clients. A missing profile can be recovered on the same UID without replacing an existing profile. Unverified password users can recover and update permitted basic fields. Verified email is required for subscription writes. Reporting and voting require a verified UM student/staff account. Guests have no persistent profile or subscriptions. Existing legacy profiles remain intact and are not mass migrated.

The local proposed rules include the M01 contract above and differ from production. No deployment was made. Production alignment requires separate review and approval.
