# Current implementation audit

> Historical implementation snapshot from before the shared cloud Demo. See [current release verification](SHARED_DEMO_TESTING.md).

Audit date 28 December 2026. Status is based on repository source, XML layouts, emulator tests, and recorded UI smoke evidence. Production readiness is assessed separately from local implementation.

## FR1.1 — Authentication — PARTIALLY IMPLEMENTED

- Intended behavior: register, sign in, sign out, guest access, password reset, and email verification.
- Actual behavior: Firebase Auth email/password and anonymous flows are integrated with Profile. Validation, recovery, verification refresh, and friendly failure messages are present.
- Source/UI: AccountRepository.java, AccountClassification.java, ProfileViewModel.java, ProfileFragment.java, fragment_profile.xml, dialog_account_form.xml, account_strings.xml.
- Data/dependencies: Firebase Authentication; profile metadata uses users/{uid}.
- Evidence: M01 Auth/Firestore emulator integration and account-classification JVM tests passed. Earlier emulator UI evidence covers sign-in, registration, verification, guest entry, and session restoration.
- Limits/readiness: Production login was previously exercised. Production password reset and verification-link completion were not re-tested in this audit. No UM SSO is implemented. Full production email verification remains unverified.

## FR1.2 — Campus profile — PARTIALLY IMPLEMENTED

- Intended behavior: create and recover the signed-in user's profile and allow permitted profile edits.
- Actual behavior: owner profile loading, safe missing-document recovery, name updates, commute selection, and subscription editing are implemented.
- Source/UI: AccountRepository.java, ProfileViewModel.java, ProfileFragment.java, fragment_profile.xml, dialog_account_form.xml.
- Data/dependencies: users/{uid} and campus_zones/{zoneId}; Firebase Auth and Cloud Firestore.
- Evidence: M01 emulator integration and profile UI smoke evidence are recorded in docs/TESTING.md.
- Limits/readiness: Production rules predate current local role-binding refinements. Profile editing exists, but a fresh production edit was not part of this audit.

## FR1.3 — Commute mode and subscriptions — PARTIALLY IMPLEMENTED

- Intended behavior: persist a commute mode and subscribe to campus zones.
- Actual behavior: Walking, Driving, and Motorcycling preferences persist to the owner's profile. Subscription IDs are bounded to five and validated.
- Source/UI: ProfileViewModel.java, ProfileFragment.java, AccountRepository.java.
- Data/dependencies: users/{uid}.commuteMode, users/{uid}.subscribedZoneIds, and campus_zones reads.
- Evidence: M01 emulator integration covers preference and subscription writes. Earlier production testing confirmed commute persistence.
- Limits/readiness: No production campus-zone records were visible in the audit, so production subscription selection cannot be completed against live zones.

## FR2.1 — Interactive campus map — PARTIALLY IMPLEMENTED

- Intended behavior: display UM campus zones and their reported conditions on an interactive map.
- Actual behavior: MapLibre renders a campus map with bundled approximate references and reads permitted Firestore zone and report sources.
- Source/UI: MapFragment.java, CampusMapRepository.java, CampusMapViewModel.java, CampusMapEntry.java, CampusMapPolicy.java, fragment_campus_map.xml.
- Data/dependencies: campus_zones, public_reports, owner-scoped flood_reports, and users. MapLibre and OpenFreeMap/OpenStreetMap tiles.
- Evidence: M02 emulator integration and Phase 10 map smoke evidence.
- Limits/readiness: Bundled points are approximate, initially UNKNOWN, and not production-imported. Field-surveyed entrance data and live production zones were not evidenced.

## FR2.2 — Search, location, filters, and details — PARTIALLY IMPLEMENTED

- Intended behavior: find campus zones, filter travel mode, show current location, and inspect map details.
- Actual behavior: zone search, travel-mode filters, optional location permission, map recentering, list view, and zone/report detail sheets are implemented.
- Source/UI: MapFragment.java, CampusMapPolicy.java, fragment_campus_map.xml.
- Data/dependencies: bundled zone asset and M02 Firestore paths; MapLibre and Android location services.
- Evidence: M02 integration and UI smoke cover search/filter logic, permission flow, marker/list details, rotation, and offline fallback.
- Limits/readiness: Fresh location use requires permission and device services. Search/detail screenshots are incomplete. Approximate bundled points are not verified entrances.

## FR2.3 — Campus-zone subscriptions — PARTIALLY IMPLEMENTED

- Intended behavior: save selected zones for later notices.
- Actual behavior: profile subscription IDs are bounded and read by map/alert components.
- Source/UI: AccountRepository.java, ProfileFragment.java, ProfileViewModel.java, MapFragment.java, AlertsFragment.java.
- Data/dependencies: users/{uid}.subscribedZoneIds and campus_zones.
- Evidence: M01/M02 emulator tests cover subscription validation and source paths.
- Limits/readiness: Production has no visible campus_zones records and no notification backend. Production subscription selection and delivery are unavailable.

## FR3.1 — Incident submission — PARTIALLY IMPLEMENTED

- Intended behavior: submit an incident with zone, type, severity, description, optional location, and photo.
- Actual behavior: validated form creates an owner-private report. Photos are compressed, orientation-corrected, stripped of metadata, and saved in app-private storage.
- Source/UI: ReportIncidentFragment.java, ReportRepository.java, ReportPolicy.java, LocalPhotoStorage.java, fragment_report_incident.xml.
- Data/dependencies: reads campus_zones and writes flood_reports/{reportId}. Firebase Auth/Firestore, Android photo picker/camera, and location APIs.
- Evidence: M03 Auth/Firestore emulator integration, report-policy tests, and UI smoke evidence.
- Limits/readiness: Photo paths are local references and are not shared. No production zones were visible. No trusted publisher or resolution process exists.

## FR3.2 — Community voting — PARTIALLY IMPLEMENTED

- Intended behavior: let eligible users submit one confirmation or clearance vote per report.
- Actual behavior: vote document ID is bound to caller UID and create-only rules prevent replacement or duplicate creation. UI feedback may be stored locally.
- Source/UI: ReportRepository.java, ReportsFragment.java, ReportPolicy.java, item_report.xml.
- Data/dependencies: flood_reports/{reportId}/votes/{uid} and report visibility checks.
- Evidence: Firestore policy suite and M03 emulator integration cover duplicate and unauthorized writes.
- Limits/readiness: No trusted vote aggregation or incident-resolution authority exists. A vote is not an official status change.

## FR3.3 — Public and personal report feeds — PARTIALLY IMPLEMENTED

- Intended behavior: browse published reports and the signed-in user's own reports.
- Actual behavior: public, personal, and advisory tabs use different query paths and filters.
- Source/UI: ReportsFragment.java, ReportFeedAdapter.java, ReportListItem.java, ReportRepository.java, fragment_reports.xml.
- Data/dependencies: public_reports for published items and owner-filtered flood_reports for personal items.
- Evidence: M03 emulator integration and UI smoke evidence.
- Limits/readiness: No production public_reports collection was visible. There is no trusted projection publisher, and pagination/refresh behavior is limited.

## FR4.1 — Image assessment — EMULATOR ONLY

- Intended behavior: assess a submitted report photo and expose bounded, reviewable AI output.
- Actual behavior: a pinned CPU image classifier is called through a local Node adapter. The adapter authenticates an owner and requires an active owned report plus both Firebase emulators.
- Source/UI: LocalAssessmentClient.java, tools/local-services/server.cjs, tools/local-services/model_service.py, tools/firestore-tests/m04.integration.test.cjs.
- Data/dependencies: local photo service and flood_reports assessment fields; local Python/PyTorch model and Firebase Admin SDK pointed to emulators.
- Evidence: M04 emulator integration passed with one synthetic JPEG. M04 policy tests passed 4/4.
- Limits/readiness: The Android production-connected build does not call this adapter. No UM image-dataset evaluation or production inference service exists. AI cannot set severity or safety status.

## FR4.2 — Information and flood advisory — PARTIALLY IMPLEMENTED

- Intended behavior: summarize report/zone context with uncertainty and source boundaries.
- Actual behavior: deterministic rule-based advisory text distinguishes missing, stale, and reported information.
- Source/UI: AdvisoryPolicy.java, ReportsFragment.java, Advisory tab in fragment_reports.xml.
- Data/dependencies: app report and zone records; no generative AI service.
- Evidence: advisory policy tests and UI smoke assertions.
- Limits/readiness: Informational only. It cannot resolve reports and is not a safety prediction. Production data is absent.

## FR4.3 — Weather information — PARTIALLY IMPLEMENTED

- Intended behavior: show weather context relevant to campus flooding.
- Actual behavior: Open-Meteo precipitation/current and forecast values display source, timestamp, cache status, and heuristic wording.
- Source/UI: WeatherRepository.java, ReportsFragment.java, fragment_reports.xml.
- Data/dependencies: Open-Meteo over HTTPS and local cache. Firestore weather_data is not the current client source.
- Evidence: Android UI smoke checked weather display and advisory wording.
- Limits/readiness: Rainfall is not a flood prediction, live road condition, or official warning. Network and source freshness can vary.

## FR5.1 — Alerts — PARTIALLY IMPLEMENTED

- Intended behavior: list active official alerts and notify users.
- Actual behavior: active Firestore alerts are displayed. Foreground changes can create local Android notifications.
- Source/UI: AlertsFragment.java, AlertRepository.java, AlertListAdapter.java, AlertListItem.java, fragment_alerts.xml.
- Data/dependencies: alerts plus zone/report reads used for summaries; Firebase Auth/Firestore and Android notification permission.
- Evidence: UI smoke verified tabs and notification permission state.
- Limits/readiness: No production alerts were visible, no alert-authoring backend exists, and FCM/background remote delivery is not implemented.

## FR5.2 — Alternative gates — PARTIALLY IMPLEMENTED

- Intended behavior: present alternative campus gates with condition context.
- Actual behavior: candidates rank from fresh status and active published-report counts, with explicit UNKNOWN/stale wording.
- Source/UI: RouteAlternativeCalculator.java, AlertRepository.java, AlertsFragment.java, fragment_alerts.xml.
- Data/dependencies: campus_zones and public_reports.
- Evidence: route-policy JVM tests and UI smoke verified mode selection and candidate wording.
- Limits/readiness: No route geometry, turn-by-turn navigation, ETA, live road closure source, or guaranteed safe route. Production data was absent.

## FR5.3 — Emergency contacts — PARTIALLY IMPLEMENTED

- Intended behavior: present actionable emergency and campus support contacts.
- Actual behavior: source-linked contact cards use Android ACTION_DIAL.
- Source/UI: AlertsFragment.java, AlertListItem.java, fragment_alerts.xml.
- Data/dependencies: contact entries are currently local/static. Android dial intent.
- Evidence: UI smoke opened the Contacts tab and reviewed source-linked cards.
- Limits/readiness: Numbers and operational ownership require UM confirmation before release. Calls require user confirmation. emergency_contacts is not currently read by the app.

## NFR01 — Performance — PARTIALLY IMPLEMENTED

- Intended behavior: keep map/data interactions responsive under representative concurrent use.
- Actual behavior: a local Firestore Emulator REST harness issued 100 reads each to campus_zones and alerts.
- Source/dependencies: tools/firestore-tests/performance.cjs, Node.js, Firestore Emulator.
- Evidence: historical result was 100/100 requests per endpoint with zero errors. p50/p95 values are in docs/TESTING.md.
- Limits/readiness: The test bypassed Firestore security rules and Android networking. It is not production-load evidence and is not tied to a defined service-level target.

## NFR02 — Offline resilience — PARTIALLY IMPLEMENTED

- Intended behavior: retain useful, clearly labelled information when connectivity is unavailable.
- Actual behavior: bundled UNKNOWN zone references, offline status, and cached Firestore data support limited read-only map/list use.
- Source/UI: MapFragment.java, CampusMapRepository.java, fragment_campus_map.xml.
- Evidence: Phase 10 UI smoke captured offline map/list fallback.
- Limits/readiness: First-launch offline behavior, cached-data freshness on every screen, photos, report submission, alert delivery, weather, and map tiles are not guaranteed offline.
