# Setup guide

## Android project

1. Open `C:\AndroidProjects\UMFloodWatch` in Android Studio.
2. Use JDK 21 for Gradle and install Android SDK Platform 35. Java source/target compatibility remains 17. Do not upgrade AGP, Gradle or unrelated libraries to silence dependency advisory warnings.
3. Keep `app/google-services.json` and `local.properties` local. Never commit them. The standard Debug build connects to Firebase project `umfloodwatch-5b713`.
4. Build and test with `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.

The standard debug APK path is `app/build/outputs/apk/debug/app-debug.apk`. To build the emulator-routed development variant use `.\gradlew.bat :app:assembleDebug -PlocalFirebaseEmulators=true`. This debug build connects Auth/Firestore to `10.0.2.2:9099` and `10.0.2.2:8080`, and can call the local AI adapter at `10.0.2.2:8787`. Do not use the emulator variant as a production build.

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
