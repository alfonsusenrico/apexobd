# Tasks: Pin Offline OpenFreeMap Styles to Downloaded Tile Template

## Phase 1: Specification & Implementation
- [x] Validate OpenSpec change `offline-map-tile-pinning` (`openspec validate offline-map-tile-pinning --strict` passed, `20/20` all changes valid).
- [x] Add read-only `resolveDominantOfflineTileTemplate`, `resolvePinnedOfflineStyleJson`, and pure `pinOpenFreeMapStyleJson` to [`OfflineMapManager.kt`](app/src/main/kotlin/com/apexobd/app/platform/OfflineMapManager.kt) and wire `pinnedTileTemplate` into `buildRoadsMaskStyleJson`.
- [x] Update [`DualMapCanvas.kt`](app/src/main/kotlin/com/apexobd/app/ui/components/DualMapCanvas.kt) (`MapLibreLayer`) and [`TripCardRenderer.kt`](app/src/main/kotlin/com/apexobd/app/platform/TripCardRenderer.kt) (`captureSurroundingRoadsLayer`) to use pinned offline styles when downloaded regions exist.
- [x] Add unit tests in [`OfflineMapPinningTest.kt`](app/src/test/kotlin/com/apexobd/app/OfflineMapPinningTest.kt) covering `pinOpenFreeMapStyleJson` and `buildRoadsMaskStyleJson` (`:obd-core:test` `62/62`, `:app:testDebugUnitTest` `39/39`, `:app:lintDebug` `0` errors).

**Expected Result:** `gradle :obd-core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` passes with 0 failures and 0 lint errors.

## Phase 2: Device Install, Verification & Commit
- [x] Install updated debug APK onto connected `RMX1921` (`lastUpdateTime=2026-11-27 07:29:03`, live PID `31676`, `0` crashes in `logcat`), record `verification.md`, commit locally on `fix/offline-map-tile-pinning`, and update `PROJECT_STATE.md`.
- [ ] After owner road confirmation, archive `offline-map-tile-pinning`, push branch, and open PR into `main`.

**Expected Result:** Clean commit and updated `RMX1921` immediately rendering all 12,720 downloaded offline map tiles.
