# ============================================================
#  Trifhop - Dev Runner (Laravel + Scheduler + ngrok)
# ------------------------------------------------------------
#  Satu perintah untuk menjalankan seluruh backend ketika
#  aplikasi Android (atau Web Admin) diuji lewat internet.
#
#  PEMAKAIAN
#    powershell -ExecutionPolicy Bypass -File .\tunnel.ps1
#        -> mode ngrok  (Laravel + scheduler + ngrok http 8000)
#
#    powershell -ExecutionPolicy Bypass -File .\tunnel.ps1 -Lan
#        -> mode LAN    (Laravel + scheduler, tanpa ngrok)
#
#    powershell -ExecutionPolicy Bypass -File .\tunnel.ps1 -Set https://abc.ngrok-free.app
#        -> mencatat URL ngrok manual (tanpa menjalankan server)
#
#    powershell -ExecutionPolicy Bypass -File .\tunnel.ps1 -Stop
#        -> menghentikan server + scheduler + ngrok yang dicatat
#
#    powershell -ExecutionPolicy Bypass -File .\tunnel.ps1 -Status
#        -> melihat alamat publik yang aktif (delegasi ke artisan)
#
#  SKRIP INI TIDAK MENGUBAH KODE APLIKASI. Yang diperbarui:
#    trifhop/.env                -> TUNNEL_URL
#    frontend apk/.../build.gradle.kts -> API_MODE, LAN_IP, TUNNEL_URL
#  Keduanya hanya berisi tulisan tangan script (tidak ada logika bisnis).
# ============================================================

[CmdletBinding()]
param(
    [switch]$Lan,
    [switch]$Stop,
    [switch]$Status,
    [switch]$NoBuild,          # jangan build APK otomatis
    [switch]$BuildApk,         # paksa build APK otomatis (default: ya, bila ngrok berhasil)
    [string]$Set,              # isi manual URL publik
    [string]$NgrokPath,
    [string]$Authtoken,
    [int]$Port = 8000
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$Root          = Split-Path -Parent $MyInvocation.MyCommand.Path
$LaravelDir    = Join-Path $Root 'trifhop'
$AndroidDir    = Join-Path $Root 'frontend apk'
$StateFile     = Join-Path $Root '.devrunner-state.json'
$LogDir        = Join-Path $Root 'storage\logs'
$EnvPath       = Join-Path $LaravelDir '.env'
$GradlePath    = Join-Path $AndroidDir 'app\build.gradle.kts'
$Utf8NoBom     = New-Object System.Text.UTF8Encoding($false)

# ------------------------------------------------------------
# Tampilan konsol
# ------------------------------------------------------------
function Write-Step($Text) { Write-Host "  [..] $Text" -ForegroundColor Cyan }
function Write-Ok($Text)   { Write-Host "  [OK] $Text" -ForegroundColor Green }
function Write-Warn2($Text){ Write-Host "  [!!] $Text" -ForegroundColor Yellow }
function Write-Err($Text)  { Write-Host "  [XX] $Text" -ForegroundColor Red }
function Write-Head($Text) {
    Write-Host ''
    Write-Host "  $Text" -ForegroundColor White
    Write-Host ('  ' + ('-' * [Math]::Max(10, $Text.Length + 2))) -ForegroundColor DarkGray
}

# ------------------------------------------------------------
# State proses yang sedang berjalan
# ------------------------------------------------------------
function Read-State {
    if (Test-Path $StateFile) {
        try { return Get-Content $StateFile -Raw | ConvertFrom-Json } catch { return $null }
    }
    return $null
}

function Save-State($State) {
    $State | ConvertTo-Json -Depth 5 | Set-Content -Path $StateFile -Encoding UTF8
}

function Stop-TrackedProcess {
    param([string]$Name, $PidValue)

    if ($null -eq $PidValue) { return }

    $proc = Get-Process -Id $PidValue -ErrorAction SilentlyContinue
    if ($null -eq $proc) { return }

    Write-Step "Menghentikan $Name (PID $PidValue)"
    # Hentikan seluruh pohon proses (cmd.exe / php / ngrok anak).
    & taskkill.exe /PID $PidValue /T /F 2>$null | Out-Null
}

# Proses diluncurkan lewat cmd.exe, sehingga mematikan cmd bisa menyisakan
# php/ngrok sebagai proses yatim yang tetap memegang port. Sapu berdasarkan
# command line (bukan PID) agar semua sisa pasti ikut berhenti.
function Stop-StrayRunnerProcess {
    $projectRoot = $Root
    $targets = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
        Where-Object {
            $cl = $_.CommandLine
            if (-not $cl) { return $false }
            if ($cl -notmatch 'aplikasi Trifhop') { return $false }
            # Hanya proses yang dijalankan oleh Dev Runner.
            ($cl -match 'artisan\s+serve') -or
            ($cl -match 'artisan"\s+serve') -or
            ($cl -match 'schedule:work') -or
            ($cl -match 'ngrok(\.exe)?"?\s+http') -or
            ($cl -match 'WindowsApps\\ngrok')
        }

    foreach ($t in @($targets)) {
        if ($null -eq $t) { continue }
        $p = Get-Process -Id $t.ProcessId -ErrorAction SilentlyContinue
        if ($null -eq $p) { continue }
        Write-Step "Menyapu sisa $($p.ProcessName) (PID $($t.ProcessId))"
        & taskkill.exe /PID $t.ProcessId /T /F 2>$null | Out-Null
    }
}

# Tunggu sampai port benar-benar bebas (maks $TimeoutSeconds).
function Wait-PortFree {
    param([int]$PortNumber, [int]$TimeoutSeconds = 10)

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $busy = Get-NetTCPConnection -LocalPort $PortNumber -State Listen -ErrorAction SilentlyContinue
        if (-not $busy) { return $true }
        Start-Sleep -Milliseconds 400
    }
    return $false
}

# ------------------------------------------------------------
# Deteksi IP LAN
# ------------------------------------------------------------
function Get-LanIp {
    $candidates = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
        Where-Object {
            $_.IPAddress -notlike '127.*' -and
            $_.IPAddress -notlike '169.254.*' -and
            $_.InterfaceAlias -notmatch 'Loopback|vEthernet|Bluetooth'
        }

    $wifi = $candidates | Where-Object { $_.InterfaceAlias -like 'Wi-Fi*' } | Select-Object -First 1
    if ($null -ne $wifi) { return $wifi.IPAddress }

    $any = $candidates | Select-Object -First 1
    if ($null -ne $any) { return $any.IPAddress }

    return $null
}

# ------------------------------------------------------------
# Tulis nilai BuildConfig di app/build.gradle.kts
#   buildConfigField("String", "API_MODE", "\"LAN\"")
# ------------------------------------------------------------
function Set-GradleField {
    param(
        [string]$Content,
        [string]$Field,
        [string]$Value
    )

    $pattern = 'buildConfigField\(\s*"String"\s*,\s*"' + [regex]::Escape($Field) + '"\s*,\s*"(?:[^"\\]|\\.)*"\s*\)'
    $replacement = 'buildConfigField("String", "' + $Field + '", "\"' + $Value + '\"")'

    if ([regex]::IsMatch($Content, $pattern)) {
        return [regex]::Replace($Content, $pattern, $replacement)
    }

    # Field belum ada -> sisipkan setelah baris applicationId (atau versionName).
    $anchor = [regex]::Match($Content, '(?m)^\s*applicationId\s*=.*$')
    if (-not $anchor.Success) {
        $anchor = [regex]::Match($Content, '(?m)^\s*versionName\s*=.*$')
    }

    if (-not $anchor.Success) {
        throw "Tidak menemukan applicationId/versionName di $GradlePath"
    }

    $insertAt = $anchor.Index + $anchor.Length
    return $Content.Insert($insertAt, "`r`n`r`n        " + $replacement)
}

# ------------------------------------------------------------
# Sinkronkan alamat backend ke Laravel + Android
# ------------------------------------------------------------
function Sync-BackendConfig {
    param(
        [string]$TunnelUrl,
        [string]$LanIp
    )

    # 1. Laravel: TUNNEL_URL, APP_URL, APP_TRUSTED_PROXIES
    if (Test-Path $EnvPath) {
        $env = [System.IO.File]::ReadAllText($EnvPath)

        $env = Set-EnvValue -Content $env -Key 'APP_URL' -Value ("http://{0}:{1}" -f $LanIp, $Port)
        $env = Set-EnvValue -Content $env -Key 'APP_TRUSTED_PROXIES' -Value '*'
        $env = Set-EnvValue -Content $env -Key 'TUNNEL_URL' -Value ([string]$TunnelUrl)

        [System.IO.File]::WriteAllText($EnvPath, $env, $Utf8NoBom)
        Write-Ok ("trifhop/.env  ->  TUNNEL_URL=" + $(if ($TunnelUrl) { $TunnelUrl } else { '(kosong, mode LAN)' }))
    } else {
        Write-Warn2 "File .env tidak ditemukan: $EnvPath"
    }

    # 2. Android: API_MODE, LAN_IP, TUNNEL_URL
    if (Test-Path $GradlePath) {
        $gradle = [System.IO.File]::ReadAllText($GradlePath)
        $mode = if ($TunnelUrl) { 'TUNNEL' } else { 'LAN' }

        $gradle = Set-GradleField -Content $gradle -Field 'API_MODE'   -Value $mode
        $gradle = Set-GradleField -Content $gradle -Field 'LAN_IP'     -Value $LanIp
        $gradle = Set-GradleField -Content $gradle -Field 'TUNNEL_URL' -Value ([string]$TunnelUrl)

        [System.IO.File]::WriteAllText($GradlePath, $gradle, $Utf8NoBom)
        Write-Ok ("Android build.gradle.kts  ->  API_MODE=$mode")
    } else {
        Write-Warn2 "File build.gradle.kts tidak ditemukan: $GradlePath"
    }
}

function Set-EnvValue {
    param([string]$Content, [string]$Key, [string]$Value)

    $pattern = '(?m)^\s*' + [regex]::Escape($Key) + '=.*$'
    $line = "$Key=$Value"

    if ([regex]::IsMatch($Content, $pattern)) {
        # Pakai evaluator agar karakter '$' pada nilai tidak dianggap grup regex.
        return [regex]::Replace($Content, $pattern, { param($m) $line })
    }

    return $Content.TrimEnd() + "`r`n" + $line + "`r`n"
}

# ------------------------------------------------------------
# Bersihkan cache config supaya .env baru langsung terpakai
# ------------------------------------------------------------
function Clear-LaravelCache {
    Write-Step 'Membersihkan cache config & route Laravel'
    Push-Location $LaravelDir
    try {
        & php artisan optimize:clear 2>&1 | Out-Null
        Write-Ok 'Cache dibersihkan'
    } catch {
        Write-Warn2 "Gagal membersihkan cache: $($_.Exception.Message)"
    } finally {
        Pop-Location
    }
}

# ------------------------------------------------------------
# Cari executable ngrok
# ------------------------------------------------------------
function Resolve-Ngrok {
    if ($NgrokPath) {
        if (Test-Path $NgrokPath) { return (Resolve-Path $NgrokPath).Path }
        throw "ngrok tidak ditemukan di path yang diberikan: $NgrokPath"
    }

    # Urutan pencarian: folder proyek -> tools\ngrok -> PATH -> winget default.
    $localCandidates = @(
        (Join-Path $Root 'ngrok.exe'),
        (Join-Path $Root 'tools\ngrok\ngrok.exe')
    )

    foreach ($candidate in $localCandidates) {
        if (Test-Path $candidate) { return (Resolve-Path $candidate).Path }
    }

    $cmd = Get-Command ngrok -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $wingetPath = Join-Path $env:LOCALAPPDATA 'Microsoft\WinGet\Links\ngrok.exe'
    if (Test-Path $wingetPath) { return $wingetPath }

    return $null
}

# ------------------------------------------------------------
# Ambil URL publik dari API lokal ngrok (http://127.0.0.1:4040)
# ------------------------------------------------------------
function Get-NgrokPublicUrl {
    param([int]$TimeoutSeconds = 20)

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)

    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-RestMethod -Uri 'http://127.0.0.1:4040/api/tunnels' -TimeoutSec 3
            $https = $response.tunnels | Where-Object { $_.public_url -like 'https://*' } | Select-Object -First 1
            if ($https) { return $https.public_url }
            if ($response.tunnels) { return $response.tunnels[0].public_url }
        } catch {
            # API ngrok belum siap
        }
        Start-Sleep -Milliseconds 700
    }

    return $null
}

# ------------------------------------------------------------
# Tambahkan authtoken ngrok (dipanggil bila user memberi -Authtoken)
# ------------------------------------------------------------
function Register-NgrokAuthtoken {
    param([string]$NgrokExe, [string]$Token)

    Write-Step 'Menyimpan authtoken ngrok (disimpan di config ngrok, bukan di proyek)'
    & $NgrokExe config add-authtoken $Token | Out-Null

    if ($LASTEXITCODE -ne 0) {
        throw 'Gagal menyimpan authtoken. Jalankan manual: ngrok config add-authtoken <TOKEN>'
    }

    Write-Ok 'Authtoken tersimpan. Jangan pernah commit/tulis token ini di kode atau chat.'
}

# ------------------------------------------------------------
# Build APK dengan URL baru
# ------------------------------------------------------------
function Build-Apk {
    if ($NoBuild) {
        Write-Warn2 'Build APK dilewati (-NoBuild). Ingat build manual agar URL baru masuk ke APK.'
        return
    }

    Write-Step 'Membuild APK debug (Android Studio boleh dibuka; build tetap jalan dari terminal)'
    Push-Location $AndroidDir
    try {
        & .\gradlew.bat assembleDebug --offline --no-daemon --console=plain 2>&1 |
            ForEach-Object { $_ } |
            Out-Null

        if ($LASTEXITCODE -ne 0) {
            Write-Warn2 'Build APK gagal. Jalankan manual: .\gradlew.bat assembleDebug --offline'
            return
        }

        $apk = Join-Path $AndroidDir 'app\build\outputs\apk\debug\app-debug.apk'
        if (Test-Path $apk) {
            $target = Join-Path $Root 'Trifhop-debug.apk'
            Copy-Item -LiteralPath $apk -Destination $target -Force
            Write-Ok "APK siap: $target"
        }
    } catch {
        Write-Warn2 "Build APK gagal: $($_.Exception.Message)"
    } finally {
        Pop-Location
    }
}

# ------------------------------------------------------------
# MODE: -Status
# ------------------------------------------------------------
if ($Status) {
    Push-Location $LaravelDir
    try { & php artisan trifhop:tunnel } finally { Pop-Location }

    # Cek nyata: apakah server dan terowongan benar-benar melayani request?
    Write-Head 'Pemeriksaan Kesehatan'

    $serverUp = $false
    $tunnelUrl = $null

    $state = Read-State
    if ($state -and $state.tunnelUrl) { $tunnelUrl = $state.tunnelUrl }

    $consoleLine = Join-Path $LogDir 'devrunner-ngrok.log'
    if (-not $tunnelUrl -and (Test-Path $consoleLine)) {
        $m = Select-String -Path $consoleLine -Pattern 'url=(https://[a-z0-9\-\.]+)' -AllMatches |
            Select-Object -Last 1
        if ($m) { $tunnelUrl = $m.Matches[0].Groups[1].Value }
    }

    try {
        $local = Invoke-RestMethod -Uri "http://127.0.0.1:$Port/api/categories" -TimeoutSec 8
        $serverUp = $true
        Write-Ok "Server lokal : hidup (port $Port menjawab)"
    } catch {
        Write-Warn2 "Server lokal : TIDAK menjawab di port $Port. Jalankan .\run-ngrok.bat"
    }

    if ($tunnelUrl) {
        try {
            $null = Invoke-RestMethod -Uri "$tunnelUrl/api/categories" -TimeoutSec 20 `
                -Headers @{ 'ngrok-skip-browser-warning' = '1'; 'Accept' = 'application/json' }
            Write-Ok "Terowongan   : hidup ($tunnelUrl)"
        } catch {
            Write-Warn2 "Terowongan   : tidak dapat dihubungi ($tunnelUrl)"
        }
    } else {
        Write-Warn2 'Terowongan   : belum ada URL ngrok aktif (mode LAN atau ngrok belum jalan)'
    }

    if ($serverUp) {
        $statusIp = Get-LanIp
        Write-Host ''
        Write-Host '  Siap dipakai:' -ForegroundColor Green
        if ($statusIp) { Write-Host "    Web Admin : http://${statusIp}:$Port/admin" }
        if ($tunnelUrl) { Write-Host "    API ngrok : $tunnelUrl/api/" }
    }

    exit $LASTEXITCODE
}

# ------------------------------------------------------------
# MODE: -Stop
# ------------------------------------------------------------
if ($Stop) {
    Write-Head 'Menghentikan Dev Runner Trifhop'

    $state = Read-State
    if ($state) {
        Stop-TrackedProcess -Name 'ngrok'    -PidValue $state.ngrokPid
        Stop-TrackedProcess -Name 'scheduler' -PidValue $state.schedulerPid
        Stop-TrackedProcess -Name 'server'   -PidValue $state.serverPid
    }

    # Sapu proses yatim yang terlepas dari cmd.exe pembungkusnya.
    Stop-StrayRunnerProcess

    # Sapu sisa listener di port yang dipakai.
    foreach ($p in @($Port, 4040)) {
        $listener = Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue
        foreach ($conn in @($listener)) {
            if ($null -eq $conn) { continue }
            Stop-TrackedProcess -Name "port $p" -PidValue $conn.OwningProcess
        }
    }

    if (Test-Path $StateFile) { Remove-Item $StateFile -Force }

    # Laporkan keadaan sebenarnya, bukan sekadar "berhasil".
    $stillBusy = @()
    foreach ($p in @($Port, 4040)) {
        if (-not (Wait-PortFree -PortNumber $p -TimeoutSeconds 8)) { $stillBusy += $p }
    }

    if ($stillBusy.Count -eq 0) {
        Write-Ok 'Semua proses dihentikan. Port 8000 & 4040 bebas.'
    } else {
        Write-Warn2 "Port masih dipakai: $($stillBusy -join ', '). Tutup terminal lain yang menjalankan artisan serve / ngrok, lalu ulangi."
        exit 1
    }
    exit 0
}

# ------------------------------------------------------------
# MODE: -Set <url>  (catat URL tanpa menjalankan server)
# ------------------------------------------------------------
if ($Set) {
    $url = $Set.Trim().TrimEnd('/')

    if ($url -notmatch '^https?://') {
        $url = "https://$url"
    }

    Write-Head 'Mencatat URL publik manual'
    $lanIp = Get-LanIp
    if (-not $lanIp) { throw 'IP LAN tidak terdeteksi. Pastikan Wi-Fi tersambung.' }

    Sync-BackendConfig -TunnelUrl $url -LanIp $lanIp
    Clear-LaravelCache
    Write-Ok "Selesai. Alamat publik aktif: $url"
    exit 0
}

# ------------------------------------------------------------
# Validasi prasyarat
# ------------------------------------------------------------
if (-not (Test-Path $LaravelDir)) { Write-Err "Folder backend tidak ditemukan: $LaravelDir"; exit 1 }

$lanIp = Get-LanIp
if (-not $lanIp) {
    Write-Err 'IP LAN tidak terdeteksi. Sambungkan laptop ke Wi-Fi terlebih dahulu.'
    exit 1
}

if (-not (Get-Command php -ErrorAction SilentlyContinue)) {
    Write-Err 'php tidak ditemukan di PATH. Buka terminal baru setelah XAMPP/Laragon aktif.'
    exit 1
}

Write-Head 'Trifhop Dev Runner'
Write-Host "  IP LAN laptop : $lanIp" -ForegroundColor Gray
Write-Host "  Port backend  : $Port" -ForegroundColor Gray

# Hentikan proses lama agar port tidak bentrok.
$existing = Read-State
if ($existing) {
    Write-Warn2 'Menemukan proses lama dari sesi sebelumnya, dihentikan dulu.'
    Stop-TrackedProcess -Name 'ngrok'     -PidValue $existing.ngrokPid
    Stop-TrackedProcess -Name 'scheduler' -PidValue $existing.schedulerPid
    Stop-TrackedProcess -Name 'server'    -PidValue $existing.serverPid
    Remove-Item $StateFile -Force -ErrorAction SilentlyContinue
}

$portOwner = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
if ($portOwner) {
    # Coba bersihkan sendiri sisa Dev Runner sebelumnya (sering terjadi setelah
    # laptop sleep atau terminal ditutup paksa) sebelum menyerah.
    $isOurOrphan = $false
    foreach ($conn in @($portOwner)) {
        $cl = (Get-CimInstance Win32_Process -Filter "ProcessId=$($conn.OwningProcess)" -ErrorAction SilentlyContinue).CommandLine
        if ($cl -and $cl -match 'aplikasi Trifhop') { $isOurOrphan = $true }
    }

    if ($isOurOrphan) {
        Write-Warn2 "Port $Port dipakai sisa Dev Runner sebelumnya. Membersihkan..."
        Stop-StrayRunnerProcess
        Stop-TrackedProcess -Name "port $Port" -PidValue $portOwner.OwningProcess
        $ngrokListener = Get-NetTCPConnection -LocalPort 4040 -State Listen -ErrorAction SilentlyContinue
        foreach ($conn in @($ngrokListener)) {
            if ($null -ne $conn) { Stop-TrackedProcess -Name 'ngrok' -PidValue $conn.OwningProcess }
        }
        [void](Wait-PortFree -PortNumber $Port -TimeoutSeconds 10)
        $portOwner = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    }
}

if ($portOwner) {
    Write-Err "Port $Port dipakai proses lain (PID $($portOwner.OwningProcess)). Tutup aplikasi itu, atau jalankan: .\tunnel.ps1 -Stop   (atau pakai -Port lain)"
    exit 1
}

# ngrok butuh port 4040 untuk API lokal. Bersihkan bila masih ada sisa.
$ngrokApi = Get-NetTCPConnection -LocalPort 4040 -State Listen -ErrorAction SilentlyContinue
if ($ngrokApi) {
    Write-Warn2 "Port 4040 (API ngrok) masih dipakai. Membersihkan..."
    foreach ($conn in @($ngrokApi)) {
        if ($null -ne $conn) { Stop-TrackedProcess -Name 'ngrok' -PidValue $conn.OwningProcess }
    }
    [void](Wait-PortFree -PortNumber 4040 -TimeoutSeconds 8)
}

if (-not (Test-Path $LogDir)) { New-Item -ItemType Directory -Path $LogDir -Force | Out-Null }

# ------------------------------------------------------------
# 1. Laravel server
# ------------------------------------------------------------
Write-Step "Menjalankan Laravel server (0.0.0.0:$Port)"
$serverLog = Join-Path $LogDir 'devrunner-server.log'
# -Redirect*StandardOutput ikut menahan konsol pemanggil, jadi stdout/stderr
# diarahkan lewat cmd /c agar skrip selesai dan terminal kembali normal.
$serverCmd = '/c php artisan serve --host=0.0.0.0 --port=' + $Port + ' > "' + $serverLog + '" 2>&1'
$server = Start-Process -FilePath 'cmd.exe' `
    -ArgumentList $serverCmd `
    -WorkingDirectory $LaravelDir `
    -WindowStyle Hidden -PassThru

# ------------------------------------------------------------
# 2. Laravel scheduler (1 menit: orders:expire, tutup lelang, dsb.)
# ------------------------------------------------------------
Write-Step 'Menjalankan Laravel scheduler (schedule:work)'
$schedulerLog = Join-Path $LogDir 'devrunner-scheduler.log'
$schedulerCmd = '/c php artisan schedule:work > "' + $schedulerLog + '" 2>&1'
$scheduler = Start-Process -FilePath 'cmd.exe' `
    -ArgumentList $schedulerCmd `
    -WorkingDirectory $LaravelDir `
    -WindowStyle Hidden -PassThru

Start-Sleep -Seconds 3

if ($server.HasExited) {
    Write-Err "Laravel server gagal start. Cek $serverLog"
    Stop-TrackedProcess -Name 'scheduler' -PidValue $scheduler.Id
    exit 1
}

Write-Ok "Laravel server PID $($server.Id)"

# ------------------------------------------------------------
# 3. ngrok (kecuali -Lan)
# ------------------------------------------------------------
$tunnelUrl = $null
$ngrok = $null

if (-not $Lan) {
    $ngrokExe = Resolve-Ngrok

    if (-not $ngrokExe) {
        Write-Warn2 'ngrok belum terpasang. Backend tetap jalan di LAN.'
        Write-Warn2 'Pasang ngrok:  winget install --id Ngrok.Ngrok -e   (lalu tutup & buka terminal)'
        Write-Warn2 'Atau unduh https://ngrok.com/download lalu simpan sebagai .\ngrok.exe'
    } else {
        Write-Ok "ngrok: $ngrokExe"
        Write-Step 'Menjalankan ngrok http ' + $Port
        $ngrokLog = Join-Path $LogDir 'devrunner-ngrok.log'

        $ngrokArgs = @('http', "$Port", '--log=stdout', '--log-format=logfmt')
        $ngrokCmd = '/c ""' + $ngrokExe + '" ' + ($ngrokArgs -join ' ') + ' > "' + $ngrokLog + '" 2>&1"'
        $ngrok = Start-Process -FilePath 'cmd.exe' `
            -ArgumentList $ngrokCmd `
            -WorkingDirectory $Root `
            -WindowStyle Hidden -PassThru

        $tunnelUrl = Get-NgrokPublicUrl -TimeoutSeconds 25

        if (-not $tunnelUrl) {
            Write-Warn2 "URL ngrok belum terbaca otomatis. Cek $ngrokLog"
            if (Test-Path $ngrokLog) {
                Get-Content $ngrokLog -Tail 6 | ForEach-Object { Write-Host "       $_" -ForegroundColor DarkGray }
            }
            Write-Warn2 'Jika authtoken belum diisi jalankan:  ngrok config add-authtoken <TOKEN>'
            Write-Warn2 'Setelah ngrok siap, catat URL-nya:    .\tunnel.ps1 -Set https://xxxx.ngrok-free.app'
        } else {
            Write-Ok "URL publik ngrok: $tunnelUrl"
        }
    }
}

# ------------------------------------------------------------
# 4. Samakan konfigurasi Laravel + Android
# ------------------------------------------------------------
Write-Step 'Menyinkronkan alamat backend (Laravel + Android)'
Sync-BackendConfig -TunnelUrl $tunnelUrl -LanIp $lanIp
Clear-LaravelCache

# Laravel server dijalankan sebelum .env berubah -> restart agar config baru terpakai.
Write-Step 'Restart Laravel server agar TUNNEL_URL aktif'
Stop-TrackedProcess -Name 'server' -PidValue $server.Id
Start-Sleep -Seconds 1
# -Redirect*StandardOutput ikut menahan konsol pemanggil, jadi stdout/stderr
# diarahkan lewat cmd /c agar skrip selesai dan terminal kembali normal.
$serverCmd = '/c php artisan serve --host=0.0.0.0 --port=' + $Port + ' > "' + $serverLog + '" 2>&1'
$server = Start-Process -FilePath 'cmd.exe' `
    -ArgumentList $serverCmd `
    -WorkingDirectory $LaravelDir `
    -WindowStyle Hidden -PassThru

Start-Sleep -Seconds 2

$state = [pscustomobject]@{
    startedAt    = (Get-Date).ToString('s')
    serverPid    = $server.Id
    schedulerPid = $scheduler.Id
    ngrokPid     = if ($ngrok) { $ngrok.Id } else { $null }
    tunnelUrl    = $tunnelUrl
    lanUrl       = "http://${lanIp}:$Port"
    mode         = if ($tunnelUrl) { 'tunnel' } else { 'lan' }
}
Save-State $state

# ------------------------------------------------------------
# 5. Ringkasan
# ------------------------------------------------------------
Write-Head 'Siap dipakai'
Write-Host "  Web Admin (LAN)      : http://${lanIp}:$Port/admin" -ForegroundColor Gray
if ($tunnelUrl) {
    Write-Host "  Web Admin (ngrok)    : $tunnelUrl/admin" -ForegroundColor Green
    Write-Host "  API untuk Android    : ${tunnelUrl}/api/" -ForegroundColor Green
} else {
    Write-Host "  API untuk Android    : http://${lanIp}:$Port/api/" -ForegroundColor Green
}
Write-Host "  Callback Midtrans    : $(if ($tunnelUrl) { $tunnelUrl } else { "http://${lanIp}:$Port" })/api/midtrans/notification" -ForegroundColor Gray
Write-Host "  Log server           : $serverLog" -ForegroundColor DarkGray
Write-Host "  Log scheduler        : $schedulerLog" -ForegroundColor DarkGray
Write-Host ''
Write-Host "  Hentikan semua       : .\tunnel.ps1 -Stop" -ForegroundColor Yellow
Write-Host ''

# ------------------------------------------------------------
# 6. Build APK dengan URL baru
# ------------------------------------------------------------
if ($BuildApk -or (-not $NoBuild -and $tunnelUrl)) {
    Build-Apk
}

Write-Ok 'Selamat menguji.'
