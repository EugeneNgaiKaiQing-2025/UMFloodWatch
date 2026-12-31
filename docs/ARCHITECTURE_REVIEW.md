# Architecture review

> Historical architecture review. See the [shared Demo integration summary](INTEGRATION_CONTRACT.md#shared-demo-v100) for current cloud components.

Audit date 28 December 2026. This describes code present in the repository and its observed data paths. Proposed or missing services are identified separately.

## Package and navigation

The Android project has one Java app module under **com.um.floodwatch**. **MainActivity** is the sole activity and hosts five top-level destinations through **NavigationHost** and **WorkspaceDestination**.

- Map uses **MapFragment**.
- Reports uses **ReportsFragment**, with public, my-reports, and advisory tabs.
- Report Incident uses **ReportIncidentFragment**.
- Alerts uses **AlertsFragment**, with alert, route, and contacts tabs.
- Profile uses **ProfileFragment**.

Fragments use XML View Binding. **WorkspaceFragment**, shared layouts, **SafetyStatusBadge**, and resource-backed colours/strings provide shared presentation pieces. Navigation notification intents can open Alerts. Back-stack and state behavior are controlled by **MainActivity**.

## Data and presentation boundaries

- M01 has the clearest lightweight MVVM boundary. **ProfileFragment** observes **ProfileViewModel**; **AccountRepository** performs Firebase Auth and Firestore profile operations. **AccountClassification** is a pure policy helper.
- M02 uses **CampusMapViewModel**, **CampusMapRepository**, **CampusMapPolicy**, and **CampusMapEntry**. **MapFragment** owns MapLibre lifecycle, permission, view interaction, and rendering.
- M03 uses **ReportRepository**, **ReportPolicy**, **LocalPhotoStorage**, feed adapters, and Fragments. UI orchestration and some list/detail rendering remain in Fragments.
- M04 uses **AdvisoryPolicy**, **WeatherRepository**, and **LocalAssessmentClient**. The advisory is part of the Reports screen. Image assessment uses a separate local development adapter.
- M05 uses **AlertRepository**, **RouteAlternativeCalculator**, list models/adapters, and **AlertsFragment**. Foreground notification lifecycle remains in the Fragment.
- There is no dependency-injection framework. Repository construction is feature-local. MVVM consistency is partial across M02–M05.

## Firebase and identity

**FloodWatchApplication** initializes Firebase. The standard build targets the configured project. Debug emulator routing is controlled by a build flag and debug-only configuration. M01 signs in through Firebase Authentication, then reads or safely recovers **users/{uid}** using the Auth UID. Firestore rules are the server-side boundary; client visibility checks do not replace rules.

The current production rules snapshot differs from the uncommitted local proposal. The app's local tests exercise the proposal against Firebase Emulators. No rules deployment is part of this review task.

## Report submission and image storage

M03 validates input, creates an owner-private **flood_reports/{reportId}** document, and may save a compressed, orientation-corrected image in app-private files. The document stores a local path/reference. The image is not uploaded to Cloud Storage and is unavailable on other devices.

Votes use **flood_reports/{reportId}/votes/{uid}**. Rules make vote creation owner-UID-bound and create-only. The UI can retain local vote feedback, while the project has no trusted vote aggregate, public projection publisher, or resolution authority.

## AI processing

**LocalAssessmentClient** is a loopback client for development. **tools/local-services/server.cjs** requires Auth and Firestore emulator environment variables and accepts only the intended test project or a demo project. It verifies the caller, report ownership, active report state, and assessment state before using the local model service. The service stores development photos under an ignored local directory.

No production endpoint is configured in the Android production build. The CPU model was exercised with one synthetic JPEG. Its label and confidence cannot be interpreted as a flood severity, safety decision, publication decision, or incident resolution.

## Map and weather flows

**CampusMapRepository** combines Firestore zones, published reports, the owner's private report query, and a bundled local campus reference dataset. Missing or stale zone status falls back to UNKNOWN. Bundled points are approximate. MapLibre obtains style/tiles from OpenFreeMap/OpenStreetMap endpoints. Cached tiles are not guaranteed offline.

**WeatherRepository** obtains precipitation context directly from Open-Meteo and caches it locally. The UI includes source and freshness wording. The heuristic is not a flood forecast or verified road status.

## Alert and route flows

**AlertRepository** reads active **alerts**, zone records, and published reports. **AlertsFragment** presents the data and may issue a local notification while the app is foregrounded. No service writes official alerts and no FCM sender/token pipeline exists.

**RouteAlternativeCalculator** ranks gate candidates from status freshness and active published-report counts. It does not calculate road geometry, travel time, or a safe path. Contact cards are local/static and open the dialler for user confirmation.

## Offline behavior

Firestore's local cache and the bundled zone references support limited offline reading. The map shows an offline message and can present saved campus references. No guarantee is made for first-launch offline map tiles, media transfer, report writes, current weather, push delivery, or stale report/alert freshness across every screen.

## Integration gaps for independent review

1. Production has no visible **campus_zones**, **public_reports**, or **alerts** root collections. Emulator-only data is not production data.
2. App-private photos have no shared storage path or lifecycle.
3. No trusted service publishes sanitized reports, aggregates votes, or resolves incidents.
4. Local AI adapter is not deployed or called by the production-connected Android app.
5. M05 has no FCM token registration or remote sender.
6. Gate ranking lacks verified road geometry and travel-time data.
7. Firestore location is historically documented as Singapore but was not exposed on the Console data page used in this audit.
8. Production and current local rules differ. Current proposal tests do not prove the production ruleset.
9. Comprehensive per-screen screenshot evidence is incomplete. See the screenshot index for exact coverage.
