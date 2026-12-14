@echo off
REM ============================================================
REM  Trifhop - pintasan satu klik untuk tunnel.ps1
REM ------------------------------------------------------------
REM  run-ngrok.bat              -> Laravel + scheduler + ngrok
REM  run-ngrok.bat -Lan         -> Laravel + scheduler (LAN saja)
REM  run-ngrok.bat -Stop        -> hentikan semua proses
REM  run-ngrok.bat -Status      -> lihat alamat publik aktif
REM ============================================================

setlocal
cd /d "%~dp0"
title Trifhop Dev Runner

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tunnel.ps1" %*

if errorlevel 1 (
    echo.
    echo   Skrip berhenti dengan error. Baca pesan di atas.
    pause
)

endlocal
