# Native GENSAL / IEEEVC explicit Java-first receiving

Native GENSAL retains twelve constants, parser/builder conventions and
IeeeVcSalientPoleMachine as its default runtime. GENSAE retains its own
GensaeMachine exponential realization. Generic SALIENT is a different swing
contract. No importer, catalog, schema, alias, native equation or default changes
occur in this slice.

The explicit consumer uses Core IeeeVcSalientModels with **IEEEVC_SALIENT** to
create FamilyIeeeVcSalientMachine before initialization. It preserves imported
machine data, identity/type/status, pole count, grounding and the same IEEEVC
metadata object, then rebinds attached SEXS/TGOV1 controllers. The model remains
in the same generator/network slot. Core owns all equations, histories, sensing
and named states; Plugin adds no physical-model implementation. Its private Core
modeling document `docs/dynamic-models/java-first-ieeevc-salient.md` maps the block
diagram, five coordinates, bases and retained numerical epochs.

The only Plugin production edit preserves IeeeVcSalientPoleMachine as the
validator's report identity. This case precedes the generic FamilySalient parent
mapping, because the final IEEEVC facade extends that shared adapter. Existing
machine checks, severities, active handling and non-mutation remain unchanged;
the directly affected generic validator method is also checked.

## Native receiving and observations

GENSAL constants retain their native order: Td01, Td011, Tq011, H, D, Xd, Xq,
Xd1, Xd11, Xl, S(1.0), S(1.2). D keeps the existing conversion by 100/network Hz;
saturation fractions become internal percent (.08/.32 become 8/32). Rating,
voltage, source resistance and grounding conversion remain native. IEEEVC keeps
its separate two constants Rc/Xc and can attach before or after explicit family
selection without changing the metadata object or sensing rule.

Named state keys remain, in order, `E'q`, `Psi'd`, `Psi''q`, `Speed deviation`,
`Angle`. The q-flux observation negates stored Psiq11 without changing its
integration coordinate; the returned map is immutable. Sensing uses the native
held-flux source and live nominal stamp. The explicit machine flag supplies
local frequency to ordinary DStabSolverImpl; DynamicSimulationSolverBase owns
its existing run-level Flux0 policy and forwards it through qualified typed
admission. Split/staggered/full snapshot and optimized-owner paths remain
unqualified.

Strict field-count errors preserve an attached family. Existing GENSAL parsing
continues to pass physical ordering, zero-time and nonfinite numeric values to
parameter validation; the consumer tests expose that boundary without
inventing a stronger parser admission claim or normalizing the data.

## Focused acceptance: 2026-12-07

Twelve distinct methods in JavaFirstIeeeVcSalientPortIntegrationTest qualify:

- Native record constants, units, machine identity and five-state receiving.
- Exact named GENSAL flat/fault traces on both ordinary solvers with imported
  SEXS/TGOV1 controllers.
- Controller status and mechanical-power edits preserve publication order.
- Missing/extra constants preserve an already attached family.
- Active/inactive/invalid-time validation retains native identity and data.
- GENSAL and GENSAE defaults stay distinct and native.
- Split-family snapshot/staggered guards reject explicitly.
- Physical/nonfinite receiving values remain visible to existing validation.
- IEEEVC attachment before/after selection retains sensing and metadata.
- Frequency-enabled faults preserve both ordinary solver trajectories.
- Named-state order, sign and immutable view remain native.
- The unchanged existing reference study is paired exactly, using its RAW/DYR,
  constant-impedance load policy, 1/240-second step and .05/.05-second fault.
  All 240 steps compare exact native/family observations.

Comparisons include every bus voltage/frequency, machine angle/speed/Pe/Pm/Efd,
all five salient coordinates and outer flux aliases, all 29 electrical-history
fields, mechanical slopes/predictor/reference, source/stamp, both field-current
bases, IEEEVC sensed voltage, native named states, numeric recorders and
controller outputs/records. Fault cases must move electrical power; no paired
trajectory tolerance is added.

One existing generic validator method and the unchanged
GensalIndependentSmibConformanceTest also pass with its existing embedded
reference settings and thresholds. Final evidence covers **14 distinct tests**,
zero failures/errors/skips, on matching Core/Plugin **1.6.2-SNAPSHOT**. The first
13 tests were accepted together; the reference-fixture pair was appended and
qualified alone. Exact source reversal proves the prior 11 consumer methods
unchanged, so they are not rerun. All 107 runtime JAR identities stay unchanged
during acceptance. The language/whitespace guards pass; no full suite repeats.

Core lib SHA-256: `fbfe8150234b80fd606a1040498c663e0842c70003565f7fc7c8428dc3207171`.
Core test SHA-256: `bf3b9d8d988aaa18215df3e123d368fdbedf1516bd0bdfadbca637e35bedd0ef`.
Local coordinated Core receipts:
`.verification-build/java-first-ieeevc-salient-plugin-v1/verification-summary.json`
and `.verification-build/java-first-ieeevc-salient-plugin-reference-v1/combined-summary.json`.
Core packaging/install uses qualified output with tests skipped.

This is named GENSAL retained port acceptance plus the stated unchanged
reference-case compatibility, not completion of the full independent simulator,
new-engine or performance matrix. No new simulator reference is generated and
no existing reference threshold changes. Full family snapshot/rollback,
unqualified optimized/staggered owners, CML retirement and SIMD remain later
Core gates. The object facade has no zero-allocation claim; its separate Core
kernel has accepted warmed allocation evidence. GENSAE and Plugin-only
controllers remain outside this slice.
