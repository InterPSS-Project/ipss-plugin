# Dynamic simulation solver selection

`DefaultDynamicSimulationSolver` is the default for imported positive-sequence
dynamic cases. It extends the generic core solver with initialization and
model-lifecycle policies. Both normally use the same modified-Euler integration
method. The additional class does not select a different integration formula.

The import loader already installs this solver. After `loadDStab(...)`, retrieve
the attached solver when needed; constructing and installing another instance
is unnecessary. Explicit installation is useful when creating an algorithm
through the core factory and choosing the imported-case policies.

## Which default is selected

| Entry point | Attached solver |
| --- | --- |
| `DStabObjectFactory.createDynamicSimuAlgorithm(network)` | Core `DStabSolverImpl` |
| `PSSEMultiFileLoader.loadDStab(...)` | Plugin `DefaultDynamicSimulationSolver` |
| `PSSE3PhaseMultiFileLoader.loadDStab(...)` | Core `DStabSolverImpl` with `DynamicEventProcessor3Phase` |
| Explicit `algorithm.setSolver(new StaggeredEulerSolver(algorithm))` | Optional staggered Euler solver |

The core factory belongs to the engine and does not depend on plugin classes.
The loader supplies the imported-case policy layer after creating the core
algorithm. The deprecated solver names remain compatibility entrypoints for
the same implementation as their neutral replacements.

The three-phase loader selects the ABC network solver and fault-event handler.
The positive-sequence imported-case solver requires a scalar network operator
and must not be attached to an ABC-only network.

## Differences from the generic core solver

The table describes untouched defaults and the additional initialization hooks.
Callers can explicitly configure the generic engine and individual models.

| Behavior | Generic core solver | Imported-case default solver |
| --- | --- | --- |
| Integration method | Uses the algorithm's selection; the factory selects `MODIFIED_EULER` | Uses the same algorithm selection |
| Parameter preparation | Core/network/model initialization | Also runs plugin parameter rules and configures `IntegrationStepAware` models before state initialization |
| Initial network balance | Uses the initialized dynamic network | Also retains a fixed Norton current residual to preserve the solved operating point, unless caller-owned custom current injections take precedence |
| Constant-current load reduction at low voltage | Network default is `SINE`, using the configured switch voltage | Selects `ELLIPTIC`, with reduction below 0.5 pu |
| Bus-frequency measurements | Standard factories create measurement blocks; the solver does not select dependencies | Selects required local, remote and output dependencies; unknown/custom consumers retain all-bus coverage |
| Controller preparation | Existing CML execution; callers/models can select compiled paths | Automatically prepares qualified controller graphs for modified Euler; custom graphs keep compatible execution |
| Model-specific event memory | General engine event and network lifecycle | Also synchronizes bus-frequency angle memory and supported voltage-derivative/plant-controller acceptance hooks at the prescribed boundaries |
| Maximum network iterations | Constructor default is 20 | Constructor default is 50; an explicit positive caller override can raise the budget |
| Network convergence defaults | `1e-4` pu voltage correction, `MAX_COMPONENT`, two minimum fresh iterations | Inherits those settings; benchmark overrides remain explicit |
| Anderson network mixing | Disabled by default | Disabled by default; qualified bounded mixing requires explicit opt-in |

The constant-current curve changes only the low-voltage reduction of the
existing current-load component. It does not choose the active/reactive ZIP
fractions. Load conversion, generator netting and coordinated power-flow
controls remain separate preparation decisions.

The initial network residual has the form:

```text
I_fixed = Y_dynamic * V_initial - I_devices(V_initial)
```

Keeping that residual prevents a representation or rounding difference between
the solved power-flow network and dynamic Norton network from immediately
moving the algebraic operating point. Caller-owned custom current-injection
tables are preserved. This residual is distinct from the auxiliary converter
Norton compensation removed by the optimized network profile.

Preserving initial network balance does not force controller derivatives to
zero, repair incorrect models or make an intentionally non-flat case flat.
The load-current and initialization policies can produce different trajectories
from an otherwise untouched generic core setup. That is different from changing
between the deprecated and neutral names, which retain the same implementation.

## Using the solver already supplied by the loader

Imports used in these examples:

```java
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.DynamicSimuMethod;
import org.interpss.dstab.algo.DefaultDynamicSimulationSolver;
import org.interpss.dstab.algo.StaggeredEulerSolver;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
```

```java
var context = new PSSEMultiFileLoader().loadDStab("case.raw", "case.dyr");
var algorithm = context.getDynSimuAlgorithm();
var solver = (DefaultDynamicSimulationSolver) algorithm.getSolver();
```

The last line obtains the existing solver for configuration or diagnostics.
Set the case's integration step, duration and output selection before
initialization, then solve power flow and initialize as usual. The constructor
does not automatically select the Texas benchmark's quarter-cycle step,
ten-second duration, tighter tolerance or full recording profile.

## Creating an algorithm manually

If `network` is an existing positive-sequence dynamic network and the
imported-case policies are wanted:

```java
var algorithm = DStabObjectFactory.createDynamicSimuAlgorithm(network);
algorithm.setSolver(new DefaultDynamicSimulationSolver(algorithm));
```

Install the solver before initialization. Constructing a solver object alone
does not replace `algorithm.getSolver()`. Keep the generic core solver when its
existing network/model policies are the intended experiment. Specialized
three-phase or hybrid solvers retain their own network and coupling roles.

## Selecting staggered integration

```java
var algorithm = DStabObjectFactory.createDynamicSimuAlgorithm(network);
algorithm.setSolver(new StaggeredEulerSolver(algorithm));
algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);
```

This is a different integration recurrence with its own derivative history and
event policy. `MODIFIED_EULER` remains the underlying derivative API selection;
it does not turn the staggered recurrence into ordinary predictor/corrector
integration. Use a fixed step and check model support at initialization.

PSS2B directly supplies the same CML block states to the shared participant
interface while retaining compiled modified-Euler execution. Its sampled-voltage
histories commit at accepted network endpoints under both methods. The
PSS2B runtime contract (Core `docs/dynamic-models/pss2b-compiled-runtime.md`) describes the
audited graph restrictions, reinitialization requirements and fine-step coupled
voltage/angle acceptance; complete controller-state parity remains open.

HYG3 directly supplies its existing Java equations and nine state coordinates
to the same participant interface. Both methods reuse prepared numerical
buffers and commit gate-backlash and deadband histories only at accepted steps.
The HYG3 runtime contract (Core `docs/dynamic-models/hyg3-prepared-curves.md`) describes
the state order, diagnostic snapshots and both-method fine-step SMIB boundary
gates. Full transient-state and production-step qualification remain open.

SVSMO3T2 supplies its states, rates and limiter projection directly through the
shared participant interface. Its coupled switching conformance also qualifies
an explicit endpoint-clock choice:

```java
var solver = new StaggeredEulerSolver(algorithm);
solver.setEndpointTimePrecision(StaggeredEulerSolver.EndpointTimePrecision.SINGLE);
algorithm.setSolver(solver);
```

`DOUBLE` is the default. `SINGLE` accumulates the timestamp passed to participant
completion callbacks with binary32 addition; it does not change integration
weights or the algorithm's nominal time. Existing participants that implement
the one-argument completion method retain their duration-based behavior.
Configure this option before initialization and record it when comparing
trajectories. The SVSMO3T2 qualification (Core `docs/dynamic-models/svsmo3t2-current-runtime.md`)
reports both methods and clocks separately. Its initially inactive/reactivated
bus devices require coherent network initialization; invalidate the prepared
network initialization state before activating new model membership.

## Selective local model substeps

Local model subdivision is an explicit modified-Euler option, disabled by default.
It addresses a model's unresolved differential states while retaining the outer
network/event interval. It does not add a network solve or advance protection
clocks at each internal step.

```java
var solver = (DefaultDynamicSimulationSolver) algorithm.getSolver();
solver.setStepSensitiveModelSubstepsEnabled(true); // before initialization
// Solve power flow, configure monitoring, then initialize as usual.
```

After initialization, inspect `getLocalSubstepPreparationReport()`. Each selected
entry includes model identity/class, affected coordinates, an entered time
constant, outer interval, local count and actual local interval. Inactive,
uninitialized metadata attachments are excluded. Initialization prepares the
final controller storage before binding optimized execution.

The qualified families are:

- Standard two-cage three-phase induction motors: local intervals are bounded by
  the smaller of 1 ms, Tp0/2 and Tpp0/2. Every internal Heun stage recomputes the
  algebraic source voltage and current. Corrector integration replays the
  accepted state with interpolated terminal phasors. Existing `subStepN` metadata
  is retained; it historically did not subdivide ordinary `nextStep()` calls.
- Exact standard ESST1A graphs: the selection considers positive lag constants
  and regulator/washout feedback gain. A coupled loop can be faster than every
  individual lag. Selected controllers use at least the resolved 1 ms local
  ceiling, with finer intervals when the conservative resolution indicator
  requires them. The complete regulator, feedback, lead-lag and transducer graph
  advances together. It does not nest separate transducer-block steps.

This selection is a numerical resolution policy, not a general eigenvalue or
accuracy certificate. Entered physical time constants and control limits remain
unchanged. Qualify the intended outer step, model mix and disturbances against a
finer run and independent references as available. The shared staggered solver
has its own recurrence and does not use this ordinary modified-Euler option.

The ESST1A predictor holds accepted boundary inputs. Its outer corrector starts
from the same accepted graph origin and interpolates sensed voltage, physical
terminal magnitude, exciter-base field current, PSS output and finite external
reference/limiter values. It retains pending origin and block histories across
zero-duration observations. An unqualified finite/infinite limiter transition
requires an explicit coherent event boundary; it is not silently blended or
bypassed. Detached snapshots from `getModifiedEulerLocalIntegrationSnapshot()`
are diagnostic evidence, not a cross-controller state-rebinding API.

For explicit component experiments, `DelayControlBlock.setLocalIntegrationSteps`
supports unlimited positive-time lags with one through 128 intervals. One keeps
the original arithmetic; larger counts own a staged local-Heun replay and require
an appropriate controller runtime plan. `DelayControlBlockState` preserves the
configuration and pending stage. A whole ESST1A graph uses
`setModifiedEulerLocalIntegrationSteps` instead of nested block-local steps.
Neither API changes imported model data or qualifies arbitrary custom graphs.

## Shared performance features

Eligible uninitialized positive-sequence dynamic networks now use the maintained
prepared polar-NR path for their static load-flow solution. The ordinary polar,
model, control and observation restrictions still apply; initialized dynamic,
custom and three-phase networks retain the appropriate generic preparation path.
Use `algorithm.getAclfAlgorithm().setPreparedNewtonEnabled(false)` to select
generic load-flow preparation for that algorithm.

Complex network solvers prepare CSC destinations and reuse them for compatible
numerical updates. Exact pattern checks and operator epochs protect symbolic,
numerical and accepted-endpoint reuse. Physical shunts remain in the dynamic
Norton matrix, including after switching and fault clearing. The matrix-local
`getJkluSolver().setCscPatternReuseEnabled(false)` setting retains ordinary CSC
conversion when needed; replacement matrices own independent settings.

See the [power-flow transfer review and validation](benchmarks/dynamic-power-flow-transfer-2026-10-30.md)
for eligible types, tests, matched timing results and qualification limits.

Sparse factor reuse, primitive current buffers, packed network iteration,
converter-compensation reformulation and accepted-endpoint certificates are
implemented in the shared engine. They are not separate numerical engines
provided only by the imported-case wrapper. Their qualification and explicit
profile settings still apply. Selecting this class alone does not enable the
complete optimized benchmark profile or establish reference accuracy.

See controller preparation and runtime settings (Core `docs/benchmarks/modified-euler-controller-preparation-2026-10-25.md`)
and bus-frequency selection (Core `docs/benchmarks/bus-frequency-selection-2026-10-25.md`)
for those specific policies.

The [current-handoff comparison](benchmarks/texas2k-current-handoff-2026-10-25.md)
separates the primitive interface from its dependent packed and endpoint paths,
including whole-run timing and numerical differences with the property OFF/ON.

## Source locations

The core factory and defaults are in `DStabObjectFactory`,
`AbstractDStabSolver`, `DStabSolverImpl` and `BaseDStabNetworkImpl` in the sibling
core repository. Plugin entrypoints and selection are in
[DefaultDynamicSimulationSolver](../ipss.plugin.core/src/main/java/org/interpss/dstab/algo/DefaultDynamicSimulationSolver.java),
[StaggeredEulerSolver](../ipss.plugin.core/src/main/java/org/interpss/dstab/algo/StaggeredEulerSolver.java)
and [PSSEMultiFileLoader](../ipss.plugin.core/src/main/java/org/interpss/fadapter/psse/PSSEMultiFileLoader.java).


### Prescribed ESST1A boundaries during whole-graph substeps

An exciter playback can prescribe terminal magnitude, exciter field current
and stabilizer output at each outer boundary. The whole-graph evaluator
uses those values for its endpoint samples and temporarily replaces them
with the selected inputs within the interval. When it leaves the stage,
it restores any caller-prescribed endpoint. This keeps output observation
and the next stage on the same boundary, including after a zero-duration
event observation. Live simulations continue to read the machine's
terminal values when the caller has supplied no override.

With whole-graph substeps enabled, `setModifiedEulerLocalInputSampling`
selects how the corrector obtains its input values. The default,
`INTERPOLATED_ENDPOINTS`, interpolates between the two outer boundaries.
`HELD_AT_INTERVAL_START` uses the initial voltage, field current, stabilizer
output, reference and limiter inputs for each substep in the interval.
The latter mode improved field-voltage MSE in two matched source-stack
components and their two-second network checks. This numerical setting is
per exciter and can be selected before a physical step begins. The network
still solves both sides of each event. The zero-duration controller refresh
samples the live event-side values and leaves the integrated state intact.
