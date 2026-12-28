Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$runtimeRoot = Join-Path $PSScriptRoot 'data\local-dev-run'
$stateFile = Join-Path $runtimeRoot 'processes.json'
if (-not (Test-Path -LiteralPath $stateFile)) {
    Write-Output 'No process state from start-local-services.ps1 was found. Nothing was stopped.'
    exit 0
}

$state = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json
foreach ($entry in @($state.processes)) {
    $process = Get-Process -Id $entry.processId -ErrorAction SilentlyContinue
    if (-not $process) { continue }
    $expectedStart = [DateTime]::Parse($entry.startUtc).ToLocalTime()
    $startDifference = [Math]::Abs(($process.StartTime - $expectedStart).TotalSeconds)
    if ($startDifference -gt 2) {
        Write-Warning "PID $($entry.processId) has a different start time. Skipping it to avoid stopping an unrelated process."
        continue
    }
    $result = Start-Process -FilePath "$env:SystemRoot\System32\taskkill.exe" `
        -ArgumentList @('/PID', [string]$entry.processId, '/T', '/F') -WindowStyle Hidden -Wait -PassThru
    if ($result.ExitCode -ne 0) {
        Write-Warning "Could not stop $($entry.role) PID $($entry.processId)."
    }
    else {
        Write-Output "Stopped $($entry.role) and its child processes."
    }
}

Remove-Item -LiteralPath $stateFile -Force
Write-Output 'Runtime PID state removed. Emulator data and logs were preserved.'
