# Shared Demo verification

| Test | Result |
| --- | --- |
| Verified UM account on Android mobile data | Opened the shared APK and submitted a private synthetic incident. Gemma 4 returned UNCERTAIN for a dark test image. |
| Owner access across networks | The same UM account read the same private result on the computer emulator. |
| Visitor visibility | A verified Visitor could not see the private submission in My reports or Public. A second eligible UM non-owner server check remains pending. |
| Manual Public review | The expired, explicitly approved synthetic KK1 summary appeared in the emulator's Public feed under Visitor. Public details omitted the photo and private analysis. No alert was created by the publication. |
| Controlled local load | 100 authenticated simulated clients ran 20,920 reads with zero errors. Campus zones p95 was 124 ms and active alerts p95 was 89 ms. |
| Live Firestore bursts and warm UI | The shared APK showed Map in 2.757 s and the populated Alerts screen in 2.668 s during tests with bursts of 100 concurrent Firestore queries. A separate first Alerts observation was 3.034 s with UI Automator polling. This does not establish a cold start or 100 distinct concurrent app users. |
| Offline and reconnect | With no default network, the emulator kept a previously loaded labelled alert visible after reopening Alerts. A server revision appeared after reconnect within the 6.324 s observation window. Offline campus references and contacts also remained accessible. Temporary alert fixtures were deactivated. |
| Worker tests | All 24 passed locally using mock service bindings and synthetic assets. |
| Verification email | Verified sessions were observed. Delivery of a new verification email was not recorded as passing. |

The project used Firebase Spark and Cloudflare Workers Free. Health and deployment checks verified automatic publication disabled. Selected evidence is summarized here without private records, user identifiers or access credentials.

## Release source rebuild

The release checkout built both debug flavors successfully with JBR 21 and the Gradle 8.9 wrapper. Production and development JVM unit tests each passed 53/53. A comparison of the original installable APK and the fresh build found 1,173 of 1,174 ZIP entries identical. Disassembly of the remaining DEX entry matched apart from the input filename lines. The distributed asset is the original accepted APK. The files are not byte-for-byte identical.

The packaged reviewer passed an isolated Firestore test for cancellation, test labelling, duplicate prevention, and a minimized public projection with a private audit record. Wrangler bundled the Worker in dry-run mode. No cloud resources were deployed for the release.
