# Known limitations and open blockers

## Production report/photo path

- Report photos are compressed, EXIF-corrected and metadata-stripped, then stored only in app-private files on the submitting device. The Firestore `photoPath` is a local reference, not a cloud URL. Another device cannot access it.
- The local Emulator backend accepts owner-authenticated uploads, strips metadata and stores a private development copy. Its default disk adapter is machine-local. A Cloudinary authenticated adapter exists but is mock-tested only. No production storage/signing service is configured. Do not publish a production report until reviewed private storage and trusted publication are available.
- The Emulator-only trusted adapter automatically creates a minimized community projection and `COMMUNITY_ADVISORY` for an eligible AI-assessed flood report. A local moderator-token process retains exception publication, synthetic-demo marking and resolution. It requires Firebase Emulators. No production or institutionally authorized equivalent exists.

## AI

- The Emulator CPU service loads `prithivMLmods/Flood-Image-Detection` at revision `1fb5408`, a SigLIP 2 image-classification fine-tune. The [Hugging Face model card](https://huggingface.co/prithivMLmods/Flood-Image-Detection/tree/1fb5408d3b778c92c79b3a7894517ce794ad21f7) declares Apache-2.0 and lists `Flooded Scene` / `Non Flooded` output labels. The card names `TheNetherWatcher/DisasterClassification` as training data. The dataset's license and provenance are not independently validated here.
- The service accepts JPEG/decodable RGB images, up to 2 MB and 16 megapixels, and returns a label/confidence. One generated synthetic JPEG was passed through the real pinned CPU model. Integration rules and storage tests also use a fake model HTTP fixture. No multi-image dry/wet/flood/unrelated benchmark, accuracy validation or UM flood-image assessment has been performed. The model-card benchmark is not reproduced or treated as accuracy evidence.
- AI output is stored with model label, confidence, model ID, pinned revision and assessment timestamp. Eligible flood output can trigger community publication in the local Emulator only. AI cannot set severity, decide road safety, verify location or resolve incidents. Community status and a `CLEARED_REPORTED` tally never mean SAFE. The production app does not call the local adapter.
- The current 0.70 image-confidence threshold, 3-confirm/3-cleared community thresholds and 24-hour report TTL are demonstration defaults. They have not been calibrated against representative UM images, field evidence or a production moderation policy.
- The synthetic label `TEST ONLY – Simulated incident` and its local alert are Emulator data. Synthetic advisories are suppressed from Android OS notification delivery. No real-user notifications or production writes occurred.
- No external AI account or payment method is configured. Production inference requires a separately reviewed trusted backend and private photo access.

## Weather, alerts and routing

- Open-Meteo is fetched directly from the client, cached for one hour, and treated as a rainfall indicator, not a flood prediction. If stale, the screen labels the cache; failure uses cached data or an unavailable message.
- In-app alerts can be read from Firestore. Local Android notifications are foreground-only. FCM tokens, remote sender and background delivery are not implemented.
- Gate alternatives use status freshness and public active-report counts. There is no road graph, route geometry, turn-by-turn directions, ETA or guaranteed safe path. A status marked SAFE is still not a safety guarantee.
- Emergency numbers and links came from UM/Malaysian official sources, but stakeholder/UM operational confirmation remains pending. Calls open ACTION_DIAL and require user confirmation.

## Data and verification

- The 18 campus references and 3 landmarks are OSM-derived approximate points. They are not surveyed entrances. All bundled statuses are UNKNOWN and no synthetic flood history is included.
- Production `campus_zones` now contains 18 OSM-derived campus-zone references imported after explicit user approval on 28 December 2026. All pedestrian and vehicle statuses are UNKNOWN, and coordinates remain unverified in the field. The authenticated user has not yet manually exercised the production subscription UI.
- Production rules are the previously approved December release. The latest local proposed rules have not been deployed. No billing, production data, or rule changes occurred during Phases 6–10.
- The latest 100-concurrent test is an emulator REST benchmark that bypasses security rules. It reported 0 errors across 200 reads, with `campus_zones` p50/p95 of 1295/1302 ms and `alerts` p50/p95 of 1162/1165 ms. It does not prove 100-user production NFR01 or actual Android render timing.
- NFR02 has a prior emulator offline map/list smoke test. Freshness UI for all cached report/alert/profile data and first-launch offline behavior across every screen remain unverified.
- No complete 15-step, two-user end-to-end production flow is possible without authorized private photo storage, trusted publication/resolution and remote notifications.
