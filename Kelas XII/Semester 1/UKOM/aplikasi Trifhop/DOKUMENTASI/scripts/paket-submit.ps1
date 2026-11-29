[CmdletBinding()]
param(
    [string]$OutputPath,
    [switch]$IncludeVendor,
    [switch]$IncludeDatabase,
    [switch]$SkipApk,
    [switch]$Force
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if (-not (Test-Path -LiteralPath (Join-Path $root 'trifhop\artisan'))) {
    throw "Root proyek tidak ditemukan. Jalankan script dari folder DOKUMENTASI/scripts."
}
if ([string]::IsNullOrWhiteSpace($OutputPath)) {
    $OutputPath = Join-Path $root 'DOKUMENTASI\submission\Trifhop-UKK.zip'
}
$OutputPath = [IO.Path]::GetFullPath($OutputPath)
if ((Test-Path -LiteralPath $OutputPath) -and -not $Force) {
    throw "File tujuan sudah ada: $OutputPath. Gunakan -Force untuk menimpa."
}

$outputDir = Split-Path -Parent $OutputPath
New-Item -ItemType Directory -Path $outputDir -Force | Out-Null
$stage = Join-Path ([IO.Path]::GetTempPath()) ('trifhop-submit-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $stage -Force | Out-Null

$excludeDirs = @(
    (Join-Path $root '.git'),
    (Join-Path $root 'trifhop\node_modules'),
    (Join-Path $root 'trifhop\bootstrap\cache'),
    (Join-Path $root 'trifhop\storage\logs'),
    (Join-Path $root 'trifhop\storage\framework\cache'),
    (Join-Path $root 'trifhop\storage\framework\sessions'),
    (Join-Path $root 'trifhop\storage\framework\views'),
    (Join-Path $root 'frontend apk\.gradle'),
    (Join-Path $root 'frontend apk\app\build'),
    (Join-Path $root 'frontend apk\build'),
    (Join-Path $root 'frontend apk\.idea'),
    (Join-Path $root 'e2e\node_modules'),
    (Join-Path $root 'e2e\test-results'),
    (Join-Path $root 'e2e\playwright-report'),
    (Join-Path $root 'e2e\blob-report'),
    (Join-Path $root 'DOKUMENTASI\submission')
)
if (-not $IncludeVendor) { $excludeDirs += (Join-Path $root 'trifhop\vendor') }

# Backup lama dan crash log tidak perlu masuk paket.
$excludeDirs += @(Get-ChildItem -LiteralPath $root -Directory -Force -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -like '.batch*_backup_*' } |
    Select-Object -ExpandProperty FullName)

$excludeFiles = @(
    '.env', '.env.backup', '.env.production', '.env.local',
    '*.log', 'hs_err_pid*.log', 'replay_pid*.log',
    'local.properties', 'Thumbs.db', '.DS_Store'
)
if (-not $IncludeDatabase) { $excludeFiles += 'database.sqlite' }

try {
    Write-Host "Menyalin proyek ke folder sementara..."
    $robocopyArgs = @($root, $stage, '/MIR', '/NFL', '/NDL', '/NJH', '/NJS', '/NP', '/XD') + $excludeDirs + @('/XF') + $excludeFiles
    & robocopy @robocopyArgs | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "Robocopy gagal dengan kode $LASTEXITCODE." }

    # Pastikan tidak ada file .env yang lolos, tetapi .env.example tetap disertakan.
    Get-ChildItem -LiteralPath $stage -Recurse -Force -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -eq '.env' -or ($_.Name -like '.env.*' -and $_.Name -ne '.env.example') } |
        Remove-Item -Force

    # Direktori runtime yang dibutuhkan Laravel tetapi tidak boleh membawa cache/log.
    foreach ($relative in @(
        'trifhop\bootstrap\cache',
        'trifhop\storage\logs',
        'trifhop\storage\framework\cache',
        'trifhop\storage\framework\sessions',
        'trifhop\storage\framework\views'
    )) {
        New-Item -ItemType Directory -Path (Join-Path $stage $relative) -Force | Out-Null
    }

    if (-not $SkipApk) {
        $apk = Join-Path $root 'frontend apk\app\build\outputs\apk\debug\app-debug.apk'
        if (Test-Path -LiteralPath $apk) {
            $artifactDir = Join-Path $stage 'ARTEFAK'
            New-Item -ItemType Directory -Path $artifactDir -Force | Out-Null
            Copy-Item -LiteralPath $apk -Destination (Join-Path $artifactDir 'Trifhop-debug.apk') -Force
            (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash |
                Set-Content -LiteralPath (Join-Path $artifactDir 'Trifhop-debug.sha256') -Encoding ASCII
        }
    }

    $leaks = Get-ChildItem -LiteralPath $stage -Recurse -Force -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -eq '.env' -or ($_.Name -like '.env.*' -and $_.Name -ne '.env.example') }
    if ($leaks) { throw "File rahasia masih ada di staging: $($leaks.FullName -join ', ')" }

    if (Test-Path -LiteralPath $OutputPath) { Remove-Item -LiteralPath $OutputPath -Force }
    Write-Host "Membuat ZIP..."
    Compress-Archive -Path (Join-Path $stage '*') -DestinationPath $OutputPath -CompressionLevel Optimal

    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [IO.Compression.ZipFile]::OpenRead($OutputPath)
    try {
        $zipLeaks = @($zip.Entries | Where-Object {
            $_.FullName -match '(^|[\\/])\.env$' -or
            ($_.FullName -match '(^|[\\/])\.env\.' -and $_.FullName -notmatch '\.env\.example$')
        })
        if ($zipLeaks.Count -gt 0) { throw "ZIP masih berisi file rahasia: $($zipLeaks.FullName -join ', ')" }
        $entryCount = $zip.Entries.Count
    } finally {
        $zip.Dispose()
    }

    $size = [math]::Round((Get-Item -LiteralPath $OutputPath).Length / 1MB, 1)
    Write-Host ""
    Write-Host "Selesai: $OutputPath"
    Write-Host "Ukuran: $size MB | Entri: $entryCount"
    Write-Host "Pemeriksaan: tidak ada .env di staging maupun ZIP."
} finally {
    if (Test-Path -LiteralPath $stage) { Remove-Item -LiteralPath $stage -Recurse -Force -ErrorAction SilentlyContinue }
}