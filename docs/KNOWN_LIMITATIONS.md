# Shared Demo limitations

These limits apply to [v1.1.4](SHARED_DEMO.md). [Requirements matrix](REQUIREMENTS_TRACEABILITY.md)

- **Uploads and privacy.** Verified UM and Visitor accounts can upload photos to their own formal reports. A temporary Visitor grant supports two DEMO uploads. Private images and Gemma 4 results have 24-hour retention. A second eligible UM non-owner direct service test remains pending.
- **Authentication.** Verified sessions and live sign-in were exercised. The team confirmed fresh email verification passed. The password-reset flow remains unverified.
- **Review and incident data.** The v1.1.4 withdrawal and 72-hour deadline passed with isolated synthetic fixtures. The v1.1.3 Visitor submission and mobile-data Reviewer rejection used a private synthetic fixture on the shared backend. Live withdrawal of a genuine report, live crowd-vote aggregation and institutional moderation remain unverified.
- **Campus information and AI.** Campus coordinates are approximate. AI assessment and the rainfall heuristic provide supporting information. Unknown, stale or simulated conditions provide no basis for declaring a route safe.
- **Notifications and routes.** Alerts work inside the app. Gate alternatives rank candidates. Background push, turn-by-turn route geometry and ETA are outside the shared Demo.
- **Performance and offline use.** Warm screens were observed during 100-query bursts. The end-to-end three-second requirement for 100 simultaneous App users remains unverified. A previously loaded alert remained accessible offline and refreshed after reconnect. A cold launch with existing data showed saved locations and contacts. First launch after installation, new offline map tiles, and retention of a known non-Unknown hazard state remain unverified.

For local DEV-specific behavior, see the [Emulator guide](DEMO_GUIDE.md) and [integration contract](INTEGRATION_CONTRACT.md).
