# Changelog

All notable changes to **Disable FlagSecure Pro** are documented in this file.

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
