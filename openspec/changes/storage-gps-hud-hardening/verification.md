# Verification Report — `storage-gps-hud-hardening` (`v1.3.2`)

- **Date:** `2026-12-04`
- **Branch:** `fix/storage-gps-hud-hardening` (branched from `main` at `0b786fc` / `v1.3.1`)
- **Version:** `versionCode = 10`, `versionName = "1.3.2"`
- **Device:** `RMX1921` (`3646fbc7`, in-place `adb install -r app/build/outputs/apk/debug/app-debug.apk`)

## Automated Verification

| Check | Outcome | Evidence |
| --- | --- | --- |
| `gradle :obd-core:test` (JDK 17) | Passed | `64` tests, `0` failed, `0` skipped |
| `gradle :app:testDebugUnitTest` (JDK 17) | Passed | `44` tests, `0` failed, `0` skipped (includes compact payload round-trip, 1 Hz persistence cadence, and `LocationTracker.isImplausibleJump` multipath filter tests) |
| `gradle :app:lintDebug` (JDK 17) | Passed | `0` errors |
| `gradle :app:assembleDebug` (JDK 17) | Passed | `BUILD SUCCESSFUL` |
| `openspec validate --all --strict` | Passed | `21 passed, 0 failed` (`storage-gps-hud-hardening` valid) |

## Road Verification (`RMX1921`, Session `#46`, `2026-12-03 16:45–17:15` WIB)

- **1 Hz Compact Storage:** `1,806` rows over `30.3 min` (`p50 = 1005 ms`, `p99 = 1021 ms`, `max = 1031 ms`), `607.6 B/row` avg (`35.4 KB/min` vs `258.9 KB/min` on Session `#45` — **86.3% reduction**), `0` JSON parse errors, `TripShareStatsCalculator` math verified cleanly (`moving_kpl = 12.65`, `peak_hp = 26.8`, `avg_eff = 74.2%`).
- **Hybrid GPS Cold-Start Assist:** Evening departure achieved **`0.0 s` cold-start delay** (`1806/1806` = **`100.0%` GPS fix** vs `186–208 s` delay on evening Sessions `#41` and `#43`).
- **Multipath Spike Filter:** **`0` jumps** (`max_step = 23.5 m`, raw GPS `10.64 km` vs trip `10.61 km`).
- **Stability:** `100.0%` OBD RPM coverage, `0.0000 L` phantom fuel, `0` crashes in `logcat`, all `24` HUD widgets intact. Owner approved releasing `v1.3.2` (`2026-12-04`).
