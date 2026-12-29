# Contributing to Disable FlagSecure Pro

Contributions, OEM ROM compatibility hooks, and bug reports are welcome!

## Guidelines

1. **Keep hooks defensive and surgical**:
   - Always resolve framework/OEM classes dynamically via `loadClass` so missing classes on other OEMs (Pixel, Samsung OneUI, HyperOS, OriginOS, etc.) fail silently without throwing into `system_server`.
   - Always guard hook installation with `HOOKED_METHODS` deduplication and wrap preferences checks via `bridge.isEnabled(...)`.
   - Never assume AOSP method signatures are identical across Android 14–17; verify against live ROM DEX bytecode.
2. **Test before opening a PR**:
   - Build both `module/` and `test-app/` cleanly via `scripts/build_all.ps1`.
   - Verify zero exceptions in `logcat` (`FlagSecureA17`) and `system_server` after reboot.
   - Verify all 7 mechanisms using `FlagSecure Test Suite`.
3. **Commit style**: Use [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `docs:`, `refactor:`).

## Licensing

By submitting a pull request, you agree that your contributions will be licensed under the [GNU General Public License v3.0](LICENSE).
