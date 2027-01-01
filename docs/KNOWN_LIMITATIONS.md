# Shared Demo limitations

These limits apply to [v1.0.0-shared-demo](SHARED_DEMO.md). See the [requirements matrix](REQUIREMENTS_TRACEABILITY.md) for scenario-level evidence.

- **Uploads and privacy.** The Worker accepts designated verified UM test accounts. Private images and Gemma 4 results have 24-hour retention. A verified Visitor was denied visibility through the app. A second eligible UM non-owner direct service test remains pending.
- **Authentication.** Verified sessions and live sign-in were exercised. The team confirmed fresh email verification passed. The password-reset flow remains unverified.
- **Review and incident data.** The release uses explicit manual approval for public summaries. The published KK1 example is an expired simulation. Genuine incident publication, live crowd-vote aggregation and institutional moderation remain unverified.
- **Campus information and AI.** Campus coordinates are approximate. AI assessment and the rainfall heuristic provide supporting information. Unknown, stale or simulated conditions provide no basis for declaring a route safe.
- **Notifications and routes.** Alerts work inside the app. Gate alternatives rank candidates. Background push, turn-by-turn route geometry and ETA are outside the shared Demo.
- **Performance and offline use.** Warm screens were observed during 100-query bursts. The end-to-end three-second requirement for 100 simultaneous App users remains unverified. A previously loaded alert remained accessible offline and refreshed after reconnect. A cold launch with existing data showed saved locations and contacts. First launch after installation, new offline map tiles, and retention of a known non-Unknown hazard state remain unverified.

For local DEV-specific behavior, see the [Emulator guide](DEMO_GUIDE.md) and [integration contract](INTEGRATION_CONTRACT.md).
