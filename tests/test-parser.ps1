# Unit tests for ModelParser (no Spring, no MagicDraw).
#   .\tests\test-parser.ps1

$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)
. (Join-Path (Get-Location) "tools\admingen-env.ps1")
Set-AdminGenJavaHome | Out-Null

if (-not (Test-Path "lib\freemarker-2.3.35.jar")) {
    Write-Error "Missing lib\freemarker-2.3.35.jar"
}

$jdkHome = $env:JAVA_HOME
if ($jdkHome) {
    $javac = Join-Path $jdkHome "bin\javac.exe"
    $java = Join-Path $jdkHome "bin\java.exe"
} else {
    $javac = "javac"
    $java = "java"
}

$sources = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
if (-not (Test-Path out)) { New-Item -ItemType Directory -Path out | Out-Null }

Write-Host "==> Compiling generator + parser tests..."
& $javac -encoding UTF-8 -cp "lib\freemarker-2.3.35.jar" -d out $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& $javac -encoding UTF-8 -cp "out;lib\freemarker-2.3.35.jar" -d out "tests\parser\ModelParserTest.java"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "==> Running ModelParserTest..."
& $java -cp "out;lib\freemarker-2.3.35.jar" admingen.parser.ModelParserTest `
    (Join-Path $PWD "tests\parser\fixtures") (Join-Path $PWD "models")
exit $LASTEXITCODE
