# Start BESSER-generated Spring Boot + Vite React UI.
# Same ports as the XML / MagicDraw apps - do not run both for one slug.
#
#   .\run-besser.ps1
#   .\run-besser.ps1 student-office
#   .\run-besser.ps1 library student-office

param(
    [Parameter(Position = 0, ValueFromRemainingArguments = $true)]
    [string[]]$Showcase = @('student-office')
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
. "$PSScriptRoot\tools\admingen-env.ps1"
Set-AdminGenJavaHome | Out-Null
$mvn = Get-AdminGenMaven

$ports = @{
    "library"         = @{ Api = 8080; Ui = 5173 }
    "student-office"  = @{ Api = 8081; Ui = 5174 }
    "event-ticketing" = @{ Api = 8082; Ui = 5175 }
}

function Stop-Listen([int]$Port) {
    $held = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
        Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($procId in $held) {
        if ($procId -and $procId -ne 0) {
            Write-Host "==> stopping PID $procId on :$Port"
            Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
        }
    }
}

foreach ($slug in $Showcase) {
    if (-not $ports.ContainsKey($slug)) {
        Write-Error "Unknown showcase '$slug'. Use: library, student-office, event-ticketing"
    }
    $api = $ports[$slug].Api
    $ui = $ports[$slug].Ui
    $backend = Join-Path $PSScriptRoot "generated-besser\$slug\backend"
    $frontend = Join-Path $PSScriptRoot "generated-besser\$slug\frontend"
    if (-not (Test-Path (Join-Path $backend "pom.xml"))) {
        Write-Error "Missing $backend. In AdminGen: BESSER, check $slug, Generate."
    }

    Stop-Listen $api
    Start-Sleep -Milliseconds 400
    Write-Host "==> BESSER $slug API :$api"
    Start-Process -FilePath $mvn -WorkingDirectory $backend -WindowStyle Minimized `
        -ArgumentList @("-DskipTests", "spring-boot:run")

    if (Test-Path (Join-Path $frontend "package.json")) {
        $listenUi = [bool](Get-NetTCPConnection -LocalPort $ui -State Listen -ErrorAction SilentlyContinue)
        if (-not $listenUi) {
            Write-Host "==> BESSER $slug UI :$ui"
            $boot = @"
Set-Location '$frontend'
if (-not (Test-Path 'node_modules')) { npm install --no-fund --no-audit }
npm run dev
"@
            Start-Process -FilePath 'powershell.exe' -WindowStyle Minimized `
                -ArgumentList @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', $boot)
        }
    }

    Write-Host "    React  http://127.0.0.1:$ui/   (API http://127.0.0.1:$api/)"
}
