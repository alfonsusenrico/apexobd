# hud-canvas Specification

## ADDED Requirements

### Requirement: Offline OpenFreeMap Tile Template Pinning
When `files/mbgl-offline.db` contains downloaded offline vector regions and no `.pmtiles` archive is active, `OfflineMapManager` and `DualMapCanvas` SHALL resolve the dominant downloaded `.pbf` `url_template` via read-only SQLite access and pin `sources.openmaptiles` in the cached style JSON to that exact template so OpenFreeMap's weekly URL rotations cannot orphan offline tiles.

#### Scenario: Downloaded offline regions remain visible after OpenFreeMap rotates tile URLs
- **WHEN** `mbgl-offline.db` holds downloaded region tiles under `.../planet/20261115_080022_pt/{z}/{x}/{y}.pbf` while `styles/dark` points to `https://tiles.openfreemap.org/backup_planet`
- **THEN** `OfflineMapManager.resolvePinnedOfflineStyleJson` rewrites `sources.openmaptiles` in memory to `"tiles":[".../planet/20261115_080022_pt/{z}/{x}/{y}.pbf"]` so `DualMapCanvas` renders 100% of cached offline tiles without network access

#### Scenario: No downloaded offline regions preserves normal online style loading
- **WHEN** `mbgl-offline.db` has no downloaded `region_tiles` entries
- **THEN** `resolvePinnedOfflineStyleJson` returns `null` and `DualMapCanvas` loads `Style.Builder().fromUri(remoteUrl)` normally
