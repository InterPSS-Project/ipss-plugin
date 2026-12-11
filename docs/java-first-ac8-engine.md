# Imported AC8B / ESAC8B engine qualification

`JavaFirstAc8EngineIntegrationTest` receives the two separately supplied
original records through strict import. The existing AC8B helper stages its
archived export order temporarily; original numeric tokens and fixture files
remain unchanged. ESAC8B uses its own supplied fifteen-field record, rather
than a synthesized AC8B conversion. Production factories retain their current
default runtime; this test explicitly constructs the new engine.

Four new cases cover flat receiving without native controller initialization,
original faults on both retained solvers, typed supported optional-time bypasses
and known-provider maps at nonuniform rated voltage. Bounds remain fixed at
5 ms: angle .01 rad, speed 1e-4 pu, voltage 1e-3 pu and actual published field
.03 pu, with positive fault response required. Typed edits follow strict import.
ESAC8B's unsupported zero-field-time variant remains rejected; its typed bypass
case keeps that field time positive.

The physical sensor normalizes on both the plain fallback and the known
zero-compensation provider branch. Five explicit field-current slots retain
their exciter base and distinct observation roles; the reverse field output
matches the engine's machine input. The unequal-base case distinguishes sensed
voltage from physical bus magnitude. Wider providers, nonzero compensation
and active external stabilizers require separate prepared ownership.

Thirteen selected Plugin cases pass: four new engine, two existing AC8B
reference, one ESAC8B reference, five analytic/adaptive PID and saturation
boundaries, and one schema/defaults check. The initial new-test identity getter
typo was corrected to the established API, preserving its failed source/log.
Maven then passed all thirteen; a runner expected-count mismatch was corrected
by revalidating original XML without rerunning numerical work. No source gate,
supplied reference or numerical threshold changed.

Core qualifies 80 distinct affected standard cases and three reused component
allocation cases. These cover receiving, 84 added mixed choices, 64 fault
profiles, an independent 48-configuration driven component reference,
refinement, independent active limits, normalized/current maps, source freezing,
explicit recording, sparse/dense replay and private/public failure handling.
Only changed/new methods rerun after the deliberate failure-fixture correction;
unchanged results carry exact source/class/runtime identities. Packaging and
installation skip already-qualified Core tests and verify artifact class bytes.
Both repositories remain aligned on 1.6.2; no full catalog or timing campaign
repeats.

Private Core modeling pages map all blocks, coordinates, receiving, input roles,
limits and observation declarations to implementation. Fourteen diagram
channels per owner distinguish raw storage from output values without inventing
native semantic names. Automatic event-side recording and whole-run costs are
not extended by this checkpoint. Historical separate dialect-boundary and
amplifier-crossing limitations remain explicit.

Receipts java-first-ac8-engine-receiving-v1/v2,
java-first-ac8-engine-receiving-allocation-v1, java-first-ac8-engine-v1/v2,
java-first-ac8-engine-artifacts-v1 and java-first-ac8-engine-plugin-v1/v2 bind
sources, classes, reports, runtime JARs and exact artifacts. Pending AC7C,
AC3C and PSS2A work is excluded and preserved. Wider compositions, non-nominal
system and independent engine/external references, recording costs, whole-run
performance, release and retirement remain open.
