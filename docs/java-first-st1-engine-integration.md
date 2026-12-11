# Imported ST1 physical engine integration

ESST1A and EXST1 are qualified on the paired Core 1.6.2-SNAPSHOT physical
engine within the scope below. Plugin keeps strict record decoding and default
native attachment. This checkpoint adds tests and documentation; the private
Core checkout owns equations, five raw memories, nineteen diagram views and
the block/base map in
`docs/dynamic-models/java-first-engine-ieee1981st1-network.md`.

The original ESST1A and EXST1 records retain their separate twenty-field and
twelve-field schemas. Every original value is asserted before variant edits.
RAW/DYR files and catalog cardinalities remain byte-identical. Both imports
can have the native runtime name ESST1A, so the data's field convention remains
authoritative. No new decoder alias or parameter interpretation is introduced.

Four new methods cover both original flat runs without native controller
initialization, original fault comparisons, explicit typed variants and six
off-base studies. Variant zero retains the complete original record. Separate
variants cover dynamic compensation and coherent all-lag bypass on both
conventions. Fast-TR subdivided and held-input variants apply to ESST1A only,
matching its existing whole-controller capability; EXST1 subdivision remains
explicitly unsupported. Original tests are never replaced by typed variants.

Sixteen fault studies use 0.5 ms steps over 0.5 seconds against both retained
modified-Euler solvers: four original-record and twelve typed-variant studies.
Gates stay angle 0.01 rad, speed 1e-4, bus magnitude 1e-3 and physical EFD 0.03.
Each fault must move physical field voltage. The fast ESST1A references set
five whole-controller intervals explicitly, matching the engine's automatic
resolution; the prepared counts are asserted equal on both solvers.

The physical engine declares 24 typed controller channels and needs only the
ordinary seven-output GENROU layout. Supported zero-compensation providers
supply normalized VT to EC and EC_RATE. The field-limit VT still receives
physical VBUS, and IFD receives exciter-base LADIFD with no extra base or
speed multiplier. Off-base tests force sensing and physical terminal voltage
to differ. Reverse EFD is the machine's required receiving field and published
physical field. No native numerical callback participates in that binding.

Prepared families have stable model/count/sampling names. Ordinary names are
ESST1A and EXST1; local groups append the resolved count and sampling policy.
Each family's five-state predictor origin and sampled boundary are private
to its immutable policy. Held integration still leaves endpoint and event
observation live. The paired Core tests separately cover mixed groups,
sparse/dense replay, failed-step rollback and read-only typed recording.

All sixteen selected Plugin methods pass on their first run: four new engine
integration methods, one schema/cardinality method, six existing decoder and
native-input methods, two field-convention methods and three local-history
methods. The 25 unique Core network/regression methods already pass, including
42 flat and 42 fault profiles against both retained solvers. Only a failed
Core fixture that accidentally included staggered integration needed a
single-method correction/rerun; production and gates were unchanged.

Installed library/test JAR entries match the exact qualified Core classes,
and every Plugin report has a single Core classpath owner. Installation skips
passed Core tests. The unchanged physical hot equations and shared schemes
reuse the three accepted allocation tests and their 640 zero-byte windows.
No broad Core/Plugin catalog or unrelated allocation suite repeats.

Paired receipts in the Core checkout are st1-engine-qualified.json,
st1-engine-paired-qualified.json and java-first-st1-engine-plugin-v1 under
.verification-build. Core binding commit: 7873b01f97c9a781a936be810afcb91c16a85053.
This qualifies the declared ST1 physical network/import scope. Active
stabilizers, nonzero compensation, unknown providers, wider limiter-crossing
and system/performance acceptance, release and CML retirement remain separate
gates. Earlier unresolved model decisions and the overall migration goal
remain open.
