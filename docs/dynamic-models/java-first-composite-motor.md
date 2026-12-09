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
