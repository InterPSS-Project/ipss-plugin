# Imported physical-engine connection qualification

Seven focused methods pass against the installed Core JAR for `5b412610e`
(SHA-256 `7857c84efe57a81bb9ea61e646eeda87cbce7a6654158d520f2fb90fbd5fefe7`)
and the current Plugin public loader/factory implementation. Five methods are
new; two existing source-poisoning and governor-policy methods are rerun.
This is imported-record, physical-connection, history and assembly evidence.
Independent model equations and numerical-reference qualification remain in
Core; this batch does not replace those gates or qualify a large case.

## Shared imported-fixture batch

Each profile uses the original supplied RAW/DYR files unchanged, disables
case-preparation auto-discovery, explicitly selects constant-impedance active
and reactive loads, requires a strictly complete dynamic import, and solves
load flow with tolerance `1e-12`. Physical preparation uses the public
`PSSEMultiFileLoader.prepareFamilyDStab` factory with no governor policy file.

| Profile | Original fixture pair under `testData/adpter/psse/v33/` | Step / steps |
| --- | --- | --- |
| Accepted PSS2B | `SMIB/SMIB_v33.raw`, `HspModels/pss2b.dyr` | 0.0025 s / 32 |
| Shared WSIEG1 | `HspModels/dual-network.raw`, `HspModels/wsieg1-dual.dyr` | 0.0025 s / 32 |
| GENQEC curve | `SMIB/SMIB_v33.raw`, `SMIB/SMIB_v33_genqec.dyr` | 0.00025 s / 320 |

One shared batch routine applies the same declared event: Bus1 fault impedance
`j0.2`, application at 0.02 s, clearing at 0.04 s and final time 0.08 s. Sparse
and dense accepted samples agree within `1e-10`. A separately prepared sparse
twin agrees exactly after the first source's native speed, Pe, PM, EFD and H
are poisoned. Model-specific late changes also exercise the frozen source
boundary. Initial physical receiving leaves the native operating point and
entered controller/curve records unchanged; no retained initialization or
advance supplies the physical state. Restoring the initial checkpoint replays
every accepted sample exactly, including both event transitions.

The three angle movements are approximately `0.00230315`, `0.00263857` and
`0.00868878` rad respectively, ensuring the batch executes moving trajectories.
The semantic checks use the existing `1e-12` converged-observation bound; exact
copy arithmetic and exact twin/replay comparisons are separate checks.

## Connection witnesses

- The imported stabilizer selects `PSS2B_ACCEPTED`, with 12 owned history
  coordinates. RAW1 receives authoritative machine speed minus one; RAW2
  receives machine-base terminal P. VS reaches the prepared exciter input.
  Late native gain/input-selector edits cannot change those prepared routes.
  This validates VS binding and history/replay; stabilizer-role recording
  metadata is a separate follow-on and is not credited by this batch.
- WSIEG1 owns one turbine row. PRIMARY and SECONDARY drive the two distinct
  machine PM commands. The two logical governor recording views share the
  row but resolve to different output coordinates. The supplied operating
  point normalizes their values equally, so unequal shaft values are not
  manufactured by changing the fixture. A reversible recording-only probe
  distinguishes the prepared gathers with two sentinel publications; both
  values are restored before any observation or advance. Probe values are
  excluded from all physical trajectory comparisons.
- The supplied GENQEC record selects `GENQEC_0` with its original saturation
  selector. Coherent model Pe, selected sensing voltage and raw VT remain
  distinct publications. Late native reactance and NETFRQ edits cannot alter
  the prepared nominal-frequency profile.

An initial harness assertion incorrectly assumed the supplied WSIEG1 shaft
values would differ; it is retained as a rejected test attempt. The final test
uses the original equal-output trajectory and the separate reversible gather
witness. Two compile-only harness corrections are retained too. No production
source, supplied record, physical ceiling or numerical setting was changed.

## Explicit TGOV1 policy handoff

A fourth original fixture, `SMIB/SMIB_v33_genrou_tgov1.dyr`, uses a temporary,
explicit one-line code-2 request for bus 1, generator 1 at 16.5 kV. The loader
first reports REGISTERED. Final physical receiving reports APPLIED for the
actual point: old maximum `1.2`, requested initialized travel `0.50001`, and
effective maximum `0.50001`. The test checks the exact numeric expression
`old + (requested - old)` and derives APPLIED versus UNCHANGED from the actual
point rather than assuming every fixture must change. Entered vMax remains
`1.2`, the source-located line/code/target metadata remain explicit, and the
native operating point is unchanged before and after physical stepping.

## Runtime and scope

The origin method checks the machine closures, accepted PSS2B equations,
WSIEG1 equations, physical owner, graph, numerical scheme, recording and
initial-policy service all resolve to the actual Core JAR. The focused output
contains only the two relevant Plugin loader/factory classes, the three test
classes and the launcher; it contains no Core numerical classes. Fixture,
source and JAR hashes are checked before and after the batch. There is no
Core overlay, full suite, Maven installation or timing claim in this check.

Evidence is retained privately under
`.verification-build/machine-readiness-agent/plugin-hybrid-physical-v1/`
in the sibling Core checkout. The selected paired import profiles do not
establish complete imported-system coverage or an external-reference
trajectory result.

## 2026-12-12 shared C/hydraulic delivery

Core source `4f95d57bdeda06f48cd04f2ac0e8921322797dbd` was compiled from an
isolated committed export and passed 59 tests in 14 affected classes. Its
installed library SHA-256 is
`22b094f865808ff58a2947bc48be7bbdc13339ea6d37756273f8162f1038dcae`;
all 4,678 packaged main-class payloads match the tested output. Installation
ran no tests and preserved the installed Core test artifact.

Three selected Plugin methods pass on that actual library, without Core
class overlays: imported PSS2C shared signals/role recording/replay,
representative imported HYGOV2D shared machine ports/replay, and numerical
class-origin verification. They use the existing original SMIB records,
strict load flow, a moving 20--40 ms fault, 80 ms total time, 2.5 ms steps,
sparse/dense agreement at `1e-10`, exact checkpoint replay and post-prepare
native source poisoning. All fixture and runtime JAR bytes remain unchanged.
The 32-step PSS2C trace records finite stored role channels with VS mapped to
the prepared output. The hydraulic trace checks speed and shaft-PM through
the shared binding interface.

The mixed HYGOV2D/WPIDHYD/WESGOVD equation/history/reference evidence remains
in Core; this representative Plugin check does not claim three separate
import profiles. C code6/code7, tail and gate evidence also remains in the
Core component/owner tests. See the Core block maps
`docs/dynamic-models/java-first-engine-pss2c-coupled.md` and
the individual HYGOV2D/WPIDHYD/WESGOVD model maps. Earlier seven-method Plugin evidence keeps
its original Core `5b412610e` identity. No full suite, performance result or
all-model release qualification is claimed here.
