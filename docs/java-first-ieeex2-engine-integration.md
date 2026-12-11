# IEEEX2 family-engine import boundary

This checkpoint pairs the existing sixteen-constant IEEEX2 record with the
qualified positive-time physical owner in Core. Core and Plugin remain on
1.6.2-SNAPSHOT. Model equations, block diagrams, numerical proofs and exact
external-reference provenance stay in private Core:
`docs/dynamic-models/java-first-engine-ieeex2-network.md` and
`docs/dynamic-models/java-first-engine-ieeex2-native.md`.

The public integration surface is normalized machine terminal sensing into
the controller and controller field output back into the machine. It needs
neither a current/compound-supply connection nor the extended machine phasor
layout. Cold configuration freezes source data and minimum-time policy before
live execution. An imported supported compensation provider preserves the
distinction between rated-voltage sensing and physical bus magnitude.

`JavaFirstIeeex2EngineIntegrationTest` covers six focused boundaries:

- Exact mapping of all sixteen entered constants, original-record receiving,
  fifteen declared recording channels, seven machine outputs and flat response
  without initializing the retained native controller.
- The original TF1=1 record under a three-cycle bus fault, against both
  retained solvers at the existing angle/speed/voltage/field ceilings.
- Entered TF1 values 0.5, 1 and 2 without borrowing retained normalization;
  the prepared physical owner responds to a voltage-reference increment.
- Supported imported compensation, off-base normalized sensing and reverse
  field publication without supply/speed/current inputs.
- Frozen explicit minimum-time policy, entered record preservation and
  independence from later source mutations.
- Explicit rejection of invalid or TF2-bypassed records by the native binding.

The separate typed TF2=0 component is not selected implicitly. Its stiff 5 ms
extension failure remains open in Core. Nonunit-TF1 retained equation
differences are also preserved there; their physical qualification uses the
independent native and converged coupled references, not widened retained
solver tolerances.

The one existing IEEEX2 retained full-trajectory conformance test is selected
alongside these six methods. No unrelated Plugin, full Core or allocation
suite is repeated. The already-qualified isolated Core output is installed
without rerunning its tests; class hashes must remain unchanged across that
packaging step. Plugin execution binds the exact installed Core library JAR hash; the Core
test artifact is installed for the paired workspace but is not on this selected
runtime classpath. It checks dependency identities before and after and confirms all seven
methods executed with no skipped gate. Raw restricted reference material is
not added to Plugin.


## Automatic request import boundary

The focused continuation parses three temporary records derived from the
existing fixture: each zero-request profile and their combined request.
Every entered coefficient is preserved at import and after engine receiving.
The prepared Core row exposes its separate effective-coefficient metadata;
the original transport columns retain their indices. The boundary test checks
flat receiving, a nonzero response, exact checkpoint replay and absence of
legacy numerical initialization. Mathematical rules, diagrams and original
reference trajectories remain in private Core evidence.

Only the new automatic method and the original flat-import method are
selected for this continuation. The earlier ordinary conformance/fault
receipts remain at their recorded runtime identities; they are not presented
as automatic-profile evidence. No broad Plugin regression or performance
claim is made. Both projects continue to use 1.6.2-SNAPSHOT.
