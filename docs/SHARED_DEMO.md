# UM FloodWatch shared Demo

Download `UM-FloodWatch-1.1.2-DEMO.apk` from the [v1.1.2 release](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/tag/v1.1.2). Open the file on Android to install or update **UM FloodWatch**. Firebase and Cloudflare are configured in the distributed APK. The release acceptance run used Wi-Fi for upload and review. The 1.1.2 mobile-data workflow remains untested.

- Open **Reports → Public → All status** for the expired, manually approved **TEST ONLY – Simulated incident (DEMO)** summaries.
- Use an account with a verified UM email for photo upload and private Gemma 4 results. Mark synthetic uploads **DEMO only · simulated incident**. The service retains photos and results for 24 hours. A designated verified Visitor can upload up to two DEMO reports if given a temporary grant.
- The appointed Reviewer opens **Profile → Review reports** to view the private photo, enter a reason and choose **Approve expired DEMO** or **Reject report**. An approval produces an expired public summary without a map marker or alert. A rejection stays private.

## Rebuild this Demo

Use the v1.1.2 source on the default branch, JBR/JDK 21, Android SDK 35, and the included Gradle wrapper. Obtain the authorized Firebase Android client configuration for application ID `com.um.floodwatch` from the project maintainer and save it locally as `app/google-services.json`. Git ignores this file. Set `ANDROID_HOME` or configure the SDK in Android Studio. The generated source archives on the v1.1.2 APK release reflect the earlier tag snapshot.

On Windows, run:

```powershell
.\gradlew.bat :app:assembleProductionDebug "-PfloodWatchBackendOrigin=https://umfloodwatch-private-staging.eugenengai4.workers.dev"
```

The build output is `app/build/outputs/apk/production/debug/app-production-debug.apk`. On macOS or Linux, use `./gradlew` with the same task and property. For identical distribution bytes, use the release asset. The local Android debug signing key can vary by machine, so a local build can require a separate installation. The original signing key is kept outside Git.

The release APK SHA-256 is `962fa9c7cce5f3a814233e27c6827f954193a574653f2eb87f3a804d8bbba88f`.

## Backend and verification

- [Cloudflare Worker and local setup](../tools/shared-demo-worker/README.md)
- [Reviewer workflow](REVIEWER_APP_HANDOFF.md) and [production Firestore rules](firebase/production.rules)
- [CLI review and manual vote tools](../tools/shared-demo-review/README.md)
- [Shared Demo tests and results](SHARED_DEMO_TESTING.md)

The shared service uses Firebase Spark and Cloudflare Workers Free. Billing is disabled and publication requires an explicit reviewer action. The previous `v1.0.0-demo` release and the existing `Start-Demo.ps1` instructions describe the historical local DEV workflow.
