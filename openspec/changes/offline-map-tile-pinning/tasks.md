# Tasks: Pin Offline OpenFreeMap Styles to Downloaded Tile Template

## Phase 1: Specification & Implementation
- [x] Validate OpenSpec change `offline-map-tile-pinning` (`openspec validate --all --strict` passed, `20/20` valid).
- [x] Add read-only `resolveDominantOfflineTileTemplate`, `resolvePinnedOfflineStyleJson`, ZLIB/GZIP `decompressResourceBytes`, and pure `pinOpenFreeMapStyleJson` to [`OfflineMapManager.kt`](app/src/main/kotlin/com/apexobd/app/platform/OfflineMapManager.kt) and wire `pinnedTileTemplate` into `buildRoadsMaskStyleJson`.
- [x] Update [`DualMapCanvas.kt`](app/src/main/kotlin/com/apexobd/app/ui/components/DualMapCanvas.kt) (`MapLibreLayer`) and [`TripCardRenderer.kt`](app/src/main/kotlin/com/apexobd/app/platform/TripCardRenderer.kt) (`captureSurroundingRoadsLayer`) to use pinned offline styles when downloaded regions exist.
- [x] Guard stale OBD values, phantom fuel burn, unplugged KPL drift, and OBD-gated run recording in [`ObdPollingEngine.kt`](obd-core/src/main/kotlin/com/apexobd/core/scheduler/ObdPollingEngine.kt), [`TelemetryCalculator.kt`](obd-core/src/main/kotlin/com/apexobd/core/protocol/TelemetryCalculator.kt), [`LocationTracker.kt`](app/src/main/kotlin/com/apexobd/app/platform/LocationTracker.kt), and [`HudViewModel.kt`](app/src/main/kotlin/com/apexobd/app/ui/HudViewModel.kt).
- [x] Add regression tests in [`OfflineMapPinningTest.kt`](app/src/test/kotlin/com/apexobd/app/OfflineMapPinningTest.kt), [`RecordingObdGateTest.kt`](app/src/test/kotlin/com/apexobd/app/RecordingObdGateTest.kt), [`EngineAndPerformanceTest.kt`](obd-core/src/test/kotlin/com/apexobd/core/scheduler/EngineAndPerformanceTest.kt), and [`TelemetryCalculatorTest.kt`](obd-core/src/test/kotlin/com/apexobd/core/protocol/TelemetryCalculatorTest.kt).

**Expected Result:** `gradle :obd-core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` passes with 0 failures and 0 lint errors.

## Phase 2: Device Verification, Version Bump & Release Prep
- [x] Verify live on `RMX1921` that `mbgl-offline.db` directly accesses `planet/20261115_080022_pt/{z}/{x}/{y}.pbf` tiles (`14` hits, `0` hits to `backup_planet`), OBD gauges clear while disconnected, and run recording requires a connected OBD-II adapter while live GPS still follows.
- [x] Owner road-confirmed working (`2026-11-30`), bumped `app/build.gradle.kts` to `versionCode = 9` / `versionName = "1.3.1"`, updated `verification.md`, and opened release PR into `main`.

**Expected Result:** Clean `v1.3.1` release PR ready for owner merge, followed by pushing tag `v1.3.1` on `main`.
