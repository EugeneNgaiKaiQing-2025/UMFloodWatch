# Project progress

## Phase 4 · M01 authentication and profile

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

## Phase 3 · Shared UI and navigation

Implemented the Material 3 day/night theme, palette, typography, spacing, brand and launcher icons, responsive workspace cards and a text-and-colour safety badge. The preview defaults to Unknown with no live safety data.

MainActivity hosts five separate Fragments with BottomNavigationView. Selection and Fragment state are restored on configuration changes. Back returns from a top-level destination to Map. M04/M05 business features and Firebase business logic remain unimplemented as requested.

JDK 21 Gradle assembleDebug, testDebugUnitTest and lintDebug succeeded. Java tests passed 11/11. Firestore emulator regression tests passed baseline 4/4, policy 11/11 and validation 10/10. Lint review reduced 17 warnings to 8 with 0 errors. Five dependency version advisories remain on the existing pinned versions. One root FrameLayout supports View Binding and the tablet layout, and two surface backgrounds are intentional. Backup exclusions and a themed launcher icon were added. Redundant backgrounds and unused resources were removed.

On the API 37 emulator, all five destinations and back-to-map were checked at 1080x2400, 840x1680 and 1680x2520. Selection survived size changes, navigation labels were exposed to accessibility, and the Map-to-Reports action passed. The emulator size was restored. No fatal app exception was observed.

Phase 3 implementation and local verification are complete. No billing, production deployment or Phase 4 work was started. A/B review of shared navigation and future module integration remains pending.

Earlier entries record prior Phase 2B work.

## Current implementation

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