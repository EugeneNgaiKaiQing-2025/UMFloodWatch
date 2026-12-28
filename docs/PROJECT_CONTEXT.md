# UM FloodWatch project context

Updated 28 December 2026.

## Ownership

The user owns M01–M05 for current development. The former Developer A/Developer B split is historical only. Existing teammate work and contribution records remain preserved. No student-authored contribution is claimed for the current AI-assisted changes.

## Project and branch

- Project root: `C:\AndroidProjects\UMFloodWatch`
- Branch: `feature/modules-1-2-3`
- Firebase project: `umfloodwatch-5b713`
- Android application ID: `com.um.floodwatch`
- JDK 21.0.13.1, Gradle 8.9, Android SDK 35, Java source compatibility 17
- Current Phase 5–10 edits are local and uncommitted. No push or merge is part of this task.

## Delivery status

Phases 0–4 are complete or previously verified. Phase 5 is implemented locally with 18 campus references and 3 landmarks, all initially UNKNOWN. Its production import remains unapproved. Phases 6–10 now have local M03 reporting, M04 advisory/model, M05 alerts/routes/contact, regression, synthetic load and QA documentation work. Actual results and limits are in [TESTING.md](TESTING.md), [FINAL_QA.md](FINAL_QA.md), [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md) and [PROGRESS.md](PROGRESS.md).

M03 stores a compressed, EXIF-corrected image in app-private device files and creates an owner-private Firestore report. In the Debug Emulator build, an explicit owner action can send a photo to the loopback adapter, which sanitizes and stores a private development copy. A local moderator-token flow can publish a minimized projection, aggregate create-only votes, resolve a report with a source/reason, or review a zone as UNKNOWN/CAUTION/UNSAFE. These trusted operations are Emulator-only. Optional Cloudinary authenticated storage has mock-adapter test coverage but is not configured. M04's CPU model and Node adapter run only against emulators. M05 offers an in-app Firestore feed and foreground local notifications. It has no remote FCM sender or road geometry engine.

## Architecture

One Java/XML Android app module with Material Design 3, View Binding, lightweight repositories and view-layer Fragments. `MainActivity` owns five destinations. M03 uses `ReportRepository`, `ReportPolicy` and app-private photo storage. M04 separates model policy, weather access and an emulator-only Node trusted adapter. M05 uses alert and route policy classes with verified source links.

## Safety and external dependencies

The installed standard Debug build targets the configured Firebase project. Tests and local AI use Firebase Auth/Firestore Emulators. The newest local `firestore.proposed.rules` source differs from the previously deployed production rules and is unreviewed for production deployment. Do not deploy it without a separate approval.

No paid service or payment method is enabled. Production image storage, trusted report publishing/resolution, remote FCM delivery, and UM validation of coordinates and contacts remain external/manual dependencies. AI output cannot set severity, resolve incidents, or mark a location safe.

## Fresh verification

JDK 21 / Gradle 8.9 build passed. Android JVM tests passed 25/25. Firestore baseline, proposed-policy and validation tests passed 4/4, 15/15 and 11/11. M01–M04 integration plus local-backend integration passed 6/6. Local assessment policy tests passed 4/4. A fresh 200-request Emulator REST read run completed with zero errors. Android UI smoke passed after its marker-details assertion was made tolerant of the sheet animation. Earlier entries in `PROGRESS.md` describe their historical checkpoints and are superseded by the latest dated checkpoint.

## M01 refinement update · 27 December 2026

M01 now classifies accounts from exact Auth email domains and distinguishes anonymous guests. Profile recovery is owner-scoped and preserves existing documents. The local proposed rules require verified UM student/staff identities for report and vote writes, and verified email for subscriptions. Production rules remain the prior deployed version. Final build, 25 JVM tests, all baseline/policy/validation cases, four M01–M04 emulator integrations and Android UI smoke passed. See `PROGRESS.md` and `TESTING.md` for counts, screenshots and remaining production checks.
