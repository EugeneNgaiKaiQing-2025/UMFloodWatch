param([switch]$Latest,[string]$Restore)
$ErrorActionPreference='Stop'
$root=Join-Path $PSScriptRoot 'data\snapshots'
New-Item -ItemType Directory -Force -Path $root | Out-Null
function Test-LocalSnapshot([string]$Folder) {
    try {
        $meta=Get-Content -LiteralPath "$Folder\firebase-export-metadata.json" -Raw | ConvertFrom-Json
        if ($meta.firestore.path -ne 'firestore_export' -or $meta.auth.path -ne 'auth_export') {return $false}
        $accounts=Get-Content -LiteralPath "$Folder\auth_export\accounts.json" -Raw | ConvertFrom-Json
        $config=Get-Content -LiteralPath "$Folder\auth_export\config.json" -Raw | ConvertFrom-Json
        return ($null -ne $accounts.users -and $null -ne $config -and (Get-Item -LiteralPath "$Folder\firestore_export\firestore_export.overall_export_metadata").Length -gt 0)
    } catch {return $false}
}
if ($Latest -or $Restore) {
    if ($Restore) {
        if ($Restore -notmatch '^[0-9a-fA-F-]+$' -or !(Test-LocalSnapshot "$root\$Restore")) {throw 'Invalid restore snapshot'}
        return "$root\$Restore"
    }
    $dirs=@(Get-ChildItem -LiteralPath $root -Directory | Sort-Object LastWriteTimeUtc -Descending)
    foreach ($folder in $dirs) {
        if (Test-LocalSnapshot $folder.FullName) {return $folder.FullName}
    }
    if ($dirs.Count) {throw 'No complete snapshot. Refusing to start empty.'}
    return
}
$hub='http://127.0.0.1:4400'
$services=Invoke-RestMethod "$hub/emulators" -TimeoutSec 5
if ($services.auth.port -ne 9099 -or $services.firestore.port -ne 8080) {throw 'Wrong local Emulator Suite'}
$dest=Join-Path $root ([DateTime]::UtcNow.ToString('yyyyMMddHHmmssfff')+'-'+[guid]::NewGuid())
if (Test-Path -LiteralPath $dest) {throw 'Backup collision'}
$body=@{path=$dest;targets=@('auth','firestore')} | ConvertTo-Json
Invoke-RestMethod "$hub/_admin/export" -Method Post -ContentType 'application/json' -Body $body -TimeoutSec 90 | Out-Null
if (!(Test-LocalSnapshot $dest)) {throw 'Incomplete export. Services must remain running.'}
$dest
