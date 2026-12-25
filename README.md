# UM FloodWatch

WIA2007 Android project for campus flood awareness. The project uses Java, XML, Material and View Binding in one app module.

## Local setup

Open C:/AndroidProjects/UMFloodWatch in Android Studio. Use Android SDK Platform 35 and JDK 21 for the Gradle runtime. Java source compatibility remains 17. Install the SDK through Android Studio if needed.

Place the local Firebase configuration at app/google-services.json. Git ignores this file and local.properties. Do not commit credentials or service account keys.

Run the Windows Gradle wrapper with :app:assembleDebug. The debug APK is written to app/build/outputs/apk/debug/. A connected emulator or device can run the app from Android Studio.

## Phase 2 status

Google Services, Firebase Authentication and Cloud Firestore are configured. The default Firebase app initialized successfully on the emulator. Firestore production rules currently deny all client access. Review and test future rules locally before changing them. No billing upgrade is authorized.

See [project progress](docs/PROGRESS.md), [database schema](docs/DATABASE_SCHEMA.md) and [integration contract](docs/INTEGRATION_CONTRACT.md). The original OneDrive project remains preserved.