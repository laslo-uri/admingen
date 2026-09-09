# Resolve JDK 17+ and Maven without hard-coded user paths.
# Dot-source from generate.ps1 / run.ps1 / tests:
#   . "$PSScriptRoot\tools\admingen-env.ps1"
#   Set-AdminGenJavaHome
#   $mvn = Get-AdminGenMaven

function Get-AdminGenJdkMajorVersion {
    param([string]$JdkHome)
    $releaseFile = Join-Path $JdkHome "release"
    if (-not (Test-Path $releaseFile)) { return 0 }
    $line = Select-String -Path $releaseFile -Pattern '^JAVA_VERSION="([^"]+)"' | Select-Object -First 1
    if (-not $line) { return 0 }
    $parts = $line.Matches[0].Groups[1].Value.Split('.')
    $major = if ($parts[0] -eq "1") { $parts[1] } else { $parts[0] }
    return [int]($major -replace '\D', '')
}

function Get-AdminGenJdkHome {
    $candidates = @()
    if ($env:ADMINGEN_JAVA_HOME) { $candidates += $env:ADMINGEN_JAVA_HOME }
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    $roots = @(
        "$env:ProgramFiles\Eclipse Adoptium",
        "$env:ProgramFiles\Java",
        "$env:ProgramFiles\Microsoft",
        "${env:ProgramFiles(x86)}\Eclipse Adoptium",
        "${env:ProgramFiles(x86)}\Java"
    )
    foreach ($root in $roots) {
        if ($root -and (Test-Path $root)) {
            $candidates += Get-ChildItem $root -Directory -ErrorAction SilentlyContinue |
                Sort-Object Name -Descending |
                ForEach-Object { $_.FullName }
        }
    }

    foreach ($candidate in $candidates) {
        if (-not $candidate) { continue }
        $jdkPath = $candidate.TrimEnd('\')
        if (-not (Test-Path (Join-Path $jdkPath "bin\javac.exe"))) { continue }
        if ((Get-AdminGenJdkMajorVersion $jdkPath) -ge 17) { return $jdkPath }
    }
    return $null
}

function Set-AdminGenJavaHome {
    $jdkHome = Get-AdminGenJdkHome
    if ($jdkHome) {
        $env:JAVA_HOME = $jdkHome
        Write-Host "==> JDK: $jdkHome"
        return $jdkHome
    }
    Write-Warning "No JDK 17+ found; using java/javac from PATH. Set JAVA_HOME or ADMINGEN_JAVA_HOME."
    return $null
}

function Get-AdminGenMaven {
    if ($env:ADMINGEN_MAVEN -and (Test-Path $env:ADMINGEN_MAVEN)) { return $env:ADMINGEN_MAVEN }

    $onPath = Get-Command mvn -ErrorAction SilentlyContinue
    if ($onPath) { return $onPath.Source }

    $searchRoots = @()
    if ($env:USERPROFILE) { $searchRoots += (Join-Path $env:USERPROFILE "tools") }
    $searchRoots += @(
        "$env:ProgramFiles\Apache",
        "$env:ProgramFiles\Apache Maven",
        "$env:ProgramFiles\Maven"
    )
    foreach ($root in $searchRoots) {
        if (-not $root -or -not (Test-Path $root)) { continue }
        $hit = Get-ChildItem $root -Directory -Filter "apache-maven-*" -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending |
            ForEach-Object { Join-Path $_.FullName "bin\mvn.cmd" } |
            Where-Object { Test-Path $_ } |
            Select-Object -First 1
        if ($hit) { return $hit }
    }

    throw "Maven not found. Install Maven 3.9+ and put mvn on PATH, or set ADMINGEN_MAVEN."
}
