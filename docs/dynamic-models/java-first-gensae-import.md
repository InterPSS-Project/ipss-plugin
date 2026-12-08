# Native GENSAE explicit Java-first receiving

Native GENSAE retains its twelve-constant record and GensaeMachine runtime.
GENSAL remains the distinct IeeeVcSalientPoleMachine. No parser, catalog,
schema, physical equation, alias or default import behavior changes here.
Plugin-only controllers are outside this migration slice.

The explicit consumer calls Core GensaeModels with **GENSAE** before
initialization. It preserves native machine data, identity, type, active status,
poles, grounding and the same IEEEVC metadata object, attaches the facade to
the original generator, and rebinds imported controllers. Core owns the five
physical coordinates and electrical histories. The private Core document
`docs/dynamic-models/java-first-gensae.md` contains the block diagram, equation
map, units, signed q-coordinate, saved-start integration and observation epochs.
Plugin adds no physical realization.

The only production edit maps final FamilyGensaeMachine to native
GensaeMachine identity in DynamicParameterValidator reports. Time constants,
reactance ordering, damping, H, resistance, rating, active handling, severity
and non-mutating validation retain their existing rules. The adjacent existing
IEEEVC salient validator method guards the unchanged sibling mapping.

## Native boundary

The twelve constants retain Td01, Td011, Tq011, H, D, Xd, Xq, Xd1, Xd11, Xl,
S(1.0), S(1.2). The shared native Xd11/Xq11 receiving convention stays intact;
the Core kernel has separate direct unequal-axis coverage. D retains the
existing 100/network-Hz conversion; saturation fractions .08/.32 become percent
8/32 internally. IEEEVC remains a separate two-constant RC/XC record and can
attach before or after explicit selection.

Native named-state order is E'q, Psi''q, Psi'd, Speed deviation, Angle.
Psi''q is minus stored Psiq11. The observation view remains immutable.
Missing/extra constants reject before displacing an attached family. Physical
ordering, zero-time and nonfinite values remain visible to the existing
validator; this does not introduce stricter parser admission or normalize data.
Full family snapshots and staggered execution explicitly reject. The run-level
Flux0 frequency option does not create frequency dependence in GENSAE's stator.
Compatible controller execution and all-bus frequency fallback remain native;
no shared solver/optimized-owner cohort was changed.

## Focused acceptance: 2026-12-07

JavaFirstGensaePortIntegrationTest passes twelve actual-Maven methods:

- Native record cardinality, units, identity/grounding and five-state receiving.
- Exact flat/fault traces on both ordinary solvers with imported SEXS/TGOV1.
- Exciter status and Pm edits retain callback/publication order.
- Malformed records cannot replace an attached family.
- Active/inactive/invalid-time validator identity and unchanged machine data.
- Distinct native GENSAE/GENSAL defaults.
- Explicit snapshot/staggered rejection.
- Existing physical/nonfinite validation boundaries.
- IEEEVC metadata/observations before and after selection.
- The existing run-level frequency option with unchanged GENSAE behavior.
- Named-state order, q sign and immutable view.
- Exact paired trajectories for two unchanged field-reference fixtures:
  esst1a-fault-coarse and open-mva50-coarse. Original RAW/DYR profile contents,
  constant-power load policy, step .0005, half-second horizon, three-cycle
  fault at .05 seconds and original controllers remain intact. All 2,000 paired
  steps compare exactly. No reference or threshold is regenerated.

Paired samples include every bus voltage/frequency, all machine coordinates,
flux, mechanical history, source/stamp, both field-current bases, IEEEVC,
named states, numeric recorder channels and imported controller outputs/records.
Core separately compares private native current/start/first-rate histories.

The unchanged GensaeRecoverySmibTest initial-state/base method also passes on
its existing eighteen profiles and original bounds. Its broader recovery
angle/feedback/governor discrepancies remain open, as do the field study's
published independent limitations. The exact family/native pair plus initial
checks do not establish a complete independent GENSAE acceptance matrix.
Together with the affected sibling validator guard this is **14 selected
methods**, zero failures/errors/skips. No full-suite repeat was run. The
accepted Core kernel/facade evidence was reused, and packaging/install skipped
tests. Matching Core/Plugin versions remain **1.6.2-SNAPSHOT**; all 107 runtime
JAR identities stay unchanged during the accepted run.

Core lib SHA-256: `293db2033d2248a6d601cdfc85ba05c816e402ccf39628611542f8f982a31aab`.
Core test SHA-256: `6473529bace5ec3c0e3183d7e8c381387136949af7cf12e778405f1448a5ba86`.
Local coordinated receipt:
`.verification-build/java-first-gensae-plugin-v1/verification-summary.json`.

The retained port is accepted and can be credited as one machine class.
Independent source/physical, new-engine, performance and release gates,
CML retirement and SIMD remain separate. No object-facade allocation claim is
made; warmed zero-byte evidence belongs to its primitive Core kernel.
