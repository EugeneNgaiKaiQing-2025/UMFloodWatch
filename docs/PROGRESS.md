# Project progress

## Phase 2 — Firebase and shared data design

Reviewed 25 December 2026. The Java/XML placeholder, Material theme and View Binding are present. The project uses one app module, SDK 35, Java 17 compatibility, AGP 8.7.3 and Gradle 8.9. No application features were added.

The collection structure is approved for design and validation. Field-level proposals and integration boundaries are recorded in [Database schema](DATABASE_SCHEMA.md) and [Integration contract](INTEGRATION_CONTRACT.md). A/B should review the remaining items in the contract.

A private GitHub repository was created. Local Git was initialized on main. The first push requires user review. No collaborators were invited.

## Firebase

Console access was blocked by the MFA page during the last check, including after the user reported completing two-step verification. No Firebase project ID, providers or database settings have been verified. No Firebase SDK dependencies or configuration file have been added.

The requested setup is Spark with Analytics disabled, Android application com.um.floodwatch, email/password and anonymous authentication, and Standard Firestore in asia-southeast1 with restrictive production rules. Confirm the project list before creating anything. Ask before choosing another database region. Do not enable billing, Storage, Functions or Maps services.

## Build and runtime

The normal offline wrapper build with JDK 21 failed at dexBuilderDebug while deleting generated directories. The paths are OneDrive reparse points and OneDrive was running. A preserved rename of one generated directory moved the failure to another directory with AccessDeniedException. The cause is not conclusively established. No project relocation occurred.

The earlier isolated Gradle build succeeded. Its APK installed on the Medium Phone API 37 emulator and MainActivity launched with ADB status ok. This verifies the placeholder launch only. Firebase, security rules, offline behavior and performance remain untested.

## Remaining work

1. Resolve Firebase Console MFA access and check for matching projects before creation.
2. Complete the authorized Firebase configuration, then add compatible Google Services and Firebase BoM dependencies and verify initialization.
3. Review field details and access rules with A/B, then implement and test shared models and restrictive rules with local emulators.
4. If normal builds continue failing, consider a copy to C:\AndroidProjects\UMFloodWatch after user approval. Preserve the original and verify the copy before switching.

No Phase 3 work has started. See AI_USAGE_LOG.md for assistance and verification status.
