$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$bt = "$sdk\build-tools\36.0.0"
$androidJar = "$sdk\platforms\android-37.0\android.jar"
$releaseKs = "$env:USERPROFILE\.android\aiths-flagsecure-release.keystore"
$releasePassFile = "$env:USERPROFILE\.android\aiths-flagsecure-release.pass"
$jbrBin = "C:\Program Files\Android\Android Studio\jbr\bin"

if ((Test-Path $releaseKs) -and (Test-Path $releasePassFile)) {
    $ks = $releaseKs
    $ksPass = (Get-Content $releasePassFile -Raw).Trim()
    $ksAlias = "aiths-release"
    Write-Host "Using release keystore: $ks (alias=$ksAlias)"
} else {
    $ks = "$env:USERPROFILE\.android\debug.keystore"
    $ksPass = "android"
    $ksAlias = "androiddebugkey"
    if (!(Test-Path $ks)) {
        New-Item -ItemType Directory -Force -Path "$env:USERPROFILE\.android" | Out-Null
        & "$jbrBin\keytool.exe" -genkeypair -v -keystore $ks -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
    }
    Write-Host "Using debug keystore: $ks"
}

$dist = "$root\dist"
New-Item -ItemType Directory -Force -Path $dist | Out-Null

# Read versionName dynamically from module/AndroidManifest.xml
$manifestText = Get-Content "$root\module\AndroidManifest.xml" -Raw
$verMatch = [regex]::Match($manifestText, 'android:versionName="([^"]+)"')
$ver = if ($verMatch.Success) { $verMatch.Groups[1].Value } else { "1.5.0" }

# ==============================================================================
# 1. Build Xposed Module: DisableFlagSecurePro-v<ver>.apk
# ==============================================================================
Write-Host "=== [1/2] Building DisableFlagSecurePro-v$ver.apk ==="
$mod = "$root\module"
$modOut = "$mod\build"
if (Test-Path $modOut) { Remove-Item -Recurse -Force $modOut }
New-Item -ItemType Directory -Force -Path "$modOut\stubs-classes", "$modOut\classes", "$modOut\dex", "$modOut\res-compiled" | Out-Null

# 1a. Compile Legacy Xposed API 82 compileOnly stubs
$stubFiles = Get-ChildItem "$mod\stubs" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
& "$jbrBin\javac.exe" -source 17 -target 17 -cp $androidJar -d "$modOut\stubs-classes" @stubFiles
if ($LASTEXITCODE -ne 0) { throw "Stub javac failed" }

# 1b. Compile resources with aapt2
& "$bt\aapt2.exe" compile --dir "$mod\res" -o "$modOut\res-compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

# 1c. Link resources + AndroidManifest + assets
& "$bt\aapt2.exe" link `
    -o "$modOut\unsigned.apk" `
    -I $androidJar `
    --manifest "$mod\AndroidManifest.xml" `
    -A "$mod\assets" `
    --min-sdk-version 34 `
    --target-sdk-version 37 `
    --java "$modOut\gen" `
    "$modOut\res-compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

# 1d. Compile Module Java sources (libxposed-api + legacy stubs are compileOnly; service + interface are runtime)
$cp = "$androidJar;$mod\libs\libxposed-api-101.0.1.jar;$mod\libs\libxposed-service-101.0.0.jar;$mod\libs\libxposed-interface-101.0.0.jar;$modOut\stubs-classes"
$srcFiles = Get-ChildItem "$mod\src" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
$genFiles = Get-ChildItem "$modOut\gen" -Recurse -Filter "*.java" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName
$allJava = @($srcFiles) + @($genFiles)
& "$jbrBin\javac.exe" -source 17 -target 17 -encoding UTF-8 -cp $cp -d "$modOut\classes" @allJava
if ($LASTEXITCODE -ne 0) { throw "Module javac failed" }

# 1e. Dex module classes + libxposed-service + libxposed-interface (NOT libxposed-api, NOT legacy stubs!)
$modClasses = Get-ChildItem "$modOut\classes" -Recurse -Filter "*.class" | Select-Object -ExpandProperty FullName
& "$bt\d8.bat" --min-api 34 --lib $androidJar --lib "$mod\libs\libxposed-api-101.0.1.jar" --lib "$modOut\stubs-classes" --output "$modOut\dex" `
    "$mod\libs\libxposed-service-101.0.0.jar" `
    "$mod\libs\libxposed-interface-101.0.0.jar" `
    @modClasses
if ($LASTEXITCODE -ne 0) { throw "Module d8 failed" }

# 1f. Inject classes.dex + META-INF/xposed/* into APK
python -c @"
import zipfile, os
apk = r'$modOut\unsigned.apk'
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(r'$modOut\dex\classes.dex', 'classes.dex')
    xdir = r'$mod\resources\META-INF\xposed'
    for fn in os.listdir(xdir):
        z.write(os.path.join(xdir, fn), 'META-INF/xposed/' + fn)
"@
if ($LASTEXITCODE -ne 0) { throw "APK zip packaging failed" }

# 1g. Zipalign & Sign
& "$bt\zipalign.exe" -f 4 "$modOut\unsigned.apk" "$modOut\aligned.apk"
& "$bt\apksigner.bat" sign --ks $ks --ks-pass "pass:$ksPass" --ks-key-alias $ksAlias --key-pass "pass:$ksPass" --out "$dist\DisableFlagSecurePro-v$ver.apk" "$modOut\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "Module apksigner failed" }
Copy-Item "$dist\DisableFlagSecurePro-v$ver.apk" "$dist\FlagSecureProA17.apk" -Force

# ==============================================================================
# 2. Build Test App: FlagSecureTestSuite-v<ver>.apk
# ==============================================================================
Write-Host "=== [2/2] Building FlagSecureTestSuite-v$ver.apk ==="
$test = "$root\test-app"
$testOut = "$test\build"
if (Test-Path $testOut) { Remove-Item -Recurse -Force $testOut }
New-Item -ItemType Directory -Force -Path "$testOut\classes", "$testOut\dex", "$testOut\res-compiled" | Out-Null

# 2a. Compile test-app adaptive icon & string resources
& "$bt\aapt2.exe" compile --dir "$test\res" -o "$testOut\res-compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "Test aapt2 compile failed" }

& "$bt\aapt2.exe" link `
    -o "$testOut\unsigned.apk" `
    -I $androidJar `
    --manifest "$test\AndroidManifest.xml" `
    --min-sdk-version 34 `
    --target-sdk-version 37 `
    --java "$testOut\gen" `
    "$testOut\res-compiled\res.zip"
if ($LASTEXITCODE -ne 0) { throw "Test aapt2 link failed" }

$testJava = Get-ChildItem "$test\src" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
$testGen = Get-ChildItem "$testOut\gen" -Recurse -Filter "*.java" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName
$allTestJava = @($testJava) + @($testGen)
& "$jbrBin\javac.exe" -source 17 -target 17 -encoding UTF-8 -cp $androidJar -d "$testOut\classes" @allTestJava
if ($LASTEXITCODE -ne 0) { throw "Test javac failed" }

$testClasses = Get-ChildItem "$testOut\classes" -Recurse -Filter "*.class" | Select-Object -ExpandProperty FullName
& "$bt\d8.bat" --min-api 34 --lib $androidJar --output "$testOut\dex" @testClasses
if ($LASTEXITCODE -ne 0) { throw "Test d8 failed" }

python -c "import zipfile; z=zipfile.ZipFile(r'$testOut\unsigned.apk','a',zipfile.ZIP_DEFLATED); z.write(r'$testOut\dex\classes.dex','classes.dex'); z.close()"
& "$bt\zipalign.exe" -f 4 "$testOut\unsigned.apk" "$testOut\aligned.apk"
& "$bt\apksigner.bat" sign --ks $ks --ks-pass "pass:$ksPass" --ks-key-alias $ksAlias --key-pass "pass:$ksPass" --out "$dist\FlagSecureTestSuite-v$ver.apk" "$testOut\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "Test apksigner failed" }
Copy-Item "$dist\FlagSecureTestSuite-v$ver.apk" "$dist\FlagSecureTestA17.apk" -Force

Write-Host "=== BUILD SUCCESS (v$ver) ==="
Get-ChildItem $dist -Filter "*.apk" | Format-Table Name, Length -AutoSize
