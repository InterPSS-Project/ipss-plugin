# Shared GFM physical owner: actual Core/Plugin delivery

Core source `83c317b8f962feccf687ff3fad9ac63dcb752a08` is installed as
1.6.2-SNAPSHOT, library SHA-256
`8df85f5e37cbe97d94425cdd884d1f1926ffd65cd60d936160956c0d6f90280c`.
All 4,820 class payloads match the Maven output that passed 70 affected tests in
18 classes. No complete Core suite or completed independent reference was
repeated. The installed Core test artifact remains unchanged, SHA-256
`c5fd5f35a5433270887d3a4415059a2ad2dd2a8b079fa5088cf5641e8ef0ef5d`.

## Imported profiles and common connection

`JavaFirstSharedConverterPhysicalIntegrationTest` uses the existing native
REGFMA1 / REGFMB1U / REGFMC1U import helpers without modifying their RAW data,
DYR fixtures, constants, flags, limits or source bases. A uses the existing
`flat11` record constants; B/C use their maintained native DYR records. These
are three separate original three-bus imports at their actual 60 Hz,
50 MVA converter / 100 MVA network bases. No plant is attached.

Each import is loaded through the normal Plugin loader both as the native
source class and the selected family source class. The new Core engine copies
their cold metadata into the same `RenewableConverters` facade and distinct
genuine A/B/C equations. No pseudo-machine or native stepping callback is used.
The family's native/source coordinates remain uninitialized and unchanged.

The additional short physical profile is declared at H=.5 ms, total 20 ms,
with a Bus2 j1 fault at 3 ms for 3 ms. Sparse versus dense agreement is at most
1e-10 across every sampled channel. Actual Bus1 physical current satisfies the
original RAW line KCL to 1e-9; instantaneous device P/Q agrees with
V*conj(system I)*(system MVA/device MVA) to 1e-12. The original network moves by
more than .01 pu. Poisoned source generator P/Q, MVA, conversion cache and
source impedance cannot affect the prepared engine. Public checkpoint replay
is exact across the fault. No entered parameter was fitted after a failure.

The separate JAR-origin test checks the actual physical owners, bridges,
controller graph and model family all resolve from the explicitly pinned Core
JAR. This is a compiled-artifact test, not a Core source overlay. Only the
unchanged current Plugin factory/loader and unchanged fixture helpers are
compiled explicitly, preventing stale Plugin target classes from defining the
selected source. All 107 runtime JARs and the nonempty installed Core-test
artifact set are hash-stable before/after the accepted run.
All eighteen consumed A constants were also proved bit-identical to a fresh
compile of the current reference-data source, without repeating a trajectory.

## Evidence and limits

Both focused methods pass in 1.323 seconds using AP2 on the modeling CPU
partition. Two initial test-only compile attempts exposed a required interface
cast and checked-exception declaration; neither launched a simulation. Their
sources/logs are retained. The corrected source passed its first numerical run.
Private receipts and complete compile-source hashes are in
`.verification-build/plugin-shared-converter-physical-v1/` in the paired Core
checkout, accepted attempt `1797136808077505300`.

This is actual import/binding/lifecycle delivery for the selected bare,
positive-lag profiles. It does not compare these imported trajectories with
the external native CSVs, expand the existing Core same-H reference scope, or
qualify plants, bypass filters, all parameters or long system trajectories.
The earlier controller/exciter and six-machine Plugin receipts retain their
own Core artifacts and exact supported profiles.

Block maps live in the private Core checkout:
`docs/dynamic-models/java-first-engine-grid-forming-bare.md` and
`docs/dynamic-models/java-first-grid-forming-runtime-reference.md`.
Modern compressor, motor and dynamic-shunt prerequisites in this artifact do
not receive Plugin import credit from the GFM checks.
