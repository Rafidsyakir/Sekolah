# ============================================================
#  Pasang ngrok di Windows (sekali saja)
# ------------------------------------------------------------
#  Jalankan:
#    powershell -ExecutionPolicy Bypass -File .\install-ngrok.ps1
#
#  Script akan:
#    1. Memakai ngrok yang sudah terpasang (bila ada).
#    2. Atau mencoba `winget install Ngrok.Ngrok`.
#    3. Atau mengunduh ngrok.zip resmi ke .\tools\ngrok\ngrok.exe
#
#  Authtoken TIDAK diminta lewat chat. Setelah terpasang jalankan:
#    ngrok config add-authtoken <TOKEN_KAMU>
#
#  PENTING: token itu kredensial akunmu. Jangan di-commit, jangan
#  ditempel di kode, dan jangan dibagikan.
# ============================================================

[CmdletBinding()]
param(
    [switch]$ForceDownload
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$toolsDir = Join-Path $root 'tools\ngrok'
$ngrokExe = Join-Path $toolsDir 'ngrok.exe'
$downloadUrl = 'https://bin.equinox.io/c/bNyj1mQVY4c/ngrok-v3-stable-windows-amd64.zip'

function Test-Ngrok {
    param([string]$Path)
    if (-not (Test-Path $Path)) { return $false }
    try {
        $version = & $Path version 2>$null
        Write-Host "  Ditemukan: $Path" -ForegroundColor Green
        Write-Host "  Versi    : $version" -ForegroundColor Gray
        return $true
    } catch {
        return $false
    }
}

Write-Host ''
Write-Host '  Memasang ngrok' -ForegroundColor White
Write-Host '  --------------'

# 1. Sudah terpasang di PATH?
$existing = Get-Command ngrok -ErrorAction SilentlyContinue
if ($existing -and (Test-Ngrok $existing.Source)) {
    Write-Host ''
    Write-Host '  ngrok sudah tersedia. Lanjutkan dengan:' -ForegroundColor Cyan
    Write-Host '    ngrok config add-authtoken <TOKEN_KAMU>'
    exit 0
}

# 2. Sudah ada di folder proyek?
if (Test-Ngrok $ngrokExe) {
    Write-Host ''
    Write-Host "  Dilengkapi skrip: tunnel.ps1 otomatis memakai $ngrokExe" -ForegroundColor Cyan
    exit 0
}

# 3. Coba winget.
if (-not $ForceDownload) {
    $winget = Get-Command winget -ErrorAction SilentlyContinue
    if ($winget) {
        Write-Host '  Mencoba memasang lewat winget...' -ForegroundColor Cyan
        try {
            & winget install --id Ngrok.Ngrok -e --accept-source-agreements --accept-package-agreements
            $installed = Get-Command ngrok -ErrorAction SilentlyContinue
            if ($installed -and (Test-Ngrok $installed.Source)) {
                Write-Host ''
                Write-Host '  Selesai lewat winget. Tutup lalu buka terminal baru.' -ForegroundColor Green
                exit 0
            }
        } catch {
            Write-Host '  winget gagal, beralih ke unduhan langsung.' -ForegroundColor Yellow
        }
    }
}

# 4. Unduh langsung dari CDN resmi ngrok.
Write-Host '  Mengunduh ngrok dari bin.equinox.io ...' -ForegroundColor Cyan
New-Item -ItemType Directory -Path $toolsDir -Force | Out-Null

$zipPath = Join-Path $toolsDir 'ngrok.zip'
$progressPreference = 'SilentlyContinue'

try {
    Invoke-WebRequest -Uri $downloadUrl -OutFile $zipPath -UseBasicParsing -TimeoutSec 180
    Expand-Archive -LiteralPath $zipPath -DestinationPath $toolsDir -Force
    Remove-Item -LiteralPath $zipPath -Force
} catch {
    Write-Host "  Gagal mengunduh otomatis: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host '  Unduh manual dari https://ngrok.com/download (Windows, amd64),' -ForegroundColor Yellow
    Write-Host "  lalu simpan ngrok.exe ke: $ngrokExe" -ForegroundColor Yellow
    exit 1
}

if (-not (Test-Ngrok $ngrokExe)) {
    Write-Host '  Unduhan selesai tetapi ngrok.exe tidak bisa dijalankan.' -ForegroundColor Red
    exit 1
}

Write-Host ''
Write-Host '  Langkah terakhir (wajib sekali saja):' -ForegroundColor Cyan
Write-Host '    .\tools\ngrok\ngrok.exe config add-authtoken <TOKEN_KAMU>'
Write-Host ''
Write-Host '  Token didapat dari https://dashboard.ngrok.com/get-started/your-authtoken' -ForegroundColor Gray
Write-Host '  Jangan bagikan token ini dan jangan commit ke Git.' -ForegroundColor Yellow
Write-Host '  Setelah itu cukup jalankan:  .\run-ngrok.bat' -ForegroundColor Green
Write-Host ''
