# ============================================================
# Samakan alamat backend (LAN mode) antara Laravel dan Android
# ------------------------------------------------------------
# Jalankan script ini setiap kali IP laptop berubah:
#   powershell -ExecutionPolicy Bypass -File .\update-server-ip.ps1
#
# Script akan memperbarui:
#   1. trifhop/.env                      -> APP_URL (dan mengosongkan TUNNEL_URL)
#   2. frontend apk/.../build.gradle.kts -> API_MODE=LAN dan LAN_IP
#
# Untuk mode ngrok (HTTPS publik) gunakan tunnel.ps1:
#   .\tunnel.ps1          (Laravel + scheduler + ngrok sekaligus)
#   .\tunnel.ps1 -Set https://xxxx.ngrok-free.app
# ============================================================

param(
    [string]$IpAddress
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

if ([string]::IsNullOrWhiteSpace($IpAddress)) {
    # Ambil IPv4 dari adapter Wi-Fi (abaikan loopback & APIPA).
    $IpAddress = Get-NetIPAddress -AddressFamily IPv4 |
        Where-Object {
            $_.IPAddress -notlike '127.*' -and
            $_.IPAddress -notlike '169.254.*' -and
            $_.InterfaceAlias -like 'Wi-Fi*'
        } |
        Select-Object -First 1 -ExpandProperty IPAddress
}

if ([string]::IsNullOrWhiteSpace($IpAddress)) {
    $IpAddress = Get-NetIPAddress -AddressFamily IPv4 |
        Where-Object {
            $_.IPAddress -notlike '127.*' -and
            $_.IPAddress -notlike '169.254.*'
        } |
        Select-Object -First 1 -ExpandProperty IPAddress
}

if ([string]::IsNullOrWhiteSpace($IpAddress)) {
    Write-Host "IP laptop tidak ditemukan. Pastikan WiFi terhubung." -ForegroundColor Red
    exit 1
}

Write-Host "IP laptop terdeteksi: $IpAddress" -ForegroundColor Cyan

# ------------------------------------------------------------
# Helper: set / tambah nilai di .env
# ------------------------------------------------------------
function Set-EnvValue {
    param([string]$Content, [string]$Key, [string]$Value)

    $pattern = '(?m)^\s*' + [regex]::Escape($Key) + '=.*$'
    $line = "$Key=$Value"

    if ([regex]::IsMatch($Content, $pattern)) {
        return [regex]::Replace($Content, $pattern, { param($m) $line })
    }

    return $Content.TrimEnd() + "`r`n" + $line + "`r`n"
}

# ------------------------------------------------------------
# Helper: set buildConfigField("String", "KEY", "VALUE") di Gradle
# ------------------------------------------------------------
function Set-GradleField {
    param([string]$Content, [string]$Field, [string]$Value)

    $pattern = 'buildConfigField\(\s*"String"\s*,\s*"' + [regex]::Escape($Field) + '"\s*,\s*"(?:[^"\\]|\\.)*"\s*\)'
    $replacement = 'buildConfigField("String", "' + $Field + '", "\"' + $Value + '\"")'

    if ([regex]::IsMatch($Content, $pattern)) {
        return [regex]::Replace($Content, $pattern, $replacement)
    }

    $anchor = [regex]::Match($Content, '(?m)^\s*applicationId\s*=.*$')
    if (-not $anchor.Success) {
        throw 'Tidak menemukan applicationId di app/build.gradle.kts'
    }

    return $Content.Insert($anchor.Index + $anchor.Length, "`r`n`r`n        " + $replacement)
}

# ------------------------------------------------------------
# 1. Laravel: APP_URL ke IP LAN, TUNNEL_URL dikosongkan (mode LAN)
# ------------------------------------------------------------
$envPath = Join-Path $root 'trifhop\.env'
if (Test-Path $envPath) {
    $content = [System.IO.File]::ReadAllText($envPath)
    $content = Set-EnvValue -Content $content -Key 'APP_URL' -Value ("http://{0}:8000" -f $IpAddress)
    $content = Set-EnvValue -Content $content -Key 'APP_TRUSTED_PROXIES' -Value '*'
    $content = Set-EnvValue -Content $content -Key 'TUNNEL_URL' -Value ''
    [System.IO.File]::WriteAllText($envPath, $content, $utf8NoBom)
    Write-Host "OK  trifhop/.env -> APP_URL=http://${IpAddress}:8000, TUNNEL_URL dikosongkan" -ForegroundColor Green
} else {
    Write-Host "File .env tidak ditemukan: $envPath" -ForegroundColor Yellow
}

# ------------------------------------------------------------
# 2. Android: API_MODE=LAN + LAN_IP (atau fallback ApiConfig.kt lama)
# ------------------------------------------------------------
$gradlePath = Join-Path $root 'frontend apk\app\build.gradle.kts'
if (Test-Path $gradlePath) {
    $content = [System.IO.File]::ReadAllText($gradlePath)
    $content = Set-GradleField -Content $content -Field 'API_MODE'   -Value 'LAN'
    $content = Set-GradleField -Content $content -Field 'LAN_IP'     -Value $IpAddress
    $content = Set-GradleField -Content $content -Field 'TUNNEL_URL' -Value ''
    [System.IO.File]::WriteAllText($gradlePath, $content, $utf8NoBom)
    Write-Host "OK  build.gradle.kts -> API_MODE=LAN, LAN_IP=$IpAddress" -ForegroundColor Green
} else {
    # Fallback untuk struktur lama: tulis langsung ke ApiConfig.kt.
    $apiPath = Join-Path $root 'frontend apk\app\src\main\java\com\example\trifhop\data\network\ApiConfig.kt'
    if (Test-Path $apiPath) {
        $content = [System.IO.File]::ReadAllText($apiPath)
        $content = [regex]::Replace($content, 'LAN_IP = "[^"]+"', ('LAN_IP = "' + $IpAddress + '"'))
        [System.IO.File]::WriteAllText($apiPath, $content, $utf8NoBom)
        Write-Host "OK  ApiConfig.kt -> LAN_IP=$IpAddress" -ForegroundColor Green
    } else {
        Write-Host "File build.gradle.kts tidak ditemukan: $gradlePath" -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "Langkah berikutnya:" -ForegroundColor Cyan
Write-Host "  1. Di folder trifhop: php artisan optimize:clear"
Write-Host "  2. Mode LAN  : .\tunnel.ps1 -Lan"
Write-Host "     Mode ngrok: .\tunnel.ps1"
Write-Host "  3. Build ulang APK, lalu pastikan HP dan laptop memakai WiFi yang sama."
