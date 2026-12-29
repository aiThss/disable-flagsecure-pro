<div align="center">

# Disable FlagSecure Pro

**Next-generation Xposed module engineered for Android 14–17 & ColorOS / OxygenOS 17 — by [aiThs](https://github.com/aiThss)**

Unblock screenshots, screen recording, Recents thumbnails, VirtualDisplay casting, OEM privacy shields, and capture detection callbacks — with a refractive **Liquid Prism** UI, **Prism Shutter Unlock** Adaptive Icons (including Material You monochrome), live `RemotePreferences`, and one-tap JSON diagnostics export.

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-4656C6.svg)](LICENSE)
[![Package](https://img.shields.io/badge/Package-cloud.aiths.disableflagsecurepro-2B3675.svg)](module/AndroidManifest.xml)
[![Android](https://img.shields.io/badge/Android-14%20--%2017%20(API%2034--37)-63D67C.svg)](https://developer.android.com/)
[![libxposed API](https://img.shields.io/badge/libxposed-API%20101%2F102%20%2B%20Legacy%2082-A9BCFF.svg)](https://github.com/libxposed/api)
[![GitHub Release](https://img.shields.io/github/v/release/aiThss/disable-flagsecure-pro?color=23C492)](https://github.com/aiThss/disable-flagsecure-pro/releases)
[![GitHub Issues](https://img.shields.io/github/issues/aiThss/disable-flagsecure-pro?color=A9BCFF)](https://github.com/aiThss/disable-flagsecure-pro/issues)

</div>

---

## Why Disable FlagSecure Pro?

Legacy `FLAG_SECURE` modules (such as DisableFlagSecure v5.0.1) silently break on **Android 17 (API 37)** and **ColorOS / OxygenOS 17** due to framework and OEM changes:

1. **`ScreenCapture$ScreenshotHardwareBuffer` was removed in Android 17** and migrated to `android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer`. Unupdated modules swallow `ClassNotFoundException`, causing `containsSecureLayers()` to always return `true` so native screenshot and screen recorder apps discard the captured buffer.
2. **New Android 17 `CaptureArgs` policies**: `mSecureContentPolicy`, `mProtectedContentPolicy`, and `mUid` (`long`, not `int`) must be patched on both `ScreenCaptureInternal` and `OplusScreenCapture$CaptureArgs$Builder`.
3. **ColorOS / OxygenOS 17 Privacy & Mirage Stack**: `OplusWindowDumpUtils.isSecureWindow()` inspects `LayoutParams.flags` directly (bypassing `WindowState.isSecureLocked()`), while `OplusMirageWindowPrivacyProtectionManager`, `ScreenProtectionController`, `WindowStateAnimatorExtImpl`, and `com.oplus.securepay` actively blackout or terminate capture sessions.
4. **Android 15–17 Sensitive Content Protection**: `SensitiveContentProtectionManagerService` and `SensitiveContentPackages` independently redact OTPs and views marked `CONTENT_SENSITIVITY_SENSITIVE`.
5. **Android 17 `DisplayControl.createVirtualDisplay` overloads**: Added 6-argument and native overloads missed by legacy 2-argument hooks.
6. **Multi-layer capture detection**: Modern apps combine Android 14+ `ScreenCaptureCallback`, Android 15+ `ScreenRecordingCallback`, and client-side `MediaStore` `ContentObserver` / `FileObserver` listeners.

---

## Recommended Root & Xposed Stack

| Component | Recommended | Notes |
| :--- | :--- | :--- |
| **Root Manager** | KernelSU Next / Magisk / APatch | Verified on KernelSU Next (Android 17 / GKI 6.12) |
| **Zygisk Implementation** | **Zygisk Next** (`v1.5+`) | Clean unmount & low detection footprint |
| **Xposed Framework** | **JingMatrix Vector** (`v2.2+`) | Native `libxposed` API 101/102 + `RemotePreferences` |
| **Fallback Compatibility** | Legacy Xposed API 82 | Bundled automatically for older LSPosed forks (Android 14–16) |

---

## Architecture: Always-On Core + 5 Optional Controls

### Always-On Core Engine (Automatic)
Essential bypasses run automatically with zero configuration clutter:
- **Android 17 & Oplus Capture Core**: `ScreenCaptureInternal.nativeCaptureDisplay/Layers`, `ScreenCaptureInternal$ScreenshotHardwareBuffer`, `ScreenCaptureParams`, `OplusScreenCapture`, `OplusWindowManagerService.getScreenShotResult`.
- **ColorOS / OxygenOS 17 Privacy Stack**: `OplusLongshotMainWindow`, `OplusWindowDumpUtils`, `OplusMirageWindowPrivacyProtectionManager`, `ScreenProtectionController`, `WindowStateAnimatorExtImpl`, `OplusMirageDisplay*`, and `com.oplus.securepay` recorder kill guard.
- **Sensitive Content & OTP Bypass**: `SensitiveContentProtectionManagerService`, `SensitiveContentPackages`, and capture-block toasts (Android 15–17).
- **Screen Recording & VirtualDisplay**: `DisplayControl.createVirtualDisplay` (2-arg & 6-arg + native) and `VirtualDisplayAdapter`.
- **Per-App Client Hooks**: Safe, non-crashing `Window.FLAG_SECURE`, `SurfaceView.setSecure`, and `setContentSensitivity` stripping for apps you explicitly add to Scope.

### Optional Live Controls (via `RemotePreferences`, No Reboot Required)

| # | Toggle | Default | Why It's Configurable |
| :-: | :--- | :-: | :--- |
| **01** | **Root-Level Unsecure Surfaces** | ON | Clears SurfaceFlinger secure flags for `adb screencap`, `scrcpy`, and 3rd-party recorders. Disable only if a DRM player requires secure surfaces. |
| **02** | **Unblock Recents Thumbnails** | ON | Displays app previews in Recents instead of blacking them out. Disable if you want multitasking cards hidden for shoulder-surfing privacy. |
| **03** | **Block Capture Callbacks (API 34/35+)** | ON | Suppresses `ScreenCaptureCallback` & `ScreenRecordingCallback` system-wide in `system_server` and `SystemUI`. |
| **04** | **MediaStore & FileObserver Stealth** | ON | Suppresses screenshot-folder `FileObserver` & live `MediaStore` `ContentObserver` in user-scoped apps (keeps `ContentResolver.query()` intact so normal gallery photo picking works). |
| **05** | **Disable Safe Volume Warnings** | OFF | Opt-in toggle that suppresses headphone Safe Media Volume dialogs, Android 14–17 CSD hearing-dose popups, ColorOS `SafetyWarningRepository` wake/vibration alerts, and automatic volume lowering on wired & Bluetooth audio (`SoundDoseHelper`, `AudioServiceExtImpl`, `SystemUI`). |

---

## Installation & Scope Setup

1. Download **`DisableFlagSecurePro-v1.5.0.apk`** (package `cloud.aiths.disableflagsecurepro`) — and optionally **`FlagSecureTestSuite-v1.5.0.apk`** (`cloud.aiths.flagsecuretest`) — from [**Releases**](https://github.com/aiThss/disable-flagsecure-pro/releases).
2. Install the APK and open **Vector Manager** (or LSPosed Manager).
3. Disable or uninstall any older conflicting `DisableFlagSecure` module (including pre-1.4.0 `com.oneplus15.flagsecurepro`).
4. Enable **Disable FlagSecure Pro** and select the recommended **Core System Scope**:
   - `system` (System Framework)
   - `com.android.systemui`
   - `com.oplus.screenshot` *(ColorOS / OxygenOS / RealmeUI)*
   - `com.oplus.screenrecorder` *(ColorOS / OxygenOS / RealmeUI)*
   - `com.oplus.appplatform` *(ColorOS / OxygenOS / RealmeUI)*
   - `com.oplus.securepay` *(ColorOS / OxygenOS / RealmeUI)*
5. **Reboot** once to activate `system_server` hooks.
6. *(Optional — Per-App Stealth)* Open **Disable FlagSecure Pro** → tap **`+ Add App`** to search and add any installed app needing client-side `MediaStore`/`FileObserver` stealth. Force-stop and reopen the selected app(s) — no reboot required.

> **Tip for banking & security-sensitive apps:** Keep banking apps **out** of Xposed scope. Core system hooks unblock captures without injecting into third-party app processes.

---

## Quick Verification Suite (`FlagSecureTestSuite`)

Verify all **7 protection & detection mechanisms** in 5 seconds with an automatic **Quick Readiness & Missing Requirements** checklist and `.json` report export:

1. `Window.FLAG_SECURE` (4-color high-contrast verification bar)
2. `SurfaceView.setSecure(true)` (4-quadrant high-contrast secure surface)
3. `Activity.setRecentsScreenshotEnabled(false)`
4. `View.setContentSensitivity(CONTENT_SENSITIVITY_SENSITIVE)` (Android 15–17 OTP box)
5. `Activity.registerScreenCaptureCallback` (API 34+ live hit counter)
6. `WindowManager.addScreenRecordingCallback` (API 35+ live state & counter)
7. `MediaStore` `ContentObserver` + `FileObserver` on `Pictures/Screenshots`

---

## Bug Reports & JSON Diagnostics Export

Encountered a blocked screen or a new OEM/Android update?

1. Open **Disable FlagSecure Pro** → tap **Export Diagnostic Log (.json)**.
   - Saves `Download/flagsecure-pro-report-YYYYMMDD-HHmmss.json` (zero storage permissions needed via `MediaStore.Downloads`) and opens the Share sheet.
   - Captures device/ROM build properties, Xposed API & scope, OEM package versions, recent module logcat, and **reflected framework/OEM capture class method & field signatures**.
2. Open a [**Bug Report Issue**](https://github.com/aiThss/disable-flagsecure-pro/issues/new?template=bug_report.yml) and attach or paste the exported `.json` file.

---

## Building from Source

Requires JDK 17, Android SDK (`android-37.0` + `build-tools 36.0.0`), and Python 3:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build_all.ps1
```

---

## Disclaimer & License

Provided strictly for educational, accessibility, UI testing, and personal device ownership purposes.
Licensed under the [**GNU General Public License v3.0 (GPL-3.0)**](LICENSE). Copyright © 2026 [**aiThs**](https://github.com/aiThss).
