# Changelog

## 2026-08-11 — Researched AirPods feature package

- Changed published FOSS builds to application ID `me.kavishdevar.librepods.complete` so this fork installs beside the original LibrePods app. Internal actions, Xposed preferences, resource URIs, companion metadata, log filtering, provider authority, and root-module permissions now follow the active variant identity.
- Added Spatial Audio controls beside the battery summary and under Audio settings, with Off, Fixed, and Head Tracked modes plus an app-scoped stereo preview. The screen explicitly reports that LibrePods cannot replace Android's system spatializer without a compatible privileged provider.
- Added Fitness-style Heart Rate sessions with workout/recovery charts, optional user-defined zones, ten-session history, bounded local storage, and separate Health Connect controls.
- Added an in-app high-resolution AirPods microphone path using the AACP AAC-ELD stream, including a live level meter, a bounded five-second local recording, and playback.
- Added a dedicated Find My page under App Settings with a local map, last-seen-near-phone state, directions, verified AirPods-advertisement RSSI guidance, and opt-in local separation notifications.
- Added capability-based nearby-finding routing: compatible phones report UWB availability, while BLE guidance remains active when UWB is absent or the AirPods owner-session contract is unavailable. Proprietary Find My network login, case-tone commands, and AirPods UWB ranging remain visibly disabled instead of being simulated.
- Added bounded, redacted auto-upload diagnostics for feature failures and lifecycle events. Diagnostics exclude location, biometric values, audio, device addresses, credentials, and protocol payloads.
- Built canonical side-by-side debug artifact `librepods-debug.apk` (59,870,238 bytes, package `me.kavishdevar.librepods.complete`, version `1.0.0-rc2-debug`, SHA-256 `a4eaa17fbbe244e9b4ce2b4919455e6c83067b30fc291bc22c13d67487dc1e1c`).

## 2026-08-11 — Fork APK workflow

- Updated `.github/workflows/ci-android.yml` so `IvanChanPing/librepods` builds and uploads the FOSS debug APK on pushes, pull requests, and manual dispatches without requiring upstream release-signing secrets.
- Preserved the signed release, root-module, bundle, release, and Discord paths for repositories other than the fork.
- Added the workflow file to its own path filter so CI runs when the workflow changes.
- Locally compile-verified version `1.0.0-rc2-debug` with `testFossDebugUnitTest assembleFossDebug`; the test task had no sources and the APK build completed successfully.
- Placed canonical artifact `librepods-debug.apk` at the repository top level: 54,029,818 bytes, SHA-256 `df9759322dac2ffbc12cfae16422c28e630fb8a74daff6dd3dc0ca478c9cd108`.
