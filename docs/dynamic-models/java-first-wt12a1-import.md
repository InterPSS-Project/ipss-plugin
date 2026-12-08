# WT12A1 selected aerodynamic import qualification

The unchanged native record imports exactly eight constants. Native construction
remains the default. Explicit Core selection attaches `FamilyWt12a1` through
`Wt12a1Models.install` at the existing shaft aerodynamic boundary; the shaft
still owns initialization, measurements and predictor/corrector order. The
selected family is local to the network. No Plugin production model, parser,
builder or validator source changes.

The consumer boundary is electrical power and turbine speed deviation ->
aerodynamic controller -> mechanical power -> shaft/electrical feedback.
Model equations, block diagram and coordinates remain in the private Core
modeling document. This Plugin slice contains schema and consumer checks only.

Fourteen focused methods pass on actual installed Core 1.6.2-SNAPSHOT artifacts:
twelve new consumer methods, one existing native aerodynamic import and one
existing native shaft import. Both induction-generator types and both ordinary
runtimes retain exact flat/fault endpoint traces. Selected electrical owners,
signed gains/droop, collapsed limits, all eight shaft/aerodynamic coordinates,
received references, output, named/recorder values, machine currents/P/Q/Pm/Efd,
angle/speed and bus complex voltage/frequency qualify. Faults must change power.

Strict missing/extra/nonfinite/invalid-time/reversed-limit/unknown-model records
cannot displace the selected owner. Valid native reimport and late shaft/aero
records restore the native default construction route even with selected
electrical owners. Related wrapper names do not alias the eight-constant model.
Existing machine validator reports stay identical. Separate networks, pure
queries, exact immutable four-key metadata and retained staggered shaft
coordinate/rate behavior also pass.

The initial attempt stopped at compilation because the new initialization helper
needed a checked-exception declaration. No test executed then; the failure/source
snapshot is retained. Only that declaration changed before the fourteen-method
qualification. No model equation, acceptance threshold or solver setting changed.

Receipt: Core `.verification-build/java-first-wt12a1-plugin-v2`. Its dependency
bytes stay identical before/after and its Core JARs match the exact installed
qualified output. Packaging skipped tests; no full Core/Plugin suite reran.
Core coupling commit: 48bbc2478. Earlier kernel/facade/allocation evidence is
reused by identity. These are retained-runtime port checks; independent source/
physical trajectories, new-engine, full-stack performance and release gates
remain separate. No new external reference or performance win is claimed.
