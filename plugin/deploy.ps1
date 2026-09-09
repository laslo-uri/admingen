# Deploy AdminGen MagicDraw plugin to C:\MagicDraw1703
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$md = "C:\MagicDraw1703"
if (-not (Test-Path "$md\lib")) {
    Write-Error "MagicDraw not found at $md"
}

$admingen = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
[System.Environment]::SetEnvironmentVariable("ADMINGEN_HOME", $admingen, "User")
$env:ADMINGEN_HOME = $admingen
Write-Host "ADMINGEN_HOME=$admingen"

$mdHomeProp = "C://MagicDraw1703"
$agHomeProp = ($admingen -replace "\\", "//")
Set-Content -Path .\build.properties -Encoding ASCII -Value @"
MAGICDRAW_HOME=$mdHomeProp
ADMINGEN_HOME=$agHomeProp
"@

if (Test-Path bin) { Remove-Item bin -Recurse -Force }
New-Item -ItemType Directory -Path bin | Out-Null
if (Test-Path dist) { Remove-Item dist -Recurse -Force }
New-Item -ItemType Directory -Path dist | Out-Null

Write-Host "Building classpath from MagicDraw lib..."
$libJars = @(Get-ChildItem "$md\lib" -Recurse -Filter "*.jar" | ForEach-Object { $_.FullName })
$cp = [string]::Join(";", $libJars)
$sources = @(Get-ChildItem src -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
Write-Host ("Compiling {0} sources..." -f $sources.Count)

# MagicDraw 17 needs Java 8 for runtime; compile plugin as 1.7 bytecode with JDK 8 if available
$javac = "javac"
$jar = "jar"
$java8 = "C:\Java8\bin"
if (Test-Path "$java8\javac.exe") {
    $javac = "$java8\javac.exe"
    $jar = "$java8\jar.exe"
}

& $javac -encoding UTF-8 -source 1.7 -target 1.7 -cp $cp -d bin @sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

& $jar cf "dist\admingen-plugin.jar" -C bin .
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$dest = Join-Path $md "plugins\admingen"
New-Item -ItemType Directory -Path $dest -Force | Out-Null
Copy-Item "dist\admingen-plugin.jar" $dest -Force
Copy-Item "resources\plugin.xml" $dest -Force
Write-Host "Deployed to $dest"
Write-Host "Restart MagicDraw. Menu: AdminGen > Create Demo Biblioteka Model / Generate"
