# Runs discovery-server, config-server, api-gateway, the 7 services + frontend in the background and monitors them in one window. Call via dev.bat:
#   dev                  start whatever is not running, then open the dashboard
#   dev order product    start only the named apps plus discovery + config ("frontend" for the web app)
#   dev status           print the status once
#   dev stop             stop the apps started by dev
# Each app logs to logs\<name>.log
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Names)

$root = $PSScriptRoot
$logs = Join-Path $root 'logs'
$apps = [ordered]@{ discovery = 8761; config = 8888; gateway = 8080; product = 8081; order = 8082; customer = 8083; inventory = 8084
                    payment = 8085; promotion = 8086; return = 8087; frontend = 5173 }
$dirs = @{ discovery = 'discovery-server'; config = 'config-server'; gateway = 'api-gateway' }   # the others are <name>service
$appNames = @($apps.Keys)   # not $names: PowerShell variables are case-insensitive, it would overwrite the $Names parameter
$infra = [ordered]@{ MariaDB = 3306; PostgreSQL = 5432; RabbitMQ = 5672 }
[Console]::OutputEncoding = [Text.Encoding]::UTF8

$E = [char]27
$ansi = "$E\[[0-9;?]*[A-Za-z]"
$green = '38;5;114'; $yellow = '38;5;221'; $red = '38;5;203'; $dim = '38;5;242'
$soft = '38;5;248'; $text = '38;5;253'; $accent = '38;5;117'
$bar = '48;5;236'; $selBg = '48;5;237'
$states = @{
    UP       = @{ dot = '●'; label = 'Running';    color = $green }
    STARTING = @{ dot = '◐'; label = 'Starting';   color = $yellow }
    FAILED   = @{ dot = '●'; label = 'Failed';     color = $red }
    OFF      = @{ dot = '○'; label = 'Stopped';    color = $dim }
}

# Resets only the foreground (22;39) so a row's background color survives
function C([string]$code, [string]$s) { "$E[$($code)m$s$E[22;39m" }
function Vis([string]$s) { ($s -replace "$E\[[0-9;]*m", '').Length }
function Pad([string]$s, [int]$n) { $s + (' ' * [Math]::Max(0, $n - (Vis $s))) }
function Cut([string]$s, [int]$n) { if ($n -le 1) { '' } elseif ($s.Length -le $n) { $s } else { $s.Substring(0, $n - 1) + '…' } }

# netstat takes ~50ms; Get-NetTCPConnection takes 0.4-1s per call and made the dashboard stutter
function Get-Listening {
    $h = @{}
    foreach ($l in (netstat -ano -p TCP) + (netstat -ano -p TCPv6)) {
        if ($l -match '^\s*TCP\s+\S+:(\d+)\s+\S+\s+LISTENING\s+(\d+)') { $h[[int]$Matches[1]] = [int]$Matches[2] }
    }
    $h
}

# Which watched ports are open, without PIDs: ~2ms vs ~110ms for netstat. Used to skip netstat when nothing changed.
function Get-PortSignature {
    $open = @{}
    foreach ($e in [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()) { $open[$e.Port] = 1 }
    (@($apps.Values) + @($infra.Values) | Where-Object { $open.ContainsKey($_) }) -join ','
}

# Background processes started by dev, recognized by their redirect into logs\<name>.log
function Get-Ours {
    $h = @{}
    Get-CimInstance Win32_Process -Filter "Name='cmd.exe'" | ForEach-Object {
        foreach ($n in $appNames) { if ($_.CommandLine -like "*$logs\$n.log*") { $h[$n] = $_ } }
    }
    $h
}

# Re-checks known dev processes by PID (~1ms each) instead of a full CIM query (~200ms).
# StartTime must match so a reused PID is not mistaken for ours.
function Confirm-Ours($ours) {
    $h = @{}
    foreach ($n in @($ours.Keys)) {
        $p = Get-Process -Id $ours[$n].ProcessId -ErrorAction SilentlyContinue
        if ($p -and [Math]::Abs(($p.StartTime - $ours[$n].CreationDate).TotalSeconds) -lt 1) { $h[$n] = $ours[$n] }
    }
    $h
}

function Start-App($name) {
    New-Item -ItemType Directory -Force $logs | Out-Null
    if ($name -eq 'frontend') {
        $dir = Join-Path $root 'frontend'
        $cmd = if (Test-Path "$dir\node_modules") { 'npm run dev' } else { 'npm install && npm run dev' }
    } else {
        $dir = Join-Path $root "backend\$(if ($dirs[$name]) { $dirs[$name] } else { "${name}service" })"
        # Explicit .\mvnw.cmd: with NoDefaultCurrentDirectoryInExePath set, cmd does not look in the current folder
        $cmd = '.\mvnw.cmd spring-boot:run'
    }
    Start-Process cmd.exe -ArgumentList "/c $cmd > `"$logs\$name.log`" 2>&1" -WorkingDirectory $dir -WindowStyle Hidden | Out-Null
}

# Services read their config from config-server at startup and exit if it is not up yet
function Wait-Core {
    for ($i = 0; ; $i++) {   # no time limit: the first run may still be downloading Maven dependencies
        $open = (Get-PortSignature) -split ','
        $missing = @('discovery', 'config' | Where-Object { $open -notcontains "$($apps[$_])" })
        if (-not $missing.Count) { return }
        if ($i -eq 0) { Write-Host "Waiting for $($missing -join ' + ')..." }
        $ours = Get-Ours
        if ($missing | Where-Object { -not $ours.ContainsKey($_) }) { return }   # it died: go on, the dashboard shows why
        Start-Sleep -Milliseconds 500
    }
}

function Stop-Tree($procId) { cmd /c "taskkill /pid $procId /t /f >nul 2>&1" }   # /t: also kills the java/node children

function Stop-Ours {
    $ours = Get-Ours
    foreach ($n in $ours.Keys) { Stop-Tree $ours[$n].ProcessId; Write-Host "[-] Stopped $n" }
    if (-not $ours.Count) { Write-Host 'No apps started by dev are running.' }
    Start-Sleep 1
    $listen = Get-Listening
    foreach ($n in $appNames) {
        if ($listen.ContainsKey($apps[$n])) { Write-Host "[=] $n is still running on port $($apps[$n]) (not started by dev, e.g. from the IDE)" }
    }
}

function Format-Age($t) {
    if (-not $t) { return '' }
    $s = (Get-Date) - $t
    if ($s.TotalHours -ge 1) { '{0}h {1:00}m' -f [int][Math]::Floor($s.TotalHours), $s.Minutes } else { '{0}m {1:00}s' -f $s.Minutes, $s.Seconds }
}

# up holds the start time; the table formats it on every draw so uptime ticks without a refresh
# started: apps this session launched, to tell Failed (launched, then died) from Stopped
function Get-AppInfo($started, $ours = (Get-Ours), $listen = (Get-Listening)) {
    $list = foreach ($n in $appNames) {
        $a = [pscustomobject]@{ name = $n; port = $apps[$n]; state = 'OFF'; up = ''; ram = ''; ours = $ours.ContainsKey($n); headline = '' }
        if ($listen.ContainsKey($a.port)) {
            $a.state = 'UP'
            try {
                $p = Get-Process -Id $listen[$a.port] -ErrorAction Stop
                $a.up = $p.StartTime
                $a.ram = '{0} MB' -f [int]($p.WorkingSet64 / 1MB)
            } catch { }
        } elseif ($a.ours) {
            $a.state = 'STARTING'
            $a.up = $ours[$n].CreationDate
        } elseif ($started -contains $n) {
            $a.state = 'FAILED'
        }
        $a.headline = Get-Headline $a
        $a
    }
    @{ apps = @($list); listen = $listen }
}

function Read-Tail($name, $count) {
    $f = "$logs\$name.log"
    if (-not (Test-Path $f)) { return @() }
    @(Get-Content $f -Tail $count -Encoding UTF8 -ErrorAction SilentlyContinue | ForEach-Object { Clean $_ } | Where-Object { $_.Trim() })
}

# A tab renders up to 8 columns but counts as 1 char => the line overflows, wraps and scrolls the frame
function Clean([string]$l) { (($l -replace $ansi, '') -replace "`t", '    ') -replace '[\x00-\x1F\x7F]', '' }

function Get-Message([string]$l) { if ($l -match '\s:\s(.+)$') { $Matches[1].Trim() } else { $l.Trim() } }

# One line that sums up the app. Failed apps: prefer the line after "Description:" (Spring's explanation of the cause)
function Get-Headline($a) {
    if ($a.state -eq 'OFF' -and -not $a.ours) { return '' }
    $tail = Read-Tail $a.name 80
    if (-not $tail.Count) { return '' }
    if ($a.state -eq 'FAILED') {
        for ($i = $tail.Count - 2; $i -ge 0; $i--) { if ($tail[$i].Trim() -eq 'Description:') { return $tail[$i + 1].Trim() } }
        $err = $tail | Where-Object { $_ -match '\sERROR\s|^\[ERROR\]' } | Select-Object -Last 1
        if ($err) { return Get-Message $err }
    }
    Get-Message $tail[-1]
}

# Spring log line "2026-..T10:54:03.420+07:00 ERROR 123 --- [..] [..] logger : message" -> "10:54:03  ERROR  message"
function Format-LogLine([string]$l, [int]$w) {
    if ($l -match '^\S*T(\d\d:\d\d:\d\d)\S*\s+(ERROR|WARN|INFO|DEBUG|TRACE)\s+\d+\s+---\s+.*?\s:\s(.*)$') {
        $lv = $Matches[2]
        $col = switch ($lv) { 'ERROR' { $red } 'WARN' { $yellow } default { $dim } }
        $msg = switch ($lv) { 'ERROR' { $red } 'WARN' { $yellow } default { $soft } }
        return (C $dim $Matches[1]) + '  ' + (C $col $lv.PadRight(5)) + '  ' + (C $msg (Cut $Matches[3] ($w - 17)))
    }
    $col = if ($l -match '^\[ERROR\]|Exception|^Caused by|^\s*Description:|^\s*Action:') { $red } else { $dim }
    C $col (Cut $l $w)
}

function Get-Width { try { [Math]::Max(80, [Console]::WindowWidth) - 1 } catch { 119 } }

function Get-HeaderLine($info, $w) {
    $counts = foreach ($s in 'UP', 'STARTING', 'FAILED', 'OFF') {
        $count = @($info.apps | Where-Object { $_.state -eq $s }).Count
        if ($count) { C $states[$s].color "$($states[$s].dot) $count" }
    }
    $infraText = ($infra.Keys | ForEach-Object {
        if ($info.listen.ContainsKey($infra[$_])) { (C $green '●') + ' ' + (C $soft $_) } else { (C $red '○') + ' ' + (C $red "$_ down") }
    }) -join '  '
    $head = ' ' + (C "1;$accent" 'Phcanh') + (C $dim ' dev') + '    ' + ($counts -join '  ') + '    ' + (C $dim 'Infra ') + $infraText
    $clock = (C $dim (Get-Date -Format HH:mm:ss)) + ' '
    "$E[$($bar)m" + (Pad $head ($w - (Vis $clock))) + $clock
}

function Get-TableLines($info, $w, $sel) {
    (C $dim ('  ' + (Pad 'APP' 12) + (Pad 'PORT' 7) + (Pad 'STATUS' 13) + (Pad 'UPTIME' 9) + (Pad 'RAM' 9) + 'LOG'))
    for ($i = 0; $i -lt $info.apps.Count; $i++) {
        $a = $info.apps[$i]
        $si = $states[$a.state]
        $name = if ($a.state -eq 'OFF') { C $dim $a.name } else { C $text $a.name }
        $logCol = switch ($a.state) { 'FAILED' { $red } 'STARTING' { $yellow } default { $dim } }
        $marker = if ($i -eq $sel) { C $accent '▌ ' } else { '  ' }
        $s = $marker + (Pad $name 12) + (Pad (C $dim "$($a.port)") 7) + (Pad (C $si.color "$($si.dot) $($si.label)") 13) +
             (Pad (C $dim $(if ($a.up) { Format-Age $a.up } else { '—' })) 9) + (Pad (C $dim $(if ($a.ram) { $a.ram } else { '—' })) 9) +
             (C $logCol (Cut $a.headline ($w - 52)))
        if ($i -eq $sel) { "$E[$($selBg)m" + (Pad $s $w) } else { $s }
    }
}

function Draw($info, $sel, $flash) {
    $w = Get-Width
    $h = 30
    try { $h = [Math]::Max(22, [Console]::WindowHeight) } catch { }
    $out = New-Object System.Collections.Generic.List[string]
    $out.Add((Get-HeaderLine $info $w))
    $out.Add('')
    foreach ($l in (Get-TableLines $info $w $sel)) { $out.Add($l) }
    $out.Add('')
    $a = $info.apps[$sel]
    $title = (C $soft ' Log · ') + (C "1;$text" $a.name) + ' '
    $path = ' ' + (C $dim "logs\$($a.name).log") + ' '
    $out.Add((C $dim '──') + $title + (C $dim ('─' * [Math]::Max(0, $w - 4 - (Vis $title) - (Vis $path)))) + $path + (C $dim '──'))
    $paneH = [Math]::Max(3, $h - 1 - $out.Count - 2)   # leave the last 2 lines for message + keys; -1 so the screen never scrolls
    # The pane only changes with new data or a new selection; the per-second clock tick reuses it
    $paneKey = "$sel|$w|$paneH"
    if ($paneKey -ne $script:paneKey -or -not [object]::ReferenceEquals($info, $script:paneInfo)) {
        $lines = if ($a.state -eq 'OFF' -and -not $a.ours -and -not (Test-Path "$logs\$($a.name).log")) { @() } else { Read-Tail $a.name ($paneH * 3) | Select-Object -Last $paneH }
        $script:pane = if (-not @($lines).Count) { , ('  ' + (C $dim '(no log yet - press R to start this app)')) } else { @($lines | ForEach-Object { '  ' + (Format-LogLine $_ ($w - 2)) }) }
        $script:paneKey = $paneKey; $script:paneInfo = $info
    }
    foreach ($l in $script:pane) { $out.Add($l) }
    while ($out.Count -lt $h - 3) { $out.Add('') }
    $out.Add($(if ($flash) { ' ' + $flash } else { '' }))
    $key = { param($k, $label) (C '1;38;5;16;48;5;117' " $k ") + "$E[$($bar)m" + (C $soft " $label  ") }
    $keys = (& $key '↑↓' 'select'), (& $key 'Enter' 'full log'), (& $key 'R' 'restart'), (& $key 'S' 'stop'), (& $key 'Q' 'stop all & quit'), (& $key 'X' 'quit, keep running')
    $out.Add("$E[$($bar)m" + ($keys -join ''))
    $sb = New-Object Text.StringBuilder
    [void]$sb.Append("$E[H")
    for ($i = 0; $i -lt $out.Count; $i++) {
        [void]$sb.Append((Pad $out[$i] $w) + "$E[0m")
        if ($i -lt $out.Count - 1) { [void]$sb.Append("`n") }
    }
    [void]$sb.Append("$E[J")
    [Console]::Out.Write($sb.ToString())
}

function Show-Log($name) {
    $w = Get-Width
    Clear-Host
    $f = "$logs\$name.log"
    [Console]::Out.WriteLine("$E[$($bar)m" + (Pad ((C "1;$text" " $name ") + (C $dim "$f   ") + (C $soft 'press any key to go back')) $w) + "$E[0m")
    if (-not (Test-Path $f)) { Write-Host '(no log yet)'; [Console]::ReadKey($true) | Out-Null; Clear-Host; return }
    Get-Content $f -Tail 200 -Encoding UTF8 | ForEach-Object { [Console]::Out.WriteLine((Format-LogLine (Clean $_) $w) + "$E[0m") }
    $sr = New-Object IO.StreamReader((New-Object IO.FileStream($f, 'Open', 'Read', 'ReadWrite')), [Text.Encoding]::UTF8)
    try {
        [void]$sr.BaseStream.Seek(0, 'End')
        while (-not [Console]::KeyAvailable) {
            while ($null -ne ($line = $sr.ReadLine())) { [Console]::Out.WriteLine((Format-LogLine (Clean $line) $w) + "$E[0m") }
            Start-Sleep -Milliseconds 300
        }
    } finally { $sr.Close() }
    [Console]::ReadKey($true) | Out-Null
    Clear-Host
}

$first = if ($Names) { $Names[0].ToLower() } else { '' }
if ($first -in 'help', '/?', '-h') { Get-Content $PSCommandPath -TotalCount 6 -Encoding UTF8 | ForEach-Object { $_.TrimStart('# ') }; return }
if ($first -eq 'stop') { Stop-Ours; return }
if ($first -eq 'status') {
    $info = Get-AppInfo @()
    $w = Get-Width
    [Console]::Out.WriteLine((Pad (Get-HeaderLine $info $w) $w) + "$E[0m")
    foreach ($l in (Get-TableLines $info $w -1)) { [Console]::Out.WriteLine($l + "$E[0m") }
    return
}

$targets = if ($Names) { @($Names | ForEach-Object { $_.ToLower() }) } else { $appNames }
foreach ($t in $targets) {
    if (-not $apps.Contains($t)) { Write-Host "[?] Unknown app '$t'. Choose from: $($appNames -join ' ')"; return }
}
if ($targets | Where-Object { $_ -notin 'discovery', 'config', 'frontend' }) {
    $targets = @('discovery', 'config') + @($targets | Where-Object { $_ -notin 'discovery', 'config' })
}
# The dashboard needs a real keyboard + window; check before starting apps so none are left orphaned in the background
try { [void][Console]::KeyAvailable; [void][Console]::WindowWidth } catch {
    Write-Host 'The dashboard needs an interactive terminal window. From scripts, use: dev status / dev stop'
    exit 1
}
$listen = Get-Listening
$ours = Get-Ours
# Fresh logs each run: drop logs of apps not running under dev (running ones still write to theirs)
foreach ($n in $appNames) { if (-not $ours.ContainsKey($n)) { Remove-Item "$logs\$n.log" -ErrorAction SilentlyContinue } }
$started = New-Object System.Collections.ArrayList
$waited = $false
foreach ($t in $targets) {
    if (-not $waited -and $t -notin 'discovery', 'config', 'frontend') { Wait-Core; $waited = $true }
    if (-not $listen.ContainsKey($apps[$t]) -and -not $ours.ContainsKey($t)) { Start-App $t; [void]$started.Add($t) }
}
$browserPending = $started -contains 'frontend'
$sel = 0
$flash = ''; $flashUntil = Get-Date
$size = ''

# Data refresh (~200ms: netstat, CIM, log tails) runs in a background runspace so keys never wait on it
$sync = [hashtable]::Synchronized(@{ info = (Get-AppInfo $started); started = @($started); kick = $false; stop = $false })
$rs = [runspacefactory]::CreateRunspace(); $rs.Open()
foreach ($v in 'apps', 'appNames', 'infra', 'logs', 'ansi', 'sync') { $rs.SessionStateProxy.SetVariable($v, (Get-Variable $v -ValueOnly)) }
$fns = 'Get-Listening', 'Get-PortSignature', 'Get-Ours', 'Confirm-Ours', 'Get-AppInfo', 'Get-Headline', 'Read-Tail', 'Clean', 'Get-Message' |
    ForEach-Object { "function $_ {`n$((Get-Item function:$_).Definition)`n}" }
$bg = [powershell]::Create(); $bg.Runspace = $rs
[void]$bg.AddScript(($fns -join "`n") + @'

$ours = $null; $listen = $null; $sig = ''; $round = 0
while (-not $sync.stop) {
    for ($i = 0; $i -lt 40 -and -not $sync.kick -and -not $sync.stop; $i++) { Start-Sleep -Milliseconds 50 }
    # Full scan after R/S and every ~30s (catches apps started by another dev window); otherwise only re-check known PIDs
    # shortcut: a port whose owner restarts within one 2s tick keeps the old PID (uptime/RAM) until the next full scan
    $full = $sync.kick -or -not $ours -or (++$round % 15 -eq 0)
    $sync.kick = $false
    try {
        $ours = if ($full) { Get-Ours } else { Confirm-Ours $ours }
        $now = Get-PortSignature
        if ($full -or $now -ne $sig) { $listen = Get-Listening; $sig = $now }
        $sync.info = Get-AppInfo $sync.started $ours $listen
    } catch { }
}
'@)
[void]$bg.BeginInvoke()

[Console]::CursorVisible = $false
$quit = ''
$shown = $null; $lastSec = -1; $dirty = $true
try {
    while (-not $quit) {
        $now = "$([Console]::WindowWidth)x$([Console]::WindowHeight)"
        if ($now -ne $size) { Clear-Host; $size = $now; $dirty = $true }   # window resized: clear everything so no stale text remains
        $info = $sync.info
        if (-not [object]::ReferenceEquals($info, $shown)) {
            $shown = $info; $dirty = $true
            # Open the browser once, when the frontend is up and nothing is still starting
            if ($browserPending -and ($info.apps | Where-Object { $_.name -eq 'frontend' }).state -eq 'UP' -and -not ($info.apps | Where-Object { $_.state -eq 'STARTING' })) {
                Start-Process 'http://localhost:5173'
                $browserPending = $false
            }
        }
        $sec = (Get-Date).Second
        if ($sec -ne $lastSec) {   # clock + uptime tick
            $lastSec = $sec; $dirty = $true
            if ((Get-Date) -gt $flashUntil) { $flash = '' }
        }
        if ($dirty) { Draw $info $sel $flash; $dirty = $false }
        if (-not [Console]::KeyAvailable) { Start-Sleep -Milliseconds 40; continue }
        # Handle every queued key, then draw once, so holding an arrow key never lags behind
        while ([Console]::KeyAvailable -and -not $quit) {
            $dirty = $true
            $k = [Console]::ReadKey($true)
            $n = $appNames[$sel]
            $ch = "$($k.KeyChar)".ToLower()
            if ($k.Key -eq 'UpArrow') { $sel = ($sel + $appNames.Count - 1) % $appNames.Count }
            elseif ($k.Key -eq 'DownArrow') { $sel = ($sel + 1) % $appNames.Count }
            elseif ($ch -match '^[0-9]$') { $sel = ([int]$ch + 9) % 10 }   # 0 = 10th app
            elseif ($k.Key -eq 'Enter') { Show-Log $n; $size = '' }
            elseif ($ch -eq 'r' -or $ch -eq 's') {
                $mine = Get-Ours
                if (-not $mine.ContainsKey($n) -and (Get-Listening).ContainsKey($apps[$n])) {
                    $flash = C $yellow "$n is running outside dev (e.g. IntelliJ), stop it there"
                } else {
                    if ($mine.ContainsKey($n)) { Stop-Tree $mine[$n].ProcessId; Start-Sleep -Milliseconds 800 }   # wait for the log file to be released
                    if ($ch -eq 'r') {
                        Start-App $n
                        if ($started -notcontains $n) { [void]$started.Add($n) }
                        $flash = C $green "Restarting $n…"
                    } else {
                        $started.Remove($n)
                        $flash = C $soft "Stopped $n"
                    }
                    $sync.started = @($started)
                }
                $flashUntil = (Get-Date).AddSeconds(4)
                $sync.kick = $true
            }
            elseif ($ch -eq 'q' -or $ch -eq 'x') { $quit = $ch }
        }
    }
} finally {
    $sync.stop = $true
    $bg.Dispose(); $rs.Dispose()
    [Console]::CursorVisible = $true
}
Clear-Host
if ($quit -eq 'q') { Stop-Ours } else { Write-Host 'Apps keep running in the background. Reopen: dev   Stop all: dev stop' }
