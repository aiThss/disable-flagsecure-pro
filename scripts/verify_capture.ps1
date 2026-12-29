$ErrorActionPreference = "Continue"
$root = Split-Path -Parent $PSScriptRoot
$outDir = "$root\test_results"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  KIEM TRA TU DONG 6 CO CHE CHAN CHUP - ONEPLUS 15 A17" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# Wake screen if needed
adb shell "input keyevent KEYCODE_WAKEUP" | Out-Null

# Record newest ColorOS screenshot before test
$beforeFiles = @((adb shell "ls -1t /sdcard/Pictures/Screenshots/ 2>/dev/null") | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne "" })
$beforeLatest = if ($beforeFiles.Count -gt 0) { $beforeFiles[0] } else { "" }
$beforeCount = $beforeFiles.Count
Write-Host "[1/5] Truoc test: $beforeCount anh trong Screenshots (moi nhat: $beforeLatest)"

# Launch Test APK with ALL 6 protections ON
Write-Host "[2/5] Mo FlagSecure Test A17 (FLAG_SECURE + SurfaceView.setSecure + Recents + Sensitive + Callbacks)..."
adb shell "am force-stop com.oneplus15.flagsecuretest" | Out-Null
adb shell "logcat -c"
adb shell "am start -n com.oneplus15.flagsecuretest/.MainActivity --ez flag_secure true --ez surface_secure true --ez block_recents true --ez sensitive true" | Out-Null
Start-Sleep -Seconds 2

# Test A: ADB screencap
Write-Host "[3/5] Test A: Chup qua adb screencap..."
adb shell "screencap -p /data/local/tmp/verify_adb.png"
adb pull /data/local/tmp/verify_adb.png "$outDir\verify_adb.png" | Out-Null

# Test B: ColorOS native screenshot (KEYCODE_SYSRQ = 120)
Write-Host "[4/5] Test B: Kich hoat chup man hinh goc ColorOS (com.oplus.screenshot)..."
adb shell "input keyevent 120"
$newShotSaved = $false
$latestShot = ""
for ($i = 0; $i -lt 6; $i++) {
    Start-Sleep -Seconds 1
    $afterFiles = @((adb shell "ls -1t /sdcard/Pictures/Screenshots/ 2>/dev/null") | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne "" })
    if ($afterFiles.Count -gt 0 -and ($afterFiles[0] -ne $beforeLatest -or $afterFiles.Count -gt $beforeCount)) {
        $latestShot = $afterFiles[0]
        $newShotSaved = $true
        break
    }
}

$colorOsSizeKB = 0
if ($newShotSaved -and $latestShot) {
    Start-Sleep -Milliseconds 500
    adb pull "/sdcard/Pictures/Screenshots/$latestShot" "$outDir\verify_coloros_latest.jpg" | Out-Null
    if (Test-Path "$outDir\verify_coloros_latest.jpg") {
        $colorOsSizeKB = [Math]::Round((Get-Item "$outDir\verify_coloros_latest.jpg").Length / 1024.0, 1)
    }
}

# Test C: Screen recording (VirtualDisplay + API 35 ScreenRecordingCallback)
Write-Host "[5/5] Test C: Quay man hinh 2 giay (screenrecord / VirtualDisplay + Callback API 35)..."
adb shell "screenrecord --time-limit 2 --bit-rate 4000000 /data/local/tmp/verify_rec.mp4" 2>$null | Out-Null
adb pull /data/local/tmp/verify_rec.mp4 "$outDir\verify_rec.mp4" 2>$null | Out-Null
adb shell "rm -f /data/local/tmp/verify_rec.mp4 /data/local/tmp/verify_adb.png" | Out-Null
$recSizeKB = if (Test-Path "$outDir\verify_rec.mp4") { [Math]::Round((Get-Item "$outDir\verify_rec.mp4").Length / 1024.0, 1) } else { 0 }

# Check callback detection logs (strict boolean cast)
$cbLogs = @((adb shell "logcat -d -s FlagSecureTestA17:*") | ForEach-Object { "$_" })
$callbackFired = [bool](($cbLogs | Where-Object { $_ -match "CALLBACK_FIRED" }).Count -gt 0)

# Analyze pixels of verify_adb.png (top window area + bottom SurfaceView area)
$pyCheck = @'
import struct, zlib, sys

def analyze_png(path):
    raw = open(path, 'rb').read()
    pos = 8; idat = bytearray(); w = h = bit_depth = color_type = 0
    while pos < len(raw):
        ln, ctype = struct.unpack('>I4s', raw[pos:pos+8])
        chunk = raw[pos+8:pos+8+ln]
        if ctype == b'IHDR':
            w, h, bit_depth, color_type = struct.unpack('>IIBB', chunk[:10])
        elif ctype == b'IDAT':
            idat.extend(chunk)
        pos += 12 + ln
    data = zlib.decompress(bytes(idat))
    bpp = 4 if color_type == 6 else 3
    stride = w * bpp
    prev = bytearray(stride)
    rows = []
    off = 0
    for y in range(h):
        ftype = data[off]; off += 1
        row = bytearray(data[off:off+stride]); off += stride
        if ftype == 1:
            for i in range(bpp, stride): row[i] = (row[i] + row[i-bpp]) & 0xff
        elif ftype == 2:
            for i in range(stride): row[i] = (row[i] + prev[i]) & 0xff
        elif ftype == 3:
            for i in range(stride):
                a = row[i-bpp] if i >= bpp else 0
                row[i] = (row[i] + ((a + prev[i]) >> 1)) & 0xff
        elif ftype == 4:
            for i in range(stride):
                a = row[i-bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i-bpp] if i >= bpp else 0
                p = a + b - c
                pa, pb, pc = abs(p-a), abs(p-b), abs(p-c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                row[i] = (row[i] + pr) & 0xff
        rows.append(row)
        prev = row

    def region_nonblack(y0_pct, y1_pct):
        y0, y1 = int(h * y0_pct), int(h * y1_pct)
        total = nonblack = 0
        for y in range(y0, y1, 8):
            r = rows[y]
            for x in range(int(w*0.1), int(w*0.9), 8):
                idx = x * bpp
                if r[idx] > 10 or r[idx+1] > 10 or r[idx+2] > 10:
                    nonblack += 1
                total += 1
        return (nonblack * 100.0 / total) if total else 0.0

    win_pct = region_nonblack(0.12, 0.45)
    surf_pct = region_nonblack(0.45, 0.72)
    print(f"ADB_PNG_RES={w}x{h}")
    print(f"ADB_WINDOW_VISIBLE_PCT={win_pct:.1f}")
    print(f"ADB_SURFACE_VISIBLE_PCT={surf_pct:.1f}")

analyze_png(sys.argv[1])
'@
$pyPath = "$outDir\_check_png.py"
Set-Content -Path $pyPath -Value $pyCheck -Encoding UTF8
$pxOut = python $pyPath "$outDir\verify_adb.png"

Write-Host ""
Write-Host "================ KET QUA KIEM TRA ================" -ForegroundColor Yellow
$pxOut | ForEach-Object { Write-Host "  $_" }
Write-Host "  COLOROS_NEW_SCREENSHOT_SAVED = $newShotSaved ($latestShot, ${colorOsSizeKB} KB)"
Write-Host "  SCREENRECORD_MP4_SAVED       = $($recSizeKB -gt 20) (${recSizeKB} KB)"
Write-Host "  APP_DETECTED_CALLBACK        = $callbackFired (False = CHONG PHAT HIEN TOT)"
Write-Host "==================================================" -ForegroundColor Yellow
Write-Host "Anh & video ket qua luu tai: $outDir"
