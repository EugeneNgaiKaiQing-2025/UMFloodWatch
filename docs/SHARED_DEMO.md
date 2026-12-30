# UM FloodWatch shared Demo

Download `UM-FloodWatch-Private-Staging.apk` from the [shared Demo release](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/tag/v1.0.0-shared-demo). On Android, open the downloaded file and install it. Open **UM FloodWatch** while connected to Wi-Fi or mobile data. Firebase and Cloudflare are already configured in the downloadable APK.

- Open **Reports → Public → All status** for the manually approved, expired KK1 simulation. It carries the **TEST ONLY – Simulated incident (DEMO)** label.
- Use the designated verified UM test account for the private photo and Gemma 4 recording. Use that account only with its owner's participation. Upload a synthetic test image on recording day. The staging service retains images and results for 24 hours.
- Keep the moderator steps on the reviewer's computer. The App displays the approved summary through Firestore.

## Rebuild this Demo

Use JBR/JDK 21, Android SDK 35, and the included Gradle wrapper. Obtain the authorized Firebase Android client configuration for application ID `com.um.floodwatch` from the project maintainer. Put it at `app/google-services.json` on your computer. Git ignores that file. Set `ANDROID_HOME` or use Android Studio to configure the SDK.

On Windows, run:

```powershell
.\gradlew.bat :app:assembleProductionDebug "-PfloodWatchBackendOrigin=https://umfloodwatch-private-staging.eugenengai4.workers.dev"
```

The build output is `app/build/outputs/apk/production/debug/app-production-debug.apk`. On macOS or Linux, use `./gradlew` with the same task and property. For identical distribution bytes, use the release asset. The local Android debug signing key can vary by machine, so a local build can require a separate installation. The original signing key is kept outside Git.

The release APK SHA-256 is `542e23180756054b495417d4596173f934b8ce1b0908bdfa518c52f5adedcabc`.

## Backend and verification

- [Cloudflare Worker and local setup](../tools/shared-demo-worker/README.md)
- [Manual reviewer tool](../tools/shared-demo-review/README.md)
- [Shared Demo tests and results](SHARED_DEMO_TESTING.md)

The shared service uses Firebase Spark and Cloudflare Workers Free. Publication requires an explicit reviewer action. The previous `v1.0.0-demo` release and the existing `Start-Demo.ps1` instructions describe the historical local DEV workflow.
