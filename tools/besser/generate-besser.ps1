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

try { $Host.UI.RawUI.WindowTitle = "AdminGen - BESSER generate ($($Showcase -join ', '))" } catch { }

function Write-Rule { Write-Host ("  " + ("-" * 62)) -ForegroundColor DarkGray }

Write-Host ""
Write-Rule
Write-Host "  AdminGen - BESSER generate" -ForegroundColor White
Write-Host ("  Models:  {0}" -f ($Showcase -join ', ')) -ForegroundColor Gray
Write-Host "  Output:  generated-besser\<model>\  (Spring Boot + React + SQL)" -ForegroundColor Gray
Write-Rule

$sw = [Diagnostics.Stopwatch]::StartNew()
Set-Location $Besser
$i = 0
foreach ($slug in $Showcase) {
    $i++
    Write-Host ""
    Write-Host ("  [{0}/{1}]  {2}" -f $i, $Showcase.Count, $slug) -ForegroundColor Cyan
    & $Gen $slug
    if ($LASTEXITCODE -ne 0) {
        Write-Host ""
        Write-Rule
        Write-Host ("  FAILED  {0} (exit {1})" -f $slug, $LASTEXITCODE) -ForegroundColor Red
        Write-Rule
        exit $LASTEXITCODE
    }
    Write-Host ("  OK      {0}" -f $slug) -ForegroundColor Green
}
$sw.Stop()

New-Item -ItemType Directory -Force -Path (Split-Path $Stamp) | Out-Null
Set-Content -Path $Stamp -Encoding UTF8 -Value (
    "{0} {1}" -f (Get-Date).ToString("o"), ($Showcase -join ",")
)

Write-Host ""
Write-Rule
Write-Host ("  Generated {0} model(s) in {1:n1} s" -f $Showcase.Count, $sw.Elapsed.TotalSeconds) -ForegroundColor Green
Write-Host "  Next: run-besser.ps1 starts Spring Boot and the React UI." -ForegroundColor Gray
Write-Host "        The AdminGen window does this automatically and opens the browser." -ForegroundColor Gray
Write-Rule
