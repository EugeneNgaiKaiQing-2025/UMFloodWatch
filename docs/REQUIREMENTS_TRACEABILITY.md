# Requirements traceability

Updated 28 December 2026. Status reflects source code and local evidence available in this repository.

| ID | Status | Evidence and remaining boundary |
| --- | --- | --- |
| FR1.1 Authentication | PARTIAL | Auth Emulator integration covers registration, email verification simulation, login, reset and session behavior. Real email-link delivery, expired-link recovery and the production project flow are not verified in this pass. |
| FR1.2 Commute mode | PARTIAL | Saved commute preference is available in Profile and used by route-candidate filtering. Persistence tests exist. End-to-end route correctness is incomplete because the app has no road graph. |
| FR1.3 Campus zone subscriptions | PARTIAL | The owner profile stores bounded zone IDs and Emulator tests cover subscription permissions. No production subscriptions or remote subscribed-zone delivery were tested. |
| FR2.1 Interactive flood map | PARTIAL | MapLibre, 18 campus references, 3 landmarks, current location and marker/list detail were exercised. Coordinates are approximate references, zone data is not in production and field verification remains pending. |
| FR2.2 Travel mode filtering | PARTIAL | Walking/Driving/Motorcycling selectors and selection persistence were exercised. Status-based candidates are filtered, but no route geometry or real-time route validation exists. |
| FR2.3 Historical hotspots and active hazards | PARTIAL | Published active reports and historical-hotspot visual treatment have separate code paths. No verified incident history or production active-hazard dataset is available, so end-to-end coverage remains incomplete. |
| FR3.1 Incident submission | Partial | Owner-private report submission and local JPEG preparation pass. In Emulator builds, an explicit owner action uploads to the loopback adapter for a private sanitized development copy. No production shared storage exists. |
| FR3.2 Community verification | PARTIAL | Create-only CONFIRM/CLEARED votes and duplicate-vote denial pass. The Emulator adapter recomputes public totals. Production aggregation and human adjudication remain unavailable. |
| FR3.3 Report feed | PARTIAL | Public/My report tabs and Emulator queries exist. A local token-protected moderator can create a minimized projection and alert. No production publisher, operational content, or full sorting/pagination/refresh validation exists. |
| FR4.1 AI image assessment | PARTIAL | The pinned open-source classifier runs through an Emulator-only adapter and passed a synthetic JPEG workflow. Accuracy across dry, wet, flooded and unrelated images, UM validation and production hosting remain unverified. |
| FR4.2 Smart advisory | PARTIAL | Deterministic report/zone summaries and uncertainty messaging are implemented. No generative LLM is connected, and broader location-query coverage is not verified. |
| FR4.3 Weather-based risk advisory | PARTIAL | Open-Meteo current/hourly data is displayed with attribution and a transparent heuristic. Weather is not a flood prediction or verified road condition. |
| FR5.1 Subscribed-zone notifications | PARTIAL | Active alert feed, expiry filtering and foreground local notifications exist. No FCM sender, background delivery or subscription-to-notification end-to-end test exists. |
| FR5.2 Alternative gates or routes | PARTIAL | Gate candidates rank by fresh status and published report counts. There is no road geometry, ETA or guarantee of safety. |
| FR5.3 Emergency contacts | PARTIAL | Click-to-dial contact cards and official UM/Malaysia source links exist. Operational UM confirmation before release remains pending. |
| NFR01 Performance | PARTIAL | 100 concurrent Emulator REST reads to each of two endpoints completed with zero errors. Latest p50/p95 was 1295/1302 ms for campus zones and 1162/1165 ms for alerts. Rules, Android networking and production contention were not measured, and the stated three-second target was not verified for the UI. |
| NFR02 Offline access | PARTIAL | Offline indicator, bundled zone list and contact cards were exercised. Last-known report/alert cache, first-launch offline and full cross-module recovery are not proven. |

Pass locally means the stated local code path and test evidence passed. It does not mean production deployment, institutional approval or end-to-end operational validation.
