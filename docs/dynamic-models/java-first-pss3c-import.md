# PSS3C native record and Core family qualification

The native reader and `DStabNetworkBuilder.addPss3c` keep the exact 26-slot
record: four integer selectors/remote-bus identifiers and 22 real constants.
The immutable Core record retains every entered value and is independent of
subsequent caller-array edits. No parser, builder, factory, schema or default
construction behavior changes in this slice.

| Record boundary | Retained behavior |
| --- | --- |
| ICS1 | Native builder admits 1–6 |
| ICS2 | Native builder admits 0–5; zero disables the second input |
| Remote bus absent | Fall back to the generator terminal and retain the entered identifier |
| Compensation | First selector 6 requires positive XCOMP and TCOMP |
| Filter times | Negative TCOMP/TPGFILT rejected; zero TPGFILT bypasses |
| Output logic | Enabled activation must be at least deactivation; negative/equal thresholds disable logic |
| Strict/lenient wrong cardinality | Report rejection without replacing the attached controller |

Core typed APIs admit their documented wider selector domain; that does not
extend the native record reader or create a published selector-7 alias.

Explicit family selection uses private Core `Pss3cModels.install` and key
`PSS3C`. Paired tests retain the complete record object, selected signal buses,
identifier/name/category/status, public washout gain and reference metadata
when replacing the native instance before receiving. The inherited base-record
API and complete `getPss3cData()` API remain distinct. Physical equations,
initialization and advancement stay in Core. Its modeling document
`docs/dynamic-models/java-first-pss3c.md` maps the inspected block diagram,
parameter/state/history layout, units, compensation observation and power
filter/latch boundaries.

`DynamicParameterValidator` recognizes the PSS3C family subtype **before** its
shared PSS3B parent. It retains canonical `Ieee2016PSS3CStabilizer` identity and
an explicit uncovered count without receiving the controller or editing data.
The directly affected PSS3B canonical-identity test remains in the scoped gate.
This does not add new parameter corrections or claim validator coverage.

The paired gate passes **21 cases, zero failures/errors/skips**: twelve new integration methods, four existing PSS3C
builder/import methods, three numerical-stage methods, one existing native
reference-trajectory test and one PSS3B validator regression. Receipt
`java-first-pss3c-plugin-v1` binds source/fixture/runtime identities and exact
installed Core 1.6.2-SNAPSHOT artifacts:

- Library SHA-256 `00a21528ca255c58ece1810f549e16757d4038e4900e827cb214821ddea8f0d6`.
- Test artifact SHA-256 `89dc90a8fb25449308564d8c660add870db6065320964e0c541b62c2d008853d`.

The new comparisons exercise all 36 builder-admitted selector pairs and both
ordinary solvers through flat/fault trajectories, bypass/reduced/signed graphs,
remote sources, power-filter bypass and enabled activation. Each accepted
boundary compares eleven coordinates and first slopes, named states,
committed/trial auxiliary memories, compensated signal, filtered power,
activation, Vs, machine and bus channels, exciter and legacy recording.
The unchanged reference fixture has paired flat and three-cycle-fault runs;
its existing independent native-reference test and thresholds are retained.
This does not qualify every variant or the new engine/performance gates.

Rejected local diagnostics remain retained: a fixture assumed a public output
field from another stabilizer family, then a probe ran outside the fixture
module directory. The corrected probe uses only PSS3C APIs and the module
working directory; no numerical law or tolerance changed.

Only affected classes/methods run. The tested Core artifacts are installed
without rebuilding or rerunning Core suites; Plugin uses bounded offline
Maven. Owned heavy work stays on CPUs 0–7 and 16–23. Shared-host functional
verification makes no performance claim. Plugin-only controllers remain deferred.
