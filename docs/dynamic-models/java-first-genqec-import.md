# Native GENQEC explicit equation-family receiving

GENQEC and the GENQECU allocation wrapper retain their existing native
GenqecMachine implementation and input mapping. GENQEJU remains the separate
native GenqejMachine; it is not selected as GENQEC. No parser, catalog, schema,
normalization, physical equation, input default or native alias changes here.
Plugin-only controllers remain deferred.

The explicit consumer calls Core GenqecModels with **GENQEC** and the same
immutable native GenqecData object before initialization. It copies machine
data/identity/type/status/poles/grounding, preserves the attached IEEEVC object
and generator, and rebinds imported SEXS/TGOV1 controllers. Core owns the six
physical coordinates, four-iteration stator solve and private electrical
histories. The private Core document `docs/dynamic-models/java-first-genqec.md`
maps the diagram, equations, bases, removed windings and observation epochs.
Plugin adds no physical realization.

## Input and validation boundary

Standard native input remains one integer selector plus sixteen constants:
Td01, Td011, Tq01, Tq011, H, D, Xd, Xq, Xd1, Xq1, Xd11, Xq11, Xl, S1, S12,
Kw. Native zero selects exponential; every nonzero selector maps to native
scaled quadratic. The typed Core API's separate saturation selector is not a
new DYR format. The USRMDL GENQECU wrapper retains its existing allocation
header. Source resistance still comes from RAW and D retains conversion by
100/network Hz. Typed saturation factors remain factors, while inherited
percent fields stay zero. Native constructor normalization and strict
nonfinite admission remain unchanged.

The only Plugin production edits recognize the final family facade in three
existing validator boundaries: native GenqecMachine report identity, immutable
compound-data lookup, and the existing removed-q-transient owner condition.
Validation thresholds, severity and non-mutating behavior are unchanged.
The supported Tq01=0/Xq1=Xq branch keeps its original treatment. Constructor-
retained Xq11>Xq1 after the compound lower bound retains its warning, rather
than being reclassified as an ordinary ordering error. Other round rotors
still require a positive q-transient time; subtransient zero-time rejection
is not relaxed by this port.

Default GENQEC compensation and an attached IEEEVC record retain their own
observation behavior. Each stator callback advances exactly four iterations;
reading the terminal-power or field-current cache does not imply another solve.
Native named Psi'q is Psikq directly. The existing immutable Map.copyOf view
is preserved without adding an iteration-order guarantee.

DynamicSimulationSolverBase forwards its existing GENQEC frequency option to
the final facade, including false to clear an earlier owner flag. Ordinary
DStabSolverImpl uses an explicit machine policy. No optimized-owner cohort,
solver equation or schedule changes. Compatible controller preparation and
all-bus frequency fallback remain in place. Full family snapshots and
staggered options explicitly reject.

## Focused acceptance: 2026-12-07

JavaFirstGenqecPortIntegrationTest passes thirteen actual-Maven methods:

- Native cardinality, units, identity/grounding and six-state configuration.
- Exact flat/fault traces on both ordinary solvers with imported controllers.
- Exciter status and Pm edits preserve publication order.
- Malformed standard records cannot replace an attached family.
- Active/inactive/invalid-time validation preserves native identity and data.
- Standard/wrapper GENQEC and native GENQEJU stay distinct.
- Explicit snapshot/staggered rejection.
- Native constructor correction and strict nonfinite/zero-primary-time rejection.
- Removed q-transient and retained compound ordering produce the same reports.
- IEEEVC attachment before/after selection preserves metadata and sensing.
- Enabled GENQEC frequency policy preserves both ordinary solver traces.
- Native named-state sign and immutable observation view.
- Two unchanged reference-fixture inputs, standard-0-coarse and wrapper-1-coarse,
  compare exactly through 1,200 paired native/family steps. Original RAW/DYR,
  load policy, .0005-second step, .3-second horizon and three-cycle fault at
  .05 seconds remain intact. These are paired input-fixture checks, not newly
  scored independent native CSV trajectories.

Samples compare all bus voltages/frequencies, six machine coordinates and
public fluxes, mechanical history, terminal-power cache, source/stamp, both
field-current bases, compensated voltage, named states, numeric recorders and
imported controller outputs/records. Core separately checks every private
coordinate/start/slope/cache field.

The existing GENSAE validator method guards the adjacent identity mapping.
All three unchanged GenqecParameterValidationTest methods also pass: supported
removed winding, invalid/subtransient times, and the ordinary-round-rotor
counterexample. Total: **17 selected methods**, zero failures/errors/skips.
No full-suite repeat or reference regeneration occurred. Core kernel/facade
and allocation evidence was reused; artifact packaging/install skipped tests.
All 107 runtime JAR identities remain stable during the accepted run, on
matching Core/Plugin **1.6.2-SNAPSHOT**.

Core lib SHA-256: `31ffb1b1cae92a435b2b7e7d4b4311991ba5a99c9af4844cf99b225b8f51b8ae`.
Core test SHA-256: `a5710315c84f2b3d36fea9b936a6486526c146563a9edf25679d0dca47540e47`.
Local coordinated receipt:
`.verification-build/java-first-genqec-plugin-v1/verification-summary.json`.

This accepts one retained Core machine port. Existing independent schema,
salient-branch, compensation and whole-machine trajectory limitations remain
open. No native/reference threshold or historical failed result is relabeled.
New-engine algebraic convergence, physical stability, performance, release,
CML retirement and SIMD remain separate gates. The object facade has no
allocation claim; zero-byte evidence belongs to its primitive kernel. GENQEJ
requires a separate KIS saturation realization/acceptance slice.
