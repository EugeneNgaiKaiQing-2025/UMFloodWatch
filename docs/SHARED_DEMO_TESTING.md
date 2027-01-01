# Shared Demo verification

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

## Release source rebuild

The release checkout built both debug flavors successfully with JBR 21 and the Gradle 8.9 wrapper. Production and development JVM unit tests each passed 53/53. A comparison of the original installable APK and the fresh build found 1,173 of 1,174 ZIP entries identical. Disassembly of the remaining DEX entry matched apart from the input filename lines. The distributed asset is the original accepted APK. The files are not byte-for-byte identical.

The packaged reviewer passed an isolated Firestore test for cancellation, test labelling, duplicate prevention, and a minimized public projection with a private audit record. Wrangler bundled the Worker in dry-run mode. No cloud resources were deployed for the release.
