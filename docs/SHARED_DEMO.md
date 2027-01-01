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

The build output is `app/build/outputs/apk/production/debug/app-production-debug.apk`. On macOS or Linux, use `./gradlew` with the same task and property. Use the verified procedure below to reproduce the Release bytes. The local Android debug signing key can vary by machine, so a local build can require a separate installation. The original signing key is kept outside Git.

### Reproduce the v1.1.4 Release byte for byte on Windows

The verified Release SHA-256 is `414f37bd0f85fc7945a334898ced11b1e1ff114ea25426ec1ce31d0277d87ce2`. The APK was also compared byte for byte with the GitHub download (54,698,759 bytes), and Android `apksigner verify` passed.

A clean build and a direct incremental build starting from the exact v1.1.3 Release layout both produced SHA-256 `52f74b4357682256ffcacab4ecb546c2f5718d9a851a01995224d611a30a88c7` in the verification environment. All 1,176 ZIP entries had the same compressed payloads as the Release. The Android Gradle Plugin retains DEX packaging state across incremental builds, and the Release build's intermediate packaging step changed the final ZIP layout.

Use JBR 21.0.13.1, the checked-in Gradle wrapper, Android SDK 35, the original local debug signing configuration, and the same Firebase Android client configuration and HTTPS origin as the Release. Keep the signing key and Firebase configuration outside Git. A newly generated debug key will produce a different file. The commands below use `--offline` and require the Gradle dependencies to be cached.

From an up-to-date checkout of `main`, create a new detached worktree at the v1.1.3 source snapshot. Set `$firebaseConfig` to the absolute path of your authorized local `google-services.json` before running the commands. Start with an unused worktree path.

```powershell
$patch = (Resolve-Path 'docs/rebuild/v1.1.4-pre-index.patch').Path
$worktree = '../umfloodwatch-v114-rebuild'
$origin = '-PfloodWatchBackendOrigin=https://umfloodwatch-private-staging.eugenengai4.workers.dev'

git worktree add --detach $worktree 439c812c8597c91b22d399ce2424074816cac882
if ($LASTEXITCODE -ne 0) { throw 'Could not create the rebuild worktree.' }
Set-Location $worktree
Copy-Item -LiteralPath $firebaseConfig -Destination 'app/google-services.json' -ErrorAction Stop
.\gradlew.bat :app:assembleDebug :app:testDevelopmentDebugUnitTest :app:testProductionDebugUnitTest --offline $origin
if ($LASTEXITCODE -ne 0) { throw 'The v1.1.3 baseline build failed.' }
```

Switch to the v1.1.4 source snapshot merged into `main`. Apply the [intermediate source patch](rebuild/v1.1.4-pre-index.patch), which restores the four Java files to their state before the public-report query gained its index-backed sort. Build once, reverse the patch, then repeat the build. Keep the same worktree and its build outputs between all three builds.

```powershell
git switch --detach 5cd75221379cfdc501d165587725f2f1e21471fb
if ($LASTEXITCODE -ne 0) { throw 'Could not switch to the v1.1.4 source.' }
$buildTasks = @(
    ':app:assembleProductionDebug', ':app:assembleDevelopmentDebug',
    ':app:assembleDevelopmentDebugAndroidTest',
    ':app:testDevelopmentDebugUnitTest', ':app:testProductionDebugUnitTest'
)

git apply $patch
if ($LASTEXITCODE -ne 0) { throw 'Could not apply the intermediate source patch.' }
try {
    .\gradlew.bat @buildTasks --offline $origin
    if ($LASTEXITCODE -ne 0) { throw 'The intermediate build failed.' }
} finally {
    git apply --reverse $patch
    if ($LASTEXITCODE -ne 0) { throw 'Could not restore the exact v1.1.4 source.' }
}

.\gradlew.bat @buildTasks --offline $origin
if ($LASTEXITCODE -ne 0) { throw 'The final v1.1.4 build failed.' }
$apk = 'app/build/outputs/apk/production/debug/app-production-debug.apk'
$expected = '414f37bd0f85fc7945a334898ced11b1e1ff114ea25426ec1ce31d0277d87ce2'
if ((Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash -ne $expected) {
    throw 'The rebuilt APK does not match the v1.1.4 Release.'
}
Get-FileHash -LiteralPath $apk -Algorithm SHA256
```

## Backend and verification

- [Cloudflare Worker and local setup](../tools/shared-demo-worker/README.md)
- [Reviewer workflow](REVIEWER_APP_HANDOFF.md), [production Firestore rules](firebase/production.rules) and [production indexes](firebase/production.indexes.json)
- [CLI review and manual vote tools](../tools/shared-demo-review/README.md)
- [Shared Demo tests and results](SHARED_DEMO_TESTING.md)

The shared service uses Firebase Spark and Cloudflare Workers Free. Billing is disabled and publication requires an explicit reviewer action. The previous `v1.0.0-demo` release and the existing `Start-Demo.ps1` instructions describe the historical local DEV workflow.
