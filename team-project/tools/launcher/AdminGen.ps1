# AdminGen demo window. Eclipse | BESSER (Warp) | About
# Start: tools\launcher\AdminGen.bat  or  .\AdminGen.bat from team-project

if ([Threading.Thread]::CurrentThread.GetApartmentState() -ne 'STA') {
    $relaunch = @(
        '-NoProfile', '-STA', '-WindowStyle', 'Hidden',
        '-ExecutionPolicy', 'Bypass', '-File', $PSCommandPath
    )
    Start-Process -FilePath 'powershell.exe' -ArgumentList $relaunch
    return
}

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
[System.Windows.Forms.Application]::EnableVisualStyles()

$LauncherDir = $PSScriptRoot
$Root = (Resolve-Path (Join-Path $LauncherDir '..\..')).Path
$BesserDir = Join-Path $Root 'besser'
$WarpDir = Join-Path $Root 'tools\warp'
$LocalDir = Join-Path $env:LOCALAPPDATA 'AdminGen'
$Workspace = Join-Path $LocalDir 'eclipse-workspace'
$PostmanDir = Join-Path $LocalDir 'postman'

$Models = @(
    @{ Name = 'Library';          Slug = 'library';         Port = 8080; Default = $false }
    @{ Name = 'Student office';   Slug = 'student-office';  Port = 8081; Default = $true }
    @{ Name = 'Event ticketing';  Slug = 'event-ticketing'; Port = 8082; Default = $false }
)

function Find-Eclipse {
    foreach ($p in @(
        "$env:LOCALAPPDATA\Microsoft\WinGet\Packages\EclipseFoundation.Eclipse.Java_Microsoft.Winget.Source_8wekyb3d8bbwe\eclipse\eclipse.exe"
        "$env:USERPROFILE\eclipse\java-latest\eclipse\eclipse.exe"
        'C:\eclipse\eclipse.exe'
    )) {
        if (Test-Path $p) { return $p }
    }
    $cmd = Get-Command eclipse -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Find-Postman {
    foreach ($p in @(
        "$env:LOCALAPPDATA\Postman\Postman.exe"
        "$env:ProgramFiles\Postman\Postman.exe"
    )) {
        if (Test-Path $p) { return $p }
    }
    return $null
}

function Find-Warp {
    $p = "$env:LOCALAPPDATA\Programs\Warp\Warp.exe"
    if (Test-Path $p) { return $p }
    $cmd = Get-Command warp -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Write-DesktopShortcut {
    $desktop = [Environment]::GetFolderPath('Desktop')
    $lnk = Join-Path $desktop 'AdminGen.lnk'
    $wsh = New-Object -ComObject WScript.Shell
    $sc = $wsh.CreateShortcut($lnk)
    $sc.TargetPath = Join-Path $LauncherDir 'AdminGen.bat'
    $sc.WorkingDirectory = $Root
    $sc.Description = 'AdminGen demo'
    $sc.Save()
}

function Set-Busy([bool]$Busy) {
    $btnEclipse.Enabled = -not $Busy
    $btnBesser.Enabled = -not $Busy
    $btnAbout.Enabled = -not $Busy
    foreach ($box in $checkboxes) { $box.Enabled = -not $Busy }
    $form.UseWaitCursor = $Busy
    [System.Windows.Forms.Application]::DoEvents()
}

function Set-Status([string]$Text) {
    $lblStatus.Text = $Text
    [System.Windows.Forms.Application]::DoEvents()
}

function Get-CheckedSlugs {
    $picked = @()
    foreach ($box in $checkboxes) {
        if ($box.Checked) { $picked += [string]$box.Tag }
    }
    return $picked
}

function Open-EclipsePart {
    $eclipse = Find-Eclipse
    if (-not $eclipse) {
        [void][System.Windows.Forms.MessageBox]::Show(
            'Eclipse was not found.',
            'AdminGen',
            [System.Windows.Forms.MessageBoxButtons]::OK,
            [System.Windows.Forms.MessageBoxIcon]::Warning
        )
        return
    }

    New-Item -ItemType Directory -Force -Path $Workspace | Out-Null
    $files = @(
        (Join-Path $Root 'plugin\src\admingen\md\MainMenuConfigurator.java')
        (Join-Path $Root 'plugin\src\admingen\md\AdminGenGenerateAction.java')
        (Join-Path $Root 'generated\library\backend\src\main\java\com\ftn\library\model\Book.java')
        (Join-Path $Root 'generated\library\backend\src\main\java\com\ftn\library\controller\BookController.java')
        (Join-Path $Root 'generated\library\backend\src\main\java\com\ftn\library\service\generated\AbstractLoanService.java')
        (Join-Path $Root 'generated\library\backend\src\main\java\com\ftn\library\service\LoanService.java')
        (Join-Path $Root 'besser\models\student_office.py')
    ) | Where-Object { Test-Path $_ }

    $argList = New-Object System.Collections.Generic.List[string]
    [void]$argList.Add('-data')
    [void]$argList.Add($Workspace)
    foreach ($f in $files) { [void]$argList.Add($f) }

    Set-Status 'Opening Eclipse...'
    Start-Process -FilePath $eclipse -ArgumentList $argList.ToArray()
    Set-Status 'Eclipse started. Plugin + Library Java + student_office.py'
}

function Copy-PostmanFor([string[]]$Slugs) {
    New-Item -ItemType Directory -Force -Path $PostmanDir | Out-Null
    $opened = New-Object System.Collections.Generic.List[string]
    foreach ($slug in $Slugs) {
        $candidates = @(
            (Join-Path $Root "generated-besser\$slug\postman\$slug.postman_collection.json")
            (Join-Path $Root "generated\$slug\postman\$slug.postman_collection.json")
        )
        foreach ($src in $candidates) {
            if (-not (Test-Path $src)) { continue }
            $dest = Join-Path $PostmanDir ("{0}.postman_collection.json" -f $slug)
            Copy-Item $src $dest -Force
            [void]$opened.Add($dest)
            break
        }
    }
    return $opened
}

function Open-PostmanFiles([string[]]$Files) {
    if ($Files.Count -eq 0) { return }
    $postman = Find-Postman
    if (-not $postman) {
        Start-Process explorer.exe $PostmanDir
        [void][System.Windows.Forms.MessageBox]::Show(
            "Postman was not found. Collections are in:`n$PostmanDir",
            'AdminGen',
            [System.Windows.Forms.MessageBoxButtons]::OK,
            [System.Windows.Forms.MessageBoxIcon]::Information
        )
        return
    }
    foreach ($f in $Files) {
        Start-Process -FilePath $postman -ArgumentList @($f)
        Start-Sleep -Milliseconds 500
    }
}

function Write-WarpLaunch([string[]]$Slugs) {
    $rootUnix = $Root.Replace('\', '/')
    $gen = (Join-Path $WarpDir 'generate-besser.ps1').Replace('\', '/')
    $slugArgs = ($Slugs | ForEach-Object { $_ }) -join ' '
    $yaml = @"
---
name: AdminGen
active_window_index: 0
windows:
  - active_tab_index: 0
    tabs:
      - title: BESSER
        color: cyan
        layout:
          cwd: $rootUnix/besser
          is_focused: true
          commands:
            - exec: powershell -NoProfile -ExecutionPolicy Bypass -File "$gen" $slugArgs
"@
    $dirs = @(
        (Join-Path $env:APPDATA 'warp\Warp\data\launch_configurations')
        (Join-Path $env:USERPROFILE '.warp\launch_configurations')
    )
    foreach ($d in $dirs) {
        New-Item -ItemType Directory -Force -Path $d | Out-Null
        Set-Content -Path (Join-Path $d 'admingen.yaml') -Value $yaml -Encoding UTF8
    }
}

function Invoke-GenerateHere([string[]]$Slugs) {
    $script = Join-Path $WarpDir 'generate-besser.ps1'
    $argList = @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass',
        '-File', $script
    ) + $Slugs
    $p = Start-Process -FilePath 'powershell.exe' -WorkingDirectory $BesserDir `
        -ArgumentList $argList -PassThru -Wait
    return $p.ExitCode
}

function Wait-BesserDone([datetime]$Since, [int]$Seconds) {
    $stamp = Join-Path $Root 'generated-besser\.last-ok'
    $until = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $until) {
        if (Test-Path $stamp) {
            $t = (Get-Item $stamp).LastWriteTime
            if ($t -gt $Since.AddSeconds(-2)) { return $true }
        }
        Start-Sleep -Milliseconds 400
        [System.Windows.Forms.Application]::DoEvents()
    }
    return $false
}

function Start-BesserPart {
    $slugs = @(Get-CheckedSlugs)
    if ($slugs.Count -lt 1) {
        [void][System.Windows.Forms.MessageBox]::Show(
            'Check at least one model.',
            'AdminGen',
            [System.Windows.Forms.MessageBoxButtons]::OK,
            [System.Windows.Forms.MessageBoxIcon]::Information
        )
        return
    }

    Set-Busy $true
    try {
        $started = Get-Date
        $warp = Find-Warp
        if ($warp) {
            Write-WarpLaunch $slugs
            Set-Status ('Warp: generating {0} ...' -f ($slugs -join ', '))
            Start-Process -FilePath $warp
            Start-Sleep -Seconds 2
            Start-Process 'warp://launch/admingen'
            $ok = Wait-BesserDone $started (180 * $slugs.Count)
            if (-not $ok) {
                Set-Status 'Warp generate timed out. Check the Warp tab.'
                [void][System.Windows.Forms.MessageBox]::Show(
                    'generate-besser.ps1 did not finish in time. Look at the Warp BESSER tab.',
                    'AdminGen',
                    [System.Windows.Forms.MessageBoxButtons]::OK,
                    [System.Windows.Forms.MessageBoxIcon]::Warning
                )
                return
            }
        } else {
            Set-Status ('Generating {0} (no Warp, PowerShell window) ...' -f ($slugs -join ', '))
            $code = Invoke-GenerateHere $slugs
            if ($code -ne 0) {
                Set-Status 'Generate failed.'
                [void][System.Windows.Forms.MessageBox]::Show(
                    ("generate-besser.ps1 exited with {0}." -f $code),
                    'AdminGen',
                    [System.Windows.Forms.MessageBoxButtons]::OK,
                    [System.Windows.Forms.MessageBoxIcon]::Error
                )
                return
            }
        }

        Set-Status 'Opening Postman...'
        $files = Copy-PostmanFor $slugs
        Open-PostmanFiles $files
        Set-Status ('Done. APIs: {0}' -f (
            ($Models | Where-Object { $slugs -contains $_.Slug } | ForEach-Object { ":$($_.Port)" }) -join '  '
        ))
    }
    finally {
        Set-Busy $false
    }
}

function Show-About {
    $about = New-Object System.Windows.Forms.Form
    $about.Text = 'About'
    $about.StartPosition = 'CenterParent'
    $about.FormBorderStyle = 'FixedDialog'
    $about.MaximizeBox = $false
    $about.MinimizeBox = $false
    $about.ClientSize = New-Object System.Drawing.Size(460, 380)
    $about.Font = New-Object System.Drawing.Font('Segoe UI', 9)

    $box = New-Object System.Windows.Forms.TextBox
    $box.Multiline = $true
    $box.ReadOnly = $true
    $box.ScrollBars = 'Vertical'
    $box.BorderStyle = 'None'
    $box.BackColor = $about.BackColor
    $box.Location = New-Object System.Drawing.Point(16, 14)
    $box.Size = New-Object System.Drawing.Size(428, 312)
    $box.Text = @"
AdminGen generates a Spring Boot admin app from a model (plus React and SQL). One hand-written function per showcase.

This window starts the two halves of the demo.

Eclipse
Opens the MagicDraw plugin and the generated Library classes. Lab path: menu, Generate, Generation Gap. Eclipse does not start the APIs.

BESSER
Check 1 to 3 models, then press the button. Warp runs besser\generate.ps1 for those models (PowerShell if Warp is missing). Postman opens the matching collection.

Library           http://127.0.0.1:8080
Student office    http://127.0.0.1:8081
Event ticketing   http://127.0.0.1:8082
Hub               http://127.0.0.1:5100

If the ports are down:  .\run.ps1  from team-project.
"@

    $close = New-Object System.Windows.Forms.Button
    $close.Text = 'Close'
    $close.Location = New-Object System.Drawing.Point(349, 338)
    $close.Size = New-Object System.Drawing.Size(95, 28)
    $close.DialogResult = [System.Windows.Forms.DialogResult]::OK
    $about.AcceptButton = $close
    $about.CancelButton = $close

    $about.Controls.Add($box)
    $about.Controls.Add($close)
    [void]$about.ShowDialog($form)
}

Write-DesktopShortcut

$form = New-Object System.Windows.Forms.Form
$form.Text = 'AdminGen'
$form.StartPosition = 'CenterScreen'
$form.FormBorderStyle = 'FixedSingle'
$form.MaximizeBox = $false
$form.ClientSize = New-Object System.Drawing.Size(400, 394)
$form.Font = New-Object System.Drawing.Font('Segoe UI', 9)

$lblTitle = New-Object System.Windows.Forms.Label
$lblTitle.Text = 'AdminGen'
$lblTitle.Location = New-Object System.Drawing.Point(16, 12)
$lblTitle.Size = New-Object System.Drawing.Size(368, 22)
$lblTitle.Font = New-Object System.Drawing.Font('Segoe UI', 12, [System.Drawing.FontStyle]::Bold)

$btnEclipse = New-Object System.Windows.Forms.Button
$btnEclipse.Text = 'Eclipse'
$btnEclipse.Location = New-Object System.Drawing.Point(16, 44)
$btnEclipse.Size = New-Object System.Drawing.Size(368, 36)
$btnEclipse.Add_Click({ Open-EclipsePart })

$grp = New-Object System.Windows.Forms.GroupBox
$grp.Text = 'BESSER models (at least one)'
$grp.Location = New-Object System.Drawing.Point(16, 92)
$grp.Size = New-Object System.Drawing.Size(368, 126)

$checkboxes = @()
$y = 24
foreach ($m in $Models) {
    $cb = New-Object System.Windows.Forms.CheckBox
    $cb.Text = '{0}    :{1}' -f $m.Name, $m.Port
    $cb.Tag = $m.Slug
    $cb.Checked = [bool]$m.Default
    $cb.Location = New-Object System.Drawing.Point(16, $y)
    $cb.Size = New-Object System.Drawing.Size(330, 24)
    $grp.Controls.Add($cb)
    $checkboxes += $cb
    $y += 28
}

$btnBesser = New-Object System.Windows.Forms.Button
$btnBesser.Text = 'BESSER (Warp) + Postman'
$btnBesser.Location = New-Object System.Drawing.Point(16, 230)
$btnBesser.Size = New-Object System.Drawing.Size(368, 36)
$btnBesser.Add_Click({ Start-BesserPart })

$btnAbout = New-Object System.Windows.Forms.Button
$btnAbout.Text = 'About'
$btnAbout.Location = New-Object System.Drawing.Point(16, 276)
$btnAbout.Size = New-Object System.Drawing.Size(368, 36)
$btnAbout.Add_Click({ Show-About })

$lblStatus = New-Object System.Windows.Forms.Label
$lblStatus.Text = 'Eclipse = plugin and Library. BESSER = Warp generate, then Postman.'
$lblStatus.Location = New-Object System.Drawing.Point(16, 326)
$lblStatus.Size = New-Object System.Drawing.Size(368, 52)

$form.Controls.Add($lblTitle)
$form.Controls.Add($btnEclipse)
$form.Controls.Add($grp)
$form.Controls.Add($btnBesser)
$form.Controls.Add($btnAbout)
$form.Controls.Add($lblStatus)

[void]$form.ShowDialog()
