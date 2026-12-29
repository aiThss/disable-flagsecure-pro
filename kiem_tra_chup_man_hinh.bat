@echo off
chcp 65001 >nul
title Kiem Tra Tu Dong 6 Co Che Chan Chup - OnePlus 15 A17
cd /d "%~dp0"
powershell -ExecutionPolicy Bypass -File "%~dp0scripts\verify_capture.ps1"
pause
