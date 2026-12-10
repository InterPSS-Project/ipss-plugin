# DERA1 selected ordinary and staggered physical owner

Set `ipss.dynmodel.family=DERA1` to select Core `FamilyDera1` for both flat
DERA1 and wrapped DERAU1 records. Existing record schemas/allocations and
parameter interpretation remain unchanged. DERAU1 is not a separate family key.
The original missing-host and replacement behavior stays in the builder.

```mermaid
flowchart LR
    D[Flat or wrapped original decode] --> C[Canonical DERA1 factory]
    C --> F[Selected row-backed physical device]
    F --> O[Ordinary accepted and trial banks]
    F --> S[Staggered accepted state and held signals]
    O --> P[Accepted protection and exact revision]
    S --> P
```

Core `docs/dynamic-models/java-first-dera1.md` maps ten coordinates, 57
protection/bank/physical cells, receiving, current/base conversion and both
runtime lifecycles. Rows allocate when the device is constructed; replacement
leaves the old device/row independent and no longer actively attached.

Twelve related Core and 23 affected Plugin methods pass. Original/selected
schema (5 each), native fault profile under both runtimes (2 each) and staggered
held-input/protection/quarter-cycle fault tests (3 each) retain every original
numerical assertion, envelope and event exclusion. Selected private-history
observations read actual first-rate/timer/latch row cells, with explicit semantic
field guards, instead of dormant superclass storage.

Three new integration methods include 16 paired networks and 5,392 receiving/
endpoints: flat/wrapped, ordinary/staggered, .5 ms/quarter-cycle, fault/trip.
States, outputs, bus voltages and complete active protection/ordinary/staggered/
physical history match the reference exactly. Replay and builder replacement/
missing-input/canonical-key witnesses also pass. Existing native recorded-profile
qualifications remain; expanded independent acceptance is not inferred.

Paired Core SHA-256:
`2c747926950a5cada8759eb4eef75d5bee912feb207bb5f595feaaf3182521b2`.
No full reactor repeated. Inventory is 165/173, eight remaining. Full engine/
graph restart, reclamation/performance and expanded independent/release/CML-
retirement/SIMD gates remain open. Plugin-only controllers stay deferred.
