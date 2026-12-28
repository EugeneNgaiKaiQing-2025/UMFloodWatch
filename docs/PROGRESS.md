# Project progress

> The newest M01 checkpoint is appended at the end of this file. It supersedes earlier same-day M01 test counts and permission notes.

## Phase 6–10 completion checkpoint · 27 December 2026

Following the user's explicit request to continue through Phase 10, completed the independently executable local implementation, regression, performance-check and QA-documentation work for M03–M05. This later checkpoint supersedes earlier Phase 5 notes saying Phase 6 had not begun or that M04/M05 remained untouched. The exact feature boundaries and unresolved requirements remain visible in [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md).

- M03 now has a validated report form, zone/type/severity inputs, optional local photo capture or selection, metadata-stripped compressed app-private images, owner/public feed tabs, filters, and create-only vote handling. A selected zone writes its Firestore document ID. Fresh-location validation and a distant-location fallback protect the report reference. Shared photo storage, trusted publication and vote aggregation remain unavailable.
- M04 has a deterministic report/zone advisory, Open-Meteo precipitation display with source and heuristic wording, and a CPU image-model pipeline behind a loopback-only Node adapter. The adapter requires a verified password user, an owned active report and both Firebase emulators. Its integration check uses one synthetic image. No AI severity or safety decision is written. The Android production-connected build does not use this local adapter.
- M05 has active-alert display, expiry handling, foreground local notifications, status-based gate candidates and source-linked click-to-dial contacts. Remote FCM delivery, road geometry, ETA and guaranteed-safe routing are absent.
- A small lint cleanup localized route mode labels and fixed the route default through Android resources. The UI smoke harness now checks actual advisory/route wording and uses a read-only package permission query supported on API 37. These fixes did not change production rules.
- Visual screenshot review found truncated report filters and long Alerts sub-tab labels. Reflowed the filters, shortened the visible Routes/Contacts labels while keeping full accessibility names, and added smoke assertions confirming the report submit button is fully above bottom navigation after scrolling and Driving can be selected in the route-mode menu.
- Added [TESTING.md](TESTING.md), [FINAL_QA.md](FINAL_QA.md), [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md) and [DEMO_GUIDE.md](DEMO_GUIDE.md). README, setup, project context and the Firestore security review now describe the current local state.

### Final verification

- JDK 21.0.13.1 / Gradle 8.9 `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` passed. The JVM suite passed 21/21. Lint has 0 errors and 11 warnings, comprising eight dependency-version recommendations, one MergeRootFrame suggestion and two surface-background Overdraw notices. Lint emitted existing Kotlin metadata 2.2.0/2.0.0 diagnostics while inspecting MapLibre, then completed successfully.
- Firestore Emulator baseline 4/4, proposed policy 11/11 and validation 10/10 passed. M01, M02, M03 and M04 Auth/Firestore emulator integration passed 1/1 each. The M04 local policy suite passed 4/4. The emulator-only 100-concurrent-user read check sent 100 requests each to `campus_zones` and `alerts`, with 0 errors. `campus_zones` p50/p95 were 641/647 ms; `alerts` p50/p95 were 612/614 ms. This used the Emulator REST API with an owner token and did not exercise Firestore rules, Android network code or production load.
- Android UI smoke passed map launch/navigation, report form/feed, advisory/weather, alert tabs, gate options, contacts, marker/list details, location flow/current marker, landscape layout and offline map/list fallback. Screenshot review confirmed readable filter/sub-tab labels, interactive travel-mode selection and the scrolled report submit control clear of bottom navigation. Evidence is in `artifacts/`. The test retained app data. The emulator initially denied fine-location access and the smoke test accepted the runtime prompt, so fine-location is now granted on that emulator. Portrait and network access were restored.
- Early smoke attempts exposed stale expected text and the removal of `pm check-permission` on API 37. The harness now checks displayed uncertainty/source text and reads permission state from `dumpsys package`. The final smoke passed. No production rules, production documents or billing settings were changed.

The work is on `feature/modules-1-2-3`, uncommitted and unpushed. No production rules deploy, billing change, merge or Phase 11 work occurred. See [FINAL_QA.md](FINAL_QA.md) for outstanding release gates.

## Phase 5 · M02 interactive campus map (AI-assisted draft)

Implemented the MapLibre Native Android map with the OpenFreeMap Liberty style, interactive pan/zoom, responsive portrait/landscape controls, search, walking/driving/motorcycling filters, location permission requested only after the location button is tapped, current-location marker, campus recenter, zone/report selection sheets, profile subscription shortcut and visible map attribution.

Prepared a bundled, reviewable asset with 18 campus zone references and 3 landmarks sourced from an OSM snapshot and cross-checked for names against the UM 2025/2026 campus guidebook. All initial risk states are UNKNOWN. No incident history or synthetic hazards are bundled. No distinct Pantai Gate point was added because the reviewed campus map identifies Pantai Baru Road beside KL Gate but did not confirm a separate Pantai Gate. Object IDs, coordinates, assumptions, import boundary and review items are listed in [Campus zone dataset review](CAMPUS_ZONE_DATASET_REVIEW.md). No production campus data was uploaded.

Connected the screen to allowed Firestore campus_zones, published public_reports, verified owner's private report query and users/{uid} subscription fields. Public report markers do not set authoritative zone statuses. Historical hotspot flags have a separate outline ring. Missing/expired statuses map to UNKNOWN. A removed/invalid remote zone falls back to its local UNKNOWN reference. Guests remain read-only. Temporary commute filters do not modify the saved profile preference.

Added validated-network change callbacks so the offline notice refreshes when connectivity changes. Cached Firestore data is used when available and bundled names/approximate points remain available on first launch. Vector tiles are not bulk downloaded and are not guaranteed to remain offline.

### Phase 5 verification

- JDK 21.0.13.1 and Gradle 8.9. `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:lintDebug` succeeded after the final Java/XML changes.
- Android JVM unit tests: 15/15. The original 11 model tests and 4 new map policy tests passed.
- Firestore deny-all baseline: 4/4. Proposed policy: 11/11. Validation: 10/10.
- Existing M01 Auth/Firestore emulator integration: 1/1. M02 Auth/Firestore emulator integration: 1/1. Combined total: 42/42, comprising the 37 existing regression cases and 5 new Phase 5 cases.
- Android Emulator UI smoke: passed actual Map screen launch, selected Map/Reports/Profile destinations, local zone list and UNKNOWN details, location permission flow, emulator location marker, landscape controls and collapsed legend, offline banner and offline location list. Screenshots are under artifacts/.
- Android Lint completed with 0 errors and 8 warnings. Five are dependency-version suggestions. The remaining three identify existing navigation/profile layout merge/overdraw opportunities. The current project build versions and unrelated layouts were left unchanged. Lint also emitted Kotlin 2.2 metadata diagnostics while inspecting MapLibre with the current Android Lint toolchain, but lintDebug completed successfully.
- The local importer created 18 records in the Firestore Emulator only, preserved no pre-existing emulator documents, and kept all statuses UNKNOWN. Its production guard was not bypassed.

The source changes in this phase were AI-assisted. No student-authored contribution is recorded. Under the updated AGENTS.md instructions, the implementation must be reviewed and modified by the student before being treated as assessed work. The assistant can explain the code and review student-authored changes.

### Pending review and safety boundary

The user has not yet reviewed the captured UI or approved the dataset for production. OSM-derived building/road centers are approximate map points, not field-surveyed entrances. Coordinate/name verification with UM/team and explicit production-import approval remain pending. Production Firestore rules were not changed or deployed. No production documents were written. Billing remains Spark. Developer B's M04/M05 were not implemented. Phase 6 did not begin. Phase 5 changes are uncommitted and unpushed on feature/modules-1-2-3.


## Phase 4 · M01 authentication and profile (completed)

Implemented Firebase email/password registration and login, anonymous guest access, logout, password reset and verification email, profile creation and name editing, commute preferences and up to five campus zone subscriptions. Profile UI uses XML and View Binding. Account access is separated into a repository and ViewModel. Failed profile creation can be retried after sign-in. The reviewed Firestore rules are deployed to umfloodwatch-5b713. The existing account profile was recovered after deployment.

JDK 21 with Gradle 8.9 built successfully. Existing Java tests passed 11/11 and Firestore baseline, policy and validation suites passed 4/4, 11/11 and 10/10. Lint reported 0 errors and 8 warnings. The local M01 Auth/Firestore SDK integration test passed, including invalid and duplicate email, incorrect password, profile validation and recovery, preference updates, subscriptions, verification and guest denials.

Android Emulator verification covered guest access, registration, session persistence, login/logout, profile recovery, profile update, commute write/readback and the empty zone state. Password reset and verification were exercised through local Emulator SDK tests. Production email-link completion, offline UI and zone subscriptions remain unverified because production contains no campus zones. No billing change occurred. M04/M05 remain separate.

## Production Firestore rules deployment

After the user's conditional approval and successful preflight, only Firestore Security Rules were deployed to Firebase project umfloodwatch-5b713 on 25 December 2026. The CLI account was the authorized Google account. The prior deny-all release was backed up at `firebase-rules-backups/2026-12-25T18-09-01-764Z-production-firestore.rules`, with release metadata beside it. The rollback configuration is `tools/firestore-tests/firebase.rules-rollback.json` and restores that backup using only `firestore:rules`.

All 25 Firestore emulator security tests passed before deployment. The active production ruleset was fetched and confirmed identical to the normalized tested source. An unauthenticated production REST document read returned HTTP 403. No billing change occurred.

The existing authenticated account had no `users/{uid}` document. The owner supplied profile details in chat, and the app created the profile on the existing UID without creating another Auth account. Profile readback succeeded. A same-value name update and same-value Walking commute preference write/readback succeeded. `campus_zones` contained no records, so there were no subscriptions to verify or change. The account email remains unverified. Production email-link completion has not been tested. No crash occurred.

## Profile permission diagnosis

The installed standard Debug APK connected to production project umfloodwatch-5b713, with Firebase Emulator routing disabled. Before deployment, the production rules denied all Firestore operations, causing `PERMISSION_DENIED` on the profile read. Email verification was not the cause. Once the tested rules were deployed, the same authenticated account could read its own profile path and received a missing-document result, which exposed the safe profile-recovery flow. Recovery then created and loaded the profile successfully for that existing UID. The app now presents a friendly rules-blocked message instead of the raw SDK exception when access is denied.

Earlier progress entries follow.
# Project progress

## Phase 5 · M02 interactive campus map (AI-assisted draft)

Implemented the MapLibre Native Android map with the OpenFreeMap Liberty style, interactive pan/zoom, responsive portrait/landscape controls, search, walking/driving/motorcycling filters, location permission requested only after the location button is tapped, current-location marker, campus recenter, zone/report selection sheets, profile subscription shortcut and visible map attribution.

Prepared a bundled, reviewable asset with 18 campus zone references and 3 landmarks sourced from an OSM snapshot and cross-checked for names against the UM 2025/2026 campus guidebook. All initial risk states are UNKNOWN. No incident history or synthetic hazards are bundled. No distinct Pantai Gate point was added because the reviewed campus map identifies Pantai Baru Road beside KL Gate but did not confirm a separate Pantai Gate. Object IDs, coordinates, assumptions, import boundary and review items are listed in [Campus zone dataset review](CAMPUS_ZONE_DATASET_REVIEW.md). No production campus data was uploaded.

Connected the screen to allowed Firestore campus_zones, published public_reports, verified owner's private report query and users/{uid} subscription fields. Public report markers do not set authoritative zone statuses. Historical hotspot flags have a separate outline ring. Missing/expired statuses map to UNKNOWN. A removed/invalid remote zone falls back to its local UNKNOWN reference. Guests remain read-only. Temporary commute filters do not modify the saved profile preference.

Added validated-network change callbacks so the offline notice refreshes when connectivity changes. Cached Firestore data is used when available and bundled names/approximate points remain available on first launch. Vector tiles are not bulk downloaded and are not guaranteed to remain offline.

### Phase 5 verification

- JDK 21.0.13.1 and Gradle 8.9. `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:lintDebug` succeeded after the final Java/XML changes.
- Android JVM unit tests: 15/15. The original 11 model tests and 4 new map policy tests passed.
- Firestore deny-all baseline: 4/4. Proposed policy: 11/11. Validation: 10/10.
- Existing M01 Auth/Firestore emulator integration: 1/1. M02 Auth/Firestore emulator integration: 1/1. Combined total: 42/42, comprising the 37 existing regression cases and 5 new Phase 5 cases.
- Android Emulator UI smoke: passed actual Map screen launch, selected Map/Reports/Profile destinations, local zone list and UNKNOWN details, location permission flow, emulator location marker, landscape controls and collapsed legend, offline banner and offline location list. Screenshots are under artifacts/.
- Android Lint completed with 0 errors and 8 warnings. Five are dependency-version suggestions. The remaining three identify existing navigation/profile layout merge/overdraw opportunities. The current project build versions and unrelated layouts were left unchanged. Lint also emitted Kotlin 2.2 metadata diagnostics while inspecting MapLibre with the current Android Lint toolchain, but lintDebug completed successfully.
- The local importer created 18 records in the Firestore Emulator only, preserved no pre-existing emulator documents, and kept all statuses UNKNOWN. Its production guard was not bypassed.

The source changes in this phase were AI-assisted. No student-authored contribution is recorded. Under the updated AGENTS.md instructions, the implementation must be reviewed and modified by the student before being treated as assessed work. The assistant can explain the code and review student-authored changes.

### Pending review and safety boundary

The user has not yet reviewed the captured UI or approved the dataset for production. OSM-derived building/road centers are approximate map points, not field-surveyed entrances. Coordinate/name verification with UM/team and explicit production-import approval remain pending. Production Firestore rules were not changed or deployed. No production documents were written. Billing remains Spark. Developer B's M04/M05 were not implemented. Phase 6 did not begin. Phase 5 changes are uncommitted and unpushed on feature/modules-1-2-3.


## Phase 3 · Shared UI and navigation

Implemented the Material 3 day/night theme, palette, typography, spacing, brand and launcher icons, responsive workspace cards and a text-and-colour safety badge. The preview defaults to Unknown with no live safety data.

MainActivity hosts five separate Fragments with BottomNavigationView. Selection and Fragment state are restored on configuration changes. Back returns from a top-level destination to Map. M04/M05 business features and Firebase business logic remain unimplemented as requested.

JDK 21 Gradle assembleDebug, testDebugUnitTest and lintDebug succeeded. Java tests passed 11/11. Firestore emulator regression tests passed baseline 4/4, policy 11/11 and validation 10/10. Lint review reduced 17 warnings to 8 with 0 errors. Five dependency version advisories remain on the existing pinned versions. One root FrameLayout supports View Binding and the tablet layout, and two surface backgrounds are intentional. Backup exclusions and a themed launcher icon were added. Redundant backgrounds and unused resources were removed.

On the API 37 emulator, all five destinations and back-to-map were checked at 1080x2400, 840x1680 and 1680x2520. Selection survived size changes, navigation labels were exposed to accessibility, and the Map-to-Reports action passed. The emulator size was restored. No fatal app exception was observed.

Phase 3 implementation and local verification are complete. No billing, production deployment or Phase 4 work was started. A/B review of shared navigation and future module integration remains pending.

Earlier entries record prior Phase 2B work.

## Phase 2B implementation checkpoint (historical)

All eight shared Java models and the local proposed Firestore policy are implemented. The independent deny-all baseline remains unchanged. The policy limits profile updates, restricts private reports to verified password owners, validates submissions and one vote per UID, and denies client writes to authoritative collections.

JDK 21 Gradle :app:assembleDebug and :app:testDebugUnitTest succeeded. Java tests passed 11/11, including eight schema mappings and optional field checks. The local Firestore emulator passed baseline 4/4, policy 11/11 and validation 10/10. These tests do not establish live Android network integration.

Developer B can use the shared models and synthetic data. Production access remains denied. Trusted processing, photo storage, notifications, route/contact verification and A/B review remain outstanding. No production deployment, billing change, commit or push occurred. Phase 3 has not begun.

Earlier entries below record prior debugging states.

## Phase 2B — Shared database foundation

Reviewed 25 December 2026. The active project is C:/AndroidProjects/UMFloodWatch. The original OneDrive project was preserved. The project uses Java, XML, Material, View Binding and one app module. SDK 35, Java 17 compatibility, AGP 8.7.3 and Gradle 8.9 remain unchanged.

## Firebase and GitHub

UMFloodWatch (umfloodwatch-5b713) is registered for com.um.floodwatch. Email/Password and Anonymous Authentication are enabled. Standard Firestore is in asia-southeast1 (Singapore), with production deny-all rules. Spark remains active. No billing upgrade or paid services were enabled.

The reviewed Phase 2 Firebase configuration and documentation were committed to main as a16642a4b376d08a18f3cb5b7eb6caaea5580735 and pushed normally to the private GitHub repository. The remote main ref was verified at that commit. Local google-services.json and local.properties were excluded. New Phase 2B work remains uncommitted and unpushed.

## Shared database and security

The eight schema models and field guidance are documented in [Shared models](SHARED_MODELS.md). No student-authored Java models are present for review yet. The [security proposal](FIRESTORE_SECURITY_REVIEW.md) describes intended permissions. The local starter rules deny all access. No production rules were deployed.

The [integration contract](INTEGRATION_CONTRACT.md) documents A/B ownership, lifecycle and unresolved dependencies. B can design M04 and M05 against synthetic fixtures; live integration requires reviewed models, rules, trusted processing and other services.

## Verification

The normal JDK 21 Gradle :app:assembleDebug build succeeded. The APK installed and cold-launched on the Android emulator with Status ok. FirebaseInitProvider logged FirebaseApp initialization successful. Sign-in and live Firestore operations remain unverified.

The local Firestore emulator ran the deny-all baseline with 4 passing tests. The proposed-policy suite ran 11 tests with 5 passing and 6 failing because the starter denies intended allowed operations. This is not a completed access policy. The test identities and data are synthetic.

## Remaining work

1. Students implement the shared models and submit them for A/B review, including nullability and serialization tests.
2. Students implement the proposed rules incrementally, review the allow and deny cases, and rerun the local suites. Agree on publication status and query constraints.
3. Verify authentication and Firestore flows in an authorized test environment. Resolve storage, trusted processing, resolution authority, notifications and verified contact/route data.
4. Obtain explicit approval before production rule deployment or further pushes. No Phase 3 work has started.

See AI_USAGE_LOG.md for assistance and pending human verification.

## Database debugging and onboarding

The [test diagnosis](FIRESTORE_TEST_DIAGNOSIS.md) identifies six failures caused by the deny-all proposed rules. The frozen baseline now has a separate configuration and rule file. No acceptance expectations were changed. The [User guide](USER_MODEL_GUIDE.md) starts student model development. The [Developer B guide](DEVELOPER_B_GUIDE.md) covers independent mock-data design and integration dependencies.

After the configuration split, the local baseline passed 4/4 and the proposed policy passed 5/11. Gradle :app:assembleDebug and :app:testDebugUnitTest succeeded with JDK 21. The unit test task was NO-SOURCE. No Java model was available for compatibility testing or review. Git status and sensitive-file checks were reviewed. Phase 2B changes remain uncommitted and unpushed. Production rules and billing were unchanged. Phase 3 has not begun.

## Phase 2B implementation and testing

Added a local verified-password-owner get rule for private reports, leaving list and write permissions denied. The independent deny-all baseline is unchanged. Added field and permission validation tests and Java SDK mapper compatibility tests for all eight proposed models. No student model source is present yet.

JDK 21 :app:assembleDebug succeeded. :app:testDebugUnitTest ran 9 tests with 1 passing mapper harness and 8 failing missing-model cases. The Firestore emulator baseline passed 4/4, policy passed 6/11, and validation passed 1/6. The validation positive controls fail for permissions not yet implemented; later assertions in those tests were not reached. The private-report get isolation test passed.

Remaining work is student implementation and A/B review of models and the remaining rules, followed by rerunning tests. Developer B can design against synthetic data. No production deployment, billing change, commit or push occurred. Phase 3 has not begun.

## Phase 3 preparation

The existing integration contract now records the proposed shared Material UI and navigation boundaries. Review the destinations, argument keys, guest access and back behavior with A/B before implementation. Phase 3 code has not started.

## Latest checkpoint — M01 account classification and profile refinement · 27 December 2026

This M01-only refinement preserved the existing Phase 5–10 work. Registration no longer accepts a manually selected role. The shared Java classifier trims input, validates addresses, normalizes the domain case and compares exact domains. SiswaMail maps to STUDENT, `um.edu.my` maps to STAFF, other valid domains map to VISITOR, and anonymous Auth maps to GUEST. The UI does not claim UM SSO.

Registration, login, guest access, reset, profile recovery/editing, commute preference, subscriptions, email verification and logout remain integrated with the existing navigation. The app reloads Firebase user state and forces an ID token refresh before changing the verification UI. Resend cooldown is per UID and survives process restart. Existing UIDs and profile fields are preserved. Recovery creates a profile only when missing. Historic stored role values are not used as authorization and were not migrated.

The local proposed rules bind newly created profile role metadata to Auth email domain. Unverified password users can recover their profile and update allowed name/commute fields. Subscription writes require verified email. Reports and votes require a verified password user on the exact `siswa.um.edu.my` or `um.edu.my` domain. Verified visitors can use profile and subscription features but cannot report or vote. Anonymous guests cannot persist a profile or subscription. Production rules were not modified or deployed.

Final local checks passed with JBR 21.0.13.1 and Gradle 8.9. `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` passed. JVM unit tests passed 25/25. Firestore baseline, proposed policy and validation passed 4/4, 11/11 and 11/11. M01–M04 Auth/Firestore emulator integrations passed 4/4. The Android UI smoke passed. Lint finished with 0 errors and 11 warnings. Existing MapLibre/Kotlin metadata 2.2.0 versus 2.0.0 diagnostics appeared during lint analysis. The UI smoke run preceded the final cooldown plural-resource wording adjustment. The final assembly, unit tests and lint ran after that adjustment.

Emulator accounts used synthetic addresses. No real verification emails, production account writes, production rules deployment, billing changes, commits or pushes occurred. M01 screenshots are in `artifacts/m01-profile-signed-out.png`, `artifacts/m01-registration.png`, `artifacts/m01-registration-student-category.png`, `artifacts/m01-email-verification.png`, `artifacts/m01-profile-verified.png` and `artifacts/m01-profile-session-restored.png`. The local proposed M01 rules need a separate production review and approval. Production email-link completion and a deliberate migration decision for legacy manually selected roles remain outstanding.

Additional latest emulator UI evidence is `artifacts/m01-login.png` and `artifacts/m01-registration-final.png`. The registration image contains the synthetic address `[email redacted]`, which was typed for category display only. No account was submitted or created. A Gboard floating toolbar is visible over the left edge of supporting text in that emulator capture; it is a system overlay rather than an app view.

## Independent technical review checkpoint · 27 December 2026

Completed the local verification rerun on `feature/modules-1-2-3` using Android Studio JBR 21.0.13.1 and Gradle 8.9. `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` passed. The JVM reports show 25/25 tests, and lint reports 11 warnings with 0 errors.

Firestore Emulator results were deny-all baseline 4/4, proposed policy 15/15, validation 11/11, and M01–M04 integration 4/4. The UI smoke script passed its reported launch, navigation, form, advisory, alert, route/contact, location, orientation and offline checks while the emulator app was signed out. The local Emulator load test completed 200 REST reads with 0 errors, and the M04 local assessment-policy unit suite passed 4/4. These are local test results and do not establish production readiness.

The independent review package is in `docs/ARCHITECTURE_REVIEW.md`, `docs/CURRENT_IMPLEMENTATION_AUDIT.md`, `docs/FIREBASE_AUDIT.md`, `docs/TESTING.md` and `docs/screenshots/`. Selected screenshots were refreshed from the successful Emulator smoke run. Account-edit, commute-picker, populated subscription, map-search result, report-detail and post-guest profile screens remain uncaptured.

Firebase Console inspection was read-only. No production data, rules, billing settings or services were changed. The documented production rules file is the last previously verified source snapshot, not a fresh exact export. Local credentials, Firebase configuration, production backups and raw `artifacts/` captures remain excluded from the review package. Commit and remote publication are tracked by the feature-branch history. No Phase 11 work was started.

## Phase 6–10 integrated implementation and final QA · 28 December 2026

Completed the local M03/M04/M05 integration and final regression work without changing production Firebase resources. The Emulator-only backend now sanitizes private JPEG uploads, stores backend-only asset metadata, gates owner/member photo retrieval, updates AI status/summary without setting AI severity, maintains public vote totals from create-only votes, and provides local-token-protected report publication, report resolution and non-SAFE zone review. Public projection fields omit the reporter, exact location, description, image path and AI details. Android only calls the local photo and vote endpoints in Debug Emulator builds. Cloudinary authenticated storage is optional and mock-tested, but no Cloudinary account or credentials are configured.

M03 Android report rows can display the server-maintained confirmation/cleared totals when available, and the Emulator UI includes an accessible photo viewer with an uncertainty notice. M05 emergency cards were cross-checked against UM and Malaysian official sources. Added a scrollable list so 999 remains reachable. M01 registration/login/reset dialogs now expand to the available display and use action-specific button names. Removed the newly unused `account_continue` resource after Lint identified it.

Added the `local-backend.integration.test.cjs` Emulator workflow test, image metadata sanitization and storage-adapter tests, and the local Firestore index manifest. Added PowerShell start/stop scripts for the Auth/Firestore Emulators, pinned model and loopback adapter. Prerequisite-only check passed. The full script then started Auth/Firestore, model revision `1fb5408` and the loopback adapter, passed both health checks, and the stop script ended the owned process trees. Ports 8080, 9099, 8788 and 8787 were confirmed closed afterward. No production connection occurred. No composite index is currently needed by the reviewed query shapes. Updated schema, integration, traceability, project context, testing, final QA, limitations, README and service documentation. Refreshed the curated M02–M05 Emulator screenshots. Appended this AI-assisted implementation and verification record without claiming unmade human contributions.

Final verification used `C:\Users\SCSM11\.jdks\jbr-21.0.13.1` and Gradle 8.9. The Android Studio `jbr` path now resolves to JDK 25; a trial Gradle 8.9 invocation under that JDK failed with `25.0.3`. The current-session JDK 21 rerun passed `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` with 53 actionable tasks, 22 executed and 31 up-to-date. JVM tests passed 25/25. Lint passed with 0 errors and 11 warnings, consisting of eight dependency version recommendations, one MergeRootFrame and two overdraw notices. The unused resource warning was fixed. MapLibre Kotlin 2.2.0 metadata diagnostics remain in the lint output while the task succeeds.

Firestore Emulator tests passed baseline 4/4, proposed policy 15/15 and validation 11/11. M01–M04 and local-backend Auth/Firestore integrations passed 6/6. The rules and Auth/Firestore integration matrix passed 36/36 total cases. The local service unit suite passed 8/8. The M04 assessment-policy suite passed 4/4. The full Android UI smoke passed navigation, incident form visibility/scroll, advisory/weather, Alerts, route controls, contacts including 999, map marker/zone detail, location state, landscape and offline fallback. Its map marker check now waits for the detail sheet animation rather than sampling at a fixed 800 ms. The Emulator already had fine-location permission, so this run preserved it. The load test completed 100 concurrent REST reads each for `campus_zones` and `alerts`, with zero errors across 200 requests. Measured p50/p95 was 1295/1302 ms for zones and 1162/1165 ms for alerts, with a combined duration of 1630 ms. It bypasses rules and is not a production NFR proof.

The APK was rebuilt at `app/build/outputs/apk/debug/app-debug.apk`. UI screenshots and the pass log are under ignored `artifacts/`, with sanitized M02–M05 captures copied to `docs/screenshots/`. No production rules, documents, indexes, accounts or services were changed. The live rules were not freshly exported; `docs/firebase/production.rules` remains the prior snapshot and exact current comparison is pending. No billing was enabled. No external push occurred. Remaining production gates include authorized photo storage, identity-backed moderation/publication/resolution, FCM delivery, field-confirmed campus/contact data, a representative UM image evaluation and load tests that include rules and Android clients. Work remains on `feature/modules-1-2-3`.
