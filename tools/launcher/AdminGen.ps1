# AdminGen desktop window (WPF). No browser, no localhost URL.

if ([Threading.Thread]::CurrentThread.GetApartmentState() -ne 'STA') {
    $re = @(
        '-NoProfile', '-STA', '-WindowStyle', 'Hidden',
        '-ExecutionPolicy', 'Bypass', '-File', "`"$PSCommandPath`""
    )
    Start-Process -FilePath 'powershell.exe' -ArgumentList $re
    return
}

Add-Type -AssemblyName PresentationFramework
Add-Type -AssemblyName PresentationCore
Add-Type -AssemblyName WindowsBase

$LauncherDir = $PSScriptRoot
$Root = (Resolve-Path (Join-Path $LauncherDir '..\..')).Path
$BesserDir = Join-Path $Root 'besser'
$WarpDir = Join-Path $Root 'tools\warp'
$Ports = @{
    'library'         = 8080
    'student-office'  = 8081
    'event-ticketing' = 8082
}
$VitePorts = @{
    'library'         = 5173
    'student-office'  = 5174
    'event-ticketing' = 5175
}

$script:Busy = $false
$script:GenProc = $null
$script:GenSlugs = @()
$script:PendingUi = $false
$script:UiSlugs = @()
$script:UiUntil = $null
$script:UiOpenedFor = ''
$script:Locale = 'en'
$script:Theme = 'dark'
$script:Page = 'eclipse'

$T = @{
    en = @{
        lang = 'Language  EN'; themeDark = 'Theme  Dark'; themeLight = 'Theme  Light'
        subtitle = 'MagicDraw · Eclipse · BESSER'
        navEclipse = 'Eclipse'; navBesser = 'BESSER'; navAbout = 'About'
        eclipseTitle = 'Eclipse'
        eclipseLead = 'MagicDraw is the model. Eclipse is the plugin source. Neither starts the APIs.'
        magicDrawBody = 'Opens MagicDraw 17 with metamodel/Biblioteka.mdzip. Menu AdminGen is the plugin. Do not Run from here.'
        openMagicDraw = 'Open MagicDraw'
        eclipseBody = 'Opens MainMenuConfigurator, AdminGenGenerateAction, Book, LoanService, and student_office.py.'
        openEclipse = 'Open Eclipse'
        besserTitle = 'BESSER'
        besserLead = 'Check the models you want. Generate writes the app, then starts Spring Boot and the React UI.'
        library = 'Library    :8080'
        office = 'Student office    :8081'
        events = 'Event ticketing    :8082'
        runBesser = 'Generate'
        openUi = 'Open React UI'
        aboutTitle = 'About'; aboutLead = 'Generator, not a library app.'
        aboutBody = "AdminGen generates Spring Boot, React, and SQL from a model. One hand-written hook per showcase.`n`nEclipse: MagicDraw (UML) and plugin source.`nBESSER: generate the checked models, then start Spring Boot and Vite.`n`nHub (after run.ps1):  http://127.0.0.1:5100/`nLibrary :8080   Student office :8081   Event ticketing :8082"
        idle = 'MagicDraw = model. Eclipse = plugin code. BESSER = generate checked models.'
        needModel = 'Check at least one model.'
        opening = 'Opening...'
        generating = 'Generating {0} ...'
        done = 'Generated {0}. Starting Spring Boot + React...'
        failed = 'Generate failed (exit {0}). Check the PowerShell window.'
        startingUi = 'Starting Spring Boot + React for {0}. Browser opens when ready.'
        uiOpened = 'Opened {0}'
        uiTimeout = 'Still starting {0}. Wait, then Open React UI again.'
        uiNeedGenerate = 'Generate first, or the BESSER output is missing.'
        eclipseOk = 'Eclipse started.'
        magicDrawOk = 'MagicDraw started with Biblioteka.mdzip.'
        magicDrawMissing = 'MagicDraw was not found (C:\MagicDraw1703).'
        magicDrawNoModel = 'Biblioteka.mdzip missing. In MagicDraw: File New Project, then AdminGen Create Demo Biblioteka Model.'
        uiNeedModel = 'Check at least one model, then Open React UI.'
    }
    sr = @{
        lang = 'Jezik  SR'; themeDark = 'Tema  Tamna'; themeLight = 'Tema  Svetla'
        subtitle = 'MagicDraw · Eclipse · BESSER'
        navEclipse = 'Eclipse'; navBesser = 'BESSER'; navAbout = 'O programu'
        eclipseTitle = 'Eclipse'
        eclipseLead = 'MagicDraw je model. Eclipse je izvor plugina. Nijedno ne pali API.'
        magicDrawBody = 'Otvara MagicDraw 17 sa metamodel/Biblioteka.mdzip. Meni AdminGen je plugin. Ovde se nista ne pokrece.'
        openMagicDraw = 'Otvori MagicDraw'
        eclipseBody = 'Otvara MainMenuConfigurator, AdminGenGenerateAction, Book, LoanService i student_office.py.'
        openEclipse = 'Otvori Eclipse'
        besserTitle = 'BESSER'
        besserLead = 'Označi modele. Generate pise aplikaciju, pa pali Spring Boot i React UI.'
        library = 'Biblioteka    :8080'
        office = 'Studentska sluzba    :8081'
        events = 'Dogadjaji    :8082'
        runBesser = 'Generisi'
        openUi = 'Otvori React UI'
        aboutTitle = 'O programu'; aboutLead = 'Generator, ne biblioteka.'
        aboutBody = "AdminGen iz modela pravi Spring Boot, React i SQL. Jedna rucna funkcija po studiji slucaja.`n`nEclipse: MagicDraw (UML) i izvor plugina.`nBESSER: generate oznacenih modela, pa Spring Boot i Vite.`n`nHub (posle run.ps1):  http://127.0.0.1:5100/`nBiblioteka :8080   Sluzba :8081   Dogadjaji :8082"
        idle = 'MagicDraw = model. Eclipse = kod plugina. BESSER = generate oznacenih modela.'
        needModel = 'Oznaci barem jedan model.'
        opening = 'Otvaram...'
        generating = 'Generisanje {0} ...'
        done = 'Generisano {0}. Palim Spring Boot + React...'
        failed = 'Generate pao (exit {0}). Pogledaj PowerShell prozor.'
        startingUi = 'Palim Spring Boot + React za {0}. Browser se otvara kad bude spreman.'
        uiOpened = 'Otvoreno {0}'
        uiTimeout = 'Jos se digne {0}. Sacekaj, pa opet Open React UI.'
        uiNeedGenerate = 'Prvo Generate, ili nema BESSER izlaza.'
        eclipseOk = 'Eclipse je pokrenut.'
        magicDrawOk = 'MagicDraw je otvorio Biblioteka.mdzip.'
        magicDrawMissing = 'MagicDraw nije nadjen (C:\MagicDraw1703).'
        magicDrawNoModel = 'Nema Biblioteka.mdzip. U MagicDraw: File New Project, pa AdminGen Create Demo Biblioteka Model.'
        uiNeedModel = 'Oznaci barem jedan model, pa Otvori React UI.'
    }
}

function L([string]$Key) { return $T[$script:Locale][$Key] }

function Find-Warp {
    $p = "$env:LOCALAPPDATA\Programs\Warp\Warp.exe"
    if (Test-Path $p) { return $p }
    return $null
}

function Write-DesktopShortcut {
    $desktop = [Environment]::GetFolderPath('Desktop')
    $wsh = New-Object -ComObject WScript.Shell
    $sc = $wsh.CreateShortcut((Join-Path $desktop 'AdminGen.lnk'))
    $sc.TargetPath = Join-Path $LauncherDir 'AdminGen.bat'
    $sc.WorkingDirectory = $Root
    $sc.Description = 'AdminGen'
    $ico = Join-Path $LauncherDir 'AdminGen-app.ico'
    if (-not (Test-Path $ico)) { $ico = Join-Path $LauncherDir 'AdminGen.ico' }
    if (Test-Path $ico) { $sc.IconLocation = "$ico,0" }
    $sc.Save()
}

function Write-WarpLaunch([string[]]$Slugs) {
    $rootUnix = $Root.Replace('\', '/')
    $gen = (Join-Path $WarpDir 'generate-besser.ps1').Replace('\', '/')
    $slugArgs = $Slugs -join ' '
    $yaml = @"
---
name: AdminGen
windows:
  - tabs:
      - title: BESSER
        layout:
          cwd: $rootUnix/besser
          commands:
            - exec: powershell -NoProfile -ExecutionPolicy Bypass -File "$gen" $slugArgs
"@
    foreach ($d in @(
        (Join-Path $env:APPDATA 'warp\Warp\data\launch_configurations')
        (Join-Path $env:USERPROFILE '.warp\launch_configurations')
    )) {
        New-Item -ItemType Directory -Force -Path $d | Out-Null
        Set-Content (Join-Path $d 'admingen.yaml') $yaml -Encoding UTF8
    }
}

function Get-CheckedSlugs {
    $slugs = @()
    if ($script:ChkLibrary.IsChecked) { $slugs += 'library' }
    if ($script:ChkOffice.IsChecked) { $slugs += 'student-office' }
    if ($script:ChkEvents.IsChecked) { $slugs += 'event-ticketing' }
    return $slugs
}

function Set-BusyUi([bool]$On) {
    $script:Busy = $On
    $script:MagicDrawBtn.IsEnabled = -not $On
    $script:EclipseBtn.IsEnabled = -not $On
    $script:BesserBtn.IsEnabled = -not $On
    $script:UiBtn.IsEnabled = -not $On
    $script:ChkLibrary.IsEnabled = -not $On
    $script:ChkOffice.IsEnabled = -not $On
    $script:ChkEvents.IsEnabled = -not $On
}

function Tick-Generate {
    if (-not $script:GenProc) { return }
    try { if (-not $script:GenProc.HasExited) { return } } catch { return }
    $code = $script:GenProc.ExitCode
    $slugs = @($script:GenSlugs)
    $script:GenProc = $null
    Set-BusyUi $false
    if ($code -eq 0) {
        $bits = foreach ($s in $slugs) { ':' + $Ports[$s] }
        $script:StatusText.Text = (L 'done') -f ($bits -join '  ')
        $script:StatusText.Foreground = New-Object Windows.Media.SolidColorBrush ([Windows.Media.Color]::FromRgb(0x3D, 0xBA, 0x9A))
        Start-BesserRuntime $slugs
    } else {
        $script:StatusText.Text = (L 'failed') -f $code
        $script:StatusText.Foreground = New-Object Windows.Media.SolidColorBrush ([Windows.Media.Color]::FromRgb(0xF0, 0xA0, 0xA0))
    }
}

function Open-Eclipse {
    Start-Process -FilePath (Join-Path $LauncherDir 'open-eclipse.bat') -WorkingDirectory $LauncherDir
    $script:StatusText.Text = L 'eclipseOk'
}

function Open-MagicDraw {
    $md = @(
        'C:\MagicDraw1703\bin\mduml.exe'
        'C:\MagicDraw UML\bin\mduml.exe'
    ) | Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $md) {
        $script:StatusText.Text = L 'magicDrawMissing'
        return
    }
    $model = Join-Path $Root 'metamodel\Biblioteka.mdzip'
    if (-not (Test-Path $model)) {
        Start-Process -FilePath $md
        $script:StatusText.Text = L 'magicDrawNoModel'
        return
    }
    Start-Process -FilePath $md -ArgumentList @("`"$model`"")
    $script:StatusText.Text = L 'magicDrawOk'
}

function Test-Listen([int]$Port) {
    return [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

function Start-BesserRuntime([string[]]$Slugs) {
    foreach ($slug in $Slugs) {
        $pom = Join-Path $Root "generated-besser\$slug\backend\pom.xml"
        if (-not (Test-Path $pom)) {
            $script:StatusText.Text = L 'uiNeedGenerate'
            return
        }
    }
    $runner = Join-Path $Root 'run-besser.ps1'
    $argList = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', "`"$runner`"") + $Slugs
    Start-Process -FilePath 'powershell.exe' -WorkingDirectory $Root -WindowStyle Minimized -ArgumentList $argList
    $script:PendingUi = $true
    $script:UiSlugs = @($Slugs)
    $script:UiUntil = (Get-Date).AddSeconds(120)
    $script:UiOpenedFor = ''
    $script:StatusText.Text = (L 'startingUi') -f ($Slugs -join ', ')
}

function Open-GeneratedUi {
    $slugs = Get-CheckedSlugs
    if ($slugs.Count -lt 1) {
        $script:StatusText.Text = L 'uiNeedModel'
        return
    }
    $ready = @()
    foreach ($s in $slugs) {
        if (Test-Listen $VitePorts[$s]) { $ready += $s }
    }
    if ($ready.Count -eq $slugs.Count) {
        foreach ($s in $slugs) {
            Start-Process ('http://127.0.0.1:{0}/' -f $VitePorts[$s])
        }
        $script:StatusText.Text = (L 'uiOpened') -f (($slugs | ForEach-Object { ':{0}' -f $VitePorts[$_] }) -join '  ')
        return
    }
    Start-BesserRuntime $slugs
}

function Tick-UiReady {
    if (-not $script:PendingUi) { return }
    $slugs = @($script:UiSlugs)
    $up = @()
    foreach ($s in $slugs) {
        if (Test-Listen $VitePorts[$s]) { $up += $s }
    }
    if ($up.Count -eq $slugs.Count) {
        $key = ($slugs -join ',')
        if ($script:UiOpenedFor -ne $key) {
            foreach ($s in $slugs) {
                Start-Process ('http://127.0.0.1:{0}/' -f $VitePorts[$s])
            }
            $script:UiOpenedFor = $key
        }
        $script:PendingUi = $false
        $script:StatusText.Text = (L 'uiOpened') -f (($slugs | ForEach-Object { ':{0}' -f $VitePorts[$_] }) -join '  ')
        $script:StatusText.Foreground = New-Object Windows.Media.SolidColorBrush ([Windows.Media.Color]::FromRgb(0x3D, 0xBA, 0x9A))
        return
    }
    if ($script:UiUntil -and ((Get-Date) -gt $script:UiUntil)) {
        $script:PendingUi = $false
        $script:StatusText.Text = (L 'uiTimeout') -f ($slugs -join ', ')
    }
}

function Start-Besser([string[]]$Slugs) {
    if ($script:Busy) { return }
    Set-BusyUi $true
    $script:StatusText.Text = (L 'generating') -f ($Slugs -join ', ')
    $script:GenSlugs = $Slugs
    $warp = Find-Warp
    if ($warp) {
        Write-WarpLaunch $Slugs
        Start-Process -FilePath $warp
        Start-Sleep -Milliseconds 300
        Start-Process 'warp://launch/admingen'
    }
    $scriptFile = Join-Path $WarpDir 'generate-besser.ps1'
    $argList = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', "`"$scriptFile`"") + $Slugs
    $script:GenProc = Start-Process -FilePath 'powershell.exe' -WorkingDirectory $BesserDir `
        -ArgumentList $argList -PassThru
}

function HexBrush([string]$Hex) {
    return [Windows.Media.BrushConverter]::new().ConvertFromString($Hex)
}

function Show-Page([string]$Name) {
    $script:Page = $Name
    $script:PageEclipse.Visibility = 'Collapsed'
    $script:PageBesser.Visibility = 'Collapsed'
    $script:PageAbout.Visibility = 'Collapsed'
    switch ($Name) {
        'eclipse' { $script:PageEclipse.Visibility = 'Visible' }
        'besser'  { $script:PageBesser.Visibility = 'Visible' }
        'about'   { $script:PageAbout.Visibility = 'Visible' }
    }
    $on = HexBrush '#1A3330'
    $off = [Windows.Media.Brushes]::Transparent
    $script:NavEclipse.Background = $(if ($Name -eq 'eclipse') { $on } else { $off })
    $script:NavBesser.Background = $(if ($Name -eq 'besser') { $on } else { $off })
    $script:NavAbout.Background = $(if ($Name -eq 'about') { $on } else { $off })
}

function Apply-Lang {
    $script:LangBtn.Content = L 'lang'
    $script:ThemeBtn.Content = if ($script:Theme -eq 'dark') { L 'themeDark' } else { L 'themeLight' }
    $script:Subtitle.Text = L 'subtitle'
    $script:NavEclipseText.Text = L 'navEclipse'
    $script:NavBesserText.Text = L 'navBesser'
    $script:NavAboutText.Text = L 'navAbout'
    $script:EclipseTitle.Text = L 'eclipseTitle'
    $script:EclipseLead.Text = L 'eclipseLead'
    $script:MagicDrawBody.Text = L 'magicDrawBody'
    $script:MagicDrawBtn.Content = L 'openMagicDraw'
    $script:EclipseBody.Text = L 'eclipseBody'
    $script:EclipseBtn.Content = L 'openEclipse'
    $script:BesserTitle.Text = L 'besserTitle'
    $script:BesserLead.Text = L 'besserLead'
    $script:ChkLibrary.Content = L 'library'
    $script:ChkOffice.Content = L 'office'
    $script:ChkEvents.Content = L 'events'
    $script:BesserBtn.Content = L 'runBesser'
    $script:UiBtn.Content = L 'openUi'
    $script:AboutTitle.Text = L 'aboutTitle'
    $script:AboutLead.Text = L 'aboutLead'
    $script:AboutBody.Text = L 'aboutBody'
    if (-not $script:Busy) {
        $script:StatusText.Text = L 'idle'
        $script:StatusText.Foreground = HexBrush $(if ($script:Theme -eq 'dark') { '#9AA79E' } else { '#6B6458' })
    }
}

function Apply-Theme {
    if ($script:Theme -eq 'dark') {
        $bg = '#121614'; $fg = '#E8EFE9'; $muted = '#9AA79E'
        $bar = '#0B1613'; $side = '#12201C'; $panel = '#1B211E'; $line = '#2C3833'
    } else {
        $bg = '#F4EFE6'; $fg = '#1C1914'; $muted = '#6B6458'
        $bar = '#0F2A24'; $side = '#17352E'; $panel = '#FFFDF8'; $line = '#DDD4C4'
    }
    $win.Background = HexBrush $bg
    $win.Foreground = HexBrush $fg
    $script:MainArea.Background = HexBrush $bg
    $script:TopBar.Background = HexBrush $bar
    $script:SideBar.Background = HexBrush $side
    $script:EclipseCard.Background = HexBrush $panel
    $script:EclipseCard.BorderBrush = HexBrush $line
    $script:MagicDrawCard.Background = HexBrush $panel
    $script:MagicDrawCard.BorderBrush = HexBrush $line
    $script:AboutCard.Background = HexBrush $panel
    $script:AboutCard.BorderBrush = HexBrush $line
    $script:EclipseTitle.Foreground = HexBrush $fg
    $script:EclipseBody.Foreground = HexBrush $fg
    $script:MagicDrawBody.Foreground = HexBrush $fg
    $script:BesserTitle.Foreground = HexBrush $fg
    $script:AboutTitle.Foreground = HexBrush $fg
    $script:AboutBody.Foreground = HexBrush $fg
    $script:EclipseLead.Foreground = HexBrush $muted
    $script:BesserLead.Foreground = HexBrush $muted
    $script:AboutLead.Foreground = HexBrush $muted
    $script:StatusText.Foreground = HexBrush $muted
    $script:ChkLibrary.Foreground = HexBrush $fg
    $script:ChkOffice.Foreground = HexBrush $fg
    $script:ChkEvents.Foreground = HexBrush $fg
}

Write-DesktopShortcut

$xamlPath = Join-Path $LauncherDir 'AdminGen.xaml'
$xaml = [IO.File]::ReadAllText($xamlPath)
$win = [Windows.Markup.XamlReader]::Parse($xaml)
$iconPng = Join-Path $LauncherDir 'AdminGen-icon.png'
if (Test-Path $iconPng) {
    $bi = New-Object Windows.Media.Imaging.BitmapImage
    $bi.BeginInit()
    $bi.CacheOption = [Windows.Media.Imaging.BitmapCacheOption]::OnLoad
    $bi.UriSource = [Uri]::new($iconPng)
    $bi.EndInit()
    $bi.Freeze()
    $win.Icon = $bi
}
foreach ($n in @(
    'TopBar','SideBar','MainArea','TopLogo','SideLogo','LangBtn','ThemeBtn','Subtitle',
    'NavEclipse','NavBesser','NavAbout','NavEclipseText','NavBesserText','NavAboutText',
    'PageEclipse','PageBesser','PageAbout','StatusText',
    'EclipseTitle','EclipseLead','EclipseBody','EclipseBtn','EclipseCard',
    'MagicDrawBody','MagicDrawBtn','MagicDrawCard',
    'BesserTitle','BesserLead','ChkLibrary','ChkOffice','ChkEvents','BesserBtn','UiBtn',
    'AboutTitle','AboutLead','AboutBody','AboutCard'
)) {
    $ctrl = $win.FindName($n)
    if (-not $ctrl) { throw "AdminGen.xaml is missing x:Name=$n" }
    Set-Variable -Name $n -Value $ctrl -Scope Script
}
if ($win.Icon) {
    $script:TopLogo.Source = $win.Icon
    $script:SideLogo.Source = $win.Icon
}

$script:LangBtn.Add_Click({
    $script:Locale = $(if ($script:Locale -eq 'en') { 'sr' } else { 'en' })
    Apply-Lang
})
$script:ThemeBtn.Add_Click({
    $script:Theme = $(if ($script:Theme -eq 'dark') { 'light' } else { 'dark' })
    Apply-Theme
    Apply-Lang
})
$script:NavEclipse.Add_Click({ Show-Page 'eclipse' })
$script:NavBesser.Add_Click({ Show-Page 'besser' })
$script:NavAbout.Add_Click({ Show-Page 'about' })
$script:EclipseBtn.Add_Click({
    $script:StatusText.Text = L 'opening'
    Open-Eclipse
})
$script:MagicDrawBtn.Add_Click({
    $script:StatusText.Text = L 'opening'
    Open-MagicDraw
})
$script:BesserBtn.Add_Click({
    $slugs = Get-CheckedSlugs
    if ($slugs.Count -lt 1) {
        $script:StatusText.Text = L 'needModel'
        return
    }
    Start-Besser $slugs
})
$script:UiBtn.Add_Click({ Open-GeneratedUi })

$timer = New-Object Windows.Threading.DispatcherTimer
$timer.Interval = [TimeSpan]::FromMilliseconds(400)
$timer.Add_Tick({ Tick-Generate; Tick-UiReady })
$timer.Start()

Apply-Theme
Apply-Lang
Show-Page 'eclipse'
[void]$win.ShowDialog()
