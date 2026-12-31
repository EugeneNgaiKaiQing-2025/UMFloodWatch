# UM FloodWatch DEV • Windows demo

> Historical Windows DEV guide for [v1.0.0-demo](https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch/releases/tag/v1.0.0-demo). Start with the [current Android Demo](docs/SHARED_DEMO.md) for recording and installation.

Download **UMFloodWatch-DEV-Windows.zip** from the archived GitHub Release. It includes the signed debug APK, local service launchers and demo data generator. The separate APK is for teammates who already have the local services running. GitHub's source archives omit the APK.

## First run

1. Use Windows with PowerShell 7, Node.js 22 or 24 with npm, Python 3.11 with the Windows launcher, JDK 21 or 25 on PATH, and Android Studio with an Android Virtual Device (Medium Phone API 37 recommended). Use JDK 21 if building source with Gradle.
2. Verify the ZIP checksum against the release notes with `Get-FileHash .\UMFloodWatch-DEV-Windows.zip -Algorithm SHA256`. After checking the source and checksum, if Windows blocks downloaded scripts, right-click the ZIP, choose Properties and Unblock before extraction. Extract into a fresh folder without spaces, such as `C:\UMDemo`. Keep the original ZIP for a fresh rehearsal.
3. Open PowerShell 7 in the folder containing Start-Demo.ps1. Close other Firebase emulator runs first using their own stop scripts. Leave ports 4400, 8080, 9099, 8787 and 8788 free.

```powershell
cd C:\UMDemo
.\Start-Demo.ps1 -CheckOnly
.\Start-Demo.ps1
```

The check only verifies local command prerequisites. First start downloads npm packages, CPU PyTorch, the Firestore emulator and public model weights. Allow time and disk space before recording. No Firebase login, billing, production configuration or private keys are needed. Do not expose local ports to the network.

4. Wait for **UM FloodWatch DEV ready**. In Android Studio Device Manager, start the Android emulator on this same PC. Drag **UM-FloodWatch-DEV.apk** onto it and open **UM FloodWatch DEV**. Android uses 10.0.2.2 to reach this PC. A physical phone cannot use this setup unchanged.
5. Open Profile and sign in. Read the generated password privately before recording. All four accounts share the password on this installation only.

```powershell
Get-Content .\tools\local-services\data\phase12-password.txt
```

| Test account | Try |
|---|---|
| phase12.student1@siswa.um.edu.my | Walking, KL Gate report, subscriptions, new report |
| phase12.student2@siswa.um.edu.my | Driving, FSKTM report, independent voting on a new report |
| phase12.staff@um.edu.my | Community votes, alerts and alternative gates |
| phase12.visitor@example.invalid | Viewing and restricted actions |

## Rehearsal

- First setup generates 18 campus zones, four synthetic users, two TEST ONLY reports, two sample votes, two advisories and three simulated gate overlays. Never present these as live conditions or official safety decisions.
- Try Map → KL Gate, Reports → Advisory → Heavy rain, and Alerts → Routes. Weather simulation is local. Live weather and new map tiles need internet.
- For an actual image classification, copy an authorized test image into the emulator and submit a new test report. The seeded reports have no photos. The classifier does not measure water depth or verify safety.
- Advisories and gate overlays last two hours. To refresh an unchanged fixture set while the services run, use `node .\tools\local-services\phase12-demo.cjs --local-test-only`. If the script detects unrelated data, preserve it. Stop and save, then use a fresh extraction and a separate Android virtual device for a clean rehearsal.

## Stop, save and restart

Run from the same demo folder. Wait for a verified backup before shutting down the PC.

```powershell
.\tools\local-services\stop-local-services.ps1
# Next rehearsal, from the same folder
.\Start-Demo.ps1
```

The latest valid Auth and Firestore snapshot is restored on startup. Keep the whole local folder private after setup. It can contain accounts, photos and passwords. Share only the original release ZIP. If setup fails, inspect `tools\local-services\data\local-dev-run` locally. Do not post raw logs or passwords.
