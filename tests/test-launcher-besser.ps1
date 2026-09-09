# BESSER from the desktop window: only checked models are generated.
#   .\tests\test-launcher-besser.ps1
#
# Runs generate-besser.ps1 student-office - other showcases must not be rewritten.
# The launcher is a WPF window (no localhost URL).

$ErrorActionPreference = "Stop"
$Root = Split-Path $PSScriptRoot -Parent
Set-Location $Root

$script:Failed = 0
$script:Passed = 0

function Ok([string]$Name) {
    $script:Passed++
    Write-Host "  PASS  $Name" -ForegroundColor Green
}
function Fail([string]$Name, [string]$Why) {
    $script:Failed++
    Write-Host "  FAIL  $Name - $Why" -ForegroundColor Red
}

function Get-PomTime([string]$Slug) {
    $p = Join-Path $Root "generated-besser\$Slug\backend\pom.xml"
    if (Test-Path $p) { return (Get-Item $p).LastWriteTimeUtc }
    return $null
}

Write-Host "==> generate-besser.ps1 student-office only"
$before = @{
    library           = Get-PomTime 'library'
    'student-office'  = Get-PomTime 'student-office'
    'event-ticketing' = Get-PomTime 'event-ticketing'
}
$started = (Get-Date).ToUniversalTime()

$gen = Join-Path $Root 'tools\besser\generate-besser.ps1'
$p = Start-Process -FilePath 'powershell.exe' -WorkingDirectory (Join-Path $Root 'besser') `
    -ArgumentList @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', "`"$gen`"", 'student-office') `
    -Wait -PassThru -NoNewWindow
if ($p.ExitCode -ne 0) {
    Fail 'generate-besser exit' "exit $($p.ExitCode)"
} else {
    Ok 'generate-besser exit 0'
}

$stamp = Join-Path $Root 'generated-besser\.last-ok'
if (-not (Test-Path $stamp)) {
    Fail 'stamp exists' 'no generated-besser\.last-ok'
} else {
    $line = (Get-Content $stamp -Raw).Trim()
    if ($line -match 'student-office' -and $line -notmatch 'library' -and $line -notmatch 'event-ticketing') {
        Ok 'stamp lists only student-office'
    } else {
        Fail 'stamp lists only student-office' $line
    }
}

$afterOffice = Get-PomTime 'student-office'
if ($afterOffice -and $afterOffice -ge $started.AddSeconds(-2)) {
    Ok 'student-office pom rewritten'
} else {
    Fail 'student-office pom rewritten' "mtime=$afterOffice"
}

foreach ($other in @('library', 'event-ticketing')) {
    $was = $before[$other]
    $now = Get-PomTime $other
    if ($null -eq $was -and $null -eq $now) {
        Ok "$other not created"
    } elseif ($was -and $now -and ([math]::Abs(($now - $was).TotalSeconds) -lt 1.5)) {
        Ok "$other pom unchanged"
    } elseif ($was -and $now -and $now -gt $was.AddSeconds(2)) {
        Fail "$other pom unchanged" "was rewritten ($was to $now)"
    } else {
        Ok "$other left alone"
    }
}

Write-Host ""
Write-Host ("Launcher BESSER tests: {0} passed, {1} failed" -f $script:Passed, $script:Failed)
if ($script:Failed -gt 0) { exit 1 }
exit 0
