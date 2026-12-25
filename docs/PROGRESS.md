# Project progress

## Phase 2 — Firebase and shared data design

Reviewed 25 December 2026. The active project is C:/AndroidProjects/UMFloodWatch. The original OneDrive project was preserved. The copy retains the original commit on main and points to the private GitHub repository. No push was performed.

The project uses Java, XML, Material, View Binding and one app module. SDK 35, Java 17 compatibility, AGP 8.7.3 and Gradle 8.9 remain unchanged. The approved collection structure and pending field-level review are documented in [Database schema](DATABASE_SCHEMA.md) and [Integration contract](INTEGRATION_CONTRACT.md).

## Firebase

The Firebase Console shows UMFloodWatch, project ID umfloodwatch-5b713, with Android app com.um.floodwatch. The local google-services.json matches and is ignored by Git. Email/Password and Anonymous Authentication are enabled.

The default Standard Firestore database was created in asia-southeast1 (Singapore) in production mode. The published rules deny all client reads and writes. The project remains on Spark. No paid backup, Storage, Functions or Maps billing was enabled.

Google Services plugin 4.6.0 and Firebase BoM 34.7.0 were added with Authentication and Firestore dependencies. No application features were implemented.

## Verification

The normal Gradle wrapper command :app:assembleDebug succeeded in the new directory using JDK 21 and the default output location. The build warned that one native library was packaged without stripping. The APK installed on the Medium Phone API 37 emulator and a cold launch returned Status ok. FirebaseInitProvider logged FirebaseApp initialization successful.

Authentication sign-in, Firestore access, security-rule behavior, offline resilience and performance were not tested. Production rules intentionally deny all client access until reviewed and tested rules are ready.

## Remaining work

1. Review field details and access rules with A/B.
2. Implement and test shared models and restrictive rules with local emulators before any production rule changes.
3. Review the local changes before any commit or first push. The original project remains available.

No Phase 3 work has started. See AI_USAGE_LOG.md for assistance and pending human verification.