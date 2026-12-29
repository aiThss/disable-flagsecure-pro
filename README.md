<div align="center">

# Disable FlagSecure Pro

**Next-generation Xposed module engineered for Android 14–17 & ColorOS / OxygenOS 17**

Unblock screenshots, screen recording, Recents thumbnails, VirtualDisplay casting, OEM privacy shields, and screenshot/recording detection callbacks — with live `RemotePreferences` controls and zero forced injection into sensitive apps.

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-4656C6.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-14%20--%2017%20(API%2034--37)-63D67C.svg)](https://developer.android.com/)
[![libxposed API](https://img.shields.io/badge/libxposed-API%20101%2F102%20%2B%20Legacy%2082-F2B233.svg)](https://github.com/libxposed/api)
[![GitHub Issues](https://img.shields.io/github/issues/aiThss/disable-flagsecure-pro?color=A9BCFF)](https://github.com/aiThss/disable-flagsecure-pro/issues)

</div>

---

## Why Disable FlagSecure Pro?

Legacy `FLAG_SECURE` modules (such as DisableFlagSecure v5.0.1) silently break on **Android 17 (API 37)** and **ColorOS / OxygenOS 17** because of structural framework and OEM changes:

1. **`ScreenCapture$ScreenshotHardwareBuffer` was removed in Android 17** and migrated to `android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer`. Unupdated modules swallow `ClassNotFoundException`, causing `containsSecureLayers()` to always return `true` so native screenshot and screen recorder apps discard the captured buffer.
2. **New Android 17 `CaptureArgs` policies**: `mSecureContentPolicy`, `mProtectedContentPolicy`, and `mUid` (`long`, not `int`) must be patched on both `ScreenCaptureInternal` and `OplusScreenCapture$CaptureArgs$Builder`.
3. **ColorOS / OxygenOS 17 Privacy & Mirage Stack**: `OplusWindowDumpUtils.isSecureWindow()` inspects `LayoutParams.flags` directly (bypassing `WindowState.isSecureLocked()`), while `OplusMirageWindowPrivacyProtectionManager`, `ScreenProtectionController`, `WindowStateAnimatorExtImpl`, and `com.oplus.securepay` actively blackout or kill capture sessions.
4. **Android 15–17 Sensitive Content Protection**: `SensitiveContentProtectionManagerService` and `SensitiveContentPackages` independently redact OTPs and views marked `CONTENT_SENSITIVITY_SENSITIVE`.
5. **Android 17 `DisplayControl.createVirtualDisplay` overloads**: Added 6-argument and native overloads missed by older 2-argument hooks.
6. **Client-side detection & safe scoping**: Many modern apps combine Android 14+ `ScreenCaptureCallback`, Android 15+ `ScreenRecordingCallback`, and client-side `MediaStore` `ContentObserver` / `FileObserver` listeners.

---

## Recommended Root & Xposed Stack

For best stability and full **Android 17 (API 37)** support:

| Component | Recommended | Notes |
| :--- | :--- | :--- |
| **Root Manager** | KernelSU Next / Magisk / APatch | Verified on KernelSU Next (Android 17 / GKI 6.12) |
| **Zygisk Implementation** | **Zygisk Next** (`v1.5+`) | Clean unmount & low detection footprint |
| **Xposed Framework** | **JingMatrix Vector** (`v2.2+`) | Native `libxposed` API 101/102 + `RemotePreferences` |
| **Fallback Compatibility** | Legacy Xposed API 82 | Bundled automatically for older LSPosed forks (Android 14–16) |

---

## Features & 9 Live Protection Layers

Every layer can be toggled live from the in-app **Liquid Glass** control UI via `RemotePreferences` (no reboot required after initial activation):

| # | Protection Layer | What It Handles |
| :-: | :--- | :--- |
| **01** | **Android 17 & Oplus Capture Core** | Hooks `ScreenCaptureInternal.nativeCaptureDisplay/Layers`, `ScreenCaptureInternal$ScreenshotHardwareBuffer.containsSecureLayers/createFromNative`, `ScreenCaptureParams`, `OplusScreenCapture`, and `OplusWindowManagerService.getScreenShotResult`. |
| **02** | **Root-Level Unsecure Surfaces** | Enables `WindowManagerService.getDisableSecureWindows()` and clears `WindowState.isSecureLocked/setSecureLocked` + `WindowStateExtImpl`. |
| **03** | **ColorOS / OxygenOS 17 Privacy Stack** | Bypasses `OplusLongshotMainWindow`, `OplusWindowDumpUtils`, `OplusMirageWindowPrivacyProtectionManager`, `ScreenProtectionController`, `WindowStateAnimatorExtImpl`, `OplusMirageDisplay*`, and blocks `com.oplus.securepay` from force-stopping screen recorders. |
| **04** | **Sensitive Content & OTP Protection** | Bypasses `SensitiveContentProtectionManagerService`, `SensitiveContentPackages`, and capture-block toast notifications (Android 15–17). |
| **05** | **Screen Recording & VirtualDisplay** | Forces secure capture support on `DisplayControl.createVirtualDisplay` (2-arg & 6-arg), `nativeCreateVirtualDisplay`, and `VirtualDisplayAdapter`. |
| **06** | **Recents Thumbnail Unblock** | Unblocks multitasking overview previews via `ActivityRecord`, `ActivityClientController`, `Task.isSecure`, and `WindowContainer.setCanScreenshot`. |
| **07** | **Anti-Detection (API 34+ & 35+)** | Suppresses `ActivityTaskManagerService.registerScreenCaptureObserver`, `WMS.notifyScreenshotListeners`, `WMS.registerScreenRecordingCallback`, `ScreenRecordingCallbackController`, `ActivityRecord.reportScreenCaptured`, and `SystemUI.ScreenshotDetectionController`. |
| **08** | **Per-App Client Hooks (Optional)** | Safe, non-crashing client-side stripping of `Window.FLAG_SECURE`, `SurfaceView.setSecure(true)`, `setContentSensitivity`, and callbacks when you explicitly scope an app. |
| **09** | **MediaStore & FileObserver Stealth** | For user-scoped apps, suppresses `FileObserver` watches on screenshot folders and live `MediaStore` `ContentObserver` registrations while leaving `ContentResolver.query()` untouched so gallery photo selection continues to work normally. |

---

## Installation & Scope Setup

1. Download **`DisableFlagSecurePro-v1.2.0.apk`** (and optionally **`FlagSecureTestSuite-v1.2.0.apk`**) from [**Releases**](https://github.com/aiThss/disable-flagsecure-pro/releases).
2. Install the APK and open **Vector Manager** (or LSPosed Manager).
3. Disable any older conflicting `DisableFlagSecure` module.
4. Enable **Disable FlagSecure Pro** and select the recommended **Core System Scope**:
   - `system` (System Framework)
   - `com.android.systemui`
   - `com.oplus.screenshot` *(ColorOS / OxygenOS / RealmeUI)*
   - `com.oplus.screenrecorder` *(ColorOS / OxygenOS / RealmeUI)*
   - `com.oplus.appplatform` *(ColorOS / OxygenOS / RealmeUI)*
   - `com.oplus.securepay` *(ColorOS / OxygenOS / RealmeUI)*
5. **Reboot** once to activate `system_server` hooks.
6. *(Optional — Per-App Stealth)* Open **Disable FlagSecure Pro** → tap **`+ Add App`** / **`+ Browse & Add Apps to Scope`** to search and add specific apps that use client-side `MediaStore` or `FileObserver` screenshot alerts. Force-stop and reopen those apps — no reboot required.

> **Tip for banking & security-sensitive apps:** Keep banking apps **out** of Xposed scope. Core system hooks (`system_server` + OEM screenshot/recorder) already unblock captures without injecting into third-party app processes.

---

## Quick Verification Suite (`FlagSecureTestSuite`)

Use the companion **FlagSecure Test Suite** APK to validate your setup in 5 seconds. It enables **7 mechanisms simultaneously** and includes an automatic **Quick Readiness & Missing Requirements** checklist:

1. `Window.FLAG_SECURE` (4-color high-contrast verification bar)
2. `SurfaceView.setSecure(true)` (4-quadrant high-contrast secure surface)
3. `Activity.setRecentsScreenshotEnabled(false)`
4. `View.setContentSensitivity(CONTENT_SENSITIVITY_SENSITIVE)` (Android 15–17 OTP box)
5. `Activity.registerScreenCaptureCallback` (API 34+ live hit counter)
6. `WindowManager.addScreenRecordingCallback` (API 35+ live state & counter)
7. `MediaStore` `ContentObserver` + `FileObserver` on `Pictures/Screenshots` (for testing optional per-app client stealth)

---

## Building from Source

### Prerequisites
- JDK 17 (e.g., Android Studio JBR 17)
- Android SDK Platform `android-37.0` (or Android 15/16+ platform JAR) and `build-tools 36.0.0`
- Python 3 (for APK archive packaging)

### Build Commands (Windows PowerShell)
```powershell
powershell -ExecutionPolicy Bypass -File scripts\build_all.ps1
```
Output APKs are generated in `dist/`:
- `dist/FlagSecureProA17.apk`
- `dist/FlagSecureTestA17.apk`

Helper scripts:
- `scripts/verify_capture.ps1` — Automated ADB + ColorOS screenshot + callback verification
- `scripts/check_logs.ps1` — Inspects live & boot-time `FlagSecureA17` and Vector/LSPosed hook logs

---

## Bug Reports & Contributing

Encountered a screen, ROM, or app that is still blocked?

1. Open **Disable FlagSecure Pro** → tap **Report Bug / Issue** (this automatically copies your ROM class probe, Android API, and framework diagnostics to clipboard).
2. Submit an issue using our [**Bug Report Template**](https://github.com/aiThss/disable-flagsecure-pro/issues/new?template=bug_report.yml).

See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md) for guidelines.

---

## Disclaimer

This software is provided strictly for **educational, accessibility, UI testing, and personal device ownership** purposes on devices you own and control. The authors take no responsibility for misuse or violation of third-party terms of service or applicable privacy laws.

## License

Licensed under the [**GNU General Public License v3.0 (GPL-3.0)**](LICENSE).
Copyright © 2026 [aiThss](https://github.com/aiThss).
