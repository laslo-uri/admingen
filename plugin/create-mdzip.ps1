# Create metamodel/*.mdzip by launching MagicDraw with an autobuild flag.
# If license / agreement dialogs appear, click through them; the plugin then
# creates the project, saves mdzip, and exits.
$ErrorActionPreference = "Stop"

$mdHome = "C:\MagicDraw1703"
$pluginDir = Join-Path $mdHome "plugins\admingen"
$team = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$metamodel = Join-Path $team "metamodel"
$marker1 = Join-Path $metamodel "Biblioteka.mdzip"
$marker2 = Join-Path $metamodel "AdminGenProfile.mdzip"

Write-Host "Redeploying plugin..."
Set-Location $PSScriptRoot
.\deploy.ps1

New-Item -ItemType Directory -Path $pluginDir -Force | Out-Null
Set-Content -Path (Join-Path $pluginDir "autobuild.flag") -Value "1" -Encoding ASCII

if (Test-Path $marker1) { Remove-Item $marker1 -Force }
if (Test-Path $marker2) { Remove-Item $marker2 -Force }

Write-Host "Starting MagicDraw. Click Agree / OK on any license dialogs..."
Start-Process -FilePath (Join-Path $mdHome "bin\mduml.exe") | Out-Null

$deadline = (Get-Date).AddMinutes(5)
while ((Get-Date) -lt $deadline) {
    if ((Test-Path $marker1) -and (Test-Path $marker2)) {
        Write-Host "Created:"
        Write-Host "  $marker1"
        Write-Host "  $marker2"
        Get-Process -Name "java","mduml" -ErrorAction SilentlyContinue | Where-Object {
            $_.Path -like "*MagicDraw*"
        } | Stop-Process -Force -ErrorAction SilentlyContinue
        exit 0
    }
    Start-Sleep -Seconds 4
}

Write-Host "Timed out waiting for mdzip. Use manual steps in ..\CREATE-MDZIP.md"
exit 1
