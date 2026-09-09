# AdminGen BESSER path - B-UML model -> Spring Boot + React
#
#   .\besser\generate.ps1
#   .\besser\generate.ps1 library
#   .\besser\generate.ps1 student-office --backend xml
#   .\besser\generate.ps1 event-ticketing --backend native

param(
    [Parameter(Position = 0)]
    [string]$Showcase = "all",
    [string]$Backend = "native"
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$python = Join-Path $PSScriptRoot ".venv\Scripts\python.exe"
if (-not (Test-Path $python)) {
    Write-Host "==> Creating Python venv and installing BESSER..."
    python -m venv .venv
    & (Join-Path $PSScriptRoot ".venv\Scripts\python.exe") -m pip install --upgrade pip
    & (Join-Path $PSScriptRoot ".venv\Scripts\python.exe") -m pip install -r requirements.txt
    $python = Join-Path $PSScriptRoot ".venv\Scripts\python.exe"
}

Write-Host "==> BESSER generator ($Backend / $Showcase)"
& $python generate.py $Showcase --backend $Backend
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
