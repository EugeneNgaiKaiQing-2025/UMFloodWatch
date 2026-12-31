# UM FloodWatch Final QA and Implementation Audit

> Historical audit from before the shared cloud Demo. See the [current requirements matrix](REQUIREMENTS_TRACEABILITY.md) and [verification](SHARED_DEMO_TESTING.md).

Updated 29 December 2026.

## Scope and evidence

This review covers the WIA2007 group-project brief, Appendix 1, the repository requirements traceability, architecture/schema/integration documents, known limitations, current source, proposed local Firestore rules, and the latest local verification run. The brief requires a real UM problem tied to a selected SDG target, a six-person team with at least 20 hours per member, at least five modules with three functional requirements each, no more than two justified non-functional requirements, appropriate testing, a 10–15 minute demonstration, and a final report limited to 15 pages and 2,500 words excluding appendices. It also requires team-contribution evidence, references and an accurate AI-use declaration.

The project selects SDG 13.1, with 13.3 as a supporting target. Appendix 1 describes campus hazard awareness, reporting, alerts, route guidance, emergency contacts, and optional AI assistance as relevant examples.

Project Planning.pdf was present and identified as a two-page PDF. Its text could not be extracted in this environment because the installed Acrobat COM interface returned access denied and the available Poppler tools did not include pdftotext. The schedule and planning-specific claims below therefore rely on the assignment brief and repository handover, not a full reading of that PDF.

The current source and local build were reviewed. No production Firebase project, production documents, rules, billing settings, user accounts, or remote Git repository were accessed or changed. Existing uncommitted project work was preserved.

## Executive assessment

UM FloodWatch is a broad, useful development prototype with working local paths across M01–M05. No top-level functional requirement is fully production-complete. The product is suitable for a controlled development demonstration when its local Firebase Emulator, trusted backend, and model services are running. It is not production-ready.

Two reported issues were corrected in code:

- Alerts now waits for both the active-alert snapshot and the authenticated user's subscription snapshot before presenting the empty state. A non-empty rendered list now always replaces an earlier empty message. Read failures show an error with a retry action.
- Synthetic-demo state now survives missing or inconsistent fields across the private report, public projection, map, and alert UI. The trusted local publication workflow repairs missing demo markers on idempotent re-publication. Synthetic alerts remain suppressed from Android OS notifications.

The latest local build and test run passed for both Android variants. The live Emulator data and rendered UI could not be verified in this pass because Auth, Firestore, backend, and model ports were not listening, and the ADB server would not connect. No services were restarted.

## Requirement-by-requirement compliance matrix

All statuses below are conservative. “Implemented” describes the verified component listed in the row. “Missing” names a required or expected boundary that remains absent or unverified.

| Requirement | Status | Implemented or evidenced | Missing or unverified |
| --- | --- | --- | --- |
| FR1.1 Authentication | PARTIAL | Registration, email/password login, guest access, logout, reset and verification flows exist. Profile recovery is supported. Emulator and manual tests are recorded in project history. | Production email-link recovery, account-domain policy and end-to-end production verification were not re-tested here. |
| FR1.2 Commute preferences | PARTIAL | Commute mode is stored in the user profile and supplied to route-candidate filtering. | A route graph, route geometry, travel time and real road-condition validation are absent. |
| FR1.3 Campus subscriptions | PARTIAL | Profile subscription IDs can be edited and are used to filter community advisories. Local ownership rules have test coverage in prior project records. | Current Emulator subscription data was unavailable. Production subscription-to-delivery behavior is unverified. |
| FR2.1 Interactive campus map | PARTIAL | MapLibre, bundled campus-zone references, status markers, report markers and zone/report detail screens exist. | Campus points are approximate OSM-derived references. Entrance coordinates and zone semantics need UM field validation. |
| FR2.2 Travel-mode filtering | PARTIAL | Walking, driving and motorcycling preferences feed gate/status candidate selection. | Candidates are not routable paths. There is no road graph, ETA, live closure feed or guarantee of safety. |
| FR2.3 Hotspots and active hazards | PARTIAL | Active published reports can appear on the map and historical-hotspot styling has a separate path. | No verified historical flood dataset or production hazard feed is available. |
| FR3.1 Incident submission | PARTIAL | Private owner reports, local photo preparation and an Emulator-only trusted assessment adapter exist. | There is no production private-photo storage and trusted publication service. Cross-device photo access is unavailable. |
| FR3.2 Community verification | PARTIAL | CONFIRM and CLEARED votes are unique by user, owner votes are restricted, and the local adapter aggregates community counts. | Production aggregation and an institutionally governed dispute/adjudication path are absent. Community votes do not make a location safe. |
| FR3.3 Report feed | PARTIAL | Public, My Reports and Advisory views exist. Query replacement, location aliases and listener-generation guards are implemented. | Production publication is unavailable. Production pagination, refresh behavior and scale validation are incomplete. |
| FR4.1 Image assessment | PARTIAL | The DEV workflow can run a pinned CPU image classifier through the trusted local adapter and persist structured model evidence. | One synthetic-image run is not an accuracy evaluation. Representative labelled UM images, false-positive analysis, provenance review and production hosting are missing. |
| FR4.2 Smart advisory | PARTIAL | Deterministic campus-report summaries and location-aware query parsing are available. | It is not a generative chatbot. Broader language coverage and usefulness evaluation with UM users are unverified. |
| FR4.3 Weather advisory | PARTIAL | Open-Meteo current/hourly data and an explained rainfall heuristic are present. | Weather is not flood prediction or verified road status. No UM validation or reliability target is established. |
| FR5.1 Alerts and notifications | PARTIAL | Firestore alerts, subscription filtering, expiry checks and foreground local notifications exist. The stale empty-state race was corrected. | FCM, background delivery and a fresh end-to-end subscription notification test are absent. |
| FR5.2 Alternative routes | PARTIAL | Gate alternatives rank current status freshness and active public-report counts, with unknown-state caveats. | No route geometry, navigable path, ETA or verified closure data is provided. |
| FR5.3 Emergency contacts | PARTIAL | Contact cards, click-to-dial and source links exist. Calls require user confirmation. | Operational details still need UM confirmation and a stakeholder acceptance check. |
| NFR01 Performance | PARTIAL | Prior project records describe a 100-concurrent Emulator REST read check with zero request errors. | It bypassed security rules and Android rendering. The stated three-second UI target and production contention were not demonstrated in this pass. |
| NFR02 Offline access | PARTIAL | Bundled zone and contact data, a cache indicator and prior offline map/list checks are recorded. | First-launch offline, freshness across reports/alerts/profile, and reliable cross-module recovery are not proven. |

The assignment also requires evidence of a genuine UM problem and user study, balanced team roles, a 10–15 minute video, and a final report within the stated length limits. These are submission artifacts and stakeholder-evidence obligations, not features proven by an APK. The repository needs current interview/survey evidence, role evidence, final video/report materials and references before submission.

## Cross-cutting implementation review

### Architecture and UI

- The app uses Java, XML, Material 3, View Binding, one app module and a single-activity fragment navigation structure. Production and development build variants compile.
- The development variant is configured for local Firebase Emulators and local trusted services. The production variant retains the production application ID/configuration. Both variants build, but neither was launched for runtime verification in this pass.
- Loading, empty and error states are present across the modules. Alerts now distinguishes loading, empty, unavailable and retry states. Further screen-reader, large-font, colour-contrast and tablet checks remain necessary.
- The most complex feature logic remains concentrated in ReportsFragment and AlertsFragment. Repositories and policies provide some separation, but the fragments still coordinate data listeners, UI state and module behavior. A later refactor should preserve current contracts and teammate boundaries.
- Demo thresholds, TTLs, route candidates and local service ports are configuration constants. They must not be described as calibrated operational policy.
- Report, advisory and alert data must keep AI assessment separate from user-reported severity, community feedback and authoritative campus risk. Unknown or stale status must never imply safety.

### Firebase, privacy and environment separation

- Client writes to authoritative public projections, alerts and campus-zone status are restricted in the proposed local rules. The proposed rules were not deployed or tested against a running Emulator in this pass.
- The local trusted backend creates sanitized public projections and alerts. It is development-only. No production equivalent for photo handling, publication, vote aggregation, moderation or resolution is established.
- Report photos are local/app-private or locally stored in the development adapter. The production application cannot offer a reviewed shared-photo workflow yet.
- Production rules and production data were not modified. The local proposed rules remain separate from the production rules snapshot.
- Documentation is inconsistent about campus_zones: docs/REQUIREMENTS_TRACEABILITY.md says zone data is not in production, while docs/KNOWN_LIMITATIONS.md records an approved 18-zone production import. Reconcile these documents before relying on the traceability summary.

### AI, offline behavior and notifications

- The classifier is assistive only. It cannot verify the reported location, infer exact water depth, set a zone to SAFE, or resolve an incident. The single synthetic test image does not establish model accuracy or a production confidence threshold.
- The weather heuristic communicates rainfall indicators, not predicted flooding or road conditions.
- Notifications are foreground-only. Android OS notifications are not a substitute for FCM/background delivery, and synthetic advisories are suppressed from OS notification delivery.
- Offline access is useful but incomplete. A full last-known report/alert cache, cache freshness display and synchronization recovery remain unverified.
- Alternative gates are suggestions based on status and reports. They are not safe routes. Emergency contacts remain subject to UM operational validation.

### Lint and static review

Both flavor lint tasks completed with zero errors and 11 warnings each:

- Eight dependency-version advisories. These are informational and were not addressed by changing pinned dependencies.
- One MergeRootFrame suggestion.
- Two possible background overdraw notices.

Lint also emitted Kotlin metadata 2.2.0 versus 2.0.0 diagnostics while analyzing MapLibre/Kotlin dependencies. Gradle completed successfully. No dependency upgrade was made for this audit.

## Prioritized open issues

| Priority | Issue | Impact / next action |
| --- | --- | --- |
| P1 | No production trusted report/photo/publishing service | Users cannot safely submit shared production reports or view production-sourced community projections. Design and security-review this service before a public rollout. |
| P1 | AI accuracy and thresholds are unvalidated | Build an authorized labelled dataset with dry, wet, flooded and unrelated images. Measure errors and calibrate thresholds before making operational claims. |
| P1 | Campus-zone data and coordinates lack field verification | Confirm zone boundaries, entrances, IDs and accessibility with UM stakeholders. Keep statuses UNKNOWN until evidence supports a change. |
| P1 | Current live Emulator and UI verification unavailable | Required local service ports 8080, 9099, 8787 and 8788 had no listeners; ADB could not connect. Re-run the Emulator integration and DEV UI smoke when services are healthy. |
| P2 | No FCM or background alert delivery | Add a reviewed delivery service, token lifecycle, consent and retry policy, then test subscribed users end to end. |
| P2 | Gate candidates are not routes | Integrate an approved campus road graph/closure source or label the current feature consistently as gate alternatives. |
| P2 | Offline coverage is partial | Define data freshness and stale-data messaging for reports, alerts and profile data, then test reconnection and conflict behavior. |
| P2 | UM contacts and operating workflow need confirmation | Ask relevant UM units to confirm contact details, escalation and ownership of official statuses. |
| P2 | Fragment responsibilities are broad | Move listener orchestration and state transformations into tested repositories/ViewModels in a follow-up that preserves module ownership. |
| P2 | Documentation contradicts itself on production zones | Align requirements traceability, known limitations and current production import status. |
| P3 | Layout and accessibility evidence is incomplete | Test larger font scales, TalkBack, colour contrast, keyboard/touch targets, landscape and additional screen classes. |

## Production readiness

**Not production-ready.** Local Android builds and JVM tests pass, but the critical production path is missing or unverified: private photo storage, trusted publication and aggregation, calibrated AI performance, UM-verified campus data/contacts, background notifications, live security-rule validation, offline recovery and stakeholder approval.

Do not use the production variant as an operational incident-reporting tool until those blockers are closed. Do not deploy local proposed rules or demo backend code without a separate review and explicit approval.

## Recommended assignment demonstration workflow

1. Start only the reviewed local Auth/Firestore Emulators, trusted backend and CPU model. Confirm health and use the DEV application, clearly separated from production.
2. Sign in with a verified synthetic UM student account and show profile/commute preferences and a campus-zone subscription.
3. Open the map and explain that unverified coordinates/status are references. Show UNKNOWN and avoid describing any point as safe.
4. Submit one clearly authorized fictional flood image manually. Show reported severity separately from the model label, confidence, version and assessment time.
5. Show the private report, then its sanitized community projection and TEST ONLY – Simulated incident label. Explain that an AI-assisted community advisory is not official UM verification.
6. Use independent test accounts to demonstrate CONFIRM/CLEARED vote behavior and duplicate prevention. Do not claim a single vote resolves an incident or confirms safety.
7. Show the subscribed advisory in Alerts, the map marker, route/gate candidates and emergency contacts with their limitations. Do not send synthetic notifications to real users.
8. Show a failure/offline case and explain stale/unknown behavior, then present actual test evidence and the remaining production blockers.
9. In the final report/video, include verified UM problem evidence, stakeholder input, balanced member roles, current test data, references and the concise AI Usage Log. Keep the presentation within 10–15 minutes and the report within the assignment’s limits.

## Verification record for this audit

| Check | Result |
| --- | --- |
| JDK / Gradle | JBR 21.0.13.1 / Gradle 8.9 |
| :app:testDevelopmentDebugUnitTest | 44 passed, 0 failures |
| :app:testProductionDebugUnitTest | 44 passed, 0 failures |
| :app:assembleDevelopmentDebug | Passed |
| :app:assembleProductionDebug | Passed |
| :app:lintDevelopmentDebug / production equivalent | Passed, 0 errors and 11 warnings per flavor |
| Local service unit suite | 14 passed, 0 failed |
| node --check for local backend and modified integration test | Passed |
| git diff --check | Passed |
| Fresh Firestore/Auth/backend Emulator integration | Not run; required host ports were not listening |
| Actual installed-app UI / KK10 record verification | Not run; ADB server could not connect |
| Production Firebase, rules, billing, app data and user sessions | Not changed |

Earlier Emulator and manual-test results recorded in existing project docs are historical evidence. They were not re-run or represented as current-pass results here.
