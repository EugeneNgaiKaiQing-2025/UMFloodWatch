# Local demonstration guide

Updated 27 December 2026. Plan for a 10–15 minute local Android Emulator demonstration. Use synthetic/test records and avoid creating real incident reports during a class or stakeholder walkthrough.

## Preparation

1. Build with JDK 21 using the command in [SETUP_GUIDE.md](SETUP_GUIDE.md).
2. Start an Android Emulator and install `app/build/outputs/apk/debug/app-debug.apk`.
3. Confirm network access if showing Open-Meteo weather. If using the emulator-routed variant, start only the local Firebase emulators described in the setup guide.
4. Do not publish a real location, image or contact detail. The M04 automated example uses synthetic data and should be described as a local development demonstration.

## Suggested flow

1. **Map** — show the bundled campus reference points and UNKNOWN states. Open a marker and the list detail. Explain that the reference coordinates are approximate and conditions are not field-confirmed.
2. **Reports** — open Public and My reports, then the advisory tab. Point out source attribution, timestamps and the rainfall heuristic disclaimer.
3. **Report Incident** — show required type, zone and description, optional photo selection, and loading/error validation. Stop before submitting a real report unless an approved test account and test data are being used.
4. **Alerts** — show the active-alert empty state or emulator fixture. Explain that the empty state does not prove that no danger exists.
5. **Gate options** — show UNKNOWN/stale warnings and how status/report counts order candidate gates. State that the app does not calculate roads, travel time or a safe route.
6. **Emergency contacts** — show source attribution and click-to-dial behavior. Do not place a call during the demonstration.
7. **M04 local test** — if demonstrating the model, use the synthetic emulator integration test and explain that its one flat image is only a technical pipeline check, not model validation.
8. **Offline/landscape** — demonstrate the bundled location list and responsive controls. Do not imply that map tiles or every screen are available offline.

## Evidence

Screenshots from the latest UI smoke test are in `artifacts/`. See [TESTING.md](TESTING.md) for the verified screen list and test boundaries. No stakeholder or UM acceptance test is represented by this guide.
