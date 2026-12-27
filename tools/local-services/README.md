# Local M03 photo and M04 model services

These services are a development-only, zero-cost path. The Node process binds to `127.0.0.1`, refuses to start unless both Firebase Authentication and Firestore emulator host variables are set, and never accepts production Firebase configuration. Photos are kept under the ignored `data/private_reports/` directory. Nothing uploads photos to Cloudinary, a public URL, or a hosted AI service.

## Requirements

- Node.js 22 or newer
- Python 3.11 (not currently installed in the inspected workstation)
- Firebase Auth and Firestore emulators on ports 9099 and 8080
- About 372 MB for the model weights and additional free disk/cache space. The model repository contains other large checkpoints, but the loader pins the single selected revision and does not fetch those checkpoints.

## Start the model process

```powershell
Set-Location C:\AndroidProjects\UMFloodWatch\tools\local-services
py -3.11 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe model_service.py
```

The first start downloads the public Apache-2.0 `prithivMLmods/Flood-Image-Detection` weights to the local Hugging Face cache. Image bytes are sent only to `127.0.0.1:8788`. It is a binary image classifier and cannot estimate water depth or establish a road condition. Its model-card benchmark is not independently reproduced here and does not validate UM campus performance.

## Start the emulator-only trusted adapter

In a second terminal, after starting both Firebase emulators:

```powershell
Set-Location C:\AndroidProjects\UMFloodWatch\tools\local-services
$env:FIRESTORE_EMULATOR_HOST='127.0.0.1:8080'
$env:FIREBASE_AUTH_EMULATOR_HOST='127.0.0.1:9099'
$env:GCLOUD_PROJECT='umfloodwatch-5b713'
npm install
npm start
```

The Android emulator build must use `-PlocalFirebaseEmulators=true`. The app submits compressed JPEG bytes to `10.0.2.2:8787`; the adapter verifies an authenticated, email-verified Firebase Emulator ID token, confirms report ownership, stores a private local copy, calls the local model, and records only `verificationStatus`, `aiSummary`, and null `aiSeverity` in the emulator. It never publishes `public_reports`, resolves incidents, or writes zone safety status. Production app builds do not call this endpoint.

## Limits

This adapter is not an internet-accessible backend and is not production storage, AI, or moderation infrastructure. It is unavailable to users on other devices and is not deployed. Model service failure records `FAILED`; retry is available for a later M04 attempt. A real production workflow would require a separately reviewed trusted backend and secure private image storage. No Cloudinary credentials or account are configured.
