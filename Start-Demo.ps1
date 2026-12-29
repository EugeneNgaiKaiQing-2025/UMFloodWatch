param([switch]$CheckOnly)
$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
if (!(Test-Path '.\UM-FloodWatch-DEV.apk')) { throw 'Run this script from the extracted Windows demo ZIP in GitHub Releases.' }
if ($PSScriptRoot -match '\s') { throw 'Extract to a folder without spaces, e.g. C:\UMDemo' }
$svc = '.\tools\local-services'
$fs = '.\tools\firestore-tests'
$python = "$svc\.venv\Scripts\python.exe"
function Assert-CommandSuccess([string]$Step) {
    if ($LASTEXITCODE -ne 0) { throw "$Step failed. Check output above before retrying." }
}
foreach($exe in 'java.exe','node.exe','npm.cmd') { Get-Command $exe -ErrorAction Stop | Out-Null }
node.exe -e "if (+process.versions.node.split('.')[0]<22) process.exit(1)"
Assert-CommandSuccess 'Node.js 22+ check'
$py311 = Join-Path $env:LOCALAPPDATA 'Programs\Python\Python311\python.exe'
if (!(Test-Path $py311)) { $py311 = 'py.exe'; $pyArgs = @('-3.11') } else { $pyArgs=@() }
& $py311 @pyArgs --version
Assert-CommandSuccess 'Python 3.11 check'
java.exe -version
Assert-CommandSuccess 'Java check (use JDK 21+)'
if ($CheckOnly) {Write-Output 'No services started.';return}
if ((Test-Path "$svc\data\demo-ready") -and !(Test-Path "$svc\data\phase12-password.txt")) {throw 'Keep the original local login file. Refusing to reset existing demo data.'}
if (!(Test-Path "$svc\data\setup-complete")) {
    foreach($dir in $fs,$svc) {
        npm.cmd --prefix $dir ci --no-audit --no-fund
        Assert-CommandSuccess "npm ci in $dir"
    }
    if (!(Test-Path $python)) {
        & $py311 @pyArgs -m venv "$svc\.venv"
        Assert-CommandSuccess 'Python venv'
    }
    & $python -m pip install --index-url https://download.pytorch.org/whl/cpu 'torch>=2.5,<3'
    Assert-CommandSuccess 'CPU PyTorch'
    & $python -m pip install -r "$svc\requirements.txt"
    Assert-CommandSuccess 'Image model libraries'
    node.exe "$fs\node_modules\firebase-tools\lib\bin\firebase.js" setup:emulators:firestore
    Assert-CommandSuccess 'Firestore Emulator download'
    New-Item -ItemType Directory -Force -Path "$svc\data" | Out-Null
    New-Item -ItemType File -Path "$svc\data\setup-complete" | Out-Null
}
$env:FLOODWATCH_STORAGE_DRIVER='local'
$env:FLOODWATCH_STORAGE_ROOT=Join-Path $PSScriptRoot 'tools\local-services\data\private_reports'
$env:FLOODWATCH_MODEL_PORT='8788'
$env:FLOODWATCH_LOCAL_MODERATOR_TOKEN=$null
$env:FIRESTORE_EMULATOR_HOST='127.0.0.1:8080'
$env:FIREBASE_AUTH_EMULATOR_HOST='127.0.0.1:9099'
$env:GOOGLE_APPLICATION_CREDENTIALS=$null
$previous=& "$svc\emulator-snapshot.ps1" -Latest
if (!$previous -and ((Test-Path "$svc\data\phase12-password.txt") -or (Test-Path "$svc\data\demo-ready"))) {throw 'Existing demo with missing snapshot. Do not reset. Check backup and running services.'}
& "$svc\start-local-services.ps1" -ModelTimeoutSeconds 1800
if (!(Test-Path "$svc\data\demo-ready")) {
    node.exe "$fs\import-campus-zones.cjs" --apply-local-emulator
    Assert-CommandSuccess 'Local zone import'
    node.exe "$svc\phase12-demo.cjs" --local-test-only
    Assert-CommandSuccess 'Local fixtures'
    & "$svc\emulator-snapshot.ps1"
    New-Item -ItemType File -Path "$svc\data\demo-ready" -Force | Out-Null
}
Write-Output 'UM FloodWatch DEV ready. Drag UM-FloodWatch-DEV.apk onto your Android Studio emulator.'
Write-Output 'Student login: phase12.student1@siswa.um.edu.my'
Write-Output 'Local password file: tools\local-services\data\phase12-password.txt (keep private)'
Write-Output 'Stop and save with .\tools\local-services\stop-local-services.ps1'
