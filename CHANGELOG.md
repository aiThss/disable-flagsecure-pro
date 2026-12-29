# Changelog

All notable changes to **Disable FlagSecure Pro** are documented in this file.

## [1.2.0] - 2026-12-30

### Added
- **Redesigned Liquid Glass UI** inspired by the Indigo Pocket design system (neutral `#101010` dark canvas, stitched Indigo Hero card, translucent clear & tinted 48dp glass pill controls, subtle local spring motion with zero full-screen distortion).
- **Generic Searchable App Picker** in Scope Manager (`+ Browse & Add Apps to Scope`) allowing users to search, filter, and add any installed app to Xposed scope via `XposedService.requestScope` without hardcoded app lists.
- **One-Tap GitHub Issue Reporting & Diagnostics Copy** directly inside both the module and test app.
- **Upgraded FlagSecure Test Suite v1.2.0**: Added Test #7 (`MediaStore ContentObserver` + `FileObserver` on Screenshots) and an automated **Quick Readiness & Missing Requirements** checklist.
- **Open-Source Release Documentation**: Added `GPL-3.0` `LICENSE`, English `README.md`, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, and structured GitHub Issue templates.

### Changed
- Removed hardcoded third-party app shortcuts in favor of the universal app picker.
- Documented **Zygisk Next + JingMatrix Vector v2.2+** as the recommended Android 17 stack.

## [1.1.0] - 2026-12-30

### Added
- Layer #9 (`KEY_MEDIA_STEALTH`): Client-side suppression of screenshot-directory `FileObserver.startWatching()` and live `MediaStore` `ContentObserver` registration for scoped apps (preserving `ContentResolver.query()` for normal gallery usage).
- `HOOKED_METHODS` deduplication to prevent duplicate boot-classpath hooks when host processes (`SystemUI`, `OplusAppPlatform`) load secondary plugin APKs.

## [1.0.0] - 2026-12-30

### Added
- Initial dual-API Xposed module (`libxposed` API 101/102 + Legacy API 82 fallback) engineered for Android 17 (API 37) and ColorOS / OxygenOS 17.
- Full bypass for `ScreenCaptureInternal$ScreenshotHardwareBuffer`, `OplusScreenCapture`, `OplusWindowDumpUtils`, `OplusMirage*` privacy protection, `SecurePay` recorder kill guard, Android 15–17 `SensitiveContentProtectionManagerService`, 6-arg `DisplayControl.createVirtualDisplay`, Recents blackout, and API 34/35 capture/recording detection callbacks.
- Companion 6-in-1 Test APK and automated ADB verification scripts.
