# IEEE 300 / IEEE 8500 dynamic co-simulation

`Ieee300Ieee8500CoSimulationBenchmark` replaces 100 transmission load-bus
demands with 100 independent, complete IEEE 8500 feeder networks. It uses the
existing IEEE 300 RAW and machine/controller data and the existing
`IEEE8500/Master-InterPSS.dss` feeder data. Input reference files are unchanged.

The fixture retains the loader's prepared dynamic solver, including its
operating-point compensation, parameter checks, and imported-model policies.
This is a transmission transient-stability simulation with three-phase
algebraic feeder solves, not QSTS. Core integrates the transmission machines and
controllers using modified Euler. Each feeder is solved at every transmission
network iteration, including predictor, corrector, fault application, and fault
clearing. The interface carries balanced positive-sequence voltage and aggregate
feeder P/Q. Negative- and zero-sequence feedback are outside this case's scope.
The ideal interface transformer retains the feeder's supplied source-voltage
reference. Its fixed per-unit voltage ratio is
`k = Vsource_reference / |Vtransmission_initial|`; thus `Vfeeder = k * Vtransmission`.
The voltage-base ratio still applies physically, and no interface impedance is
added. This preserves the intended feeder operating voltage when the solved
transmission bus is away from 1 pu. The supplied IEEE 8500 source is 1.05 pu.
Tap selection is automatic for every attachment, using the solved transmission
power-flow voltage and the feeder's imported source target before settling its
controls and scaling its power. There is no Bus526-specific tap input. For
example, the Bus526 ratio `1.11365524124` is a calculated result, not a setting
reused at other buses. Here the reported ratio means `Vfeeder_pu / Vtransmission_pu`.
Each ratio remains fixed during the transient, so disturbances propagate into
the feeder without automatic voltage clamping or instantaneous tap control.
The supplied feeder files do not specify motor or inverter differential models;
this fixture does not invent such dynamics or perform EMT simulation.

## Load replacement and scaling

The fixture selects the 100 largest active positive-P load buses without
generation or existing dynamic devices. Descending real demand and ascending bus
ID break ties deterministically. Selection happens before attachment.

Each attachment imports its own feeder graph and retains its own voltage state
and factorization cache. No feeder solution or mutable network is shared across
load buses. Actual imported bus and branch counts are reported rather than
assuming that the feeder's node count equals its bus count.
The standalone ideal source and its artificial stiff-source branch are retired;
transmission imposes its boundary voltage at the physical `sourcebus` terminal.
The complete feeder downstream of that terminal is retained.

The 100-feeder case uses eight workers. Core snapshots transmission boundary voltages
before dispatching independent feeder solves to a bounded worker pool, joins
all results, and then solves transmission. Machine integration, event handling,
and convergence decisions stay on the coordinating thread. A regression checks
the sequential and two-worker results at every transmission bus and feeder port.

For an original load `S0` on transmission base `St`, solve the unscaled feeder
at `k * V0`, where `V0` is the original transmission bus voltage, then choose
`scale = Re(S0) * St / Re(Sfeeder_MVA)`. Multiply the feeder MVA base by this
factor while preserving its per-unit parameters. This represents a homothetic
feeder: physical powers and shunt admittances multiply by `scale`, and physical
series impedances divide by `scale`. Scaling only the load records would change
the feeder's voltage-drop and loss behavior and is not the scaling used here.

An explicit reactive compensator at the boundary supplies the remaining initial
Q difference. Its power varies as `Qcomp * |V/V0|^2`, so both P and Q match the
original load at initialization, including feeder losses. The compensator may
consume or supply reactive power and is reported in `mapping.csv`.

The original load records and bus load P/Q are removed. The feeder's frozen
static Norton matrix is reduced to its ABC boundary port, then projected to
positive sequence and converted to the transmission MVA base. The fixed matrix
contains feeder branches, transformer taps, shunts, and nominal load Norton
admittances, including the PF solver's numerical stabilization. It is not a
dynamic Y-matrix or the nonlinear load Jacobian.

```text
YD_abc = Ybb - Ybi * inverse(Yii) * Yib
YN = (Sbase_D / Sbase_T) * |k|^2 * positive_sequence_projection(YD_abc) + Ycomp
Iport = YN * V - conjugate(Sfeeder(k * V) / V)
```

`YN` is stamped once in transmission's shunt admittance and its matching
`YN*V` term is included in the updated current source. Thus net load current is
precisely the scaled nonlinear feeder plus compensator current. `mapping.csv`
records each actual transmission-base Norton conductance and susceptance.
The squared voltage ratio is the admittance transformation through the ideal
interface transformer. Terminal power and current convergence are checked on
the transmission base. Mapping exports include the feeder source reference and
voltage ratio, and boundary exports include the actual feeder source voltage.
The reduction performs three triangular solves against the factored feeder
matrix without changing physical bus voltages or control states. It applies
to one active swing source; the frozen equivalent must be recomputed if taps,
topology, or the fixed load Norton data change.
A small-system regression compares this Norton formulation with direct current
coupling. The full case explicitly rejects prefault boundary-magnitude drift
above `1e-5`.
The fixture sets transmission static loads to constant impedance and excludes
pre-existing dynamic loads at replaced buses.
Current and monitoring getters never solve the feeder. Core's
`NetworkIterationAware` callbacks evaluate it; a converged-action callback
checks the accepted-voltage current correction and requests another numerical
pass if it exceeds `1e-7` on transmission current base. These passes do not
advance physical time or differential states.
The dynamic transmission voltage tolerance is `1e-9`, the frozen feeder voltage
tolerance is `1e-10`, and each network solve allows up to 48 iterations. Core's
bounded mixing fallback is explicitly enabled for the memory-free feeder ports;
it retains the same voltage and terminal-current convergence gates. Feeder
initialization first settles discrete controls at `1e-8`, then solves the frozen
operating point at `1e-10` before calibrating the scaling and compensation.
Because PF's convergence rule uses voltage magnitudes, each boundary evaluation
also repeats frozen feeder solves until terminal current changes by at most
`1e-10` on transmission base. Failure to settle within 20 passes fails the run.

The distribution solver refreshes the eliminated source-column RHS from the
live source voltage. This update applies both to cached factorizations and to
numeric value reuse with frozen regulator metadata. A source phasor change does
not itself change the matrix. Tests compare the reused result with a freshly
rebuilt matrix, including small phase changes and both branch orientations.

Regulator and capacitor controls settle during feeder initialization, then stay
fixed during the short transient. This avoids interpreting an algebraic
iteration as elapsed time for a slow device. For longer studies, explicit
physical-time control models would be needed.

## Running

The benchmark is explicitly selected and is excluded from the default Surefire
scan. Java 21 and the matching installed Core dependency are required.
The recovery verification used the unchanged matching Core checkout installed
under the isolated local version `1.5.3-bus526-recovery-SNAPSHOT`, avoiding a
concurrently replaced shared snapshot. Current commands use the Core version
selected in the root POM. Install that matching Core build first. Tests and
fixtures now live in `ipss.test.plugin.core`; the retained results describe
the original recovery verification.

```powershell
$env:MAVEN_OPTS = "-Xms64m -Xmx384m -XX:ActiveProcessorCount=4 -Djava.io.tmpdir=E:/InterPSS-results/td-ieee300-ieee8500/tmp"
python tools/run_bounded.py --log E:/InterPSS-results/td-ieee300-ieee8500/100-feeder-example-01.log -- mvn.cmd -B -Pisolated-verification "-Dmaven.multiModuleProjectDirectory=E:/InterPSS-results/td-ieee300-ieee8500" "-Dverification.run.id=100-feeder-example-01" -pl ipss.test.plugin.core -am "-Dtest=Ieee300Ieee8500CoSimulationBenchmark" "-Dsurefire.failIfNoSpecifiedTests=false" "-DargLine=-Xms256m -Xmx6g -XX:ActiveProcessorCount=8 -Djava.io.tmpdir=E:/InterPSS-results/td-ieee300-ieee8500/tmp" test
```

Run settings are in the `Ieee300Ieee8500CoSimulationBenchmark` section of
`ipss.test.plugin.core/src/test/resources/test-config/ipss.plugin.3phase.json`. The checked-in case
currently uses 100 feeders, eight feeder workers, automatic interface taps,
the dynamic ABC solver, a 5 ms step, and a 0.5 s transient. A finite-impedance balanced
fault at Bus1 starts at 0.1 s and clears after 0.02 s. `feederCount` can be
reduced explicitly for diagnostics; a reduced run does not validate the
100-feeder workload. The 100-feeder setting uses an empty `replacementBusId`
to select the largest eligible demands. To reproduce the single Bus526 case,
set `replacementBusId` to `Bus526`, `feederCount` to one, and `feederWorkers`
to one. An explicit bus requires exactly one feeder and fails
if the bus is ineligible; it never falls back to a different load.
The 100-feeder power-flow case uses a bounded 4 GiB test heap. The native ABC
comparison required at least 5 GiB with bounded JVM threads; 4 GiB exhausted
memory. The current full transient verification uses a bounded 6 GiB heap.
The single-feeder case and regression tests use 2 GiB. Workstation memory must
support the configured budget.

The configured output directory is
`E:/InterPSS-results/td-ieee300-ieee8500/reference-preserved-results` for the
current 100-feeder case. Single-bus traces remain under `bus526-results` and
earlier 100-feeder traces remain under `results`. Bounded logs and isolated
Maven build outputs also go to E:. Create the `tmp` subdirectory before the
first run. Maven still runs from the repository root, so case paths retain
their normal module-relative meaning.
Each invocation creates a unique `run-*` subdirectory and prints its path as
`TD_DYNAMIC_OUTPUT`, preserving earlier successful and failed traces.

- `mapping.csv`: all selected buses, feeder sizes, scaling, original P/Q, and
  reactive compensation.
- `initial-power-flow.csv`: solved transmission power-flow magnitudes for all
  active buses, a `below_0p95_pu` flag, and a `feeder_attached` marker. The voltage
  snapshot is taken before feeder replacement and dynamic initialization. Values
  strictly below 0.95 pu also print `TD_INITIAL_VOLTAGE_WARNING` before feeder
  imports; exactly 0.95 pu is not flagged. The summary reports all flagged buses
  and flagged attachment buses. These warnings do not modify the operating point
  or attachment selection.
- `boundary.csv`: every feeder's boundary voltage and P/Q at every accepted
  integration step, plus both sides of fault application and clearing.
- `machine-speed.csv` and `machine-angle.csv`: all imported machine traces,
  exported with round-trip double precision and duplicate event timestamps.
  These exports also run after an integration failure, preserving partial traces.
- `TD_DYNAMIC_SUMMARY` in the bounded run log: actual sizes, time settings,
  and elapsed time.

CSV output retains the complete configured samples. Writers stop with failure
at 512 MiB per file or below a 2 GiB free-space reserve; they never decimate
channels or samples automatically. Reuse of an existing bounded log filename is
rejected; choose a new name for subsequent runs.

## Regression checks

`Ieee300Ieee8500CoSimulationTest` exercises two independent feeders, initial
P/Q preservation, original-load removal, read-only getters,
transmission integration, and a balanced fault with both event sides retained.
`DistributionSourceVoltageCacheTest` additionally covers both branch directions
with factor caching enabled and disabled, retaining frozen regulator metadata.
The interface-tap regression uses two distinct attachment voltages and checks
the initialized feeder target, preserved P/Q, and fixed-ratio phasor response
during a boundary perturbation.

```powershell
python tools/run_bounded.py --log E:/InterPSS-results/td-ieee300-ieee8500/check.log -- mvn.cmd -B -Pisolated-verification "-Dmaven.multiModuleProjectDirectory=E:/InterPSS-results/td-ieee300-ieee8500" "-Dverification.run.id=smoke" -pl ipss.test.plugin.core -am "-Dtest=Ieee300Ieee8500CoSimulationTest,DistributionSourceVoltageCacheTest" "-Dsurefire.failIfNoSpecifiedTests=false" "-DargLine=-Xmx2g -Djava.io.tmpdir=E:/InterPSS-results/td-ieee300-ieee8500/tmp" test
```

Convergence assertions fail the run on an unsuccessful feeder solve, network
iteration, initialization, or integration step. These checks establish internal
coupling consistency; they are not an independent trajectory validation against
a reference simulator.

## Initial verification (legacy equal-pu interface)

The 2026-11-23 full run completed the configured 0.2 s transient at 5 ms steps
with 100 independent feeders and eight feeder workers. The imported graphs
contain 369 transmission buses (including generator step-up buses), 487,700
distribution buses, and 489,500 distribution branches. Distribution counts
include the retired standalone-source objects.

The replaced initial demand totals 20,856.91 MW and 6,306.97 Mvar. The maximum
initial P/Q mismatch measured from the exported records was below `5.1e-9` MVA;
maximum prefault boundary-voltage magnitude drift was below `2.2e-9` pu.
The run exercised 825 bounded mixing updates without relaxing convergence gates.

Output verification found all 4,500 boundary records (45 per feeder), plus
69 channels with 43 samples each in both machine exports. Both machine samples
at fault application and clearing are retained. The full run and the dedicated
precision-export test passed; a separate regression run passed 25 tests covering
coupling, source-voltage reuse, feeder controls, and test configuration.

`E:/InterPSS-results/td-ieee300-ieee8500/verified-run.json` points to the accepted
result directory. Its `verification.json` records numerical checks, source,
input and binary hashes, output checksums, Java provenance, and test reports.
The single case elapsed time was 766.787 s, including import, initialization,
simulation and export; this is not a warmed performance comparison. This short
case establishes the implemented workload, not long-duration dynamic accuracy.

## Extended fault numerical check (legacy equal-pu interface)

The follow-up case changes only the fault start to 0.1 s and the requested
duration to 0.5 s. It retains 100 feeders, eight workers, 5 ms steps, the Bus1
three-phase fault with `Z = j0.5` pu, and clearing at 0.12 s. Solver tolerances
and the 48-iteration coupling budget are unchanged.

The run did not reach 0.5 s. Fault application and clearing converged, and the
last accepted state was 0.35 s. The next PREDICTOR evaluation at 0.355 s exhausted
48 outer network iterations. Bus192 led the remaining voltage change of
`1.0553258267265164e-9` pu, above the `1e-9` pu tolerance. Its feeder-port current
change was `1.9515516764632928e-7` pu at failure. No inner feeder power-flow or
terminal-current settling failure was reported. This identifies an outer
coupling convergence-budget issue; it does not establish inner feeder divergence
or successful completion with a larger budget.

The partial output contains 7,500 boundary records, including both sides of
both events. Accepted boundary magnitudes range from 0.863005628543 pu to
1.06504132574 pu, and maximum prefault magnitude drift is below `3.6e-9` pu.
The machine CSV export occurs after successful integration and was not reached
in this failed run. The bounded log and failure diagnostics are preserved.

`E:/InterPSS-results/td-ieee300-ieee8500/fault-0p1-duration-0p5-run.json` points
to the partial traces and `numerical-check.json`, including the failed stage,
residuals, tests, configuration, and input/output/binary hashes. The initial
successful 0.2 s evidence remains unchanged.

## Native dynamic ABC feeder solver

`dynamicFeederSolver` selects the feeder solver in the benchmark JSON and is
enabled for the follow-up comparison. Setting it to `false` restores the
power-flow solver used in the extended fault check. The transmission solver,
fault parameters, steps, scaling, Norton stamps, and outer convergence limits
are unchanged.

The fixture first settles the same static operating point, then imports an
independent `DStabNetwork3Phase` for each feeder. It transfers the solved ABC
voltages, scalar and phase transformer taps, capacitor load values, source
status, and scaled MVA base. This avoids selecting a different discrete-control
operating point during the solver comparison. Initialization PF caches are
released before stepping. Each boundary evaluation subsequently calls the
native `initDStabNet()`-prepared `solveNetEqn()` ABC network path, with exact
source-row/column elimination rather than an approximate stiff source impedance.

Standard dynamic initialization represents static load demand as impedance.
To preserve this case's supplied ZIP equations, the test fixture adds an
explicit current compensation for the dynamic load Norton admittance:

```text
Yextra = Yii_dynamic - Yii_powerflow
Icustom(Vabc) = Yextra * Vabc + Iphase_loads_and_generators(Vabc)
```

The matching terms cancel in the physical network equation. Feeder iterations
require a maximum complex phase-voltage change of `1e-10` pu and retain the
terminal-current settling gate. A two-feeder regression checks voltage-dependent
P/Q at perturbed magnitude and phase, and all transmission-bus voltages through
a small fault, against the power-flow path at `1e-7` pu tolerance.

This comparison changes the network solver, while preserving the supplied
algebraic devices. No motor, inverter, or other differential feeder devices are
added. The fixture rejects such devices rather than silently omitting their
integration. `TD_FEEDER_SOLVER` identifies the selected path, and
`TD_FEEDER_DYNAMIC_LINEAR_SOLVES` counts actual native ABC solves on completion
or integration failure.

The completed 100-feeder native ABC comparison reproduced the outer PREDICTOR
iteration limit at 0.355 s, led by Bus192. Its remaining voltage change was
`1.053317544297272e-9` pu after 48 iterations, versus `1e-9` pu allowed. No inner
feeder failure was reported. All 7,500 accepted boundary records matched the
power-flow run within `3.629e-9` pu in voltage magnitude. The dynamic path made
4,861,985 native ABC linear solves and retained 69 machine channels with
73 samples each through 0.35 s, including event-side duplicates. Thus changing
the feeder network solver alone did not remove this outer coupling limit.

`E:/InterPSS-results/td-ieee300-ieee8500/dynamic-feeder-run.json` points to its
numerical evidence. PNG and SVG overview, comparison, and machine-response
plots are in that run's `plots` directory. A separate regression run passed
38 three-phase tests and the Core test-configuration check.

## Original single Bus526 numerical check (superseded)

The single-feeder dynamic ABC case completed the full 0.5 s run with the same
Bus1 fault at 0.1 s, clearing at 0.12 s, and 5 ms steps. Only Bus526's demand was
replaced: 145.3 MW and -34.9 Mvar initially, including feeder losses and the
reported boundary reactive compensation. The other transmission loads were
retained. The imported feeder contains 4,877 buses and 4,895 branches.

All 306 coupling solves converged, with a maximum of 25 out of 48 iterations
and maximum current correction below `5.48e-9` pu. Prefault voltage-magnitude
drift was below `4.27e-9` pu. Bus526's accepted boundary magnitude ranged from
0.875795327259 to 0.94284116046 pu. No inner feeder network or terminal-current
settling failure was reported. This establishes numerical completion of the
single-attachment setup; it does not qualify the 100-feeder case or constitute
independent trajectory validation.

The run retained 105 boundary samples and 69 machine channels with 103 samples
each, including both sides of fault application and clearing. The benchmark,
explicit Bus526 selection test, and Core configuration check passed. The single
case elapsed time was 70.253 s, including import, initialization and export.

The original traces and verification remain in
`E:/InterPSS-results/td-ieee300-ieee8500/bus526-results/run-3214556726155309444`.
The voltage, P/Q, and coupling plots are under that run's `plots` directory as
PNG and SVG files.

Those original traces converged numerically but retained a depressed boundary
voltage after clearing. They used equal transmission and feeder per-unit
voltages, imposing about 0.943 pu on a feeder specified at 1.05 pu. The
reference-preserving interface above supersedes that initialization policy.
`preserveFeederSourceVoltage=false` is retained only to reproduce the legacy
case; the corrected default and current JSON setting are `true`.

The fault-clearing audit confirms that the transmission matrix is exactly
restored and that accepted current-balance residuals remain small. With all
machine/controller states frozen, the legacy feeder attachment still selected
the lower-voltage equilibrium after clearing. This occurred with both Norton
and direct-current coupling, while the no-feeder network recovered. Retaining
the supplied feeder reference with the derived transformer ratio restores the
original frozen-state solution to within `2.5e-9` pu without changing integration
states or numerical tolerances.

## Corrected single Bus526 recovery verification

The corrected dynamic ABC case completed 0.5 s with the same fault, clearing
time, 5 ms steps, load equations, frozen slow controls, and convergence limits.
The fixed interface ratio is `1.11365524124`, derived from the supplied 1.05 pu
source reference and the initial Bus526 magnitude `0.942841160460` pu. The
matching Norton admittance conversion includes the squared ratio. Initial
demand remains 145.3 MW and -34.9 Mvar, including feeder losses and compensation.
The ratio stays constant throughout the simulation; the feeder source follows
the live transmission phasor rather than being clamped to its reference.

Bus526 is `0.942970788927` pu immediately after clearing at 0.12 s and
`0.942775572029` pu at 0.5 s. Its maximum post-clearing magnitude deviation
from the initial value is `0.000129629` pu. All 306 coupling solves converged,
using at most 35 of 48 iterations; the maximum accepted current correction was
`4.97e-9` pu. The feeder solver performed 102,098 native ABC linear solves.
All 105 boundary records and 69 machine channels with 103 samples each were
retained, including duplicate event timestamps.

The benchmark and relevant regressions passed 46 tests with no failures,
errors, or skips. Added checks cover complete transmission-matrix restoration,
accepted current balance, and frozen-state recovery with both Norton and direct
current coupling. These checks identify the original depressed trajectory as
an alternate equilibrium of the legacy feeder setup, rather than an uncleared
fault stamp. This verifies internal consistency of the corrected single-bus
case. The subsequent 100-feeder result below requires its own recovery assessment;
the single-bus frozen-state audit does not qualify that larger system.

`E:/InterPSS-results/td-ieee300-ieee8500/bus526-verified-run.json` points to the
corrected traces and a verification manifest containing configuration, test
reports, diagnostic evidence, and input/source/binary/output hashes. The run is
`bus526-results/run-8738744039060186522`; its `plots/bus526-voltage-recovery.png`
and `.svg` compare the legacy and corrected voltage, reactive power, and
iteration histories. The adjacent plot manifest records both trace hashes and
the plotting script hash.

## Automatic-tap 100-feeder 0.5 s numerical check

The 2026-11-24 rerun completed the full 0.5 s with 100 independent feeders,
eight feeder workers, the dynamic ABC feeder solver, and automatic fixed
interface voltage ratios. It retained the Bus1 three-phase fault from 0.1 to
0.12 s, its `j0.5` pu impedance, the 5 ms step, and all convergence limits.
The imported graphs contain 369 transmission buses, 487,700 distribution buses,
and 489,500 distribution branches, including the retired feeder-source objects.

The calculated ratios range from `0.986191070022` to `1.15491264592`. All 100
feeder sources initialize at their supplied 1.05 pu target. Initial replacement
demand remains 20,856.91 MW and 6,306.97 Mvar; the maximum exported initial power
component mismatch is below `4.1e-9` MVA. Maximum prefault boundary-magnitude
drift is `4.2441e-9` pu. The live feeder/transmission voltage mapping agrees
with the exported fixed ratios to within `1.45e-11` pu throughout the run.

All 306 coupling solves converged, using at most 48 of 48 iterations. Maximum
accepted port-current change is `2.524e-8` pu against the `1e-7` limit. The run
performed 4,942,873 native ABC linear solves and passed the previous 0.355 s
failure point. The benchmark and Core configuration check passed two tests with
no failures, errors, or skips. Reported case elapsed time is 6,663.931 s, including
import, initialization, and export; this is not a matched performance comparison.

Numerical completion does not resolve the post-clearing voltage depression.
Bus526 starts at `0.942841160460` pu, is `0.850442700982` pu immediately after
clearing, reaches a minimum of `0.846379925383` pu at 0.225 s, and ends at
`0.848790074459` pu. Bus63 starts at `0.958271591039` pu and ends at
`0.914570048132` pu. These are the only two attachments with final magnitude
decreases greater than 0.01 pu. Automatic initial tap selection therefore does
not establish voltage recovery for the full system. Distinguishing a selected
algebraic equilibrium from the physical response needs a separate larger-system
audit; no independent trajectory validation was performed.

The run retains 10,500 boundary records and 69 machine channels with 103 samples
each through 0.5 s, including both sides of fault application and clearing.
`E:/InterPSS-results/td-ieee300-ieee8500/100-feeder-reference-preserved-run.json`
points to `reference-preserved-results/run-6869653787710885528` and its
`verification.json`. That manifest includes per-bus initial, cleared, and final
voltages, test results, configuration, runtime classpaths, and source, input,
dependency, binary, and trace hashes. The exact command is retained in
`100-feeder-reference-preserved-01-command.ps1` under the results root.

The run's `plots` directory contains `100-feeder-results`, `machine-response`,
and `previous-run-comparison` as PNG and SVG files, plus a plotting manifest.
The earlier run is shown only through its last accepted 0.35 s point; its failed
0.355 s solve is marked separately. Both runs use the dynamic ABC feeder path,
but their interface reference and calibrated compensation differ, so their
trajectories are not an equivalence check.

## Initial-voltage review and frozen-state diagnosis

The original solved power flow has Bus526 at `0.9428411604604281` pu and
Bus63 at `0.958271591039244` pu. Bus526 is below the requested 0.95 pu threshold;
Bus63 is above it. The eight low-voltage attachment buses are Bus170, Bus121,
Bus192, Bus157, Bus122, Bus178, Bus526, and Bus225, ordered by increasing
initial magnitude. Across the entire 369-bus transmission graph, 18 active buses
are below the threshold. The feeder-side 1.05 pu source target does not raise
the upstream transmission power-flow voltages.

`Ieee300Ieee8500VoltageAuditBenchmark` reuses the configured case but performs
only network solves: initialization, fault application, clearing, and a separate
restart from the original algebraic voltages. Select
`Ieee300Ieee8500VoltageAuditBenchmark#auditInitialVoltageAndFrozenStateRecovery`
instead of the transient benchmark in the running command, retaining the 5 GiB test heap for
100 feeders. Its output prefix is `voltage-audit-`. The simulation clock remains
zero, and machine angle and speed changes are asserted to be exactly zero.
The diagnostic restart is separate from the original transient; no restart is
added to the co-simulation algorithm.

The 100-feeder audit reproduced low cleared voltages of `0.853853923396` pu at
Bus526 and `0.919769076401` pu at Bus63 with no differential integration.
The cleared transmission operator exactly matches the initialized operator.
Reevaluating all feeders at their original boundary voltages reproduces their
initial powers to within `1.019e-10` pu. Restarting the algebraic voltages then
recovers the original complex transmission solution within `3.195e-12` pu.
Thus the additional post-fault depression can persist on a different coupled
algebraic solution; it is not explained solely by a low initial voltage.
The physical validity of that lower-voltage branch has not been independently verified.

The threshold/snapshot regression, frozen-state audit, and Core configuration
check passed three tests. The independently repeated power-flow values agree
with the original 100-feeder transient's initial magnitudes within `4.954e-12` pu.
The review preserves the original transient traces and verification manifest.
`E:/InterPSS-results/td-ieee300-ieee8500/initial-voltage-review.json` points to
`voltage-audit-13955685823998138000`, its `verification.json`, and the sorted
`flagged-initial-voltages.csv`. The audit also retains the complete initial
power-flow report, four algebraic snapshots, operator/restart/state metrics,
test reports, and input/source/binary hashes.

## Fault-solution continuation and final-voltage acceptance

The retained abrupt-event run has two attachment buses whose final magnitudes
differ from initialization by more than 0.02 pu: Bus526 (-0.094051086001 pu)
and Bus63 (-0.043701542907 pu). Removing the matching feeder Norton pair
reproduces the lower solution, so the fixed admittance alone is not its cause.
A two-feeder diagnostic at these buses finds a continuous high-voltage solution
through the exact fault operator. Eight intermediate admittance solves recover
the initial voltages after clearing without a voltage restart or time integration.

`Ieee300FaultContinuation` implements this numerical continuation around the
stock event processor. `faultContinuationSteps: 8` selects eight admittance
levels at each event instant; `1` retains the abrupt-event solve. The helper
intercepts the transmission Y-matrix change before the processor's preliminary
network solve and restores the previous change listener afterward. It currently
supports one balanced bus-fault diagonal stamp and rejects other changes.
The final level uses the exact requested matrix entry. Its `finally` block
also restores that entry if a solve fails.

These are algebraic solver levels at a single physical instant, not a ramp in
fault impedance over physical time. Machine states, integration steps, ZIP
equations, transformer ratios, fault times, and both event-side samples retain
their original definitions. Each level uses the same voltage and current
convergence tolerances and the configured iteration ceiling; the event performs
additional solves.
The helper records all their iterations and independently checks transmission
current balance below 1e-6 pu without advancing simulation time.

The transient benchmark now records `transmission-voltage.csv` for every active
transmission bus at every original sample. `final-voltage-deviations.csv` reports
each bus's initial power-flow magnitude, initial dynamic magnitude, final
magnitude, signed change, and strict `abs(change) > 0.02` flag. The benchmark
fails if any active transmission bus exceeds this limit. Initial power-flow
values below 0.95 pu remain separately flagged. `fault-continuation.csv` retains
the intermediate numerical iteration, voltage-correction, and current-balance
diagnostics without adding physical-time samples to the voltage or machine traces.
Select `Ieee300Ieee8500VoltageAuditBenchmark#auditContinuedNortonFrozenStateRecovery`
for the frozen-state audit with eight continuation levels. Other explicitly
selected diagnostic methods retain abrupt-event, direct-current, damping, and
critical-pair experiments; they are not the maintained transient acceptance run.

The 100-feeder frozen-state continuation audit passed with the fixture's original
48-iteration ceiling. Clearing restored the initial complex transmission voltages
within `2.644e-9` pu, before any diagnostic restart. The cleared operator matched
exactly, and machine angle, speed, and integrated time changes were zero. Its
retained directory is `voltage-audit-continued-8455177783060180547` under
`reference-preserved-results`. The broader co-simulation, convergence, source
voltage, and configuration regression run passed all 50 tests.

The maintained transient configuration selects `maximumCouplingIterations: 48`,
the original ceiling. Voltage tolerance remains `1e-9` pu and port-current
tolerance remains `1e-7` pu. The existing bounded mixer remains enabled.
The explicit `Ieee300CouplingIterationAuditBenchmark` checks 24- and 32-iteration
caps on the critical pair. Both passed for that pair, but the full 100-feeder
trials exhausted their budgets at fault levels four and five, respectively.
Those runs retain their original convergence gates and are not accepted results.
The first 48-iteration transient was intentionally interrupted for that
experiment; the maintained profile restores 48. Its partial traces, both rejected
lower-budget trials, and the interruption reason remain on drive E.

## Completed 100-feeder transient verification

The full 0.5 s run passed with 100 independent dynamic ABC feeder networks,
eight feeder workers, the original 5 ms integration step, automatic fixed
interface taps, and the Bus1 balanced fault from 0.1 s to 0.12 s. The original
48-iteration ceiling and voltage/current tolerances were retained.
At 0.5 s, none of the 369 active transmission buses exceeded an absolute
magnitude change of 0.02 pu from its initial dynamic voltage.

| Bus | Initial voltage (pu) | Voltage at 0.5 s (pu) | Signed change (pu) |
| --- | --- | --- | --- |
| Bus526 | 0.942841160460 | 0.942672216801 | -0.000168943659 |
| Bus63 | 0.958271591039 | 0.958230195086 | -0.000041395953 |
| Bus10051 | 1.050700000000 | 1.049663365876 | -0.001036634124 |

Bus10051 had the largest final absolute change across the entire transmission
network. All 322 coupling solves converged; the maximum per-call iteration count
was 45 and the maximum port-current residual was `2.467e-8` pu. The 16 additional
event-continuation solves accounted for 562 of the 5,417 total coupling
iterations. The dynamic ABC networks performed 7,465,469 linear solves.

The export retains 10,500 boundary rows, 38,745 transmission-voltage rows,
16 continuation diagnostics, and 69 machine channels with 103 samples each
for both speed and angle, including both sides of both events. The initial
power-flow report still flags 18 buses below 0.95 pu, including eight feeder
attachments. Initial-low-voltage and final-deviation flags are separate.

Results are under
`E:/InterPSS-results/td-ieee300-ieee8500/continuation-results/run-5605196129346667678`.
`verification.json` records the executed settings, successful qualification
reports, source/input/binary hashes, numerical gates, sampling checks, and output
hashes. `final-voltage-deviations.csv` covers all 369 transmission buses;
`flagged-initial-voltages.csv` lists the 18 initial warnings. The `plots` directory
contains inspected PNG and SVG comparisons, a post-clear voltage zoom, machine
responses, and continuation diagnostics. The complete physical run and its
configuration check passed, alongside the 50-test broader regression suite and
the separate frozen-state and stricter-cap qualifications.

## Outer-tolerance comparison

An achieved current-balance residual is different from a configured tolerance.
The strict profile uses a transmission voltage-correction tolerance of `1e-9`
pu, an interface-current update tolerance of `1e-7` pu, and an independent
event current-balance validation limit of `1e-6` pu. Its observed residuals can
be much smaller than these limits. Increasing the validation limit alone does
not shorten the nonlinear solve.

The explicitly selected `Ieee300Ieee8500ToleranceComparisonBenchmark` tests
transmission voltage and interface-current tolerances of `1e-4` pu. The
`Ieee300Ieee8500ToleranceHybridBenchmark` instead retains a `1e-6` pu voltage
tolerance with the same `1e-4` pu current tolerance. Both experimental profiles
keep strict operating-point/device initialization and the feeder voltage
tolerance of `1e-10` pu. Their independent event current-balance limit is
`1e-4` pu. The prefault magnitude-drift check is explicitly `1e-4` pu for these
experiments; the strict profile retains its original `1e-5` pu check.
Neither experiment changes the maintained strict defaults.

The comparison preserves all 369 transmission channels, all 100 feeder P/Q
channels, all 69 machine angle/speed channels, event-side duplicates, the 5 ms
step, the 0.1--0.12 s fault, and the original 48-iteration ceiling. Numerical
agreement is assessed separately from final recovery: maximum voltage-magnitude
error against the strict trajectory at most `1e-4` pu, speed error at most
`1e-5` pu, angle error at most 0.01 degrees, and boundary apparent-power error
at most 0.1 percent of each attachment's initial apparent demand. These are
internal numerical comparisons, not independent simulator acceptance.

The full 100-feeder trial with both outer tolerances at `1e-4` pu failed before
the fault. Its last accepted point was 0.055 s; the PREDICTOR evaluation at
0.060 s exhausted 48 iterations with Bus526 leading the voltage correction
(`2.061e-4` pu) and an interface-current update residual of `7.902e-4` pu.
The maximum accepted voltage-magnitude error was `8.086e-5` pu at Bus526.
The rejected trial has no 0.5 s result. Accepted samples, failure diagnostics,
and a plot are retained in
`E:/InterPSS-results/td-ieee300-ieee8500/tolerance-comparison-results/run-13905836643735474844`.

The two-feeder Bus63/Bus526 qualification verifies that passive residual
recording leaves every transmission complex voltage and machine angle/speed
unchanged within `1e-12`. It also reproduces the coarse prefault failure and
checks the mixed profile through 0.14 s, including both fault events. The
mixed profile's maximum voltage-magnitude error was `4.166e-6` pu, speed error
`1.024e-9` pu, angle error `1.307e-6` degrees, and event current-balance residual
`2.781e-6` pu. Its full-case acceptance requires a separate 100-feeder run.

`network-residual.csv` records existing solver-stage diagnostics without
re-evaluating injections. Additional current-injection assembly can change
algebraic caches, so the recorder must not call it to obtain extra residuals.
Independent KCL values remain the existing 16 event-continuation checks.

The full mixed-tolerance trial completed 0.5 s and passed all comparison gates.
Its voltage tolerance was `1e-6` pu and its interface-current tolerance was
`1e-4` pu. The maximum achieved event current-balance residual was `1.784e-5`
pu, below the experimental `1e-4` limit. This deliberately differs from the
strict profile's `1e-6` current-balance validation limit.

| Comparison against the strict trajectory | Maximum error | Acceptance limit |
| --- | --- | --- |
| Transmission voltage magnitude, all 369 buses | `4.398e-6` pu | `1e-4` pu |
| Transmission complex voltage, recorded for review | `4.599e-6` pu | Not a separate acceptance gate |
| Voltage magnitude at 0.5 s, all 369 buses | `6.765e-7` pu | Included in the trajectory gate |
| Machine speed, all 69 channels | `4.995e-9` pu | `1e-5` pu |
| Machine angle, all 69 channels | `1.934e-5` degrees | 0.01 degrees |
| Boundary apparent power, relative to initial demand | 0.001092 percent | 0.1 percent |

The worst voltage-magnitude error occurred at Bus526 at 0.405 s; the largest
final error against the strict run occurred at Bus192. Machine angles retain
the monitor's convention of degrees relative to the unchanged reference
machine. The mixed profile also passed the original strict prefault-drift
limit of `1e-5` pu across all 369 buses: its maximum drift was `3.680e-6` pu.
At 0.5 s no bus exceeded 0.02 pu deviation from initialization. The largest
deviation was `0.001036656922` pu at Bus10051. The 18 initial low-voltage flags
remain unchanged; the operating point was not retuned.

The mixed run used 3,963 coupling iterations versus 5,417 in the strict run.
Its 16 continuation solves used 400 iterations versus 562. However, dynamic
ABC linear solves increased from 7,465,469 to 7,596,551 (about 1.8 percent).
Fewer coupling iterations therefore did not reduce feeder linear-solve work.
The observed complete-study times were 9,742.794 s for this trial and
10,555.762 s for the historical strict invocation. These are single runs on a
shared workstation, not a controlled repeated performance benchmark.

The accepted result directory is
`E:/InterPSS-results/td-ieee300-ieee8500/tolerance-hybrid-results/run-10661147537809278434`.
`tolerance-comparison.json` records each accuracy gate, full raw and comparison
CSV hashes, actual classpath/dependency hashes, source snapshots, binary
comparisons, and executed test reports. All 113 shared dependency JARs match
the strict run. The manifest explicitly records the different test-JAR path
with identical configuration-helper bytecode and the three omitted JSON-library
JARs that this case does not use. The numerical engine dependency is unchanged.

The export retains 38,745 transmission-voltage samples, 10,500 boundary samples,
and 103 samples for each of 69 machine channels for both angle and speed,
including both sides of both events. Three inspected PNG/SVG figures compare
voltage trajectories (including the rejected coarse prefix), event current
balance and both work counters, and machine trajectory errors. The accepted
full run and configuration check passed two tests, in addition to the 37
qualification/regression checks. The strict profile remains the maintained
default; the mixed profile is a qualified option for this specific case.

## Primary interface voltage guard

`Ieee300Ieee8500VoltageGuardBenchmark` selects the voltage-primary study.
Its `primaryInterfaceVoltageGuard: true` setting requires every attachment's
boundary-voltage update to pass before accepting a coupled network solution.
The interface tolerance is derived from each network-solve context as
`0.5 * transmissionVoltageTolerancePu`; it cannot be configured looser than
this relationship. The selected transmission tolerance of `1e-6` pu therefore
gives an interface tolerance of `5e-7` pu. The historical strict and mixed
profiles retain their original criteria for reproducible comparisons.

The guard compares the current transmission boundary phasor with the boundary
phasor used for the preceding feeder evaluation, on the transmission per-unit
voltage base. It uses the transmission solver's active convergence norm:
maximum real/imaginary component change by default, or complex-magnitude
change when that norm is selected. A phase-only change is therefore checked.
Comparing the transmission voltage with the imposed feeder-source voltage
would not be a convergence test, since those values match through the fixed
interface ratio by construction.

After the transmission voltage test passes, the existing converged-action
callback refreshes the feeder responses. The primary interface voltage guard
then requests another network iteration if any boundary update exceeds half
the transmission tolerance. The existing `1e-4` pu interface-current guard
remains an additional safeguard. Independent event current-balance validation
also remains at `1e-4` pu. No extra current-injection assembly is performed by
the voltage recorder, and device states and physical time are not reset.

`interface-voltage-guard.csv` records the stage, solver evaluation time,
maximum interface voltage change, derived tolerance, and accepted/rejected
status for every coupled network solve. The summary also counts port
corrections requested by the voltage guard while the current guard would
already have passed. This distinguishes actual use of the new guard from a
run that merely enables an inactive option. Existing CSV schemas and sampling
remain unchanged. The new study writes to
`E:/InterPSS-results/td-ieee300-ieee8500/voltage-primary-results`.

The voltage-primary 100-feeder run completed 0.5 s and passed all acceptance
checks. All 322 accepted network solves satisfied the derived `5e-7` pu
interface limit. The maximum accepted boundary update was `4.953217219e-7`
pu. The voltage guard independently requested 372 port corrections while
the current guard would already have passed, confirming that voltage was an
active acceptance condition. The 48-iteration ceiling, 5 ms time step,
automatic interface ratios, dynamic ABC feeder solver, and original fault
from 0.1 s to 0.12 s were retained.

| Comparison against the strict trajectory | Maximum error |
| --- | --- |
| Transmission voltage magnitude, all 369 buses | `2.132349e-6` pu |
| Transmission complex voltage | `2.224954e-6` pu |
| Voltage magnitude at 0.5 s | `6.998380e-7` pu |
| Machine speed, all 69 channels | `2.113554e-9` pu |
| Machine angle, all 69 channels | `8.201622e-6` degrees |
| Boundary apparent power relative to initial demand | 0.000528461 percent |

The largest trajectory voltage error occurred at Bus526 at 0.185 s. The
maximum prefault drift was `2.021482e-6` pu, below the original `1e-5` pu
limit. All existing voltage, machine, and apparent-power comparison gates
passed. The independent event current-balance residual remained below
`1.173496e-5` pu, satisfying the secondary `1e-4` limit. No transmission bus
exceeded 0.02 pu final deviation from initialization; Bus10051 had the
largest final deviation, `0.001036643229` pu. All 18 initial low-voltage
flags remain present.

The study used 5,454 coupling iterations, including 514 iterations for the
16 continuation solves, and 9,176,059 dynamic ABC linear solves. These are
more than the preceding current-guarded mixed profile's 3,963 coupling
iterations and 7,596,551 ABC linear solves. The tighter boundary condition
therefore increased numerical work in this case. The observed complete-study
time was 12,103.269 s; historical invocation times are not a controlled
repeated runtime comparison.

Results are retained in
`E:/InterPSS-results/td-ieee300-ieee8500/voltage-primary-results/run-16933129107481335895`.
`tolerance-comparison.json` records the primary guard, comparison gates,
37 passed qualification/regression checks, the two passed full-run checks,
actual settings, source/input/dependency/class hashes, and output hashes.
All original channels and event-side duplicates are retained: 38,745
transmission-voltage rows, 10,500 boundary rows, and 103 samples for each
of 69 machine channels for both angle and speed. Four inspected PNG/SVG
figures show the half-transmission voltage guard, voltage trajectories,
event current balance and work counters, and machine errors. The legacy
profiles and their retained reference results are unchanged.

## Reuse of corrected network endpoints

Modified Euler still integrates each physical interval with its predictor and
corrector. The shared Core scheduler can now carry the accepted corrector's
network solution into the next predictor, instead of repeating an ordinary
`INITIAL` network solve at the same physical time. The first interval obtains
its starting network solution normally. Fault application, clearing and changed
electrical inputs retain their required algebraic solves and input rebasing.

Unconditional omission is unsafe for the supplied distribution motor model:
its `afterStep()` can change protection status and electrical demand. In the
retained negative experiment, omitting all subsequent starting solves changed
the protection-case voltage by 0.0076015274 pu and the motor output by
0.0815280737 pu. The guarded implementation refreshes that changed endpoint.
The balanced protection pair then agreed within 2.7881e-11 pu in complex
voltage and 7.0314e-9 across the motor's public numeric and boolean state/history
fields.

Reuse requires the same physical timestamp and a matching electrical
certificate: network and operator identity, monotonic matrix revision,
activity and membership, terminal voltages, injected currents, custom sources,
voltage norm/tolerance, iteration settings and observation owners. The standard
positive-sequence backend and standard/imported stepping implementations are
qualified. Other solver/backend implementations retain fresh starting solves
unless they provide their own qualified implementation. Nonfinite settings,
an unsupported certificate, explicit invalidation, clock changes and
reinitialization also reject reuse.

Matching the electrical fingerprint alone is insufficient at a loose stopping
threshold. An additional unbalanced protection trial at the engine's default
1e-4 voltage tolerance exposed a 0.0085542210 pu voltage difference. The final
policy also requires achieved endpoint quality. Positive-sequence correction
must be no greater than `min(transmission tolerance, 1e-6)`; the ABC backend must
have a measured full-phase correction no greater than
`min(network tolerance, 1e-9)`. These are reuse eligibility checks, not changes
to the configured stopping tolerances. Under-refined endpoints retain their
ordinary starting solve. At the default tolerance, the final transmission pair
reused 21 endpoints with a maximum complex-voltage difference of 3.4871e-8 pu;
the unbalanced protection pair reused six and had zero measured voltage,
machine and numeric motor-state differences.

The optional `INetwork3Phase.captureNetworkEndpointState()` capability defaults
to an unsupported result. `DStabNetwork3phaseImpl` supplies a phase-aware
certificate containing all ABC voltages and currents, including custom
injections and the ABC matrix identity/revision. It does not run another
network solve or advance device history. Optional preparation records the last
successful iteration's full-phase correction. Tracking is enabled only for the
ABC network driven by that solver; nested IEEE 8500 solves retain their existing
full-phase convergence checks and do not incur this extra tracking. This also
prevents a common-mode phase change from being hidden by positive-sequence
convergence. Registered iteration callbacks require
an explicit owner assertion before their unchanged `INITIAL` pass may be
omitted. This case's driver supplies that assertion for its independently
solved static ZIP feeders and read-only observers, and invalidates the endpoint
when interface settings or observers change.

The new `Ieee300Ieee8500EndpointReuseBenchmark` profile enables
`reuseCorrectedEndpoint` with the same 0.005 s interval, 0.5 s duration,
0.1--0.12 s fault, eight continuation levels, 48-iteration ceiling,
1e-6 transmission tolerance, 5e-7 interface voltage guard and 1e-4 current
guard. Historical benchmark profiles explicitly retain their previous fresh
starting-solve behavior. The paired qualifications check all transmission bus
phasors, all machine angles/speeds, physical/event-side timestamps and the
distribution motor's numeric state/history fields, including protection timers.
Severe unbalanced distribution clearing uses a 200-iteration budget in both
controls: its legacy control exhausted 48 iterations at the unchanged 1e-9
voltage tolerance. This does not change the 100-feeder profile's budget.

The maintained fix is in Core's `AbstractDStabSolver` and `INetwork3Phase`.
The case comparison uses the isolated local artifact
`1.5.3-endpoint-guarded-v5-SNAPSHOT`, preserving the pinned engine's model
classes. Only the shared scheduler and the optional ABC interface differ;
the added scheduler record stores certificate identity. The candidate manifest
under `E:/InterPSS-results/td-ieee300-ieee8500/endpoint-reuse/guarded-v5`
records maintained/compiled source hashes and every changed Core class.
The maintained Core checkout is also built separately and its network,
event-timing and controller-stage regressions are run against the source fix.

Run the explicit large verification with the retained command
`E:/InterPSS-results/td-ieee300-ieee8500/100-feeder-endpoint-03-command.ps1`.
It selects `Ieee300Ieee8500EndpointReuseBenchmark` and the isolated Core artifact,
and keeps all generated outputs on E:. Numerical work counters and trajectory
agreement are reported separately from wall time.

The completed `100-feeder-endpoint-03` run passed through 0.5 s and reused
99 accepted endpoints. Its 223 network calls comprise one ordinary `INITIAL`
at t=0, 100 predictors, 100 correctors, two pre-event checks, two event updates,
two post-event checks and 16 same-time continuation solves. The existing
callback reports the six event checks as `INITIAL`; the derived
`network-stages-classified.csv` records their source-defined event roles while
preserving the original exports. Ordinary starting solves after t=0 were
omitted throughout this case. The same-tolerance control used 322 network calls,
5,454 coupling iterations and 9,176,059 ABC linear solves; endpoint reuse used
223 calls, 4,427 coupling iterations and 7,939,975 ABC linear solves. The single
invocation took 11,053.164 s, with other qualification jobs overlapping its
beginning, so these runs do not establish a controlled wall-time speedup.

Across all 369 transmission buses and preserved physical/event-side samples,
the maximum voltage-magnitude difference was 1.816011e-6 pu against the
same-tolerance control and 2.156236e-6 pu against the stricter control. Maximum
complex-voltage differences were 1.895833e-6 and 2.249095e-6 pu, respectively.
All 100 boundary-power comparisons and all 69 machine angle/speed channels
passed their retained gates. Against the same-tolerance control, the largest
machine angle difference was 7.458698e-6 degrees and speed difference was
4.009592e-9 pu. These internal comparisons do not replace independent reference
acceptance.

At 0.5 s, zero of 369 buses exceeded 0.02 pu change from the initial voltage;
the maximum change was 0.001036724 pu. All 18 initial power-flow voltages below
0.95 pu remain flagged, with the supplied power-flow solution and feeder
mapping unchanged. Maximum prefault drift was 2.001331e-6 pu, below the
unchanged 1e-5 limit. The maximum accepted interface-voltage correction was
4.940817e-7 pu against the 5e-7 guard, and maximum event current-balance residual
was 1.173496e-5 pu against the 1e-4 guard.

The complete export, `endpoint-reuse-verification.json`, comparison CSVs and
inspected PNG/SVG plots are retained under
`E:/InterPSS-results/td-ieee300-ieee8500/endpoint-reuse-results/run-6534924929019092365`.
All 38,745 transmission-voltage rows, 10,500 boundary rows and 103 samples per
machine channel are retained, including fault-side duplicates. The maintained
Core fix passed 119 selected tests; the final Plugin qualification passed 48,
backward compatibility with the pinned original Core passed 31, and the full
100-feeder invocation passed its two selected checks. All six Plugin reactor
modules compiled and packaged with tests skipped; the full unfiltered test
suite was not run.
