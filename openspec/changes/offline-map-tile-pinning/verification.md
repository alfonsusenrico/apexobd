# Verification Report — `offline-map-tile-pinning` (`v1.3.1`)

- **Date:** `2026-11-30`
- **Branch:** `fix/offline-map-tile-pinning` (branched from `main` at `a5ff9ff`)
- **Version:** `versionCode = 9`, `versionName = "1.3.1"`
- **Device:** `RMX1921` (`3646fbc7`, in-place `adb install -r app/build/outputs/apk/debug/app-debug.apk`)

## Automated Verification

| Check | Outcome | Evidence |
| --- | --- | --- |
| `gradle :obd-core:test` (JDK 17) | Passed | `64` tests, `0` failed, `0` skipped (includes silent-ECU phantom-fuel guard and unplugged KPL freeze regression tests) |
| `gradle :app:testDebugUnitTest` (JDK 17) | Passed | `42` tests, `0` failed, `0` skipped (includes ZLIB/GZIP `OfflineMapPinningTest` and `RecordingObdGateTest`) |
| `gradle :app:lintDebug` (JDK 17) | Passed | `0` errors |
| `gradle :app:assembleDebug` (JDK 17) | Passed | `BUILD SUCCESSFUL` |

## Device & Road Verification (`RMX1921`)

- **Offline Map Tile Pinning:** Verified via `mbgl-offline.db` after launching the HUD on `RMX1921`: `14` direct tile hits to `planet/20261115_080022_pt/{z}/{x}/{y}.pbf` and `0` hits to `backup_planet/20261122_124456_pt`, with full crisp dark-contrast roads and labels rendered on the HUD minimap.
- **Stale OBD & Recording Gate:** Verified on `RMX1921` that all OBD gauges display `—` while disconnected, Live GPS continues tracking on the map, the Record button renders muted, and tapping Record blocks logging with `"Connect OBD-II adapter to start recording"`.
- **Owner Road Confirmation (`2026-11-30`):** Owner confirmed the build is working on the road and authorized releasing `v1.3.1`.
