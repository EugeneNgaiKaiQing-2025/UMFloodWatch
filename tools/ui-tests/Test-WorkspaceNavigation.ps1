param(
    [string]$Adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
    [string]$Serial = "",
    [switch]$TestScreenSizes
)

$ErrorActionPreference = "Stop"
if (-not (Test-Path -LiteralPath $Adb)) { throw "adb not found: $Adb" }
$prefix = @()
if ($Serial) { $prefix = @("-s", $Serial) }
$remoteXml = "/sdcard/umfloodwatch-nav-$PID.xml"
$package = "com.um.floodwatch"

function Invoke-DeviceCommand {
    param([string[]]$Arguments)
    $output = & $Adb @prefix @Arguments
    if ($LASTEXITCODE -ne 0) { throw "adb failed: $($Arguments -join ' ')" }
    return ($output -join "`n")
}

function Get-WorkspaceTree {
    $null = Invoke-DeviceCommand @("shell", "uiautomator", "dump", "--compressed", $remoteXml)
    $raw = Invoke-DeviceCommand @("exec-out", "cat", $remoteXml)
    return [xml]$raw
}

function Find-WorkspaceNode {
    param([xml]$Tree, [string]$Id)
    $node = $Tree.SelectSingleNode("//node[@resource-id='$($package):id/$Id']")
    if (-not $node) { throw "Missing UI node: $Id" }
    return $node
}

function Tap-WorkspaceNode {
    param([xml]$Tree, [string]$Id)
    $node = Find-WorkspaceNode $Tree $Id
    if ($node.GetAttribute("bounds") -notmatch '^\[(\d+),(\d+)\]\[(\d+),(\d+)\]$') {
        throw "Invalid bounds for $Id"
    }
    $x = [int](([int]$Matches[1] + [int]$Matches[3]) / 2)
    $y = [int](([int]$Matches[2] + [int]$Matches[4]) / 2)
    $null = Invoke-DeviceCommand @("shell", "input", "tap", "$x", "$y")
    Start-Sleep -Milliseconds 700
}

function Assert-WorkspacePage {
    param([string]$Id, [string]$Title)
    $tree = Get-WorkspaceTree
    $actual = (Find-WorkspaceNode $tree "screen_title").GetAttribute("text")
    $selected = (Find-WorkspaceNode $tree $Id).GetAttribute("selected")
    if ($actual -ne $Title -or $selected -ne "true") {
        throw "Expected $Title / $Id selected, got $actual / $selected"
    }
    foreach ($navId in @("nav_map", "nav_reports", "nav_incident", "nav_alerts", "nav_profile")) {
        $node = Find-WorkspaceNode $tree $navId
        if (-not $node.GetAttribute("content-desc")) { throw "Missing accessibility label: $navId" }
    }
    return $tree
}

$sizeInfo = Invoke-DeviceCommand @("shell", "wm", "size")
$originalOverride = if ($sizeInfo -match 'Override size:\s*(\d+x\d+)') { $Matches[1] } else { "" }
try {
    $null = Invoke-DeviceCommand @("shell", "am", "start", "-W", "-n", "$package/.MainActivity")
    Start-Sleep -Seconds 2
    $tree = Get-WorkspaceTree
    $pages = @(
        @("nav_map", "Campus map"), @("nav_reports", "Reports"),
        @("nav_incident", "Report Incident"), @("nav_alerts", "Alerts"), @("nav_profile", "Profile")
    )
    $sizes = @("original")
    if ($TestScreenSizes) { $sizes += @("840x1680", "1680x2520") }
    foreach ($size in $sizes) {
        if ($size -ne "original") {
            Tap-WorkspaceNode $tree "nav_profile"
            $tree = Assert-WorkspacePage "nav_profile" "Profile"
            $null = Invoke-DeviceCommand @("shell", "wm", "size", $size)
            Start-Sleep -Seconds 3
            $tree = Assert-WorkspacePage "nav_profile" "Profile"
        }
        foreach ($page in $pages) {
            Tap-WorkspaceNode $tree $page[0]
            $tree = Assert-WorkspacePage $page[0] $page[1]
            Write-Output "$size $($page[0]) PASS"
        }
        $null = Invoke-DeviceCommand @("shell", "input", "keyevent", "KEYCODE_BACK")
        Start-Sleep -Milliseconds 700
        $tree = Assert-WorkspacePage "nav_map" "Campus map"
        Write-Output "$size back-to-map PASS"
    }
    Tap-WorkspaceNode $tree "action_button"
    $tree = Assert-WorkspacePage "nav_reports" "Reports"
    Write-Output "Map action to Reports PASS"
} finally {
    if ($TestScreenSizes) {
        if ($originalOverride) {
            $null = Invoke-DeviceCommand @("shell", "wm", "size", $originalOverride)
        } else {
            $null = Invoke-DeviceCommand @("shell", "wm", "size", "reset")
        }
    }
    $null = Invoke-DeviceCommand @("shell", "rm", "-f", $remoteXml)
}