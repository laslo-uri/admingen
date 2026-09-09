$ErrorActionPreference = "Stop"
$Root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$hub = Join-Path $Root "generated\hub"
if (-not (Test-Path (Join-Path $hub "package.json"))) {
    Write-Error "No generated\hub. Run .\generate.ps1 from the project root."
}
if (-not (Test-Path (Join-Path $hub "node_modules"))) {
    Write-Host "npm install hub ..."
    Push-Location $hub
    npm install --no-fund --no-audit
    Pop-Location
}

$listening = [bool](Get-NetTCPConnection -LocalPort 5100 -State Listen -ErrorAction SilentlyContinue)
Write-Host ""
Write-Host "AdminGen hub  :5100" -ForegroundColor Cyan
if ($listening) {
    Write-Host "Already up  http://127.0.0.1:5100/" -ForegroundColor Green
    return
}

Set-Location $hub
npm run dev
