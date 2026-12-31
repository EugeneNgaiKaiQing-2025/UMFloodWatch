# Local trusted services

> Local DEV services. The [current shared Android Demo](../../docs/SHARED_DEMO.md) connects to Firebase and Cloudflare.

These services are for controlled development against Firebase Authentication and Cloud Firestore Emulators. `server.cjs` requires the exact local Auth endpoint `127.0.0.1:9099`, the exact local Firestore endpoint `127.0.0.1:8080`, an HTTP loopback model URL, and binds to `127.0.0.1`. It refuses remote endpoints. Do not expose the port to a LAN or deploy this server.

## Runtime

- Node.js 22 or newer.
- Python 3.11 with the pinned dependencies in `requirements.txt` to run the actual CPU image model.
- The Firebase Auth and Firestore Emulators from `tools/firestore-tests`.

The image assessment service is a local CPU model. Its binary image class is an assistive signal only. It does not assign severity, confirm the location, estimate water depth, resolve incidents or establish route safety. A successful eligible FLOOD assessment may trigger a sanitized, unverified community projection and a `COMMUNITY_ADVISORY`; it is not official UM verification. Other incident types, non-flood images, low-confidence output and model failures are held for exception review.

## Start the emulator workflow

From the repository root, start all three local services with one command:

```powershell
.\tools\local-services\start-local-services.ps1
```

The script starts Auth/Firestore Emulators, waits for their ports, starts the pinned CPU model, verifies its revision, and then starts the loopback adapter. It requires the Firebase CLI installed by `npm ci`, the Python 3.11 virtual environment, and the model weights in the Hugging Face cache. The first model startup may need network access to fetch the pinned public weights. Ports 8080, 9099, 8788 and 8787 must be available. The script refuses to take over existing listeners.

To check local prerequisites without starting anything:

```powershell
.\tools\local-services\start-local-services.ps1 -CheckOnly
```

To stop only the service process trees recorded by the startup script:

```powershell
.\tools\local-services\stop-local-services.ps1
```

Logs and PID state are written under the ignored `tools/local-services/data/local-dev-run` directory. To enable local moderation, set `FLOODWATCH_LOCAL_MODERATOR_TOKEN` to a fresh random value of at least 32 characters in the same terminal before starting. The token is inherited by the server process and is not printed or written into those runtime files.

For a manual setup, start Auth and Firestore Emulators from `tools/firestore-tests` using `firebase.m02-emulator.json`, start `model_service.py` with the Python 3.11 environment, then start `server.cjs` with the exact local host variables shown above. The Android Emulator reaches the adapter at `10.0.2.2:8787`. The backend itself binds to `127.0.0.1:8787`.

Use `npm test` in this folder for deterministic assessment-policy, image-sanitization and storage-adapter tests. Use `npm run test:backend` in `tools/firestore-tests` for the Auth/Firestore Emulator workflow test.

## Image storage

The default `FLOODWATCH_STORAGE_DRIVER=local` stores a private development copy under the ignored `tools/local-services/data/private_reports` directory. This supports authorized processing and retrieval from the same running development machine. It is not shared across machines.

An optional Cloudinary adapter is implemented for an authenticated, server-side, cross-device image flow. It uploads assets with Cloudinary's `authenticated` delivery type and returns them only through the authenticated local backend. The API secret stays in the backend process environment and is never placed in Android resources, `BuildConfig`, or the APK. The backend does not make photo URLs public. Set `FLOODWATCH_STORAGE_DRIVER=cloudinary`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET` only after creating a Cloudinary account and reviewing the current free-plan usage limit. Do not put credentials in a committed `.env` file. Cloudinary Free is currently listed as no-card with a monthly credit allowance. The allowance is shared by storage, transformations and delivery, so it is not unlimited. This project has not connected or exercised a Cloudinary account.

Firebase Cloud Storage is not used because the current Firebase plan/requirements do not include Blaze billing. No billing or card should be enabled.

## Local review and moderation

Only a local operator with the shell token may manually publish an exception with a reason/source, mark an Emulator report as a synthetic demo, resolve it, expire stale reports, or update a campus zone to `UNKNOWN`, `CAUTION`, or `UNSAFE` with a reason and expiry. The local tool deliberately cannot promote a zone to `SAFE`. These operations are local demonstration controls, not a production moderation system. Example commands are:

- `node moderate.cjs publish <reportId> "review reason of at least 20 characters" "<official source URL>"`
- `node moderate.cjs resolve <reportId> "review reason of at least 20 characters" "<official source URL>"`
- `node moderate.cjs zone <zoneId> CAUTION UNKNOWN "review reason of at least 20 characters" "<official source URL>" 60`
- `node moderate.cjs publish-demo <reportId>`
- `node moderate.cjs expire-stale`

The moderation token is not a Firebase credential. It is a local development secret and must not be committed or pasted into chat. Manual exception publication requires a reason and HTTPS source and records a private review document. AI-automatic publication and the synthetic-demo path do not invent a source URL. Synthetic projection and advisory text uses `TEST ONLY – Simulated incident`, and the app suppresses OS notifications for that synthetic marker. Vote totals are recomputed from independent, create-only vote documents. Configurable local thresholds default to three CONFIRM or three CLEARED votes, with a minimum of two. A balanced threshold conflict is surfaced as `CONFLICTING_EVIDENCE`; `CLEARED_REPORTED` does not mean safe or resolved. The adapter never changes authoritative zone status because of AI output or votes.

The current demonstration environment defaults are `FLOODWATCH_MIN_AI_CONFIDENCE=0.70`, `FLOODWATCH_CONFIRM_THRESHOLD=3`, `FLOODWATCH_CLEARED_THRESHOLD=3`, and `FLOODWATCH_REPORT_TTL_HOURS=24`. The confidence threshold is uncalibrated and must not be adopted as a production threshold.

## Remaining external setup

The Cloudinary code is implemented and tested with a mock HTTP adapter, but no Cloudinary account or credentials were provided. Until the user configures a free account and sets server-only environment variables, local file storage remains active and photos do not sync across developer machines. Production hosting, Firestore rules/indexes deployment, FCM credentials and real-user delivery remain outside this local emulator service.
