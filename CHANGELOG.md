# Changelog

All notable changes to **Disable FlagSecure Pro** (by **aiThs**) are documented in this file.

## [1.5.1] - 2026-12-30

### Fixed
- **Hardware Volume Buttons with Toggle `05` (Disable Safe Volume Warnings) Enabled**: Fixed inverted boolean return value on `SoundDoseHelper.checkSafeMediaVolume`, `SoundDoseHelper.checkSafeMediaVolume_l`, and `AudioService.checkSafeMediaVolume` (`true` = safe/allowed to change volume; returning `false` caused `AudioService.adjustStreamVolume` to abort hardware volume up/down key presses while slider dragging still worked).

## [1.5.0] - 2026-12-30

### Added
- **Optional Toggle `05` — Disable Safe Volume Warnings (Default OFF / Opt-In)**:
  - Suppresses Android 14–17 Safe Media Volume & CSD hearing-dose warnings and prevents automatic volume lowering (headset plug/Bluetooth reconnect, 20h timer, RS2→RS1 dose lowering) via `SoundDoseHelper`, `SoundDoseHelper$1`, `AudioService`, `AudioService$VolumeController`, and ColorOS/OxygenOS `AudioServiceExtImpl` (`system_server`).
  - Suppresses UI warning popups and screen wake/vibration in `com.android.systemui` (`Oplus SafetyWarningRepository`, `VolumeDialogImpl`, `SafetyWarningDialogDelegate`, and `CsdWarningDialogDelegate`).
  - Fully live via `RemotePreferences` (zero extra Xposed scope needed — reuses `system` + `com.android.systemui`).
- **Diagnostics Probe Expansion**: Added `android.media.ISoundDose`, `ISoundDoseCallback`, `IVolumeController`, `OplusAudioManager`, and `audio.safemedia.*` system properties to exported `.json` diagnostics.

### Changed
- **Per-Toggle Defaults**: `Prefs.defaultValueFor(key)` & `Reset Defaults` now respect opt-in defaults (`01`–`04` ON, `05` OFF).

## [1.4.0] - 2026-12-30

### Added
- **Prism Shutter Unlock Adaptive Icons**: Full pure-Vector Android Adaptive Icons (`background` + `foreground` + Material You `monochrome`) for both **Disable FlagSecure Pro** (Cobalt/Emerald unlocked padlock inside shutter frame) and **FlagSecure Test Suite** (Violet/Amber verification checkmark inside shutter frame), plus an in-app brand icon badge in the top bar.
- **Official LSPosed / Vector Repository Compatibility**: Migrated package IDs to domain-verified **`cloud.aiths.disableflagsecurepro`** and **`cloud.aiths.flagsecuretest`** with `140-1.4.0` release versioning (`versionCode=140`, `versionName=1.4.0`).

### Changed
- **Author & Brand Attribution**: Standardized author display name to **`aiThs`** across the app UI, `LICENSE`, `README.md`, `strings.xml`, and exported JSON diagnostics (`module.author`).
- **Build Pipeline**: Updated `scripts/build_all.ps1` to compile `test-app/res` adaptive icons via `aapt2` and output versioned release APKs (`DisableFlagSecurePro-v1.4.0.apk`, `FlagSecureTestSuite-v1.4.0.apk`).

## [1.3.0] - 2026-12-30

### Added
- **Liquid Prism Hero Card** (frosted refractive dark glass over dual chromatic radial orbs with top-weighted specular glass rim) in both **Disable FlagSecure Pro** and **FlagSecure Test Suite**.
- **Structured JSON Diagnostics Export (`Export Diagnostic Log (.json)`)**: Saves machine-readable `.json` reports directly to `Download/` (zero permissions via `MediaStore.Downloads`) and opens the Android Share sheet. Includes device/OEM properties, Xposed API & scope, reflected framework/OEM capture class methods & fields, OEM package versions, and recent module logcat.
- **Lazy-Loaded App Picker Icons**: Opening `+ Add App` / `+ Browse & Add Apps to Scope` now loads instantly with on-demand icon caching.

### Changed
- **Simplified Settings to 4 Meaningful Optional Controls**: Essential Android 17 capture core, ColorOS 17 privacy/Mirage bypass, Sensitive/OTP bypass, VirtualDisplay hooks, and per-app `FLAG_SECURE`/`SurfaceView` stripping are now always active automatically; only true behavior trade-offs remain toggleable.
- **Fixed Bottom Action Buttons Layout**: Unified single-line 48dp Liquid Glass pill sizing (`Export Diagnostic Log (.json)` full-width primary + clean 2-column `Report Issue` / `GitHub Repo`) preventing text wrapping or clipping on narrow screens.
- **Cleaner Mobile-Focused Repository**: Removed Windows-only `.bat` helper scripts and redundant `.aar` archives from git tracking.

## [1.2.0] - 2026-12-30

### Added
- Generic searchable installed App Picker in Scope Manager (`XposedService.requestScope`).
- Companion 7-in-1 Test Suite with MediaStore/FileObserver test and Quick Readiness checklist.
- GPL-3.0 `LICENSE`, English `README.md`, `SECURITY.md`, `CONTRIBUTING.md`, and GitHub Issue templates.

## [1.1.0] - 2026-12-30

### Added
- Client-side `MediaStore` `ContentObserver` & screenshot `FileObserver` stealth for user-scoped apps.
- `HOOKED_METHODS` deduplication for plugin-loading host processes (`SystemUI`, `OplusAppPlatform`).

## [1.0.0] - 2026-12-30

### Added
- Initial dual-API Xposed module (`libxposed` API 101/102 + Legacy API 82) for Android 17 (API 37) and ColorOS / OxygenOS 17.
