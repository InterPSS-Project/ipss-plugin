# DEGOV1D bypassed control-box retained-port qualification

`JavaFirstDegov1BypassPortIntegrationTest` receives the unchanged sixteen-field
DEGOV1D fixture before applying explicitly declared test variants: literal T1
bypass, small positive T1 corrected to bypass at the configured interval,
actuator droop with bypassed actuator/measurement blocks, and T3/delay bypass
with a different rating. The original fixture and DEGOV1DU alias schema stay
unchanged. It runs both DStabSolverImpl and DynamicSimulationSolverBase with
flat and cleared-fault excitation: sixteen native/family pairs, 201 samples
per trajectory, 3,216 exact sample comparisons. It checks machine/network
coordinates, governor Pm, all six native named semantic states and the held
completed error. No generic reference-setter or auxiliary composition claim
is made. Existing extra integration coordinates in the generic getStates
table are separate from the native ICMLStateProvider named-state surface.

Core's `docs/dynamic-models/java-first-degov1-bypass.md` supplies the block,
coordinate and predictor/corrector map. With effective T1 bypass the control
box uses e + T3*(e-ec)/h at a positive interval; ec starts at zero and commits
only after the corrector. Bypassed position normalization observes the state
entering RHS, not its combined candidate. The context is projection-only,
read-only, exception-safe and restricted to scalar modified Euler.

81 distinct affected Core and ten Plugin cases qualify on exact source,
class and runtime identities. The final test-only addition reruns only five
Core cases and reuses 76 unchanged cases; Plugin reruns only the two new
cases and reuses eight passing engine checks. All installed artifact class
bytes match final production classes, so no repeat test/install is needed.
Two new-test recording-surface assumptions failed and are retained; correcting
those assumptions changed no equation, source fixture or numerical bound.

The new COMMITTED_ERROR discrete column is included in private/public pending
corrector rollback with the existing transport history. Prepared layout tokens
must be rebuilt. The original continuous coordinates and first two memory
indices retain order; version-one detached restart still rejects delayed rows.

The physical engine remains qualified only for positive effective T1. Its
adapter explicitly rejects the bypass branch until the separate hybrid stage
coupling, independent dynamics and unchanged network envelopes qualify it.
There is no new-engine bypass, external-simulator, allocation or elapsed-speed
claim. Pending PSS2A work stays outside the tested artifact and scoped commits.

Local Core receipts are `java-first-degov1-bypass-v1`, `v2`,
`java-first-degov1-bypass-artifacts-v1`, and
`java-first-degov1-bypass-plugin-v1` through `v3` under `.verification-build`.
No full catalog or reactor test run was repeated.
