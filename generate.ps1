# AdminGen - generate.ps1
# Compiles the FreeMarker generator and writes Spring Boot + React + SQL.
#
#   .\generate.ps1                  # all three showcases
#   .\generate.ps1 library
#   .\generate.ps1 student-office
#   .\generate.ps1 event-ticketing
#   .\generate.ps1 models\from-magicdraw.xml templates generated\library handwritten\library
#
# Needs JDK 17+. Lab PCs keep JDK 8 on PATH for MagicDraw; the script prefers a
# newer JDK. Set ADMINGEN_JAVA_HOME to force one.

param(
    [Parameter(Position = 0)]
    [string]$Showcase = "all",
    [Parameter(Position = 1)]
    [string]$Templates = "",
    [Parameter(Position = 2)]
    [string]$Output = "",
    [Parameter(Position = 3)]
    [string]$Handwritten = ""
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$showcases = @("library", "student-office", "event-ticketing")
$directXml = ($Showcase -like "*.xml")

function Get-JdkMajorVersion {
    param([string]$JdkHome)

    $releaseFile = Join-Path $JdkHome "release"
    if (-not (Test-Path $releaseFile)) { return 0 }

    $line = Select-String -Path $releaseFile -Pattern '^JAVA_VERSION="([^"]+)"' | Select-Object -First 1
    if (-not $line) { return 0 }

    # "1.8.0_504" -> 8, "17.0.18" -> 17
    $parts = $line.Matches[0].Groups[1].Value.Split('.')
    $major = if ($parts[0] -eq "1") { $parts[1] } else { $parts[0] }
    return [int]($major -replace '\D', '')
}

function Get-JdkHome {
    $candidates = @()
    if ($env:ADMINGEN_JAVA_HOME) { $candidates += $env:ADMINGEN_JAVA_HOME }
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    $roots = @("C:\Program Files\Eclipse Adoptium", "C:\Program Files\Java", "C:\Program Files\Microsoft")
    foreach ($root in $roots) {
        if (Test-Path $root) {
            $candidates += Get-ChildItem $root -Directory |
                Sort-Object Name -Descending |
                ForEach-Object { $_.FullName }
        }
    }

    foreach ($candidate in $candidates) {
        $jdkPath = $candidate.TrimEnd('\')
        if (-not (Test-Path (Join-Path $jdkPath "bin\javac.exe"))) { continue }
        if ((Get-JdkMajorVersion $jdkPath) -ge 17) { return $jdkPath }
    }
    return $null
}

$jdkHome = Get-JdkHome
if ($jdkHome) {
    $javac = Join-Path $jdkHome "bin\javac.exe"
    $java = Join-Path $jdkHome "bin\java.exe"
    Write-Host "==> JDK: $jdkHome"
} else {
    $javac = "javac"
    $java = "java"
    Write-Warning "No JDK 17+ found; falling back to javac/java from PATH."
}

if (-not (Test-Path "lib\freemarker-2.3.32.jar")) {
    Write-Error "Missing lib\freemarker-2.3.32.jar"
}

$sources = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
if (-not (Test-Path out)) { New-Item -ItemType Directory -Path out | Out-Null }

Write-Host "==> Compiling generator..."
& $javac -encoding UTF-8 -cp "lib\freemarker-2.3.32.jar" -d out $sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if ($directXml) {
    if (-not $Templates) { $Templates = "templates" }
    if (-not $Output) { $Output = "generated\from-magicdraw" }
    Write-Host "==> Generating from $Showcase -> $Output"
    & $java -cp "out;lib\freemarker-2.3.32.jar" admingen.Generator `
        $Showcase $Templates $Output $Handwritten
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} else {
    if ($Showcase -ne "all" -and $showcases -notcontains $Showcase) {
        Write-Error "Unknown showcase '$Showcase'. Use: all, $($showcases -join ', '), or a .xml model path."
    }
    $targets = if ($Showcase -eq "all") { $showcases } else { @($Showcase) }
    foreach ($name in $targets) {
        Write-Host ""
        Write-Host "==> Generating showcase '$name' ..."
        & $java -cp "out;lib\freemarker-2.3.32.jar" admingen.Generator `
            "models\$name.xml" "templates" "generated\$name" "handwritten\$name"
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
    Write-Host ""
    Write-Host "==> Generating AdminGen hub ..."
    & $java -cp "out;lib\freemarker-2.3.32.jar" admingen.HubGenerator templates models generated\hub
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    Write-Host ""
    Write-Host "Done. One console for all three showcases:"
    Write-Host "  .\run.ps1                 # APIs + http://127.0.0.1:5100/"
    Write-Host "  .\run.ps1 library         # standalone Library UI :5173"
}
