# Headless stand-in for MagicDraw menu AdminGen → Generate AdminGen app.
# Cannot click MagicDraw here; this is the same sequence the plugin runs:
#   1. Write models/from-magicdraw.xml (OpenAPI export shape, no seeds)
#   2. SeedMerger copies <seed> from models/library.xml
#   3. generate.ps1 xml templates generated/{slug} handwritten/{slug}
#
#   .\tests\test-magicdraw.ps1

$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)
. (Join-Path (Get-Location) "tools\admingen-env.ps1")
Set-AdminGenJavaHome | Out-Null

$jdkHome = $env:JAVA_HOME
if ($jdkHome) {
    $javac = Join-Path $jdkHome "bin\javac.exe"
    $java = Join-Path $jdkHome "bin\java.exe"
} else {
    $javac = "javac"
    $java = "java"
}

$fixture = Join-Path $PWD "tests\parser\fixtures\md-export-library.xml"
$export = Join-Path $PWD "models\from-magicdraw.xml"
Copy-Item $fixture $export -Force

$seedOut = Join-Path $PWD "out\plugin-test"
if (-not (Test-Path $seedOut)) { New-Item -ItemType Directory -Path $seedOut | Out-Null }

Write-Host "==> Compiling SeedMerger (no MagicDraw JARs)..."
& $javac -encoding UTF-8 -d $seedOut "plugin\src\admingen\md\SeedMerger.java"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "==> Merging showcase seeds into MagicDraw export..."
& $java -cp $seedOut admingen.md.SeedMerger $export
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$merged = Get-Content $export -Raw -Encoding UTF8
if ($merged -notmatch 'firstName="George"') {
    Write-Error "SeedMerger did not copy Library seed rows into from-magicdraw.xml"
}

Write-Host "==> generate.ps1 (same args as the MagicDraw plugin)..."
& (Join-Path $PWD "generate.ps1") $export "templates" "generated\from-magicdraw" "handwritten\library"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if (-not (Test-Path "generated\from-magicdraw\backend\pom.xml")) {
    Write-Error "MagicDraw generate path did not write generated\from-magicdraw\backend\pom.xml"
}
if (-not (Test-Path "generated\from-magicdraw\backend\src\main\java\com\ftn\library\service\LoanService.java")) {
    Write-Error "Hand-written LoanService missing after MagicDraw generate path"
}

Write-Host "MagicDraw generate path: OK (export + seeds + generate.ps1 + LoanService kept)"
exit 0
