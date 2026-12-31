# UM FloodWatch project context

> Current release entry point is [Shared Demo](SHARED_DEMO.md). The development-phase notes below are historical.

Updated 28 December 2026.

## Ownership

The user owns M01–M05 for current development. The former Developer A/Developer B split is historical only. Existing teammate work and contribution records remain preserved. No student-authored contribution is claimed for the current AI-assisted changes.

## Project and branch

- Project root: `C:\AndroidProjects\UMFloodWatch`
- Branch: `feature/modules-1-2-3`
- Firebase project: `umfloodwatch-5b713`
- Production application ID: `com.um.floodwatch`; development application ID: `com.um.floodwatch.dev`
- JDK 21.0.13.1, Gradle 8.9, Android SDK 35, Java source compatibility 17
- Current Phase 5–10 edits are local and uncommitted. No push or merge is part of this task.

## Delivery status

Phases 0–4 are complete or previously verified. Phase 5 has 18 campus references in local and production `campus_zones` following explicit approval, plus 3 local-only landmarks. All initial pedestrian/vehicle statuses are UNKNOWN and field verification remains pending. Phases 6–10 have local M03 reporting, M04 advisory/model, M05 alerts/routes/contact, regression, synthetic load and QA documentation. The latest community publication refinement remains local, uncommitted and unpushed.

M03 stores a compressed, EXIF-corrected image in app-private device files and creates an owner-private Firestore report. In the Debug Emulator build, an explicit owner action can send a photo to the loopback adapter, which sanitizes and stores a private development copy. A successful eligible CPU-model assessment can trigger automatic sanitized community publication and an expiring `COMMUNITY_ADVISORY`. Independent create-only votes update community status only. Uncertain, unrelated or failed assessments remain private for manual exception review. A local moderator-token flow can mark the authorized synthetic report, resolve a report with reason/source, or review a zone as UNKNOWN/CAUTION/UNSAFE. These trusted operations are Emulator-only. The marker `TEST ONLY – Simulated incident` is confined to local Emulator data. Optional Cloudinary authenticated storage has mock-adapter test coverage but is not configured. M05 offers an in-app Firestore feed and foreground local notifications. It has no remote FCM sender or road geometry engine.

## Architecture

One Java/XML Android app module with Material Design 3, View Binding, lightweight repositories and view-layer Fragments. `MainActivity` owns five destinations. M03 uses `ReportRepository`, `ReportPolicy` and app-private photo storage. M04 separates model policy, weather access and an emulator-only Node trusted adapter. M05 uses alert and route policy classes with verified source links.

## Safety and external dependencies

The installed standard Debug build targets the configured Firebase project. Tests and local AI use Firebase Auth/Firestore Emulators. The newest local `firestore.proposed.rules` source differs from the previously deployed production rules and is unreviewed for production deployment. Do not deploy it without a separate approval. This refinement did not write production data, deploy rules or change billing.

No paid service or payment method is enabled. Production image storage, trusted report publishing/resolution, remote FCM delivery, and UM validation of coordinates and contacts remain external/manual dependencies. AI output cannot set severity, resolve incidents, or mark a location safe.

## Fresh verification

Latest verification is recorded in `PROGRESS.md` and `TESTING.md`. The 28 December 2026 JDK 21 / Gradle 8.9 run built both explicit variants, passed 28/28 JVM tests per flavor and passed Lint with 0 errors and 11 warnings per flavor. The installed development APK matched its build and read-only Emulator checks confirmed the synthetic test account/profile and preserved J9 record. Earlier Firestore and M01–M04 integration results remain recorded as historical checkpoints.

## M01 refinement update · 27 December 2026

M01 now classifies accounts from exact Auth email domains and distinguishes anonymous guests. Profile recovery is owner-scoped and preserves existing documents. The local proposed rules require verified UM student/staff identities for report and vote writes, and verified email for subscriptions. Production rules remain the prior deployed version. Final build, 25 JVM tests, all baseline/policy/validation cases, four M01–M04 emulator integrations and Android UI smoke passed. See `PROGRESS.md` and `TESTING.md` for counts, screenshots and remaining production checks.


## Separate production and development APKs · 28 December 2026

Gradle now has `production` and `development` environment flavors. Production retains the existing `com.um.floodwatch` identity and Google Services configuration. Development uses `com.um.floodwatch.dev`, a separate DEV label/header badge, explicit local Firebase options, and Auth/Firestore Emulator routing. The local trusted backend and CPU model remain reachable through their existing development endpoints. Both packages are installed side by side on the Android Emulator.

Latest JDK 21 / Gradle 8.9 verification built both variants, passed 28/28 JVM tests in each flavor, and passed Lint with 0 errors and 11 existing/accepted warnings per flavor. The installed DEV APK matched the built artifact. Local Emulator data was only read: 18 campus zones, the verified synthetic user/profile with three subscriptions, and J9 plus its public projection/alert remain present. A synthetic Gallery image was prepared for manual submission. A DEV-only UI hierarchy smoke later passed the tab transition, rapid-switch, rotation and return-navigation checks without report submission or Firebase writes. Production Firebase, billing, commit and push remained untouched. See `TESTING.md` and `PROGRESS.md` for current details.

## Latest M04 Campus Information verification · 29 December 2026

`ReportsFragment` now uses exact zone-aware question parsing and an independent public report snapshot cache. FSKTM, KK1–KK13, campus zone IDs, full names and gate aliases are recognized with case-insensitive token-boundary matching. Remote campus name snapshots refresh names already mapped into report items. Search replacement, listener-generation guards, separate empty/access/network messages, state restoration, Advisory filter hiding and quick-search chips are covered by JVM and DEV UI regression checks.

JBR 21.0.13.1 / Gradle 8.9 `:app:testDevelopmentDebugUnitTest`, `:app:assembleDevelopmentDebug` and `:app:lintDevelopmentDebug` passed. The test suite is 36/36. Lint has 0 errors and 11 warnings (eight dependency-version notices, one root-frame suggestion, two overdraw notices). The final DEV APK was installed with `adb install -r`; the production package remains installed. The API 37 UI regression passed the specified location sequence, casing, no-report KK10, unknown/empty input, blocked-road/all/nearby queries, chips, rapid searches, tab return and landscape restoration.

Read-only Emulator data remains at 18 campus zones and two active published reports, at `gate-kl` and `faculty-fsktm`. No Emulator report/profile or production Firebase data was written. Firebase Auth/Firestore Emulator and the local trusted-backend listener remained up. No services were restarted. The full worktree remains uncommitted and unpushed.
