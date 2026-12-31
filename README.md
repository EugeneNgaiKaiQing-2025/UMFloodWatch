> Recording the shared Demo? See [the APK download and rebuild guide](docs/SHARED_DEMO.md).

# UM FloodWatch

UM FloodWatch is a Java/XML Android application for campus flood awareness at Universiti Malaya, aligned with SDG 13.1. It uses one Android app module, Material Design 3, View Binding, Firebase Authentication, Cloud Firestore, MapLibre Native and OpenFreeMap.

## Windows team demo

Download **UMFloodWatch-DEV-Windows.zip** from [GitHub Releases](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/latest) and follow [START-HERE.md](START-HERE.md). The demo ZIP includes the DEV APK and runs the local services on the same PC as the Android emulator. The first run needs internet and generates its own synthetic accounts. The release launcher expects the APK alongside it. For source builds use the Gradle instructions below.

## Current implementation

- M01 provides email/password registration and sign-in, anonymous browsing, password reset and verification, profile editing, commute mode, and campus-zone subscriptions.
- M02 provides an interactive campus map with bundled reference places, optional GPS, report/zone overlays, travel-mode status selection, and UNKNOWN fallback for missing or stale conditions.
- M03 provides report submission, private owner reports, public/private feeds, local photo preparation, and create-only community feedback. The Debug Emulator build can send photos to a loopback adapter. An emulator-only moderator-token tool can create a minimized public projection, maintain vote totals, resolve reports with a source/reason, and review non-SAFE zone states. No production publisher is deployed.
- M04 provides a data-based advisory, a cached Open-Meteo rainfall panel, and a local CPU flood-image classifier behind an emulator-only trusted adapter. The classifier is not validated for UM and cannot set incident resolution, road safety, or AI severity.
- M05 provides an in-app alert feed, foreground-only local notifications, conservative gate alternatives, and offline emergency contact cards with click-to-dial.

See [progress](docs/PROGRESS.md), [final QA](docs/FINAL_QA.md), [testing](docs/TESTING.md), [requirements traceability](docs/REQUIREMENTS_TRACEABILITY.md), [demo guide](docs/DEMO_GUIDE.md) and [known limitations](docs/KNOWN_LIMITATIONS.md) for verification and operation notes.

## Local setup

Open `C:\AndroidProjects\UMFloodWatch` in Android Studio with JDK 21 and Android SDK Platform 35. Java source compatibility remains 17. Keep `app/google-services.json` and `local.properties` local. They are ignored by Git and must not be committed.

Build and test both Android environment variants with:

```powershell
.\gradlew.bat :app:assembleProductionDebug :app:assembleDevelopmentDebug :app:testProductionDebugUnitTest :app:testDevelopmentDebugUnitTest :app:lintProductionDebug :app:lintDevelopmentDebug
```

`productionDebug` keeps application ID `com.um.floodwatch`, uses the production Firebase Android configuration, and is labelled `UM FloodWatch`. `developmentDebug` uses application ID `com.um.floodwatch.dev`, is labelled `UM FloodWatch DEV`, and displays a DEV badge. It creates explicit local Firebase options and routes Auth/Firestore to `10.0.2.2:9099` and `10.0.2.2:8080`. The development flavor skips the Google Services task, so it does not need or consume a production-registered Firebase app configuration. The local trusted adapter/model use `10.0.2.2:8787` and `10.0.2.2:8788`.

APK paths are `app/build/outputs/apk/production/debug/app-production-debug.apk` and `app/build/outputs/apk/development/debug/app-development-debug.apk`. Install the development APK with `adb install -r app/build/outputs/apk/development/debug/app-development-debug.apk` to keep it alongside the production package. Never install the development flavor as a production release.

## Local emulators and tests

From `tools/firestore-tests`, run `npm ci`, then use `npm run test:baseline`, `npm run test:policy`, `npm run test:validation`, `npm run test:m01`, `npm run test:m02`, `npm run test:m03`, `npm run test:m04`, `npm run test:backend`, and `npm run test:performance`. `npm run test:ui` checks general navigation and screen behavior. `npm run test:alerts-tabs` checks Alerts/Routes/Contacts switching, fast taps, rotation, return navigation and Reports tab visibility on the installed DEV app without submitting a report. The Firebase integration commands target local Emulators.

M04 uses Node.js 22+ and Python 3.11 with CPU PyTorch, Transformers and Pillow. Follow [local setup instructions](docs/SETUP_GUIDE.md). Its first model run downloads the pinned open-source weights to the local Hugging Face cache. No API token or payment details are required. The adapter refuses to run without local Auth and Firestore emulator environment variables.

After local prerequisites are installed, start the Emulator/model/adapter stack from the repository root with `tools/local-services/start-local-services.ps1`. Run it with `-CheckOnly` to validate prerequisites without starting services. Stop the owned local process trees with `tools/local-services/stop-local-services.ps1`. Details, ports and log location are in [`tools/local-services/README.md`](tools/local-services/README.md).

## Data and safety boundaries

All bundled campus status values are UNKNOWN. Map points sourced from OpenStreetMap are approximate references and have not been field-surveyed. A report, rainfall heuristic, or AI-only result never establishes safety. Client apps cannot write authoritative zone status, official alerts, public projections, AI severity, or incident resolution.

The app has no configured production photo-storage provider, background FCM sender, or trusted publication backend. Local AI, photo processing and moderator actions are development-only. Production Firestore rules were deployed in December 2026 after an earlier user approval. Current Phase 6 changes to the local proposed rules have not been deployed. No billing or production data change occurred during this work.

## External services

OpenFreeMap provides the map style, OpenStreetMap provides map/reference data, and Open-Meteo provides non-commercial educational weather data with attribution. No paid Google Maps, hosted AI, Cloudinary account, or payment method is configured.
## Independent review package

- [Firebase read-only audit](docs/FIREBASE_AUDIT.md)
- [Current implementation audit](docs/CURRENT_IMPLEMENTATION_AUDIT.md)
- [Architecture review](docs/ARCHITECTURE_REVIEW.md)
- [Emulator screenshot index](docs/screenshots/README.md)
