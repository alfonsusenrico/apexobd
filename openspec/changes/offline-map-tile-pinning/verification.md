# Verification Report — `offline-map-tile-pinning`

- **Date:** `2026-11-27`
- **Branch:** `fix/offline-map-tile-pinning` (branched from `main` at `a5ff9ff`)
- **Artifact:** `app/build/outputs/apk/debug/app-debug.apk` (SHA-256 `62d2f48605b0f26eeecd8d57960ea2d720144b25862444814afb6e7fb8f2eeec`)
- **Device:** `RMX1921` (`3646fbc7`, in-place `adb install -r app/build/outputs/apk/debug/app-debug.apk`)

## Automated Verification

| Check | Outcome | Evidence |
| --- | --- | --- |
| `gradle :obd-core:test --offline` (JDK 17) | Passed | `62` tests, `0` failed, `0` skipped |
| `gradle :app:testDebugUnitTest --offline` (JDK 17) | Passed | `39` tests, `0` failed, `0` skipped (includes `OfflineMapPinningTest`) |
| `gradle :app:lintDebug --offline` (JDK 17) | Passed | `0` errors (`lint-results-debug.xml`) |
| `gradle :app:assembleDebug --offline` (JDK 17) | Passed | `BUILD SUCCESSFUL in 48s` |
| `openspec validate --all --strict` | Passed | `20 passed, 0 failed` (`offline-map-tile-pinning` valid) |

## Device & Runtime Verification (`RMX1921`)

- Installed in place via `adb install -r app/build/outputs/apk/debug/app-debug.apk` (`versionCode=8`, `versionName=1.3.0`, `lastUpdateTime=2026-11-27 07:29:03`).
- Launched `MainActivity` (`Events injected: 1`), confirmed live process PID `31676`, and verified empty crash output (`logcat -d -s AndroidRuntime:E System.err:W`).
- **Not Verified Live:** Driving across previously blank segments of Sessions 29–35 with Wi-Fi bound to `192.168.0.10:35000` awaits the user's next road run.
