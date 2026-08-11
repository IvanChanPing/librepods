# Changelog

## 2026-08-11 — Fork APK workflow

- Updated `.github/workflows/ci-android.yml` so `IvanChanPing/librepods` builds and uploads the FOSS debug APK on pushes, pull requests, and manual dispatches without requiring upstream release-signing secrets.
- Preserved the signed release, root-module, bundle, release, and Discord paths for repositories other than the fork.
- Added the workflow file to its own path filter so CI runs when the workflow changes.
- Locally compile-verified version `1.0.0-rc2-debug` with `testFossDebugUnitTest assembleFossDebug`; the test task had no sources and the APK build completed successfully.
- Placed canonical artifact `librepods-debug.apk` at the repository top level: 54,029,818 bytes, SHA-256 `df9759322dac2ffbc12cfae16422c28e630fb8a74daff6dd3dc0ca478c9cd108`.
