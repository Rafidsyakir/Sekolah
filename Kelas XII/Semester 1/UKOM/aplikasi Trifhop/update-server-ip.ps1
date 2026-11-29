# ============================================================
# Update IP server Laravel otomatis
# ------------------------------------------------------------
# Jalankan script ini setiap kali IP laptop berubah:
#   powershell -ExecutionPolicy Bypass -File .\update-server-ip.ps1
#
# Script akan memperbarui:
#   1. trifhop/.env            -> APP_URL
#   2. frontend apk/.../ApiConfig.kt -> BASE_URL
#
# Setelah itu build ulang APK / jalankan ulang aplikasi dari Android Studio.
# ============================================================

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

# Ambil IPv4 dari adapter Wi-Fi (abaikan loopback & APIPA)
$ip = Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object {
        $_.IPAddress -notlike '127.*' -and
        $_.IPAddress -notlike '169.254.*' -and
        $_.InterfaceAlias -like 'Wi-Fi*'
    } |
    Select-Object -First 1 -ExpandProperty IPAddress

if (-not $ip) {
    $ip = Get-NetIPAddress -AddressFamily IPv4 |
        Where-Object {
            $_.IPAddress -notlike '127.*' -and
            $_.IPAddress -notlike '169.254.*'
        } |
        Select-Object -First 1 -ExpandProperty IPAddress
}

if (-not $ip) {
    Write-Host "IP laptop tidak ditemukan. Pastikan WiFi terhubung." -ForegroundColor Red
    exit 1
}

Write-Host "IP laptop terdeteksi: $ip" -ForegroundColor Cyan

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

# 1. Update .env
$envPath = Join-Path $root 'trifhop\.env'
if (Test-Path $envPath) {
    $content = [System.IO.File]::ReadAllText($envPath)
    $content = [regex]::Replace($content, '(?m)^APP_URL=.*$', "APP_URL=http://${ip}:8000")
    [System.IO.File]::WriteAllText($envPath, $content, $utf8NoBom)
    Write-Host "OK  trifhop/.env -> APP_URL=http://${ip}:8000" -ForegroundColor Green
} else {
    Write-Host "File .env tidak ditemukan: $envPath" -ForegroundColor Yellow
}

# 2. Update ApiConfig.kt
$apiPath = Join-Path $root 'frontend apk\app\src\main\java\com\example\trifhop\data\network\ApiConfig.kt'
if (Test-Path $apiPath) {
    $content = [System.IO.File]::ReadAllText($apiPath)
    $content = [regex]::Replace($content, '(?m)^\s*// IP Laptop saat ini:.*$', "    // IP Laptop saat ini: $ip")
    $content = [regex]::Replace(
        $content,
        '(?m)^(\s*)const val BASE_URL = "http://[^"]+"',
        "`$1const val BASE_URL = `"http://${ip}:8000/`""
    )
    [System.IO.File]::WriteAllText($apiPath, $content, $utf8NoBom)
    Write-Host "OK  ApiConfig.kt -> BASE_URL=http://${ip}:8000/" -ForegroundColor Green
} else {
    Write-Host "File ApiConfig.kt tidak ditemukan: $apiPath" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Langkah berikutnya:" -ForegroundColor Cyan
Write-Host "  1. php artisan config:clear   (di folder trifhop)"
Write-Host "  2. Jalankan server: php artisan serve --host=0.0.0.0 --port=8000"
Write-Host "  3. Build ulang APK / Run dari Android Studio"
