# Requirements traceability

Updated 27 December 2026. Status reflects source code and local evidence available in this repository.

| ID | Status | Evidence and remaining boundary |
| --- | --- | --- |
| FR1.1 Authentication | Pass locally | M01 Auth Emulator integration covers registration, verification, login/reset/session-related flow. Live production behavior is separate. |
| FR1.2 User profile | Pass locally | Profile creation/update and field restrictions are covered by rules and M01 tests. Production profile recovery was previously exercised manually, but is not repeated in this phase. |
| FR1.3 Commute and subscriptions | Partial | Preferences and subscription fields are persisted and emulator validated. No production subscription population or alert-delivery validation is claimed. |
| FR2.1 Campus map | Pass locally | Map, 18 bundled campus references and 3 landmarks render. Actual field accuracy and approval remain pending. |
| FR2.2 Location, filters and detail | Pass locally | Emulator UI checked location permission, list/marker detail, UNKNOWN fallback and rotation. Current-location use is optional. |
| FR2.3 Zone subscriptions | Partial | Subscription hooks are present and emulator data path is tested. No production subscriptions or notification service validation. |
| FR3.1 Incident submission | Partial | Local UI and M03 emulator lifecycle pass. Photo files are app-private and there is no shared upload service or trusted public projection. |
| FR3.2 Community voting | Partial | Create-only vote and duplicate-vote denial pass. No trusted vote aggregation or resolution workflow exists. |
| FR3.3 Public and personal feeds | Partial | Public/My report tabs and emulator query path exist. A trusted public projection, production content and full pagination/refresh behavior remain unavailable. |
| FR4.1 Image assessment | Partial | Pinned model and emulator-only adapter pass one synthetic JPEG test. Accuracy, UM dataset evaluation and production hosting remain unverified. |
| FR4.2 Information/advisory | Partial | Deterministic report/zone responses and uncertainty messaging are implemented. No generative LLM is connected. |
| FR4.3 Weather information | Partial | Open-Meteo current/hourly data is displayed with attribution and a transparent heuristic. Weather is not a flood prediction or verified road condition. |
| FR5.1 Alerts | Partial | Active alert feed, expiry filtering and foreground local notifications exist. No FCM sender or remote delivery test. |
| FR5.2 Alternative gates | Partial | Gate candidates rank by fresh status and published report count. There is no route geometry, ETA or guarantee of safety. |
| FR5.3 Emergency contacts | Partial | Click-to-dial contact cards and official UM source links exist. UM release-time confirmation remains pending. |
| NFR01 Performance | Partial | 100 concurrent emulator REST requests to each of two endpoints completed with zero errors. Rules, Android networking, production contention and response targets were not measured. |
| NFR02 Offline resilience | Partial | Offline indicator and bundled zone list were verified. Map tiles and Firestore cache depend on prior availability; full offline behavior across every module is not proven. |

Pass locally means the stated local code path and test evidence passed. It does not mean production deployment, institutional approval or end-to-end operational validation.
