# HANDOFF — Disable FlagSecure Pro (`aiThss/disable-flagsecure-pro`)

## User Requirements (Verbatim Checklist)
- Target device: OnePlus 15 India (`CPH2745IN` / `OP611FL1`), Android 17 (API 37, REL), ColorOS / OxygenOS V17.0.0 (`CPH2745_17.0.2.301`), KernelSU Next 33355 + Zygisk Next 1.5.3 + JingMatrix Vector v2.2 (libxposed API 102).
- [x] Research why legacy DisableFlagSecure 5.0.1 fails on Android 17 / ColorOS 17 and research Android 17 LSPosed/Vector compatibility.
- [x] Build dual-API Xposed module (`libxposed` API 101/102 + Legacy API 82 fallback) covering all 9 protection/stealth layers with live `RemotePreferences`.
- [x] Redesign Module UI & Companion Test Suite UI using the Indigo Pocket (`new finance`) + Liquid Glass visual system (no full-screen wave/ripple per `d:\memory\GEMINI.md`).
- [x] Replace hardcoded app shortcuts with a generic searchable Installed App Picker (`QUERY_ALL_PACKAGES` + `XposedService.requestScope`) + one-tap GitHub Issue reporting with auto-copied diagnostics.
- [x] Upgrade Companion Test App (`FlagSecure Test Suite v1.2.0`) to 7 tests (including MediaStore `ContentObserver` + `FileObserver` stealth check) + automated Quick Readiness & Missing Requirements checklist.
- [x] Add professional open-source repository files (`LICENSE` GPL-3.0, English `README.md`, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `.github/ISSUE_TEMPLATE/*`) recommending Zygisk Next + Vector v2.2+.
- [x] Audit OnePlus 15 SELinux status (`Enforcing`, no SUSFS), mountinfo leaks (`oneplus-messages-oxygen16`, `OPlusHapticsEnhancer`, `com.locket.Locket-morphe`, `zygisk_vector/bin/dex2oat64`), EFISP compatibility, and why MBBank (`com.mbmobile`) detects root.
- [x] Push repository to `https://github.com/aiThss/disable-flagsecure-pro` and publish GitHub Release `v1.2.0` with rebuilt APKs attached.

## Current State
- Version `1.2.0` built, installed, and live-verified on OnePlus 15.
- Remote target: `https://github.com/aiThss/disable-flagsecure-pro.git` (`aiThss`, authenticated via `gh` CLI).

## Build & Verification Commands
- Build & install both APKs: `build_va_cai_dat.bat` (`scripts/build_all.ps1` + `adb install -r`).
- Automated verification: `kiem_tra_chup_man_hinh.bat` (`scripts/verify_capture.ps1`).
- Check hook logs: `xem_log_lsposed_va_hook.bat` (`scripts/check_logs.ps1`).
- Gotchas: `libxposed-api-101.0.1.jar` & `module/stubs` must remain `compileOnly`; `libxposed-service` & `libxposed-interface` must be dexed.
