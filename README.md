# UM FloodWatch

UM FloodWatch is a Java/XML Android app for campus flood awareness at Universiti Malaya, aligned with SDG 13.1. It uses Material Design 3, View Binding, Firebase Authentication, Cloud Firestore, MapLibre Native and OpenFreeMap.

## Install the current Android Demo

1. [Download UM-FloodWatch-1.1.3-Visitor.apk](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/download/v1.1.3/UM-FloodWatch-1.1.3-Visitor.apk) on an Android 8.0 or later device.
2. Install the APK and open **UM FloodWatch**. The online acceptance covered a verified Visitor submission with a private photo and an appointed Reviewer who viewed the photo and rejected the report over mobile data.
3. Open **Reports → Public** and select **All status** to see published samples marked **TEST ONLY – Simulated incident (DEMO)** with status **EXPIRED**.

The APK uses Firebase Spark and Cloudflare Workers Free. Verified UM and Visitor accounts can upload photos for their own formal reports and view private Gemma 4 results. An appointed UM Reviewer can open **Profile → Review reports**, view a pending photo and manually approve or reject the report. A temporary Visitor grant permits two DEMO submissions. Billing and automatic publication are disabled.

## Documentation

- [Demo installation, recording and source rebuild](docs/SHARED_DEMO.md)
- [FR and NFR verification by requirement](docs/REQUIREMENTS_TRACEABILITY.md)
- [Test results for the released APK](docs/SHARED_DEMO_TESTING.md)
- [Reviewer workflow](docs/REVIEWER_APP_HANDOFF.md), [Cloudflare Worker](tools/shared-demo-worker/README.md) and [Firestore rules](docs/firebase/production.rules)
- [Known limitations](docs/KNOWN_LIMITATIONS.md) and [documentation index](docs/README.md)

## Local DEV and project history

Use the [archived Windows DEV release](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/tag/v1.0.0-demo) and its [local setup instructions](START-HERE.md) for Emulator-based development. The Windows DEV workflow uses local Firebase Emulators, a local CPU model and a separate Android app ID. Earlier QA, design decisions and development notes remain linked from the documentation index.

The app labels simulated incidents and treats missing or stale campus conditions as unknown. Public summaries omit private photos, identity and Gemma 4 results.
