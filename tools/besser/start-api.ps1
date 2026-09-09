param(
    [Parameter(Mandatory = $true)][string]$Name,
    [Parameter(Mandatory = $true)][int]$Port
)

$ErrorActionPreference = "Stop"
$Root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
Set-Location $Root
. (Join-Path $Root "tools\admingen-env.ps1")
Set-AdminGenJavaHome | Out-Null
$mvn = Get-AdminGenMaven

$backend = Join-Path $Root "generated\$Name\backend"
if (-not (Test-Path (Join-Path $backend "pom.xml"))) {
    $backend = Join-Path $Root "generated-besser\$Name\backend"
}
if (-not (Test-Path (Join-Path $backend "pom.xml"))) {
    Write-Error "No backend for $Name. Run generate.ps1 or besser\generate.ps1 first."
}

$listening = [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
Write-Host ""
Write-Host "AdminGen  $Name  :$Port" -ForegroundColor Cyan
if ($listening) {
    Write-Host "Already listening. Leaving this tab open." -ForegroundColor Green
    Write-Host "http://127.0.0.1:$Port/"
    return
}

Write-Host "mvn spring-boot:run ..." -ForegroundColor Yellow
Set-Location $backend
& $mvn -DskipTests spring-boot:run
