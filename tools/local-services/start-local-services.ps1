param(
    [switch]$CheckOnly,
    [string]$Restore,
    [switch]$FirebaseOnly,
    [int]$ModelTimeoutSeconds = 240
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$serviceRoot = [System.IO.Path]::GetFullPath($PSScriptRoot)
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $serviceRoot '..\..'))
$firestoreRoot = Join-Path $projectRoot 'tools\firestore-tests'
$firebaseEntry = Join-Path $firestoreRoot 'node_modules\firebase-tools\lib\bin\firebase.js'
$python = Join-Path $serviceRoot '.venv\Scripts\python.exe'
$modelScript = Join-Path $serviceRoot 'model_service.py'
$serverScript = Join-Path $serviceRoot 'server.cjs'
$runtimeRoot = Join-Path $serviceRoot 'data\local-dev-run'
$stateFile = Join-Path $runtimeRoot 'processes.json'

$nodeCommand = Get-Command node.exe -ErrorAction Stop
if (-not (Test-Path -LiteralPath $firebaseEntry)) {
    throw 'Firebase CLI is missing. Run npm ci in tools/firestore-tests first.'
}
if (-not (Test-Path -LiteralPath $python) -or -not (Test-Path -LiteralPath $modelScript)) {
    throw 'The Python 3.11 model environment is missing. Follow the local-services README setup steps first.'
}

function Test-LocalPortOpen {
    param([Parameter(Mandatory)][int]$Port)
    $client = [System.Net.Sockets.TcpClient]::new()
    try {
        $connect = $client.ConnectAsync('127.0.0.1', $Port)
        return $connect.Wait(400) -and $client.Connected
    }
    catch {
        return $false
    }
    finally {
        $client.Dispose()
    }
}

function Wait-LocalPort {
    param(
        [Parameter(Mandatory)][int]$Port,
        [Parameter(Mandatory)][int]$TimeoutSeconds
    )
    $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        if (Test-LocalPortOpen -Port $Port) { return }
        Start-Sleep -Milliseconds 500
    }
    throw "Timed out waiting for local port $Port. Check logs under $runtimeRoot."
}

function Wait-LocalHealth {
    param(
        [Parameter(Mandatory)][string]$Uri,
        [Parameter(Mandatory)][int]$TimeoutSeconds
    )
    $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        try {
            return Invoke-RestMethod -Uri $Uri -Method Get -TimeoutSec 3
        }
        catch {
            Start-Sleep -Seconds 1
        }
    }
    throw "Timed out waiting for $Uri. Check logs under $runtimeRoot."
}

function Stop-LocalProcessTree {
    param([Parameter(Mandatory)][int]$ProcessId)
    $taskkill = Join-Path $env:SystemRoot 'System32\taskkill.exe'
    & $taskkill /PID $ProcessId /T /F *> $null
}

if (!$FirebaseOnly -and (Test-Path -LiteralPath $stateFile)) {
    $oldState = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json
    $liveProcesses = @($oldState.processes | Where-Object { Get-Process -Id $_.processId -ErrorAction SilentlyContinue })
    if ($liveProcesses.Count -gt 0) {
        throw 'A local services run already appears active. Use stop-local-services.ps1 before starting another one.'
    }
    Remove-Item -LiteralPath $stateFile -Force
}

$candidatePorts = @(8080, 9099, 8788, 8787)
if ($FirebaseOnly) { $candidatePorts = @(8080,9099,4400) }
$portsInUse = @($candidatePorts | Where-Object { Test-LocalPortOpen -Port $_ })
if ($portsInUse.Count -gt 0) {
    throw "Refusing to take over existing local service port(s): $($portsInUse -join ', '). Stop the known development service or choose another controlled setup."
}

if ($CheckOnly) {
    Write-Output 'Local service prerequisites are present. Ports 8080, 9099, 8788 and 8787 are available.'
    Write-Output 'This check did not start a service or contact production Firebase.'
    exit 0
}

New-Item -ItemType Directory -Path $runtimeRoot -Force | Out-Null
$started = [System.Collections.Generic.List[object]]::new()
$snapshot = & "$serviceRoot/emulator-snapshot.ps1" -Latest -Restore $Restore
$exitDir=Join-Path $serviceRoot ('data/snapshots/e-'+[guid]::NewGuid())
if (Test-Path -LiteralPath $exitDir) {throw 'Backup collision'}
$firebaseArgs=@($firebaseEntry,'emulators:start','--config','firebase.m02-emulator.json','--project','umfloodwatch-5b713','--only','auth,firestore','--export-on-exit',$exitDir)
if ($snapshot) { $firebaseArgs+=@('--import',$snapshot); Write-Output "Restoring $snapshot" }
try {
    $firebaseProcess = Start-Process -FilePath $nodeCommand.Source `
        -ArgumentList $firebaseArgs `
        -WorkingDirectory $firestoreRoot -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $runtimeRoot 'firebase.stdout.log') `
        -RedirectStandardError (Join-Path $runtimeRoot 'firebase.stderr.log')
    $started.Add([pscustomobject]@{ processId = $firebaseProcess.Id; role = 'firebase-emulators'; startUtc = $firebaseProcess.StartTime.ToUniversalTime().ToString('o') })
    Wait-LocalPort -Port 8080 -TimeoutSeconds 60
    Wait-LocalPort -Port 9099 -TimeoutSeconds 60

    Wait-LocalPort -Port 4400 -TimeoutSeconds 60
    if ($FirebaseOnly) {
        $other=@()
        if (Test-Path $stateFile) { $other=@((Get-Content $stateFile -Raw | ConvertFrom-Json).processes | Where-Object role -ne 'firebase-emulators') }
        @{processes=$other+@($started)} | ConvertTo-Json -Depth 4 | Set-Content $stateFile -Encoding utf8
        Write-Output 'Firebase Emulators started'
        return
    }
    $env:FIRESTORE_EMULATOR_HOST = '127.0.0.1:8080'
    $env:FIREBASE_AUTH_EMULATOR_HOST = '127.0.0.1:9099'
    $env:GCLOUD_PROJECT = 'umfloodwatch-5b713'
    $env:FLOODWATCH_MODEL_URL = 'http://127.0.0.1:8788/assess'
    $env:FLOODWATCH_LOCAL_PORT = '8787'
    if (-not $env:FLOODWATCH_STORAGE_DRIVER) { $env:FLOODWATCH_STORAGE_DRIVER = 'local' }

    $modelProcess = Start-Process -FilePath $python -ArgumentList @($modelScript) `
        -WorkingDirectory $serviceRoot -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $runtimeRoot 'model.stdout.log') `
        -RedirectStandardError (Join-Path $runtimeRoot 'model.stderr.log')
    $started.Add([pscustomobject]@{ processId = $modelProcess.Id; role = 'image-model'; startUtc = $modelProcess.StartTime.ToUniversalTime().ToString('o') })
    $modelHealth = Wait-LocalHealth -Uri 'http://127.0.0.1:8788/health' -TimeoutSeconds $ModelTimeoutSeconds
    if ($modelHealth.revision -ne '1fb5408') { throw 'The running model revision does not match the pinned project revision.' }

    $backendProcess = Start-Process -FilePath $nodeCommand.Source -ArgumentList @($serverScript) `
        -WorkingDirectory $serviceRoot -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $runtimeRoot 'backend.stdout.log') `
        -RedirectStandardError (Join-Path $runtimeRoot 'backend.stderr.log')
    $started.Add([pscustomobject]@{ processId = $backendProcess.Id; role = 'trusted-local-adapter'; startUtc = $backendProcess.StartTime.ToUniversalTime().ToString('o') })
    $backendHealth = Wait-LocalHealth -Uri 'http://127.0.0.1:8787/health' -TimeoutSeconds 20
    if ($backendHealth.backend -ne 'local-emulator-only') { throw 'The local adapter returned an unexpected health identity.' }

    [pscustomobject]@{ processes = @($started) } | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath $stateFile -Encoding utf8
    Write-Output 'Started Firebase Auth/Firestore Emulators, the pinned CPU image model and the loopback trusted adapter.'
    Write-Output 'Emulator hosts are 127.0.0.1:9099 and 127.0.0.1:8080. Model health is http://127.0.0.1:8788/health.'
    Write-Output 'Adapter health is http://127.0.0.1:8787/health. Android Emulator clients use http://10.0.2.2:8787.'
    Write-Output 'Process IDs and logs are stored in the ignored tools/local-services/data/local-dev-run directory.'
    Write-Output 'Stop the services with .\tools\local-services\stop-local-services.ps1.'
    if ($env:FLOODWATCH_LOCAL_MODERATOR_TOKEN) { Write-Output 'A moderator token was inherited from this terminal. It was not printed or written to the runtime files.' }
    else { Write-Output 'Moderation routes remain disabled until a terminal-only moderator token of 32 or more characters is set.' }
}
catch {
    if (Test-LocalPortOpen -Port 4400) { & "$serviceRoot\emulator-snapshot.ps1" }
    for ($index = $started.Count - 1; $index -ge 0; $index--) {
        $entry = $started[$index]
        Stop-LocalProcessTree -ProcessId $entry.processId
    }
    throw
}
