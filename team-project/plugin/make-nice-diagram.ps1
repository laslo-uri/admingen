# Recreate Biblioteka.mdzip with a clean Class Diagram (full model rebuild).
# Closes MagicDraw if it is running. Save work first.
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$mdHome = "C:\MagicDraw1703"
$pluginDir = Join-Path $mdHome "plugins\admingen"
$team = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$mdzip = Join-Path $team "metamodel\Biblioteka.mdzip"
$done = Join-Path $team "metamodel\nice-diagram.done"

Write-Host "Deploying plugin..."
.\deploy.ps1

Write-Host "Closing MagicDraw if open..."
Get-Process -Name "javaw","java","mduml" -ErrorAction SilentlyContinue | Where-Object {
    try { $_.Path -like "*MagicDraw*" } catch { $false }
} | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 3

Remove-Item $done -Force -ErrorAction SilentlyContinue
if (Test-Path $mdzip) {
    $before = (Get-Item $mdzip).LastWriteTime
} else {
    $before = Get-Date
}

New-Item -ItemType Directory -Path $pluginDir -Force | Out-Null
Set-Content -Path (Join-Path $pluginDir "autobuild.flag") -Value "1" -Encoding ASCII
Remove-Item (Join-Path $pluginDir "nice-diagram.flag") -Force -ErrorAction SilentlyContinue

Write-Host "Starting MagicDraw full rebuild with clean diagram..."
Write-Host "If a license/agreement dialog appears, click Agree / OK."
Start-Process -FilePath (Join-Path $mdHome "bin\mduml.exe") | Out-Null

$deadline = (Get-Date).AddMinutes(5)
while ((Get-Date) -lt $deadline) {
    if ((Test-Path $done) -and (Test-Path $mdzip)) {
        $after = (Get-Item $mdzip).LastWriteTime
        Write-Host "Done. Clean diagram project saved:"
        Write-Host "  $mdzip"
        Write-Host "  modified: $after (was $before)"
        Get-Process -Name "javaw","java","mduml" -ErrorAction SilentlyContinue | Where-Object {
            try { $_.Path -like "*MagicDraw*" } catch { $false }
        } | Stop-Process -Force -ErrorAction SilentlyContinue
        Remove-Item $done -Force -ErrorAction SilentlyContinue
        exit 0
    }
    Start-Sleep -Seconds 4
}

Write-Host "Timed out."
exit 1
