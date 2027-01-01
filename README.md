# UM FloodWatch

UM FloodWatch is a Java/XML Android app for campus flood awareness at Universiti Malaya, aligned with SDG 13.1. It uses Material Design 3, View Binding, Firebase Authentication, Cloud Firestore, MapLibre Native and OpenFreeMap.

## Install the current Android Demo

1. [Download UM-FloodWatch-1.1.4-Lifecycle.apk](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/download/v1.1.4/UM-FloodWatch-1.1.4-Lifecycle.apk) on an Android 8.0 or later device.
2. Open **UM FloodWatch → Reports → Public** to see active reports approved by a Reviewer. Reports leave Public 72 hours after publication.
3. Reviewers can open **Profile → Review reports → Manage published reports** to withdraw a published report. Withdrawal and the 72-hour cutoff passed in isolated Android and Firebase emulators using synthetic reports.

The APK uses Firebase Spark and Cloudflare Workers Free. Verified UM and Visitor accounts use the same submission form and can view their own private photos and Gemma 4 results. An appointed UM Reviewer manually decides whether a report is published. Billing and automatic publication are disabled.

## Documentation

- [Demo installation, recording and source rebuild](docs/SHARED_DEMO.md)
- [FR and NFR verification by requirement](docs/REQUIREMENTS_TRACEABILITY.md)
- [Test results for the released APK](docs/SHARED_DEMO_TESTING.md)
- [Reviewer workflow](docs/REVIEWER_APP_HANDOFF.md), [Cloudflare Worker](tools/shared-demo-worker/README.md), [Firestore rules](docs/firebase/production.rules) and [Firestore indexes](docs/firebase/production.indexes.json)
- [Known limitations](docs/KNOWN_LIMITATIONS.md) and [documentation index](docs/README.md)

## Local DEV and project history

Use the [archived Windows DEV release](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/tag/v1.0.0-demo) and its [local setup instructions](START-HERE.md) for Emulator-based development. The Windows DEV workflow uses local Firebase Emulators, a local CPU model and a separate Android app ID. Earlier QA, design decisions and development notes remain linked from the documentation index.

The app labels simulated incidents and treats missing or stale campus conditions as unknown. Public summaries omit private photos, identity and Gemma 4 results.
