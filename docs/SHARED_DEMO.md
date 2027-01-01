# UM FloodWatch shared Demo

Open `UM-FloodWatch-1.1.4-Lifecycle.apk` on Android to install or update **UM FloodWatch**. Firebase and Cloudflare are configured in the distributed APK. The v1.1.4 acceptance covered Reviewer withdrawal and the 72-hour cutoff using synthetic reports in isolated emulators. [v1.1.4 release](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/tag/v1.1.4)

- Open **Reports → Public** to view active, manually approved reports. Public and the public Map layer hide reports 72 hours after publication.
- Use a verified email/password account to submit a report with a private photo and view its Gemma 4 result. Both UM and Visitor accounts use the same form. The service retains photos and results for 24 hours.
- The appointed Reviewer opens **Profile → Review reports** to examine and decide a pending report. Use **Manage published reports → Withdraw from Public** to remove a public summary and disable its linked alert, with a private audit reason.

## Rebuild this Demo

Use the v1.1.4 source on `main`, JBR/JDK 21, Android SDK 35, and the included Gradle wrapper. The GitHub-generated archives on the APK release reflect an earlier source snapshot. Obtain the authorized Firebase Android client configuration for application ID `com.um.floodwatch` from the project maintainer and save it locally as `app/google-services.json`. Git ignores this file. Set `ANDROID_HOME` or configure the SDK in Android Studio.

On Windows, run:

```powershell
.\gradlew.bat :app:assembleProductionDebug "-PfloodWatchBackendOrigin=https://umfloodwatch-private-staging.eugenengai4.workers.dev"
```

The build output is `app/build/outputs/apk/production/debug/app-production-debug.apk`. On macOS or Linux, use `./gradlew` with the same task and property. For identical distribution bytes, use the release asset. The local Android debug signing key can vary by machine, so a local build can require a separate installation. The original signing key is kept outside Git.

The release APK SHA-256 is `414f37bd0f85fc7945a334898ced11b1e1ff114ea25426ec1ce31d0277d87ce2`.

## Backend and verification

- [Cloudflare Worker and local setup](../tools/shared-demo-worker/README.md)
- [Reviewer workflow](REVIEWER_APP_HANDOFF.md), [production Firestore rules](firebase/production.rules) and [production indexes](firebase/production.indexes.json)
- [CLI review and manual vote tools](../tools/shared-demo-review/README.md)
- [Shared Demo tests and results](SHARED_DEMO_TESTING.md)

The shared service uses Firebase Spark and Cloudflare Workers Free. Billing is disabled and publication requires an explicit reviewer action. The previous `v1.0.0-demo` release and the existing `Start-Demo.ps1` instructions describe the historical local DEV workflow.
