# UM FloodWatch

## Current phase · M01 authentication and profile

M01 implements Firebase Authentication and profile preferences through a Java ViewModel and repository. Local emulator testing is opt-in. The tested Phase 2B Firestore rules are deployed to umfloodwatch-5b713; only Firestore Rules were deployed. See [M01 verification](PHASE4_M01_VERIFICATION.md).

Phase 2B commit a197424 was pushed to GitHub main and verified against the remote hash. Phase 3 provides the shared UI and navigation foundation. The app now uses Material 3 day/night resources, View Binding, a single MainActivity and five Fragment destinations. Bottom navigation exposes Map, Reports, Report Incident, Alerts and Profile. The incident label shortens to Incident on narrow screens and retains the full accessibility label.

At Phase 3, the destinations were UI previews. M01 authentication and profile have since been implemented. M02–M05 remain outside this phase. M04 advisory and M05 alerts/navigation remain Developer B's responsibility. See [Integration contract](INTEGRATION_CONTRACT.md) for the shared navigation boundary.

## Purpose

WIA2007 Mobile Application Development, UM, 2026/2027 Semester 1. The team proposes a campus flash-flood information app for students, staff and visitors. Its primary target is SDG 13.1, with 13.3 supporting awareness and early warning. Validate the problem with real UM stakeholders and retain evidence. Planning examples and suggested locations are not verified incident records.

## Requirements and deliverables

The assignment brief requires six members, at least five modules with three functional requirements each, and up to two non-functional requirements. The team plan uses these modules

| Module | Planned functions | Owner |
| --- | --- | --- |
| M01 | Authentication and guest access, commute mode, zone subscriptions | A |
| M02 | Campus map, pedestrian/vehicle filters, hotspots and incidents | A |
| M03 | Geotagged photo reports, confirmations/clearance feedback, report browsing | A |
| M04 | Photo analysis, report summaries or queries, weather risk warnings | B |
| M05 | Zone notifications, alternative routes, verified emergency contacts | B |

The planned NFRs are map and active alerts within 3 seconds under 100 concurrent active users, and access to last-known conditions and contacts during interruptions. Both require testing. Firestore caching does not guarantee offline map tiles.

The video is 10–15 minutes, due 3 January 2027 at noon. The report is due 10 January 2027 at noon, limited to 15 pages excluding appendices and 2500 words, using Times New Roman 12 pt and double spacing except tables. The brief requires AI usage disclosure and evidence of contributions and validation. Consult the lecturer's brief for full assessment criteria.

## Architecture and boundaries

The existing single app module uses Java, XML, Material and View Binding. Gradle Kotlin DSL is used only for build configuration. The project specifies SDK 35, minimum SDK 26, Java 17 compatibility, AGP 8.7.3 and Gradle 8.9. Use lightweight ViewModels and repositories as needed. A owns setup, shared models and M01–M03. B owns M04–M05 and backend integration. Review shared schema and navigation with both developers before changing them.

Firebase Authentication and Firestore are configured. Storage, Maps, messaging and trusted backend processing require separate setup and review. Cloud billing and deployment require approval. Keep credentials out of Git and privileged secrets out of the APK.

The supplied course brief, SDG appendix, AI declaration form and project planning PDF were reviewed during handover. The planning PDF is a proposal. For Android registration and configuration, consult the [Firebase Android setup guide](https://firebase.google.com/docs/android/setup). The [Storage billing guidance](https://firebase.google.com/docs/storage/faqs-storage-changes-announced-sept-2024) requires Blaze for Cloud Storage access. Use the [local emulator](https://firebase.google.com/docs/emulator-suite/) for rule tests without connecting to production.

The collection structure in the [Phase 2 review](PHASE2_REVIEW.md), including public_reports, is approved for design and validation. The [database schema](DATABASE_SCHEMA.md) and [integration contract](INTEGRATION_CONTRACT.md) record field proposals and review items. Keep AI assessment separate from incident resolution. Missing, stale, demo or AI-only data must never be shown as confirmed safe. Verify contacts and coordinates before use.

The private GitHub repository was created during Phase 2. The reviewed Firebase configuration and documentation were pushed to main in a16642a. Subsequent changes require review and authorization. Firebase project umfloodwatch-5b713 is registered for com.um.floodwatch. Email/Password and Anonymous Authentication are enabled. Standard Firestore is in asia-southeast1. The reviewed Phase 2B rules are deployed. They protect private user profiles and reserve report/vote writes for verified accounts. The production source and rollback snapshot are recorded in docs/PROGRESS.md. The project remains on Spark. No paid services or Storage provisioning are authorized.

## Academic integrity

UM Level 2 permits limited assistance such as brainstorming, code refinement and review. Students retain the core intellectual work and verify changes. Record actual prompts, assistance, affected files, human verification and tests in AI_USAGE_LOG.md. Do not fabricate results or contributions.
