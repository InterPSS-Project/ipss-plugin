# Java-first composite motor import and physical runtime

Both composite import scopes now pass their captured `DynModelSelector` into
the Core selector constructors before card configuration. `COMPOSITE_MOTOR`
selects three-phase A/B/C components; `ALL` composes that choice with the other
qualified component selectors. Other explicit choices retain those motors.
No schema, coefficients, record ordering or allocation scope changes.

```mermaid
flowchart TD
    D[Validated record and source scope] --> S[Capture selector]
    S --> C[Core root constructor selects A B C before card configuration]
    C --> PRE[Imported pre-receiving numerical policy]
    PRE --> R[Core receives network-local family rows]
    R --> CHECK[Final initialized-policy confirmation and report]
    CHECK --> STEP[Existing physical network and motor callbacks]
```

| Boundary | Adapter implementation | Core owner |
| --- | --- | --- |
| Explicit bus/load scope | `PSSEDStabDirectParser` legacy composite constructor call | `Cmldblu1Model` |
| Zone/source scope | Same parser, per-source constructor call | `Cmldznu2Model` |
| Pre-receiving preparation | `PsseDStabSolver.prepareImportedLoadModels`, `ImportedLoadModelSupport.prepareCompositeMotorSubstepsBeforeReceiving` | `FamilyInductionMotor.preparePhysicalIntegrationStep` |
| Initialized confirmation/report | `ImportedLoadModelSupport.prepareMotorSubsteps` | Frozen maximum/outer pair and selected family |
| Integration and network stamping | Existing physical solver/device callbacks | Core motor equations, states and Norton source |

The adapter's existing automatic two-cage policy uses a maximum interval of
`min(1 ms, Tp0/2, Tpp0/2)`. Selected performance-card motors capture that policy
before receiving, when the family layout can still be chosen. One interval
selects staged family equations; multiple intervals select local equations.
The later initialized-device pass confirms the same pair without replacing rows
and emits the existing substep report. Native motor preparation remains at its
existing initialized boundary. This resolves the former exact-class filter
that prepared only retained motors and could leave family motors on a different
integrator.

The enable switch, modified-Euler guard, active source-bus guard and single-cage
exclusion remain explicit. The pre-receiving adapter traverses the existing
composite source list. Only a family owner that captured this policy enters the
later confirmation path; unrelated unprepared family owners retain their prior
behavior. The Core public cache now also publishes ordinary equivalent
admittance at receiving, matching the retained physical receiver.

`JavaFirstCompositeMotorIntegrationTest` passes nine cases. It compares 58 full
retained/selected network pairs and 5,320 accepted endpoints across both
modified-Euler physical solvers. Coverage includes both roots, three configured
motors, represented/collapsed distribution, faults, staged/local settings,
partial/full shedding, other components under `ALL`, longer prepared steps,
disabled preparation, reports and single-cage cards. Comparisons preserve exact
bus/branch values, matrix entries, machine outputs, motor states/histories,
sources, public attributes and capacity status. Faulted cases must produce a
real voltage dip. Four staggered initialization controls reject explicitly;
they do not claim staggered support.

Eleven existing affected cases pass: six zone schema/trajectory cases, one
selector-composition case and four preparation/report/disabled/inactive/method
controls. Five focused Core methods cover the receiving/cache/preparation APIs.
No full Core reactor or broad Plugin suite is repeated.

Nine compiled faults fail assertions, covering both import scopes, pre-receiving
capture, disable policy, reports, single-cage admission, ordinary admittance
publication, one-interval mode and frozen post-receiving policy. Six installed
Core classes are identical to their actual Maven output; accepted Plugin gates
retain identical runtime JAR hashes. The paired Core modeling document is
`docs/dynamic-models/java-first-composite-motor-selection.md`; private receipt
prefix `java-first-composite-motor-plugin-` retains `v6`, `consumers-v1`,
`counterfactual-v1` and binary/source identity proofs, plus prior failed attempts.

Both projects remain on 1.6.2-SNAPSHOT. This is component import/physical-runtime
qualification, with no default or performance claim. Independent reference
trajectories, direct common-engine source publication, staggered execution,
derivative-monitor/native snapshots and parent composite port credit remain open.
The overall inventory stays 144/173; Plugin-only controllers remain deferred.


## Derivative observation qualification

The subsequent Core observation slice publishes exact retained derivative epochs
from canonical row coordinates and reusable buffers. Staged observations retain
stage-start electrical evaluation coordinates and the post-electrical slip rate;
local motors publish endpoint evaluations. Initialization resets observation and
local-count metadata. Zero intervals sample without advancing state or timers.
Ordinary full-trip reconnection now uses the held published source for both
stage current and Norton injection, and earlier ordinary factories also read
canonical row coordinates.

The nine focused Plugin cases now compare derivative snapshots and local-count
metadata for all three motors at every endpoint, retaining all 58 complete pairs
and 5,320 accepted endpoints. Core passes 25 focused methods, ten compiled assertion
faults and eight zero-allocation primitive point-rate profiles with escape
analysis disabled. The allocation claim excludes facade and snapshot-map
objects; there is no end-to-end speed claim. No full reactor or broad Plugin
suite is repeated. Receipt prefix: java-first-composite-motor-observation- and
java-first-composite-motor-plugin-observation-v1. Block/epoch/unit map:
docs/dynamic-models/java-first-composite-motor-observation.md in paired Core.

This closes the supported modified-Euler observation-map gate. Native
serialization, rollback of observation metadata, staggered execution, independent
reference trajectories and direct common-engine publication remain open.


## Physical trial rollback qualification

The Core family motor now participates in the existing PhysicalStepTrial
registration loop. Its row-scoped checkpoint restores numerical/stage history
without rewinding neighboring motors, and the owner restores published sources,
current/power/load caches, protection publication, output-table contents and
derivative observations. Prepared configuration and external network state are
held outside this local trial.

Ten focused Plugin cases pass. The existing 58 complete network pairs and
5,320 endpoints remain exact with automatic trials enabled. Eight additional
predictor/corrector rejection scenarios, covering both roots and staged/local
policies, verify that a real candidate row precedes failure, all three motor
owners and output caches restore, trials clear, and retry succeeds. This does
not establish whole-network rollback or whole-network retry equivalence.

Core passes sixteen focused cases, twelve compiled assertion faults and eight
zero-allocation numerical-row checkpoint profiles with escape analysis disabled.
A fresh-owner control detects equally corrupted retries; only its strengthened
method reran after the related gate. Receipt prefixes:
java-first-composite-motor-rollback- and
java-first-composite-motor-plugin-rollback-v1. Ownership/phase/field map:
docs/dynamic-models/java-first-composite-motor-rollback.md in paired Core.

Model-local physical trial rollback is qualified on these modified-Euler paths.
Native serialization, whole-network rollback, staggered execution, independent
references, direct common-engine publication and parent composite credit remain
open. No full reactor, broad Plugin suite or performance claim is added.


## Configured-state constructor checkpoint

Paired Core commit b909f43c7 adds a declared network-registry constructor and
value-state support before receiving. Core's state layer preserves pending
configuration/protection, nullable caches, initial bus demand and metadata, then
binds the copied allocator after network attachment. Receiving creates rows
lazily; cold owners can join restored warm registry families. The initialized
companion also preserves shared-family row indices and active trial boundaries.

The tested Core 1.6.2 artifacts were installed without repeating Core tests.
All ten existing focused Plugin motor integration cases pass against the exact
qualified Core library, retaining the paired physical trajectories, observation
checks and injected-failure recovery. Core separately passes 71 affected tests
for cold/initialized state, selector and phase-device compatibility. No full
Core reactor or broad Plugin suite was run, and Plugin production code is unchanged.

Paired Core receipts: java-first-motor-cold-final-v1,
java-first-composite-motor-plugin-cold-v1 and java-first-motor-cold-proof.json
under .verification-build. Block/field/allocation mapping:
docs/dynamic-models/java-first-composite-motor-cold-state.md in paired Core.

These Plugin cases qualify constructor/runtime regression; they do not establish
full imported-composite network serialization or complete solver checkpoints.
Custom cold allocation providers need explicit companions; parent composite,
staggered/reference, common-engine, release and SIMD gates remain open. The
Core inventory remains 144/173 and no numerical threshold or speed claim changes.


## Received-base power-record regression

Paired Core commit 39765f720 fixes system-base motor P/Q records on non-100-MVA
networks. Family receiving stores SYS_MVA in its row, while the inherited
recorder previously read an unused private 100-MVA constructor value. Core now
converts cached motor power directly using the received row denominator, keeping
the existing table/keys, motor-base mode and all other records unchanged. The
retained implementation and numerical solver paths are unchanged.

The new importedSystemPowerRecordsUseTheReceivedBaseOnBothRuntimes case fails
against the preceding Core artifact and passes with the qualified correction.
All eleven focused Plugin cases pass. Sixteen additional paired networks cover
both roots/runtimes, local/staged policies and 50/200-MVA bases through 320 solved
endpoints. Including initialization, the case performs 1,008 complete per-motor
record comparisons with raw-bit P/Q checks and unit toggles. Existing physics,
observation and injected-failure recovery cases stay passing.

Core passes 39 affected cases, including 96 receiving profiles, 32 trajectory
profiles, frozen per-row receiving bases, reinitialization and received/value/
cold copies. The packaged facade class matches actual Maven output, and the
Plugin runtime consumes the exact qualified Core 1.6.2 library. Paired Core
receipts: java-first-motor-power-record-v4, java-first-motor-power-plugin-v1,
java-first-motor-power-plugin-counterexample-v1 and java-first-motor-power-record-proof.json
under .verification-build. Block/unit mapping:
docs/dynamic-models/java-first-composite-motor-power-records.md in paired Core.

No full Core reactor, broad Plugin suite, tolerance change or speed claim is
introduced. Inventory remains 144/173; broader independent-reference, parent
composite, solver/graph, staggered, release, CML-retirement and SIMD gates remain open.
