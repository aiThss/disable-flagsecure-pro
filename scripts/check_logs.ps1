$ErrorActionPreference = "Continue"
Write-Host "=== KIEM TRA LOG HOOK FlagSecureA17 & LSPOSED / VECTOR ===" -ForegroundColor Cyan
Write-Host "--- 1. Live Logcat FlagSecureA17 ---" -ForegroundColor Yellow
adb shell "logcat -d -s FlagSecureA17:* | tail -n 40"

Write-Host ""
Write-Host "--- 2. Boot-time Hooks (KernelSU logcat + Vector modules) ---" -ForegroundColor Yellow
$sh = @'
id
echo "=== MODULES ==="
for d in /data/adb/modules/*; do
    echo "[$(basename "$d")] $(grep -E '^(name|version)=' "$d/module.prop" 2>/dev/null | tr '\n' ' ')"
done
echo "=== BOOT system_server FlagSecureA17 ==="
grep -F "FlagSecureA17" /data/adb/ksu/log/logcat.log 2>/dev/null | head -n 30
echo "=== VECTOR MODULE LOG ==="
cat /data/adb/lspd/log/modules_*.log 2>/dev/null | tail -n 30
'@
$sh = $sh -replace "`r`n", "`n"
$tmpSh = Join-Path $env:TEMP "check_flagsecure_logs.sh"
[System.IO.File]::WriteAllText($tmpSh, $sh)
adb push $tmpSh /data/local/tmp/check_flagsecure_logs.sh 2>$null | Out-Null
$suOut = adb shell "su -c 'sh /data/local/tmp/check_flagsecure_logs.sh'" 2>&1
adb shell "rm -f /data/local/tmp/check_flagsecure_logs.sh" 2>$null | Out-Null
if ($LASTEXITCODE -ne 0 -or ($suOut -match "inaccessible or not found")) {
    Write-Host "Chua cap quyen Root (su) cho Shell tren app quan ly Root (KernelSU/SukiSU/Magisk/APatch)." -ForegroundColor Red
} else {
    $suOut | ForEach-Object { Write-Host $_ }
}
