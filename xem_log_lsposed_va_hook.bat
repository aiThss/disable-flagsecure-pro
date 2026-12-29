@echo off
chcp 65001 >nul
title Xem Log LSPosed va Hook FlagSecure Pro A17
cd /d "%~dp0"
powershell -ExecutionPolicy Bypass -File "%~dp0scripts\check_logs.ps1"
pause
