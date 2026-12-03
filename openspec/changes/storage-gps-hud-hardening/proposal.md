# Proposal: Telemetry Storage Compaction, Hybrid GPS Cold-Start & Spike Filter, and HUD Delete Guard

## Problem Statement
Real-world audit of `v1.3.1` across 8 drives (`#38`–`#45`) surfaced four targeted reliability and usability improvements:
1. `apex_obd.db` grew to `288 MB` across 38 trips because `telemetry_samples` persisted full unrounded 17-digit JSON blobs at 4 Hz (`~864 B/row`, `~7–8 MB` per 30-min drive).
2. Evening departures from covered parking suffered `186–208 s` GPS cold-start delays when `preferPureGnss` disabled `FusedLocationProvider` before hardware GNSS acquired its first fix.
3. Urban GPS multipath reflections caused a `225 m` single-tick coordinate jump (`Session #38`) at `5.6 km/h`.
4. Deleting a HUD widget via `"×"` (placed directly beside `"Done ✓"`) or `Remove Component` had no confirmation dialog, enabling accidental deletion of the RPM gauge.

## Proposed Changes
1. Persist `telemetry_samples` at `1 Hz` while keeping the `250 ms` math loop for exact `maxSpeed`, `peakRpm`, and live trip integration, and compact numeric formatting in `TripExporter.encodePayload` (zero schema migration, ~86% smaller per drive).
2. Enable temporary `FusedLocationProvider` cold-start assist when `preferPureGnss` has no recent hardware GNSS fix, automatically detaching the instant the first real `GPS_PROVIDER` fix arrives.
3. Add a Haversine speed-plausibility multipath filter (`LocationTracker.isImplausibleJump`) with a 2-fix escape hatch.
4. Separate `"×"` from `"Done ✓"` in Edit Mode and require explicit confirmation before deleting any HUD widget.
