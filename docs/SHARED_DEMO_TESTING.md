# Shared Demo verification

## v1.1.3 Visitor reporting acceptance

The team used the released 1.1.3 APK and a synthetic photo to exercise the Visitor formal submission path. The submission screenshot showed a 5G connection. The team confirmed that the appointed Reviewer viewed the private photo and rejected the report over mobile data.

| Check | Result |
| --- | --- |
| Visitor formal submission | Passed. A verified Visitor created the report through the formal submission path. The acceptance record was given a private QA label after submission. Firestore rules restricted it to rejection. |
| Private photo and Gemma 4 | Passed. Worker storage contained the private photo and completed assessment. The uploader opened the result in My reports. The synthetic image returned FLOODED ROAD. |
| Reviewer photo and rejection | Passed over mobile data. The Reviewer opened the private photo, submitted a reason and rejected the report. The backend recorded the decision and reason in the private audit. |
| Public and Alerts | Passed. The rejected report had no public projection and no associated alert. This live scenario covered rejection of a synthetic report. Live publication of a genuine Visitor report remains untested. |
| Release | The released APK matched the accepted local file by SHA-256. Firebase Spark and Cloudflare Workers Free were used with billing and automatic publication disabled. |

### v1.1.3 source rebuild

Both Android Debug variants built successfully and each passed 54 JVM tests. The rebuilt production APK matched 1,175 of 1,176 ZIP entries. The remaining entry was `classes7.dex`. Its disassembly matched the release after excluding the input filenames. The rebuilt APK has a different SHA-256, so use the original release asset for identical bytes.

The 28 Worker tests, Wrangler dry run and Firestore emulator Reviewer policy test passed. The checked-in Firestore rules matched the active rules.

### Local Android community vote check

The 1.1.3 development build connected to isolated Firebase emulators. Two verified test members tapped **Confirm** and **Cleared** on a labeled local fixture. Each action wrote the corresponding vote. After explicit confirmation in the manual tally, the Public card displayed one confirmation and one cleared vote. An expired DEMO card hid both actions. The live Public feed was outside this check.

## v1.1.4 public lifecycle acceptance in isolated emulators

The Android emulator repeated both vote actions and displayed the 1–1 tally. The Public feed hid a fixture published 73 hours earlier. Firestore emulator tests confirmed that the Reviewer withdrawal hid the public record, disabled the linked alert and preserved a private audit and the source report. The deployed Public index reached READY. The candidate opened the live Public feed and displayed its empty state, consistent with the live query returning zero active reports. No live report was withdrawn for this test.

The signed 1.1.4 APK passed the UI test with a separate instrumentation APK and isolated Firebase Auth and Firestore emulators.

| Check | Result |
| --- | --- |
| Reviewer withdrawal | The Reviewer withdrew a synthetic report through **Manage published reports**. The linked test alert was disabled, and the private withdrawal reason and original report were preserved. |
| 72-hour cutoff | A second synthetic report was visible in Public before its deadline and disappeared while the screen stayed open. Visibility changed without a Firestore write. |
| Release asset | The APK download matched the signed APK used in the test by SHA-256. |

### v1.1.4 source rebuild

Both Android Debug variants and both JVM test suites passed. A fresh build matched all 1,176 ZIP entries by name and compressed payload, with a different ZIP order and whole-file hash. Replaying the original three-build sequence then matched the Release APK byte for byte, including SHA-256 `414f37bd0f85fc7945a334898ced11b1e1ff114ea25426ec1ce31d0277d87ce2`. The Release download is the exact file used for acceptance. [Verified Windows rebuild procedure](SHARED_DEMO.md#reproduce-the-v114-release-byte-for-byte-on-windows)

The 28 Worker tests and Wrangler dry run passed. The production rules matched the checked-in rules, and the Public composite index was ready.

## v1.1.2 online acceptance

The team used Wi-Fi for submission and in-app review. Both DEMO files were uploaded and the Reviewer manually approved one and rejected the other. The mobile-data workflow was not tested with v1.1.2.

| Check | Result |
| --- | --- |
| Private upload and Gemma 4 | Both synthetic photos and assessment records were present in private Worker storage. |
| Approve | The Public projection was marked **TEST ONLY – Simulated incident (DEMO)** and **EXPIRED**. Its status excludes it from the active map, and there was no associated alert or private field in Public. |
| Reject | The private decision was recorded, the entry left Pending, and no Public projection or alert was created. |
| Authorization | The designated Visitor was restricted to two DEMO submissions. Local Firestore and Worker tests exercised denial of a third DEMO, formal Visitor reporting, and unauthorized photo access. |
| Release | The accepted APK was distributed as the sole v1.1.2 asset. Its SHA-256 matched the GitHub download. Firebase Spark and Workers Free remained in use, with billing and automatic publication disabled. |

The Worker test suite passed 27 tests. The isolated Firestore Reviewer policy test passed, along with 53 JVM tests per Android Debug variant. The emulator test exercised opening the Reviewer queue and DEMO details. These local checks supplement the Wi-Fi acceptance.

### v1.1.2 source rebuild

The checked-in Android sources built both Debug flavors from rerun Gradle tasks. With the release workstation's local Firebase configuration and original signing inputs, the rebuilt production Debug APK matched the GitHub release asset byte for byte. Wrangler bundled the Worker in dry-run mode, and the checked-in Firestore rules matched the active production rules. The source synchronization did not redeploy backend services.

## Earlier v1.0.0 Shared Demo evidence

| Test | Result |
| --- | --- |
| Verified UM account on Android mobile data | Opened the shared APK and submitted a private synthetic incident. Gemma 4 returned UNCERTAIN for a dark test image. |
| Owner access across networks | The same UM account read the same private result on the computer emulator. |
| Visitor visibility | A verified Visitor could not see the private submission in My reports or Public. A second eligible UM non-owner server check remains pending. |
| Manual Public review | The expired, explicitly approved synthetic KK1 summary appeared in the emulator's Public feed under Visitor. Public details omitted the photo and private analysis. No alert was created by the publication. |
| Controlled local load | 100 authenticated simulated clients ran 20,920 reads with zero errors. Campus zones p95 was 124 ms and active alerts p95 was 89 ms. |
| Live Firestore bursts and warm UI | One warm Android emulator running the shared APK showed the Map sync timestamp within 2.757 s and the labelled Alerts fixture within 2.668 s on retest. The first Alerts observation was 3.034 s using UI Automator. The backend workload used 100-query bursts under one load-generator identity. The end-to-end target for 100 simultaneous App users remains unverified. |
| Offline and reconnect | An already loaded test alert survived reopening Alerts with no default network. Its server revision appeared within the 6.324 s reconnect observation bound. A separate cold launch with existing app data showed offline locations and contacts. First launch immediately after installation and a previously known hazard level remain unverified. |
| Worker tests | All 24 passed locally using mock service bindings and synthetic assets. |
| Verification email | The team confirmed the fresh email verification scenario passed on 1 January 2027. Live verified sign-in was previously observed on mobile data and the emulator. Password reset remains unverified. |

The latest functional retest used the released APK. On the verified Visitor test account, the commute preference and zone subscription were saved and read back, then restored. Walk, Drive and Ride were selected. KL Gate displayed a historical hotspot with Unknown current status. The Advisory returned a no-active-report response and displayed Open-Meteo weather data. The public DEMO, Alerts empty state, candidate gates and emergency contacts were also observed.

The project used Firebase Spark and Cloudflare Workers Free. Health and deployment checks verified automatic publication disabled. Selected evidence is summarized here without private records, user identifiers or access credentials.

### Earlier v1.0.0 source rebuild

The release checkout built both debug flavors successfully with JBR 21 and the Gradle 8.9 wrapper. Production and development JVM unit tests each passed 53/53. A comparison of the original installable APK and the fresh build found 1,173 of 1,174 ZIP entries identical. Disassembly of the remaining DEX entry matched apart from the input filename lines. The distributed asset is the original accepted APK. The files are not byte-for-byte identical.

The packaged reviewer passed an isolated Firestore test for cancellation, test labelling, duplicate prevention, and a minimized public projection with a private audit record. Wrangler bundled the Worker in dry-run mode. No cloud resources were deployed for the release.
