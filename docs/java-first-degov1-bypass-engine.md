# Imported DEGOV1D bypass engine qualification

`JavaFirstDegov1BypassEngineIntegrationTest` receives the original sixteen-field
DEGOV1D fixture and its generated DEGOV1DU alias. Only after receiving does it
declare literal T1 bypass for the native record and configured-small-T1 bypass
for the alias. Reference fixture bytes and record cardinality stay unchanged.
Both start flat without initializing the retained source controller. Both
meet the existing 5 ms physical fault bounds against DStabSolverImpl and
DynamicSimulationSolverBase: angle .01 rad, speed 1e-4 pu, voltage 1e-3 pu,
EFD .03 pu and physical shaft PM .005 pu, with a positive governor response.

Six affected Plugin tests pass: two new engine cases, two existing positive-T1
engine cases and two exact retained bypass-port cases. They use the actual
installed Core 1.6.2 artifacts whose class bytes match the qualified reactor.
No full Plugin/Core catalog or numerical threshold change is involved.

Core's `docs/dynamic-models/java-first-engine-degov1-bypass.md` maps the hybrid
error/actuator/transport/shaft loop and stage clock. The adapter simply removes
its temporary data rejection; rates, stage-entry projection, corrector-only
error/history acceptance and pure physical publication still delegate to the
qualified component. The held error uses predictor speed at the corrector,
before final network publication. Repeated observation does not recommit it.
T3-positive bypass is a finite-step held-error law, not an ideal continuous
derivative. T3-zero bypass has a separate independent continuous ODE check.

33 affected Core cases pass, including original positive-T1 engine consumers,
native/family exact trajectories, unchanged fault envelopes, sparse/dense
agreement, public replay, private post-corrector rollback, an independent full
hybrid swing/governor reference and a separate 0.1 ms RK4 physical ODE. The
final test-only addition reruns five cases and reuses 28 unchanged cases with
source/class/runtime proof. A first fixture compile queried a nonexistent
generic data getter; that failed attempt is retained. The corrected fixture
prepares data before installation and explicitly configures the native step.
No production visibility, rate, sample or acceptance bound was fitted.

Local receipts are `java-first-degov1-bypass-engine-v1` through `v3`,
`java-first-degov1-bypass-engine-artifacts-v1`, and
`java-first-degov1-bypass-engine-plugin-v1` under Core `.verification-build`.
This supersedes the earlier positive-T1-only and engine-bypass-rejection scope
statements for the exercised native profiles. Wider governor/auxiliary/PSS,
system, performance, external-simulator and release gates remain open.
Pending PSS2A work is excluded from these tested artifacts and scoped commits.
