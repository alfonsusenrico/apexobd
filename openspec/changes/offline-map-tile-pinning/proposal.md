# Proposal: Pin Offline OpenFreeMap Styles to Downloaded Tile Template

**Approved by owner:** `2026-11-27` (`"ok"` in session).

## Why

Auditing `mbgl-offline.db` on `RMX1921` (`v1.3.0`, `153 MB`, `7` downloaded regions, `12,720` cached tiles) proved why live HUD maps rendered blank black across most of the route until entering a few specific locations:

- All `12,720` downloaded tiles (`9,369` at `z=14`, covering `100%` of Sessions 29–35) were stored under `https://tiles.openfreemap.org/planet/20261115_080022_pt/{z}/{x}/{y}.pbf`.
- OpenFreeMap rotated its weekly planet build to `20261122_124456_pt` and switched `styles/dark` to `backup_planet`.
- Because `DualMapCanvas` loaded `Style.Builder().fromUri(remoteUrl)` directly, MapLibre queried `mbgl-offline.db` strictly for `backup_planet/20261122_124456_pt/{z}/{x}/{y}.pbf` (which only had `4` ambient-cached `z=14` tiles), orphaning all `12,720` downloaded offline tiles whenever the app was bound to the Wi-Fi OBD-II adapter without internet.

## Expected Outcome

Offline MapLibre HUD maps and Route Card surrounding-road snapshots remain permanently immune to OpenFreeMap's weekly URL rotation and immediately render all `12,720` already-downloaded offline tiles without re-downloading.

## What Changes

- Add read-only `mbgl-offline.db` inspection in `OfflineMapManager` (`resolveDominantOfflineTileTemplate` and `resolvePinnedOfflineStyleJson`) plus pure `pinOpenFreeMapStyleJson` source rewriting that pins `sources.openmaptiles` to the dominant downloaded `.pbf` `url_template` in `region_tiles`.
- Update `DualMapCanvas` (`MapLibreLayer`) to load the pinned style JSON when offline regions exist in `mbgl-offline.db` and no `.pmtiles` archive is active, falling back cleanly to `fromUri(remoteUrl)` when no offline regions are downloaded.
- Update `OfflineMapManager.buildRoadsMaskStyleJson` and `TripCardRenderer.captureSurroundingRoadsLayer` to pin `openmaptiles` to the same downloaded template so Route Card surrounding roads render offline as well.

## Non-goals

- Modifying MapLibre's `mbgl-offline.db` schema or writing directly to MapLibre's SQLite database.
- Changing `.pmtiles` style loading or `OfflineFramePickerMap` online region downloads.

## Impact

- Capabilities affected: `hud-canvas`, `logging-tracking` (no new project capability).
