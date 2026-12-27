# Phase 6–10 final QA

Updated 27 December 2026.

## Overall result

The local implementation and verification work for the remaining M03, M04, M05, regression, performance and QA tasks is complete. The Android build, 21 JVM tests, 25 Firestore security-rule cases, four M01–M04 emulator integration cases, four local assessment-policy tests and the Android UI smoke test passed. The detailed matrix is in [TESTING.md](TESTING.md), and requirement-level status is in [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md).

This is a local development result. It does not establish that the app is production-ready or that model, campus, contact, notification and route behavior has been validated by UM stakeholders.

## Safety and data integrity

- Firebase project remains `umfloodwatch-5b713`. Emulator tests use local Auth/Firestore Emulator processes.
- Production Firestore rules were not deployed or modified during this work. The local proposed rules have a change to owner-only reads of an existing vote and differ from the production rules previously deployed.
- No production Firestore documents were changed by these tests.
- The 18 campus references used in the map were imported into a local emulator only. Their initial conditions remain UNKNOWN.
- No billing changes, production image uploads, remote AI calls, FCM sends, commits or pushes were performed.
- Local photos used by M03 remain app-private. They are not uploaded or visible to other devices.

## Review findings

- Reports can be submitted as private owner records. Public projections and aggregate voting require a trusted, reviewed publisher that is not present.
- AI assessment is kept separate from incident severity and resolution. The tested local pipeline writes no AI severity and cannot set a location to SAFE.
- Weather indicators identify their source and describe a heuristic, not a flood prediction or verified road condition.
- Alerts are shown from Firestore and local foreground notifications can be presented while the app is open. Remote push delivery is not implemented.
- Gate alternatives are status-based candidates. No geometry, ETA, live road closure service or guaranteed safe path exists.
- Official contact cards were checked against UM sources, but should be re-confirmed with UM before release.
- The UI test accepted the emulator's fine-location runtime prompt. That permission is now granted on the emulator. App data was retained.
- Screenshot review found clipped report filters and long Alerts sub-tab labels. The filters were rearranged, the visible labels were shortened with full accessibility descriptions, and a final UI run confirmed the report submit action is fully visible after scrolling. The same run opened the travel-mode menu, selected Driving and confirmed the displayed selection.

## Outstanding gates

1. Review the local proposed rules separately before any production deployment. Do not deploy as part of this QA record.
2. Obtain an approved shared photo-storage and trusted publishing/resolution design before public reports or cross-device images can work.
3. Validate campus coordinates, zone semantics, contacts and route information with UM.
4. Evaluate the image model on an authorized, representative and labelled dataset before making any claims about accuracy.
5. Implement and verify remote FCM delivery, production-grade background execution and access auditing if required by the final assignment.
6. Validate performance against stated service-level targets using an environment that includes security rules and representative clients.

## Repository state

The work is on `feature/modules-1-2-3` and remains uncommitted and unpushed. Local configuration, credentials, emulator fixtures and model files must remain excluded from Git.
