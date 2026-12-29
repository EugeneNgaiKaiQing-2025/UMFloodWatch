# M01 local verification

Use JDK 21 for Gradle 8.9. The installed Firebase CLI requires JDK 25 for the Firestore emulator. Set JAVA_HOME and PATH in separate terminal sessions as needed.

From tools/firestore-tests, start the local emulators with:

```powershell
.\node_modules\.bin\firebase.cmd emulators:start --config firebase.m01-emulator.json --project umfloodwatch-5b713 --only auth,firestore --non-interactive
node --test m01.integration.test.cjs
```

Run the test command in a second terminal. The test creates synthetic data in the local emulators only. Do not deploy the proposed rules.

From the project root, build the Android emulator variant with:

```powershell
.\gradlew.bat :app:assembleDevelopmentDebug
```

Install `app/build/outputs/apk/development/debug/app-development-debug.apk` on an Android Emulator. Its distinct ID is `com.um.floodwatch.dev`, and it connects to `10.0.2.2:9099` and `10.0.2.2:8080`. The production package keeps ID `com.um.floodwatch` and can remain installed at the same time. Production rules are deployed to umfloodwatch-5b713. Keep synthetic integration data in the local emulators. Do not use the emulator variant on a physical device without configuring its host address.

In Profile, create an account, inspect the verification status, change the commute mode, subscribe and unsubscribe to a synthetic zone, then sign out and sign back in. Restart the app to check session persistence. Guest accounts have no profile writes. Verification and reset messages are captured by the Auth emulator. Seed zones only in the local emulator using trusted test tooling.


Historical note from the initial M01 verification: the user later completed email verification and approved the production campus-zone import, as recorded in `PROGRESS.md`. Use `developmentDebug` and local Emulator data for repeatable subscription tests.