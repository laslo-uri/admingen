# Start the MagicDraw / XML backends and the hub (tabs for every showcase).
# BESSER backends: .\run-besser.ps1  (same ports - do not run both for one slug).
#
#   .\run.ps1                  # three APIs + http://127.0.0.1:5100/
#   .\run.ps1 library          # Library API + standalone UI :5173

param(
    [Parameter(Position = 0)]
    [string]$Showcase = "all"
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
. "$PSScriptRoot\tools\admingen-env.ps1"
Set-AdminGenJavaHome | Out-Null
$mvn = Get-AdminGenMaven

$apps = @(
    @{ Name = "library";          Api = 8080; Ui = 5173 }
    @{ Name = "student-office";   Api = 8081; Ui = 5174 }
    @{ Name = "event-ticketing";  Api = 8082; Ui = 5175 }
)

$hubOnly = $Showcase -eq "all"
if (-not $hubOnly) {
    $apps = @($apps | Where-Object { $_.Name -eq $Showcase })
    if ($apps.Count -eq 0) {
        Write-Error "Unknown showcase '$Showcase'. Use: all, library, student-office, event-ticketing"
    }
}

function Ensure-Npm($dir) {
    if (-not (Test-Path (Join-Path $dir "node_modules"))) {
        Write-Host "==> npm install $dir"
        Push-Location $dir
        npm install --no-fund --no-audit
        Pop-Location
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
}

foreach ($app in $apps) {
    $root = Join-Path $PSScriptRoot "generated\$($app.Name)"
    $backend = Join-Path $root "backend"
    if (-not (Test-Path (Join-Path $backend "pom.xml"))) {
        Write-Error "Missing $backend. Run .\generate.ps1 first."
    }
    Write-Host "==> $($app.Name) API :$($app.Api)"
    Start-Process -FilePath $mvn -WorkingDirectory $backend -WindowStyle Minimized `
        -ArgumentList @("-DskipTests", "spring-boot:run")

    if (-not $hubOnly) {
        $frontend = Join-Path $root "frontend"
        Ensure-Npm $frontend
        Write-Host "==> $($app.Name) UI http://127.0.0.1:$($app.Ui)/"
        Start-Process -FilePath "npm" -WorkingDirectory $frontend -WindowStyle Minimized `
            -ArgumentList @("run", "dev")
    }
}

if ($hubOnly) {
    $hub = Join-Path $PSScriptRoot "generated\hub"
    if (-not (Test-Path (Join-Path $hub "package.json"))) {
        Write-Error "Missing $hub. Run .\generate.ps1 first."
    }
    Ensure-Npm $hub
    Write-Host "==> AdminGen console http://127.0.0.1:5100/"
    Start-Process -FilePath "npm" -WorkingDirectory $hub -WindowStyle Minimized `
        -ArgumentList @("run", "dev")
}

Write-Host ""
if ($hubOnly) {
    Write-Host "Open  http://127.0.0.1:5100/   (Library | Student Office | Event Ticketing)"
} else {
    foreach ($app in $apps) {
        Write-Host ("  {0,-18}  {1}" -f $app.Name, "http://127.0.0.1:$($app.Ui)/")
    }
}
