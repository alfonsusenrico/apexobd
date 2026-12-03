## ADDED Requirements

### Requirement: Compact 1 Hz Telemetry Persistence
The recording logger SHALL persist `TelemetrySampleEntity` rows at 1 Hz (at least 1000 ms apart after the initial sample of each leg) using compact decimal JSON formatting while maintaining 250 ms peak-value and trip-math tracking.

#### Scenario: Compact payload encoding preserves precision and cuts size
- **WHEN** `TripExporter.encodePayload` serializes a live telemetry map containing floating-point and whole numbers
- **THEN** whole numbers serialize without trailing `.0`, decimal values serialize compactly to 2–3 significant decimal places, non-finite values are omitted, and `TripExporter.decodePayload` recovers the values accurately.

### Requirement: Hybrid GPS Cold-Start Assist and Multipath Spike Filter
`LocationTracker` SHALL assist cold GNSS acquisition with `FusedLocationProvider` until the first hardware `GPS_PROVIDER` fix arrives, then detach assist immediately, and SHALL reject physically implausible single-tick multipath coordinate jumps while never locking out after consecutive confirming fixes.

#### Scenario: Urban multipath teleport jump rejected
- **WHEN** a new GPS sample jumps 225 m in 0.25 s while moving at 5.6 km/h
- **THEN** `LocationTracker.isImplausibleJump` returns `true` and the spike is rejected from live trail and position state.
