# Design: Offline OpenFreeMap Tile Template Pinning

## Context

MapLibre Android indexes cached vector tiles in `files/mbgl-offline.db` by exact `url_template`. OpenFreeMap rotates its TileJSON `tiles` URL weekly (`YYYYMMDD_HHMMSS_pt`) and can switch between `/planet` and `/backup_planet`, invalidating offline region tile lookups whenever the style JSON refreshes online.

## Goals & Non-Goals

- **Goals:** Resurrect existing downloaded `mbgl-offline.db` regions immediately; keep live HUD maps and Route Card surrounding roads working offline across weekly OpenFreeMap rotations; never open `mbgl-offline.db` read-write concurrently with MapLibre.
- **Non-Goals:** Mutating `mbgl-offline.db` rows or forcing re-downloads.

## Decisions

### Decision 1: Read-Only `mbgl-offline.db` Inspection + In-Memory Style Source Pinning
- **Choice:** Open `files/mbgl-offline.db` strictly with `SQLiteDatabase.OPEN_READONLY` on `Dispatchers.IO`, query the dominant `.pbf` `url_template` joined with `region_tiles` (`COUNT(*) DESC LIMIT 1`), read the cached style JSON from `resources` (`kind = 1`, decompressing gzip when `compressed == 1`), and rewrite `sources.openmaptiles` in memory to `{"type":"vector","tiles":[pinnedTemplate],"minzoom":0,"maxzoom":14}` before passing to `Style.Builder().fromJson(...)`.
- **Rejected Alternative:** Updating `tiles.url_template` in place via SQLite write. Writing to MapLibre's native SQLite DB while MapLibre holds its own connection risks lock contention or corruption.
- **Fallback:** If `mbgl-offline.db` does not exist, has no downloaded `region_tiles`, or the style JSON is not cached yet, fall back cleanly to `Style.Builder().fromUri(remoteUrl)`.

### Decision 2: Pure Brace-Balanced JSON Rewriter
- **Choice:** Implement `OfflineMapManager.pinOpenFreeMapStyleJson(rawStyleJson, pinnedTileTemplate)` without Android-only `org.json` runtime dependencies so JVM unit tests verify exact source rewriting without mocking stubs.
