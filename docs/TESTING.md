# Local testing and verification

> Historical local and Emulator test record. See [Shared Demo verification](SHARED_DEMO_TESTING.md) for the released APK.

Updated 28 December 2026.

## Toolchain

- Windows, JDK 21.0.13.1, Gradle 8.9, Android SDK 35, Java source compatibility 17
- Firebase Emulator Suite for Auth and Firestore integration tests
- Pixel 9 Android Emulator API 37, 1080 × 2424 portrait
- Python 3.11 CPU environment and the pinned local image model for M04

## Results

| Check | Actual result | Scope |
| --- | --- | --- |
| `:app:assembleProductionDebug` and `:app:assembleDevelopmentDebug` | Passed | Separate APKs at `app/build/outputs/apk/production/debug/app-production-debug.apk` and `app/build/outputs/apk/development/debug/app-development-debug.apk` |
| `:app:testProductionDebugUnitTest` | 28/28 passed | Production flavor regression suite |
| `:app:testDevelopmentDebugUnitTest` | 28/28 passed | Development flavor regression suite, including report-label cases |
| `:app:lintProductionDebug` and `:app:lintDevelopmentDebug` | Passed, 0 errors and 11 warnings per flavor | Eight pinned dependency-version advisories, one root-frame suggestion and two intentional surface-background overdraw notices |
| Firestore deny-all baseline | 4/4 passed | Frozen baseline remains separate from the proposed policy |
| Proposed Firestore policy | 15/15 passed | Local emulator only |
| Proposed Firestore validation | 11/11 passed | Local emulator only |
| M01 integration | 1/1 passed | Auth and Firestore emulator, synthetic account |
| M02 integration | 1/1 passed | Auth and Firestore emulator, 18 local campus references seeded, all UNKNOWN |
| M03 integration | 1/1 passed | Auth and Firestore emulator, report lifecycle and vote restrictions |
| M04 integration | 1/1 passed | Synthetic JPEG, local model and trusted adapter, emulator only |
| Local-backend integration | 2/2 passed | Refuses remote emulator/model endpoints; verifies identities, private photo access, sanitized projection, publication review metadata, create-only vote aggregation, guarded moderator lifecycle and refusal to set SAFE |
| M04 policy unit tests | 4/4 passed | Deterministic assessment thresholds and fail-closed behavior |
| Local service unit tests | 8/8 passed | Assessment policy, image metadata sanitization, local storage and mocked authenticated Cloudinary adapter |
| Android UI smoke | Passed | Navigation, report form, advisory/weather, alerts, route candidates, contacts, marker and zone detail, location state, rotation and offline list fallback |
| `node alerts-tabs-ui-smoke.cjs` | Passed | DEV-only tab transitions, rapid switching, rotation, return navigation, and Reports tab visibility; no report or Firebase writes |
| Emulator read load check | 100/100 requests per endpoint passed | `campus_zones` p50/p95 1295/1302 ms; `alerts` 1162/1165 ms. Emulator REST only, no rules or production contention measured |

Firestore baseline, proposed policy and validation passed 4/4, 15/15 and 11/11. M01–M04 plus the local-backend emulator workflow passed 6/6. Together, the Firestore rules and Auth/Firestore integration suites contain 36 passing cases. Android JVM tests passed 28/28 per production and development flavor, including the three community-report label cases. The M04 local assessment-policy tests passed 4/4, and the local service unit suite passed 8/8. These counts describe different test layers and are not evidence of production readiness.

The latest full Gradle invocation completed successfully with JBR 21.0.13.1 and Gradle 8.9. The Android Studio bundled `jbr` path now resolves to JDK 25, so the verified JBR 21 installation at `%USERPROFILE%\.jdks\jbr-21.0.13.1` was selected only for the current command session. A separate attempted Gradle 8.9 run under JDK 25 failed with `25.0.3`; no source or build configuration was changed for that environment error. The final JBR 21 run succeeded. Lint completed with 0 errors and 11 warnings. Kotlin metadata 2.2.0 versus 2.0.0 diagnostics appeared while inspecting MapLibre, then the configured lint task completed successfully. No dependency versions were changed to silence the eight advisory warnings.

## Production and development variant verification · 28 December 2026

Both variants were built with Android Studio JBR 21.0.13.1 and Gradle 8.9. Generated BuildConfig confirms production uses `com.um.floodwatch` with emulator routing disabled, while development uses `com.um.floodwatch.dev` with emulator routing enabled. The production APK uses the existing `google-services.json`; `processDevelopmentDebugGoogleServices` is skipped and `FloodWatchApplication` initializes a local-only Firebase app for `umfloodwatch-5b713`, then points Auth and Firestore to the Android Emulator host. The development header shows a DEV badge. The normal FirebaseInitProvider reports no default options before the explicit development initializer runs; the app then logs its local Auth/Firestore emulator routing.

The development APK is installed beside the pre-existing production package. The installed development APK SHA-256 matched the newly built APK. The production package remained installed and was not replaced. Local Auth, Firestore, trusted backend and CPU model services were already healthy on ports 9099, 8080, 8787 and 8788. Read-only Emulator checks confirmed 18 campus zones, the existing verified synthetic student account and profile with three subscriptions including `gate-kl`, and the preserved `J9FrwhdINc5vUJ87NEch` private/public report with its alert. No emulator services were restarted and no report was created.

A fictional image remains available in the emulator Gallery at `Pictures/UMFloodWatchTest/TEST_ONLY_Fictional_Flood_CampusRoad_20261228.png`; it was not submitted. The focused DEV UI smoke now passes Alerts → Routes → Alerts, Alerts → Contacts → Alerts, Routes → Contacts → Routes, Contacts → Routes → Alerts, repeated rapid switching, selected-panel restoration through landscape/portrait rotation, return from Map/Reports, and Reports Public/My reports/Advisory visibility. It restores the emulator orientation and leaves the DEV app on the Alerts panel. The script only taps UI controls and does not submit reports or clear app/Firebase data.

After the UI run, a read-only check found two active report records, including the preserved J9 record, and two public projections/alerts. The test script never opens the incident form or submits a report. The origin of the second local record was not determined and the record was left untouched. Visual styling still remains available for the user's manual inspection.

## UI evidence

The Android smoke test saved screenshots in `artifacts/`:

- `phase10-map-screen.png`
- `phase6-incident-form.png`
- `phase6-incident-form-bottom.png`
- `phase6-reports-feed.png`
- `phase7-advisory-weather.png`
- `phase8-alerts.png`
- `phase8-gate-options.png`
- `phase8-emergency-contacts.png`
- `phase10-marker-details.png`
- `phase10-zone-details.png`
- `phase10-location-permission.png`
- `phase10-current-location.png`
- `phase10-landscape.png`
- `phase10-offline-fallback.png`
- `phase10-ui-smoke.txt`

The smoke test preserved app data and was run on the existing Pixel 9 Emulator. Fine-location permission was already granted, so this run preserved that state. The test restored portrait orientation and network access after its checks. Its marker details assertion now waits up to 4.2 seconds for the bottom sheet after a map tap. The prior fixed 800 ms wait occasionally sampled the hierarchy before the sheet animation completed.

The report form was scrolled to its final actions and the submit control was confirmed fully above bottom navigation. Filter rows now keep labels readable, and the Alerts sub-tabs use short visual labels with fuller accessibility descriptions. The smoke test also opened the travel-mode menu, selected Driving and confirmed the selection remained visible.

## Reproduction

Run `tools/local-services/start-local-services.ps1` from the repository root for the combined local Auth/Firestore Emulator, pinned CPU model and loopback adapter workflow. `-CheckOnly` validates prerequisites without starting services. Use the stop script to end only its recorded process trees. From `tools/firestore-tests`, run the suites listed in [SETUP_GUIDE.md](SETUP_GUIDE.md). `npm run test:m02` imports only into Firestore Emulator. `npm run test:m04` uses synthetic identities and an image. `npm run test:performance` seeds and removes emulator-only fixtures.

## Limits

The M04 image test uses one synthetic flat image. It does not measure classifier accuracy or UM flood-domain performance. The latest 100-concurrent load check completed 200 requests with 0 errors in 1630 ms. It does not include Firestore rules, Android clients, network variability or production contention. The route test ranks candidate gates using current local/emulator data and does not calculate road geometry, distance or travel time. No production rules, documents, billing settings or remote services were changed in this verification run.

## Latest M01 verification · 27 December 2026

The final JBR 21.0.13.1 / Gradle 8.9 run passed `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug`. The JVM suite passed 25/25. Lint completed with 0 errors and 11 warnings. The warnings were eight dependency-version recommendations, one MergeRootFrame suggestion and two surface-background overdraw notices. Existing Kotlin metadata 2.2.0/2.0.0 diagnostics appeared during lint analysis of MapLibre, and the Gradle task still succeeded.

Firestore baseline passed 4/4, proposed policy passed 15/15, and schema/negative validation passed 11/11. The Auth/Firestore emulator integrations for M01, M02, M03 and M04 each passed 1/1. The full Android UI smoke passed. M01 registration, verification, profile recovery, password reset and session/preferences tests used synthetic accounts in the Firebase Emulators. The screen-level M01 evidence is in the eight `artifacts/m01-*.png` files, including the latest login and registration captures. No production email, account write or rules deployment was performed. The registration capture contains a synthetic address typed without submission. The emulator Gboard floating toolbar overlays part of the explanatory copy at the left edge of that screenshot. The full UI smoke preceded the final plural and vector-icon resource changes. Targeted M01 login and registration screenshots were captured afterward. Build, tests and lint passed after those changes.

## Independent technical review rerun · 27 December 2026

The JBR 21.0.13.1 / Gradle 8.9 run completed `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` successfully. The JVM report contained 25 tests with 0 failures. The lint XML contained 11 warnings and 0 errors. The build reported 53 actionable tasks, with 1 executed and 52 up to date.

The local Firestore Emulator rerun passed the independent deny-all baseline 4/4, proposed policy 15/15, schema/negative validation 11/11, and M01, M02, M03 and M04 integration suites 1/1 each. That is 34 passing Firestore/auth emulator tests across the listed suites. The M02 run imported 18 campus references into the emulator only, and each status remained UNKNOWN. No production data was targeted.

The Android UI smoke script passed all reported checks for launch, Map/Reports/Profile navigation, incident form visibility and scrolling, advisory/weather, alerts, travel-mode selection, gate/contact entry points, zone detail, location state, landscape layout and offline fallback. The emulator was signed out for this run. Screenshots were refreshed in the ignored `artifacts/` directory, and selected sanitized emulator captures were copied to `docs/screenshots/`. Account-edit, commute-picker, populated-subscription, search-result, report-detail and post-guest profile states remain uncaptured.

The emulator-only load script completed 100 requests each for `campus_zones` and `alerts`, with 0 errors across 200 requests. Measured p50/p95 latency was 881/883 ms for `campus_zones` and 844/847 ms for `alerts`. The M04 local assessment-policy unit suite also passed 4/4. This is a local Emulator REST read benchmark. It does not measure app networking, Firestore rule evaluation, production contention or live-service latency.

Production Firebase was not changed. The console audit was read-only, and `docs/firebase/production.rules` is identified as the last previously verified source snapshot rather than a fresh byte-for-byte export of the active console rules. Billing remains Spark. No deployment occurred.
