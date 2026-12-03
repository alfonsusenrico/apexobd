# Tasks: Storage Compaction, Hybrid GPS Cold-Start & Spike Filter, and HUD Delete Guard

- [x] Implement compact numeric formatting in `TripExporter.encodePayload` and 1 Hz sample persistence in `HudViewModel`.
- [x] Implement temporary `FusedLocationProvider` cold-start assist (auto-detached on first hardware GNSS fix) and `LocationTracker.isImplausibleJump` multipath spike filter.
- [x] Add widget deletion confirmation dialog in `HudCanvasScreen` and separate `"×"` from `"Done ✓"`.
- [x] Add focused unit tests and run `:obd-core:test`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `openspec validate --all --strict`.
- [x] Install debug build on `RMX1921`, verify live startup (`PID 12368`, `0` crashes), and record verification evidence.
