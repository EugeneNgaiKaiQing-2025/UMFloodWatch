# Phase 6–10 final QA

> Historical phase QA. Current release tests are in [Shared Demo verification](SHARED_DEMO_TESTING.md).

Updated 28 December 2026.

## Latest build-variant verification

Production and development Debug APKs were rebuilt with JBR 21.0.13.1 and Gradle 8.9. Each flavor passed 28/28 JVM tests and Lint completed with 0 errors and 11 warnings. The DEV APK was installed alongside the existing production package and configured for local Auth/Firestore Emulators. The targeted Alerts/Routes/Contacts/Reports transition smoke passed, including rotation and return paths. See [TESTING.md](TESTING.md) for APK identities, installed hash and Emulator data checks.

## Previous functional verification baseline

## Previous functional verification detail

The local implementation and verification work for the remaining M03, M04, M05, regression, performance and QA tasks is complete. On JBR 21.0.13.1 with Gradle 8.9, `assembleDebug`, all 25 JVM tests and Lint passed. Lint has 0 errors and 11 warnings. Firestore baseline, proposed rules and validation passed 4/4, 15/15 and 11/11. M01–M04 plus local-backend integration passed 6/6. The local-service unit suite passed 8/8, the M04 assessment-policy suite passed 4/4, the full Android UI smoke passed, and the 200-request Emulator load run completed without errors. The detailed matrix is in [TESTING.md](TESTING.md), and requirement-level status is in [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md).

This is a local development result. It does not establish that the app is production-ready or that model, campus, contact, notification and route behavior has been validated by UM stakeholders.

## Safety and data integrity

- Firebase project remains `umfloodwatch-5b713`. Emulator tests use local Auth/Firestore Emulator processes.
- Production Firestore rules were not deployed or modified during this work. The local proposed rules have a change to owner-only reads of an existing vote and differ from the production rules previously deployed.
- No fresh byte-for-byte export of the live production rule source was made in this task. `docs/firebase/production.rules` and `docs/FIREBASE_AUDIT.md` remain the previously recorded review snapshot, so exact active-rule comparison is still pending.
- No production Firestore documents were changed by these tests.
- The 18 campus references used in the map were imported into a local emulator only. Their initial conditions remain UNKNOWN.
- No billing changes, production image uploads, remote AI calls or FCM sends were performed. No changes were pushed.
- Original M03 photos remain app-private on the device. An explicit Emulator assessment action sends a copy to the local adapter. Its default private disk storage is machine-local. Optional authenticated Cloudinary storage has only mock-adapter coverage and is not configured.

## Review findings

- Reports can be submitted as private owner records. The Emulator-only loopback service can sanitize and privately store an image, run the local model, aggregate votes, and execute token-protected publish, resolve and zone-review flows. It refuses to set a zone SAFE. This adapter is not a production publisher or institutional moderation service.
- AI assessment is kept separate from incident severity and resolution. The tested local pipeline writes no AI severity and cannot set a location to SAFE.
- Weather indicators identify their source and describe a heuristic, not a flood prediction or verified road condition.
- Alerts are shown from Firestore and local foreground notifications can be presented while the app is open. Remote push delivery is not implemented.
- Gate alternatives are status-based candidates. No geometry, ETA, live road closure service or guaranteed safe path exists.
- Official contact cards were checked against UM sources, but should be re-confirmed with UM before release.
- The UI test preserved the emulator's existing fine-location permission and app data.
- Screenshot review found clipped report filters and long Alerts sub-tab labels. The filters were rearranged, the visible labels were shortened with full accessibility descriptions, and a final UI run confirmed the report submit action is fully visible after scrolling. The same run opened the travel-mode menu, selected Driving and confirmed the displayed selection.

## Outstanding gates

1. Review the local proposed rules separately before any production deployment. Do not deploy as part of this QA record.
2. Obtain an approved shared photo-storage and trusted publishing/resolution design before public reports or cross-device images can work.
3. Validate campus coordinates, zone semantics, contacts and route information with UM.
4. Evaluate the image model on an authorized, representative and labelled dataset before making any claims about accuracy.
5. Implement and verify remote FCM delivery, production-grade background execution and access auditing if required by the final assignment.
6. Validate performance against stated service-level targets using an environment that includes security rules and representative clients.

## Repository state

The work is on `feature/modules-1-2-3` and has not been pushed. Local configuration, credentials, emulator fixtures and model files must remain excluded from Git.
