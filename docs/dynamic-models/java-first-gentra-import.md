# GENTRA explicit Java-first receiving

The native direct parser and builder remain the import path. They still create
`GentraMachine` by default, accept exactly nine GENTRA constants, preserve AF
metadata and attach IEEEVC through its existing two-constant record. No record
alias, cardinality, model catalog entry or default selection changes.

For the migration consumer, the focused integration test creates
`FamilyGentraMachine` with private Core `GentraModels` and the explicit GENTRA
selector. It retains the original `GentraData` object, copies live machine data,
identity, type, status and pole count, transfers the attached controls and keeps
the IEEEVC metadata object. The parent's dynamic generator device is replaced
before initialization. This is explicit pre-initialization selection, not an
in-place mid-step migration or snapshot conversion API.

The Core model owns all equations and model documentation. Its private
`docs/dynamic-models/java-first-gentra.md` maps the three named states, algebraic
E'd, inherited EQ1 field/swing/stator blocks, native predictor lifecycle and
IEEEVC boundary. Plugin introduces no copied equations. The inherited physical
kernel remains distinct from record decoding and existing builder conversions:
MVA/kV bases, native damping conversion, source-impedance stator resistance,
Xl=X'd, Sliner=0.85 and unchanged saturation receiving. AF remains metadata;
no additional dynamic coordinate or acceleration multiplier is introduced.

The only Plugin production change maps the final family facade to the native
GentraMachine name in parameter-validation reports. Both remain uncovered by
the existing generic-machine validation branch; this change does not invent
new numerical validation or mark the model covered. Native model identity and
active/inactive reporting are retained.

## Focused acceptance

`JavaFirstGentraPortIntegrationTest` passes eight actual-Maven cases:

- Actual imported native record metadata, bases, damping, resistance and
  grounding survive explicit replacement.
- IEEEVC can attach before or after selection and keeps identical data/sensing.
- Both ordinary solvers produce exact paired flat/fault trajectories on the
  imported two-bus fixture.
- Imported SEXS and IEEEVC retain controller status, live compensation,
  shaft-power edits and network-event ordering.
- Missing/extra or invalid GENTRA constants cannot displace the attached family.
- Malformed IEEEVC records cannot replace the model or its compensation data.
- Validation preserves the native uncovered identity and imported metadata.
- Named states remain immutable and AF is retained.

The paired traces compare all bus complex voltages/frequencies, both machine
angles/speeds/powers/field voltages/currents, E'q and algebraic E'd, named and
numeric recorder channels, electrical predictor histories, IEEEVC sensed
voltage and attached exciter observations. Fault runs require moving electrical
power. No tolerance is introduced for these paired comparisons.

The existing `GentraPsseSmibConformanceTest` also executes once, retaining its
native reference-consumer envelope and original fixtures. This is compatibility
with the existing reference test, not a new simulator campaign or expanded
independent qualification. The final result is **nine tests, zero failures,
errors or skips**, on matching Core/Plugin **1.6.2-SNAPSHOT**. The Maven gate
compiles one Plugin production class and two affected test classes; all 107
runtime JAR identities stay unchanged during the accepted run. Earlier cached
probe setup/test-fixture failures are retained locally; they did not change
solver equations or acceptance thresholds.

The private local receipt is
`.verification-build/java-first-gentra-plugin-v1/verification-summary.json` in
the coordinated Core workspace. Core installation used its qualified output
with tests skipped. No full Core or Plugin suite repeats for this slice.

Independent equation/unit and physical-equilibrium questions, full family
snapshot copying, split/staggered integration, new-engine adoption and production
performance retain their separate gates. The object-based facade makes no
zero-allocation claim; the unchanged Core EQ1 kernel has its own accepted
allocation evidence. No restricted simulator material is added here.
