<#
.SYNOPSIS
    Combined-mod boot gate for dragonminez-cultivation#67.

.DESCRIPTION
    Stages the pack's real mod set (dragonminez + cultivation + lightmans +
    lightmanscurrency + every dependency the pack ships) into a disposable
    sibling instance and boots it headless, failing on any @Redirect
    conflict line pairing dragonminez_cultivation with dragonminez_lightmans
    (the #67 boot crash), on any mixin/loading fatal, on a server process
    that dies before Done, or on timeout. Success = logs/latest.log reaches
    "Done (" with zero pairing conflicts.

    The live pack server is never touched: it is only read from (junctioned
    libraries, copied files), the gate refuses to run while a java process
    pointing at the pack root is alive, and the staged server runs on its
    own port (25566) with its own copied world.

    Staging is one-time (marker file .gate-staged); each run replaces only
    the two payment-mod jars, logs and crash-reports, so it is cheap to
    re-run against new builds.

.PARAMETER CultivationJar
    The dragonminez_cultivation build under test (overlay into staged mods).

.PARAMETER LightmansJar
    The dragonminez_lightmans build to test against (overlay into staged mods).

.PARAMETER PackRoot
    The live pack server. Read-only source for staging.

.PARAMETER GateRoot
    The disposable staged instance.

.PARAMETER TimeoutSec
    Seconds to wait for "Done (" before failing.

.EXAMPLE
    # Proof that the gate trips on the broken pair (alpha.67 + 1.0.2-alpha.02):
    .\tools\combined-mod-boot-gate.ps1 `
        -CultivationJar 'C:\Games\Servers\Minecraft\DBA Micro\mods\dragonminez_cultivation-forge-1.20.1-1.0.0-alpha.67.jar' `
        -LightmansJar 'C:\Games\Minecraft\Mods\dragonminez-lightmans\build\libs\dragonminez_lightmans-forge-1.20.1-1.0.2-alpha.02.jar'

.EXAMPLE
    # The fixed pair:
    .\tools\combined-mod-boot-gate.ps1 `
        -CultivationJar '...\versions\1.20.1-forge\build\libs\dragonminez_cultivation-forge-1.20.1-1.0.0-alpha.67.jar' `
        -LightmansJar 'C:\Games\Minecraft\Mods\dragonminez-lightmans\build\libs\dragonminez_lightmans-forge-1.20.1-1.0.2-alpha.02.jar'

.NOTES
    Exit codes: 0 = booted to Done with no pairing conflict (PASS),
                1 = gate FAILED (conflict/fatal/exit/timeout),
                2 = usage or safety refusal.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$CultivationJar,

    [Parameter(Mandatory = $true)]
    [string]$LightmansJar,

    [string]$PackRoot = 'C:\Games\Servers\Minecraft\DBA Micro',

    [string]$GateRoot = 'C:\Games\Servers\Minecraft\DBA Micro-gate',

    [int]$TimeoutSec = 600,

    [string]$JavaExe = 'C:\Program Files\Java\jdk-21\bin\java.exe'
)

$ErrorActionPreference = 'Stop'

function Write-Step([string]$Message) {
    Write-Host ("[gate] " + $Message) -ForegroundColor Cyan
}

function Read-LogText([string]$Path) {
    # latest.log stays open by log4j - read it with write sharing.
    if (-not (Test-Path $Path)) { return '' }
    try {
        $fs = [System.IO.File]::Open($Path, 'Open', 'Read', 'ReadWrite')
        try {
            $reader = New-Object System.IO.StreamReader($fs)
            try { return $reader.ReadToEnd() } finally { $reader.Close() }
        } finally { $fs.Close() }
    } catch {
        return ''
    }
}

# --- 0. Inputs and safety -------------------------------------------------
foreach ($jar in @($CultivationJar, $LightmansJar)) {
    if (-not (Test-Path $jar)) {
        Write-Host "[gate] jar not found: $jar" -ForegroundColor Red
        exit 2
    }
}
if (-not (Test-Path $JavaExe)) {
    Write-Host "[gate] java not found: $JavaExe" -ForegroundColor Red
    exit 2
}

$live = Get-CimInstance Win32_Process -Filter "Name='java.exe'" |
    Where-Object {
        $_.CommandLine -and
        ($_.CommandLine.Contains($PackRoot) -or $_.CommandLine.Contains($GateRoot))
    }
if ($live) {
    $pids = $live.ProcessId -join ', '
    Write-Host "[gate] REFUSING: a server java process for this pack is already running (PID $pids) - nothing was touched." -ForegroundColor Red
    exit 2
}

# --- 1. Stage the disposable instance (one time) --------------------------
$marker = Join-Path $GateRoot '.gate-staged'
if (-not (Test-Path $marker)) {
    Write-Step "staging gate instance at $GateRoot (one-time copy)"
    New-Item -ItemType Directory -Force -Path $GateRoot | Out-Null

    $libLink = Join-Path $GateRoot 'libraries'
    if (-not (Test-Path $libLink)) {
        New-Item -ItemType Junction -Path $libLink `
            -Target (Join-Path $PackRoot 'libraries') | Out-Null
    }

    $copyDirs = @('mods', 'world', 'config', 'data', 'defaultconfigs',
        'dragonballs', 'local', 'modernfix', 'patchouli_books',
        'resourcepacks', 'crash-reports')
    foreach ($d in $copyDirs) {
        $src = Join-Path $PackRoot $d
        if (Test-Path $src) {
            Copy-Item -Recurse -Force $src (Join-Path $GateRoot $d)
        }
    }

    $copyFiles = @('eula.txt', 'user_jvm_args.txt', 'server.properties',
        'ops.json', 'whitelist.json', 'banned-ips.json', 'banned-players.json',
        'usercache.json', 'usernamecache.json')
    foreach ($f in $copyFiles) {
        $src = Join-Path $PackRoot $f
        if (Test-Path $src) {
            Copy-Item -Force $src (Join-Path $GateRoot $f)
        }
    }

    # Own port so a concurrently-started pack server can never collide.
    $props = Join-Path $GateRoot 'server.properties'
    (Get-Content $props) -replace '^server-port=\d+$', 'server-port=25566' |
        Set-Content $props

    New-Item -ItemType File -Path $marker | Out-Null
    Write-Step 'staging done'
}

# --- 2. Overlay the pair under test, reset per-run state ------------------
Write-Step "overlay mods: $(Split-Path $CultivationJar -Leaf) + $(Split-Path $LightmansJar -Leaf)"
Get-ChildItem (Join-Path $GateRoot 'mods') -Filter 'dragonminez_cultivation-*.jar' |
    Remove-Item -Force
Get-ChildItem (Join-Path $GateRoot 'mods') -Filter 'dragonminez_lightmans-*.jar' |
    Remove-Item -Force
Copy-Item -Force $CultivationJar (Join-Path $GateRoot 'mods')
Copy-Item -Force $LightmansJar (Join-Path $GateRoot 'mods')

foreach ($d in @('logs', 'crash-reports')) {
    $p = Join-Path $GateRoot $d
    if (Test-Path $p) { Remove-Item -Recurse -Force $p }
}

# --- 3. Boot ---------------------------------------------------------------
$forgeDir = Get-ChildItem (Join-Path $GateRoot 'libraries\net\minecraftforge\forge') |
    Select-Object -First 1
if (-not $forgeDir) {
    Write-Host '[gate] forge libraries not found under staged instance' -ForegroundColor Red
    exit 2
}
$winArgs = '@libraries\net\minecraftforge\forge\' + $forgeDir.Name + '\win_args.txt'

Write-Step "booting (timeout ${TimeoutSec}s, port 25566)"
$logPath = Join-Path $GateRoot 'logs\latest.log'
$stdoutPath = Join-Path $GateRoot 'gate-stdout.log'
$stderrPath = Join-Path $GateRoot 'gate-stderr.log'

try {
    $proc = Start-Process -FilePath $JavaExe `
        -ArgumentList '@user_jvm_args.txt', $winArgs, 'nogui' `
        -WorkingDirectory $GateRoot `
        -RedirectStandardOutput $stdoutPath `
        -RedirectStandardError $stderrPath `
        -WindowStyle Hidden -PassThru
} catch {
    Write-Host ("[gate] failed to launch java: " + $_.Exception.Message) -ForegroundColor Red
    exit 2
}

# --- 4. Poll the log -------------------------------------------------------
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$passed = $false
$failReason = $null
$failLines = @()
$warnLines = @()
$yieldLine = $null

while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 2
    $text = Read-LogText $logPath
    if (-not $text) { continue }
    $lines = $text -split "`r?`n"

    $pairing = @($lines | Where-Object {
            $_ -match '@Redirect conflict' -and
            $_ -match 'dragonminez_cultivation' -and
            $_ -match 'dragonminez_lightmans'
        })
    if ($pairing.Count -gt 0) {
        $failReason = '@Redirect conflict pairing dragonminez_cultivation with dragonminez_lightmans'
        $failLines = $pairing
        break
    }

    $fatal = @($lines | Where-Object {
            $_ -match 'InjectionError|MixinTransformerError|LoadingFailedException|has failed to load correctly'
        })
    if ($fatal.Count -gt 0) {
        $failReason = 'fatal mixin/loading error'
        $failLines = @($fatal | Select-Object -First 6)
        break
    }

    $warnLines = @($lines | Where-Object {
            $_ -match '@Redirect conflict' -and
            -not ($_.Contains('dragonminez_cultivation') -and $_.Contains('dragonminez_lightmans'))
        })

    $yieldLine = @($lines | Where-Object { $_ -match 'Payment mixins (applied|yielded)' } |
        Select-Object -First 1)

    if ($lines | Where-Object { $_ -match 'Done \(' }) {
        $passed = $true
        break
    }

    if ($proc.HasExited) {
        $failReason = "server process exited (code $($proc.ExitCode)) before Done"
        $tail = @($lines | Select-Object -Last 15)
        $failLines = $tail
        break
    }
}
if (-not $passed -and -not $failReason) {
    $failReason = "timeout after ${TimeoutSec}s waiting for Done"
    $text = Read-LogText $logPath
    if ($text) { $failLines = @(($text -split "`r?`n") | Select-Object -Last 15) }
}

# --- 5. Stop the staged server (it is disposable) --------------------------
if (-not $proc.HasExited) {
    Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
    Wait-Process -Id $proc.Id -Timeout 30 -ErrorAction SilentlyContinue
}

# --- 6. Report -------------------------------------------------------------
if ($warnLines.Count -gt 0) {
    Write-Host '[gate] WARN - unrelated @Redirect conflicts:' -ForegroundColor Yellow
    $warnLines | ForEach-Object { Write-Host ("    " + $_) -ForegroundColor Yellow }
}
if ($yieldLine) {
    Write-Host ("[gate] decision log: " + $yieldLine.Trim())
}

if ($passed) {
    Write-Host '[gate] PASS - staged pack reached Done with no cultivation/lightmans @Redirect conflict' `
        -ForegroundColor Green
    exit 0
}

Write-Host "[gate] FAIL - $failReason" -ForegroundColor Red
$failLines | ForEach-Object { Write-Host ("    " + $_) -ForegroundColor Red }
exit 1
