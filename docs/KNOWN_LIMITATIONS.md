# Known limitations and open blockers

## Production report/photo path

- Report photos are compressed, EXIF-corrected and metadata-stripped, then stored only in app-private files on the submitting device. The Firestore `photoPath` is a local reference, not a cloud URL. Another device cannot access it.
- No Cloudinary account, signing service, Firebase Storage or secure image upload backend is configured. Do not publish a report until an authorized private storage path and trusted publisher exist.
- The client creates an owner-private report. No trusted process currently creates a sanitized `public_reports` projection, updates authoritative zone status, resolves incidents or aggregates vote counts.

## AI

- A pinned open-source binary classifier runs locally on CPU for emulator development. It was tested on a generated synthetic image only. It has not been validated on UM flood images or field data. A model-card benchmark is not reproduced or treated as accuracy evidence.
- AI output can set ANALYZED or REVIEW_REQUIRED and a bounded summary through the emulator-only adapter. It cannot set AI severity, decide road safety, publish reports or resolve incidents. The production app does not call the local adapter.
- No external AI account or payment method is configured. Production inference requires a separately reviewed trusted backend and private photo access.

## Weather, alerts and routing

- Open-Meteo is fetched directly from the client, cached for one hour, and treated as a rainfall indicator, not a flood prediction. If stale, the screen labels the cache; failure uses cached data or an unavailable message.
- In-app alerts can be read from Firestore. Local Android notifications are foreground-only. FCM tokens, remote sender and background delivery are not implemented.
- Gate alternatives use status freshness and public active-report counts. There is no road graph, route geometry, turn-by-turn directions, ETA or guaranteed safe path. A status marked SAFE is still not a safety guarantee.
- Emergency numbers and links came from UM/Malaysian official sources, but stakeholder/UM operational confirmation remains pending. Calls open ACTION_DIAL and require user confirmation.

## Data and verification

- The 18 campus references and 3 landmarks are OSM-derived approximate points. They are not surveyed entrances. All bundled statuses are UNKNOWN and no synthetic flood history is included.
- Production `campus_zones` was not populated. Zone subscriptions against synthetic emulator zones pass; production subscription data was absent.
- Production rules are the previously approved December release. The latest local proposed rules have not been deployed. No billing, production data, or rule changes occurred during Phases 6–10.
- The 100-concurrent test is an emulator REST benchmark that bypasses security rules. It does not prove 100-user production NFR01 or actual Android render timing.
- NFR02 has a prior emulator offline map/list smoke test. Freshness UI for all cached report/alert/profile data and first-launch offline behavior across every screen remain unverified.
- No complete 15-step, two-user end-to-end production flow is possible without authorized private photo storage, trusted publication/resolution, active production campus data and remote notifications.