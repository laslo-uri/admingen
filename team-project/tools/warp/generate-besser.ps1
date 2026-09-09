# Runs the BESSER generator for one or more showcases.
#   .\generate-besser.ps1 student-office
#   .\generate-besser.ps1 library student-office event-ticketing

param(
    [Parameter(Mandatory = $true, ValueFromRemainingArguments = $true)]
    [string[]]$Showcase
)

$ErrorActionPreference = "Stop"
$Root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$Besser = Join-Path $Root "besser"
$Gen = Join-Path $Besser "generate.ps1"
$Stamp = Join-Path $Root "generated-besser\.last-ok"

Set-Location $Besser
foreach ($slug in $Showcase) {
    Write-Host ""
    Write-Host "==> BESSER  $slug" -ForegroundColor Cyan
    & $Gen $slug
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

New-Item -ItemType Directory -Force -Path (Split-Path $Stamp) | Out-Null
Set-Content -Path $Stamp -Encoding UTF8 -Value (
    "{0} {1}" -f (Get-Date).ToString("o"), ($Showcase -join ",")
)
Write-Host ""
Write-Host "Done. Output: generated-besser\{$($Showcase -join ', ')}\" -ForegroundColor Green
