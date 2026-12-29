@echo off
chcp 65001 >nul
title Build va Cai Dat FlagSecure Pro A17 + Test APK
cd /d "%~dp0"
echo === Build FlagSecureProA17.apk va FlagSecureTestA17.apk ===
powershell -ExecutionPolicy Bypass -File "%~dp0scripts\build_all.ps1"
if errorlevel 1 (
    echo [LOI] Build that bai!
    pause
    exit /b 1
)
echo.
echo === Cai dat len OnePlus 15 qua ADB ===
adb install -r "%~dp0dist\FlagSecureProA17.apk"
adb install -r "%~dp0dist\FlagSecureTestA17.apk"
echo.
echo === Mo giao dien FlagSecure Pro A17 ===
adb shell am start -n com.oneplus15.flagsecurepro/.ui.MainActivity
echo.
echo Da xong! Neu lan dau cai, hay bat module trong LSPosed/Vector va khoi dong lai may.
pause
