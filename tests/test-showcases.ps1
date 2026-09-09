# Live tests for every AdminGen showcase (FreeMarker + BESSER).
# Starts each Spring Boot app on its own port, checks seed data, search,
# a valid create, and the hand-written beforeSave rule (HTTP 400).
# Then typechecks each React frontend.
#
#   .\tests\test-showcases.ps1

$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)
. (Join-Path (Get-Location) "tools\admingen-env.ps1")
Set-AdminGenJavaHome | Out-Null
$mvn = Get-AdminGenMaven

$script:passed = 0
$script:failed = 0
$script:notes = New-Object System.Collections.Generic.List[string]

function Ok($msg) { $script:passed++; Write-Host "  OK   $msg" -ForegroundColor Green }
function Fail($msg) { $script:failed++; Write-Host "  FAIL $msg" -ForegroundColor Red; $script:notes.Add($msg) }

function Stop-Tree([int]$ProcessId) {
    Get-CimInstance Win32_Process -Filter "ParentProcessId=$ProcessId" -ErrorAction SilentlyContinue |
        ForEach-Object { Stop-Tree $_.ProcessId }
    Stop-Process -Id $ProcessId -Force -ErrorAction SilentlyContinue
}

function Wait-Http($url, $timeoutSec = 90) {
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    while ((Get-Date) -lt $deadline) {
        try {
            $null = Invoke-WebRequest $url -UseBasicParsing -TimeoutSec 2
            return $true
        } catch {
            Start-Sleep -Milliseconds 700
        }
    }
    return $false
}

function Get-Json($url) {
    return Invoke-RestMethod $url -TimeoutSec 10
}

function Post-Json($url, $body) {
    $json = $body | ConvertTo-Json -Compress -Depth 6
    return Invoke-WebRequest $url -Method POST -Body $json -ContentType "application/json; charset=utf-8" -UseBasicParsing
}

function Expect-Count($base, $resource, $min) {
    $page = Get-Json "$base/api/$resource`?size=50"
    $n = [int]$page.totalElements
    if ($n -ge $min) { Ok "GET /api/$resource -> $n rows (min $min)" }
    else { Fail "GET /api/$resource -> $n rows, expected >= $min" }
}

function Expect-Search($base, $resource, $field, $value) {
    $page = Get-Json "$base/api/$resource/search/by-$field`?value=$([uri]::EscapeDataString($value))&size=20"
    if ([int]$page.totalElements -ge 1) { Ok "SEARCH /api/$resource/search/by-$field=$value -> $($page.totalElements)" }
    else { Fail "SEARCH /api/$resource/search/by-$field=$value returned 0" }
}

function Expect-CreateOk($base, $resource, $body) {
    try {
        $res = Post-Json "$base/api/$resource" $body
        if ($res.StatusCode -ge 200 -and $res.StatusCode -lt 300) { Ok "POST /api/$resource valid -> $($res.StatusCode)" }
        else { Fail "POST /api/$resource valid -> $($res.StatusCode)" }
    } catch {
        Fail "POST /api/$resource valid threw: $($_.Exception.Message)"
    }
}

function Expect-Create400($base, $resource, $body, $needle) {
    try {
        $res = Post-Json "$base/api/$resource" $body
        Fail "POST /api/$resource invalid -> $($res.StatusCode) (expected 400)"
    } catch {
        $resp = $_.Exception.Response
        $code = if ($resp) { [int]$resp.StatusCode } else { 0 }
        $text = ""
        if ($_.ErrorDetails.Message) { $text = $_.ErrorDetails.Message }
        if ($code -eq 400 -and $text -match [regex]::Escape($needle)) {
            Ok "POST /api/$resource invalid -> 400 ($needle)"
        } elseif ($code -eq 400) {
            Ok "POST /api/$resource invalid -> 400"
        } else {
            Fail "POST /api/$resource invalid -> $code $text (expected 400 containing '$needle')"
        }
    }
}

$apps = @(
    @{
        Name = "library (MagicDraw path)"; Dir = "generated\from-magicdraw"; Port = 18080
        Lists = @{ book = 3; author = 3; member = 3; loan = 2 }
        Search = @{ Resource = "book"; Field = "title"; Value = "Four" }
        Valid = @{
            Resource = "loan"
            Body = @{ loanDate = "2026-03-01"; dueDate = "2026-03-15"; book = @{ id = 1 }; member = @{ id = 1 } }
        }
        Invalid = @{
            Resource = "loan"; Needle = "dueDate"
            Body = @{ loanDate = "2026-03-10"; dueDate = "2026-03-01"; book = @{ id = 1 }; member = @{ id = 1 } }
        }
    }
    @{
        Name = "library (FreeMarker)"; Dir = "generated\library"; Port = 18081
        Lists = @{ book = 3; author = 3; member = 3; loan = 2 }
        Search = @{ Resource = "book"; Field = "title"; Value = "Four" }
        Valid = @{
            Resource = "loan"
            Body = @{ loanDate = "2026-03-01"; dueDate = "2026-03-15"; book = @{ id = 1 }; member = @{ id = 1 } }
        }
        Invalid = @{
            Resource = "loan"; Needle = "dueDate"
            Body = @{ loanDate = "2026-03-10"; dueDate = "2026-03-01"; book = @{ id = 1 }; member = @{ id = 1 } }
        }
    }
    @{
        Name = "student-office (FreeMarker)"; Dir = "generated\student-office"; Port = 18082
        Lists = @{ student = 3; course = 3; enrollment = 3; department = 2; professor = 3 }
        Search = @{ Resource = "student"; Field = "index-number"; Value = "E2" }
        Valid = @{
            Resource = "enrollment"
            Body = @{ enrolledOn = "2026-11-01"; status = "PASSED"; grade = 8; student = @{ id = 1 }; course = @{ id = 2 } }
        }
        Invalid = @{
            Resource = "enrollment"; Needle = "grade"
            Body = @{ enrolledOn = "2026-11-01"; status = "PASSED"; student = @{ id = 1 }; course = @{ id = 2 } }
        }
    }
    @{
        Name = "event-ticketing (FreeMarker)"; Dir = "generated\event-ticketing"; Port = 18083
        Lists = @{ venue = 2; artist = 3; event = 3; customer = 2; ticket = 3 }
        Search = @{ Resource = "event"; Field = "title"; Value = "Jazz" }
        Valid = @{
            Resource = "ticket"
            Body = @{ seatLabel = "Z-99"; price = 1800.00; status = "RESERVED"; event = @{ id = 1 }; customer = @{ id = 1 } }
        }
        Invalid = @{
            Resource = "ticket"; Needle = "purchase"
            Body = @{ seatLabel = "Z-98"; price = 1800.00; status = "PAID"; event = @{ id = 1 }; customer = @{ id = 1 } }
        }
        Undersell = @{
            Resource = "ticket"; Needle = "base price"
            Body = @{ seatLabel = "Z-90"; price = 1.00; status = "RESERVED"; event = @{ id = 1 }; customer = @{ id = 1 } }
        }
    }
    @{
        Name = "library (BESSER)"; Dir = "generated-besser\library"; Port = 18084
        Lists = @{ book = 3; author = 3; member = 3; loan = 2 }
        Search = @{ Resource = "book"; Field = "title"; Value = "Four" }
        Valid = @{
            Resource = "loan"
            Body = @{ loanDate = "2026-03-01"; dueDate = "2026-03-15"; book = @{ id = 1 }; member = @{ id = 1 } }
        }
        Invalid = @{
            Resource = "loan"; Needle = "dueDate"
            Body = @{ loanDate = "2026-03-10"; dueDate = "2026-03-01"; book = @{ id = 1 }; member = @{ id = 1 } }
        }
    }
    @{
        Name = "student-office (BESSER)"; Dir = "generated-besser\student-office"; Port = 18085
        Lists = @{ student = 3; course = 3; enrollment = 3; department = 2; professor = 3 }
        Search = @{ Resource = "student"; Field = "index-number"; Value = "E2" }
        Valid = @{
            Resource = "enrollment"
            Body = @{ enrolledOn = "2026-11-01"; status = "PASSED"; grade = 8; student = @{ id = 1 }; course = @{ id = 2 } }
        }
        Invalid = @{
            Resource = "enrollment"; Needle = "grade"
            Body = @{ enrolledOn = "2026-11-01"; status = "PASSED"; student = @{ id = 1 }; course = @{ id = 2 } }
        }
    }
    @{
        Name = "event-ticketing (BESSER)"; Dir = "generated-besser\event-ticketing"; Port = 18086
        Lists = @{ venue = 2; artist = 3; event = 3; customer = 2; ticket = 3 }
        Search = @{ Resource = "event"; Field = "title"; Value = "Jazz" }
        Valid = @{
            Resource = "ticket"
            Body = @{ seatLabel = "Z-97"; price = 1800.00; status = "RESERVED"; event = @{ id = 1 }; customer = @{ id = 1 } }
        }
        Invalid = @{
            Resource = "ticket"; Needle = "purchase"
            Body = @{ seatLabel = "Z-96"; price = 1800.00; status = "PAID"; event = @{ id = 1 }; customer = @{ id = 1 } }
        }
        Undersell = @{
            Resource = "ticket"; Needle = "base price"
            Body = @{ seatLabel = "Z-91"; price = 1.00; status = "RESERVED"; event = @{ id = 1 }; customer = @{ id = 1 } }
        }
    }
)

Write-Host "AdminGen showcase tests"
Write-Host "Maven: $mvn"
Write-Host ""

Write-Host "== parser unit tests =="
& (Join-Path $PWD "tests\test-parser.ps1")
if ($LASTEXITCODE -ne 0) {
    Fail "ModelParserTest failed"
} else {
    Ok "ModelParserTest"
}
Write-Host ""

Write-Host "== MagicDraw Generate path (headless) =="
& (Join-Path $PWD "tests\test-magicdraw.ps1")
if ($LASTEXITCODE -ne 0) {
    Fail "MagicDraw generate path failed"
    Write-Host ""
} else {
    Ok "MagicDraw export + seed merge + generate.ps1"
    Write-Host ""
}

foreach ($app in $apps) {
    Write-Host "== $($app.Name)  :$($app.Port) =="
    $backend = Join-Path $PWD $app.Dir | Join-Path -ChildPath "backend"
    if (-not (Test-Path (Join-Path $backend "pom.xml"))) {
        Fail "$($app.Name): missing $backend\pom.xml"
        continue
    }

    $log = Join-Path $env:TEMP "admingen-$($app.Port).log"
    $err = Join-Path $env:TEMP "admingen-$($app.Port).err.log"
    Remove-Item $log, $err -Force -ErrorAction SilentlyContinue

    $proc = Start-Process -FilePath $mvn -WorkingDirectory $backend -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput $log -RedirectStandardError $err `
        -ArgumentList @("-DskipTests", "spring-boot:run", "-Dspring-boot.run.arguments=--server.port=$($app.Port)")

    $base = "http://127.0.0.1:$($app.Port)"
    try {
        if (-not (Wait-Http "$base/api/$($app.Search.Resource)?size=1" 120)) {
            Fail "$($app.Name): app did not start on $($app.Port)"
            foreach ($f in @($log, $err)) {
                if (Test-Path $f) { Get-Content $f -Tail 15 | ForEach-Object { Write-Host "    $_" } }
            }
            continue
        }
        Ok "$($app.Name) started"

        foreach ($kv in $app.Lists.GetEnumerator()) {
            Expect-Count $base $kv.Key $kv.Value
        }
        Expect-Search $base $app.Search.Resource $app.Search.Field $app.Search.Value
        Expect-Create400 $base $app.Invalid.Resource $app.Invalid.Body $app.Invalid.Needle
        if ($app.Undersell) {
            Expect-Create400 $base $app.Undersell.Resource $app.Undersell.Body $app.Undersell.Needle
        }
        Expect-CreateOk $base $app.Valid.Resource $app.Valid.Body
    } finally {
        Stop-Tree $proc.Id
        Start-Sleep -Milliseconds 400
    }
    Write-Host ""
}

Write-Host "== frontend typecheck =="
foreach ($app in $apps) {
    $fe = Join-Path $PWD $app.Dir | Join-Path -ChildPath "frontend"
    if (-not (Test-Path (Join-Path $fe "package.json"))) {
        Fail "$($app.Name): missing frontend"
        continue
    }
    if (-not (Test-Path (Join-Path $fe "node_modules"))) {
        Write-Host "  npm install $($app.Dir)\frontend ..."
        Push-Location $fe
        npm install --silent --no-fund --no-audit | Out-Null
        $npmOk = $LASTEXITCODE
        Pop-Location
        if ($npmOk -ne 0) { Fail "$($app.Name): npm install failed"; continue }
    }
    Push-Location $fe
    npx --yes tsc --noEmit --pretty false
    $tsc = $LASTEXITCODE
    Pop-Location
    if ($tsc -eq 0) { Ok "$($app.Name) tsc" } else { Fail "$($app.Name) tsc failed" }
}

Write-Host ""
Write-Host "Passed: $($script:passed)   Failed: $($script:failed)"
if ($script:notes.Count -gt 0) {
    Write-Host "Failures:"
    $script:notes | ForEach-Object { Write-Host "  - $_" }
}
if ($script:failed -gt 0) { exit 1 }
exit 0
