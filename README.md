# UM FloodWatch

UM FloodWatch is a Java/XML Android app for campus flood awareness at Universiti Malaya, aligned with SDG 13.1. It uses Material Design 3, View Binding, Firebase Authentication, Cloud Firestore, MapLibre Native and OpenFreeMap.

## Install the current Android Demo

1. [Download UM-FloodWatch-Private-Staging.apk](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/download/v1.0.0-shared-demo/UM-FloodWatch-Private-Staging.apk) on an Android 8.0 or later device.
2. Open the downloaded APK, install it, and open **UM FloodWatch** while connected to Wi-Fi or mobile data.
3. Open **Reports → Public** and select **All status** to see the expired KK1 simulation. The entry is marked **TEST ONLY – Simulated incident (DEMO)**.

The APK connects to the shared Firebase Spark and Cloudflare Workers Free services. Photo upload and private Gemma 4 analysis are available to designated verified UM test accounts. An authorized reviewer explicitly approves publication of a public summary.

## Documentation

- [Demo installation, recording and source rebuild](docs/SHARED_DEMO.md)
- [FR and NFR verification by requirement](docs/REQUIREMENTS_TRACEABILITY.md)
- [Test results for the released APK](docs/SHARED_DEMO_TESTING.md)
- [Cloudflare Worker](tools/shared-demo-worker/README.md) and [manual review tool](tools/shared-demo-review/README.md)
- [Known limitations](docs/KNOWN_LIMITATIONS.md) and [documentation index](docs/README.md)

## Local DEV and project history

Use the [archived Windows DEV release](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/tag/v1.0.0-demo) and its [local setup instructions](START-HERE.md) for Emulator-based development. The Windows DEV workflow uses local Firebase Emulators, a local CPU model and a separate Android app ID. Earlier QA, design decisions and development notes remain linked from the documentation index.

The app labels simulated incidents and treats missing or stale campus conditions as unknown. Public summaries omit private photos, identity and Gemma 4 results.
