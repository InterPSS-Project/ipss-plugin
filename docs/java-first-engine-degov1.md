# Imported delayed DEGOV1D engine qualification

`JavaFirstDegov1EngineIntegrationTest` checks strict PSSEMultiFileLoader
receiving for the sixteen-field DEGOV1D fixture and its DEGOV1DU alias. Both
use the original values unchanged, run flat without initializing retained
controller state, and meet the existing 5 ms fault envelope on both reference
solvers: angle .01 rad, speed 1e-4 pu, voltage 1e-3 pu, field .03 pu and
physical published shaft PM .005 pu. Positive shaft response is required.
Exact native/family adapter parity remains a separate retained-runtime gate.

Eight selected Plugin tests pass on exact installed Core 1.6.2 artifacts,
including existing SEXS/BBSEX1 engine consumers. Core passes 59 affected cases,
including eleven diesel engine and three physical-adapter cases, the selected
existing exact diesel transport-governor parity method, shared delay/rollback
and recording, and existing HYGOV/IEESGO engine consumers. No broad catalog or
full-reactor test run was repeated.

Core's `docs/dynamic-models/java-first-engine-degov1.md` maps the complete
control-box/actuator/droop/transport diagram, exact record order, physical
point publication and seven declared observation labels. The engine adapter
delegates existing receiving, six-state rates/projection and corrector-only
history acceptance. It applies the native configured-step/minimum-multiplier
policy once during cold copying, without modifying the source record. Its
physical shaft observation reads transport at the current time and speed;
the retained adapter keeps its stage latch.

Coverage includes forty native correction-boundary profiles, all 216 supported
governor row combinations, an independent eight-state fine-grid method-of-steps
reference, actuator clamp/non-windup, pure observation, fixed-delay refinement,
sparse/dense faults, post-corrector history rollback, public checkpoint replay,
frozen data and literal native recording. Pre-package class hashes match actual
installed artifacts; Plugin sources, fixtures and runtime bytes stay fixed.
The first test compile used a private phase field; the failed attempt is
retained and the test now uses the existing public query. No numerical data,
trajectory bound or source equation rate was fitted or relaxed.

Local Core receipts are `java-first-degov1-engine-v1`,
`java-first-degov1-engine-v2`, `java-first-degov1-engine-artifacts-v1` and
`java-first-degov1-engine-plugin-v1` under `.verification-build`. There is no
new allocation/timing or external-simulator engine claim. The represented
positive-T1 profile is qualified; the pre-existing T1-bypassed differentiating
path, other delayed governors, wider systems/actions and release/CML retirement
remain open. Pending PSS2A work stays outside the qualified artifact.
