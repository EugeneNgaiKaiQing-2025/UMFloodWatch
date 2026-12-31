# Firebase read-only audit

> Historical Firebase snapshot. See the [shared Demo guide](SHARED_DEMO.md) for the current services.

Audit date 28 December 2026, local time. This review used the Firebase Console in read-only mode and local project configuration. No Firebase resource, rule, document, billing setting, or account was changed.

## Findings

| Topic | Finding | Evidence status |
| --- | --- | --- |
| Project configuration | Console project is UM FloodWatch with project ID **umfloodwatch-5b713**. Local **app/google-services.json** targets the same project and package **com.um.floodwatch**. The file remains ignored and is not included in this review package. | Verified in console and local config |
| Android package | **com.um.floodwatch** | Verified in Gradle and local Firebase config |
| Pricing plan | Spark, displayed as the free monthly plan | Verified in console |
| Authentication providers | Email/Password and Anonymous are enabled | Verified in console |
| Email verification | The built-in email-verification template is present. The app sends verification and gates selected actions. Authorized domains and link-completion behavior were not rechecked. | Template verified, end-to-end delivery not verified |
| Authentication account count | Three accounts were displayed, two anonymous and one email/password. No account identifiers or addresses are retained in this audit. | Aggregate only |
| Firestore database | The default Firestore database is present. | Verified in console |
| Firestore location and edition | Earlier project setup records say Singapore (**asia-southeast1**) and Standard edition. The current Console data page did not display these fields and the CLI database query could not complete because Firebase CLI could not write its local auth cache. Treat location and edition as historically recorded, not freshly confirmed here. | Historical, current metadata unverified |
| Root collections | The Console root collection list displayed only **users**. One document was visible. The list showed no **campus_zones**, **flood_reports**, **public_reports**, **alerts**, **emergency_contacts**, or **weather_data** root collection. | Read-only Console observation |
| Observed profile schema | **name** string, **role** string, **commuteMode** string, **createdAt** timestamp, and **subscribedZoneIds** array. Only names and types are recorded. No values, IDs, or user content are included. | Field names/types only |
| Composite indexes | The Firestore composite-index page displayed no manually defined composite indexes. Single-field indexing is managed by Firestore. No declarative index manifest is present in the repository. | Verified in console and repository |
| Deployed rules | The active rules page showed a latest release dated 26 December 2026 at 2:10 AM in the console display. The source snapshot in **firebase/production.rules** is the previously verified deployment source from the local committed baseline. The Console editor was inspected read-only, but its complete text was not exported in this audit, so this is not a new byte-for-byte export. | Release timestamp observed; source provenance documented |
| Local rules difference | The current uncommitted proposal adds email/domain-derived roles, verified-email subscription requirements, UM-member report/vote checks, and an owner-only vote read. The production baseline does not contain those current M01 refinements. | Source comparison |
| Campus data | No production **campus_zones** root collection was displayed. The bundled 18 zone references and 3 landmarks are local review data and were not imported to production. | Console and repository |
| Public reports | No production **public_reports** root collection was displayed. | Console observation |
| Photo storage | The Android app uses app-private files for report photos. The Firestore **photoPath** is not a shared upload URL. No Firebase Storage SDK, Storage rules, or hosted upload service is configured in the Android app. | Source inspection |
| AI processing | No production AI endpoint is configured. The Python model and Node adapter are local development services, require both Firebase emulators, and bind to loopback. | Source inspection |
| Firebase Cloud Messaging | No FCM dependency, token registration, or remote sender is present. M05 notifications are local and foreground-triggered. | Source inspection |
| Trusted backend | No deployed backend is evidenced by this repository. **tools/local-services/** is a loopback-only emulator development service, not a production service. | Repository inspection |
| Required production setup | Validate and deliberately import campus zones, provide reviewed private photo storage, create a trusted publication and vote aggregation path, provision alert production data and remote delivery if required, review indexes against real queries, and complete email-link and two-account production checks. | Remaining work |

## Rules review

The last release source retained at the time of the prior authorized deployment is included as a reviewable text snapshot. The active Console page showed a **verifiedUser**-based ruleset and the same restrictive rule structure. The current local proposal is intentionally separate and must not be treated as deployed. The snapshot contains no user data or credentials.

The production baseline has owner-scoped user and private-report access, authenticated read paths, verified-password report writes, bounded list queries, create-only votes, and a deny-by-default catch-all. It does not contain an unrestricted **allow read, write: if true** rule. Its main differences from the current proposal are that it lacks UM-domain and role-claim binding, does not require verified email for subscription changes, and does not permit the owner-only vote **get** added to the local proposal.

No production rule was deployed or modified during this audit.

## Audit limitations

The local Firebase CLI has a cached account, but its project-list operation failed with an **EPERM** error while writing under the user config directory. The Firebase Console was available and supplied the read-only findings above. No direct REST export, database export, private-document export, or user-data download was performed.
