# Setup guide

> Local development and Emulator setup. See the [shared Demo guide](SHARED_DEMO.md) to install or rebuild the current release.

## Android project

1. Open `C:\AndroidProjects\UMFloodWatch` in Android Studio.
2. Use JDK 21 for Gradle and install Android SDK Platform 35. Java source/target compatibility remains 17. Do not upgrade AGP, Gradle or unrelated libraries to silence dependency advisory warnings.
3. Keep `app/google-services.json` and `local.properties` local. Never commit them. The production flavor connects to Firebase project `umfloodwatch-5b713`; the development flavor constructs local-only Firebase options and skips Google Services processing.
4. Build, test and lint both variants with `.\gradlew.bat :app:assembleProductionDebug :app:assembleDevelopmentDebug :app:testProductionDebugUnitTest :app:testDevelopmentDebugUnitTest :app:lintProductionDebug :app:lintDevelopmentDebug`.

The production APK is `app/build/outputs/apk/production/debug/app-production-debug.apk` with application ID `com.um.floodwatch`. The Emulator development APK is `app/build/outputs/apk/development/debug/app-development-debug.apk` with application ID `com.um.floodwatch.dev` and app name `UM FloodWatch DEV`. Install it alongside the existing app with `adb install -r app/build/outputs/apk/development/debug/app-development-debug.apk`. It uses Auth/Firestore Emulator hosts `10.0.2.2:9099` and `10.0.2.2:8080`, plus the local adapter/model at `10.0.2.2:8787` and `10.0.2.2:8788`. Do not use the development flavor for production data or release builds.

## Firebase Emulator tests

From `tools/firestore-tests` run `npm ci`. Then run:

```powershell
npm run test:baseline
npm run test:policy
npm run test:validation
npm run test:m01
npm run test:m02
npm run test:m03
npm run test:m04
npm run test:backend
npm run test:performance
npm run test:ui
npm run test:alerts-tabs
```

These scripts start local emulators and use synthetic identities/data. `test:m04` requires the Python environment below and may load the pinned model. `test:backend` checks the local trusted adapter against Auth and Firestore Emulators. `test:performance` measures local emulator REST reads with an emulator owner token, not security-rule or production performance. `test:ui` requires a connected Android Emulator and preserves app data. If fine-location permission is denied, the smoke test opens the system prompt and accepts it to verify the location flow, leaving that permission granted after the test.

## Local model and trusted adapter

Requirements are Node.js 22+ and Python 3.11. The repository ignores `tools/local-services/.venv`, `data`, and model caches.

```powershell
Set-Location C:\AndroidProjects\UMFloodWatch\tools\local-services
npm install
py -3.11 -m venv .venv
.\.venv\Scripts\python.exe -m pip install --index-url https://download.pytorch.org/whl/cpu 'torch>=2.5,<3'
.\.venv\Scripts\python.exe -m pip install 'transformers>=4.50,<5' 'Pillow>=10,<13'
.\.venv\Scripts\python.exe model_service.py
```

The first run downloads public model weights to the local Hugging Face cache. No API token is needed. The process binds only to loopback port 8788. The Node adapter binds only to loopback port 8787 and requires both `FIRESTORE_EMULATOR_HOST` and `FIREBASE_AUTH_EMULATOR_HOST`. It refuses other project IDs except the named UM test project or a `demo-*` project. The adapter is not a deployed service.

For the complete emulator, model and adapter workflow, use `tools/local-services/start-local-services.ps1` from the repository root. It checks prerequisites, owns only the processes it starts and writes logs/PID state under the ignored local data directory. Stop those process trees with `tools/local-services/stop-local-services.ps1`. See [the local services guide](../tools/local-services/README.md) for ports and moderation-token controls.

Run the local classifier policy tests with `npm test` from `tools/local-services`.

## Project references and zero-cost limits

See `docs/INTEGRATION_CONTRACT.md`, `docs/DATABASE_SCHEMA.md` and `docs/KNOWN_LIMITATIONS.md`. No billing, payment method, Cloudinary account or hosted AI service is configured. Production image storage, publisher, resolver and FCM sender are not available.
