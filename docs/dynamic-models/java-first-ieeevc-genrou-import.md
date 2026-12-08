# Native GENROU / GENROE IEEEVC explicit Java-first receiving

Native GENROU and GENROE retain their fourteen-constant layouts, common
IeeeVcRoundRotorMachine runtime, distinct exponential flag and existing parser/
builder conversions. No importer, catalog, schema, alias, equation or default
changes occur here. Generic GENROU remains a separate swing/adapter contract.

The explicit consumer uses Core IeeeVcGenrouModels with **IEEEVC_GENROU** before
initialization. It copies machine data/identity/type/status/poles/grounding,
preserves the native GENROE flag and same IEEEVC metadata object, attaches the
family to the same generator, and rebinds imported SEXS/TGOV1 controllers. The
caller retains policy ownership: ordinary solver frequency is explicitly
configured on the machine, while DynamicSimulationSolverBase forwards its
existing run-level Flux0 flag. Core owns all six equations, characteristic,
histories and sensing. Its private modeling document
`docs/dynamic-models/java-first-ieeevc-genrou.md` maps blocks, state coordinates,
bases, cache epochs and acceptance limits. Plugin adds no physical equations.

The only production edit preserves native IeeeVcRoundRotorMachine identity in
validator reports for the final family facade. Existing checks include the four
time constants, d/q reactance ordering, damping, resistance, H and rating.
Severity, active handling and non-mutating behavior remain unchanged. The
existing salient validator method also runs to guard its adjacent mapping.

## Native records and observations

Native constants remain Td01, Td011, Tq01, Tq011, H, D, Xd, Xq, Xd1, Xq1, Xd11,
Xl, S(1.0), S(1.2). Xq11 retains the existing shared-Xd11 receiving convention.
D keeps its existing conversion by 100/network Hz, and saturation fractions
become internal percent (.08/.32 become 8/32). Rating, voltage, source resistance,
Sliner, grounding and pole configuration remain native. IEEEVC stays a separate
two-constant Rc/Xc record and can attach before or after explicit selection.

GENROE changes the saturation choice, not the runtime class or parameter count.
The explicit family copies that live flag and can switch it at accepted
endpoints in the same way as native. Native names remain E'q, E'd, Psi'd, Psi'q,
Speed deviation, Angle, in that order. Psikq is observed directly without the
salient-model q-flux sign transformation; the named-state view is immutable.

Missing/extra constants reject for both identifiers before replacing an attached
family. Existing parsing passes physical ordering, zero-time and nonfinite
numeric values to parameter validation. Tests expose that boundary without a
stronger parser admission claim, data normalization or relaxed validation.
Full family snapshots and staggered/local-staggered ownership remain unqualified
and reject explicitly; no snapshot factory is registered for this facade.

## Focused acceptance: 2026-12-07

JavaFirstIeeeVcGenrouPortIntegrationTest passes twelve actual-Maven methods:

- Native constants, units, identity/grounding and six-state receiving.
- Exact GENROU and GENROE flat/fault traces on both ordinary solvers with
  imported SEXS/TGOV1 controls.
- Status/Pm edits and live characteristic switches preserve publication order.
- Both identifiers reject missing/extra constants without displacing a family.
- Active/inactive/invalid-time validation keeps native identity and data.
- Both defaults remain native, with their respective flag preserved by explicit
  family replacement rather than aliased to generic GENROU.
- Snapshot/staggered guards remain explicit.
- Physical/nonfinite values remain visible to existing validation.
- IEEEVC attachment before/after selection retains metadata and sensing.
- Frequency-enabled faults preserve both characteristics and both solvers.
- Native named-state order, sign and immutable observation view.
- An exact native/family pair of the unchanged existing ANDES line-trip study:
  same RAW/DYR, constant-impedance load policy, .001-second step, five-second
  horizon, permanent line outage at one second and standard monitors. All
  5,000 steps compare exactly.

Paired observations include bus voltage/frequency; all six machine states;
public outer flux and private flux aliases; all 31 electrical-history fields;
mechanical slopes/predictor/reference; terminal-P cache; source/stamp; both field
bases; IEEEVC voltage; named states; numeric recorders and controller outputs/
records. Faults must move power. No paired trajectory tolerance is added.

The unchanged GenrouAndesSmibConformanceTest passes against its existing ANDES
2.0.0 embedded reference and original bounds. No new simulator run/reference
is generated and no threshold/event convention changes. Its exact paired study
establishes the stated family/native compatibility; it does not close a full
independent GENROE or new-engine matrix. The affected existing salient validator
method completes **14 selected tests**, zero failures/errors/skips. All 107
runtime JAR identities stay stable on matching Core/Plugin **1.6.2-SNAPSHOT**.
Only the validator and affected test classes compile; no full-suite repeat.
Core packaging/install uses qualified output with tests skipped.

Core lib SHA-256: `5945d77244bc4bbdb8c199a3c93b6722ce87a3fc932b91eee8566192692825a3`.
Core test SHA-256: `79be1846257a610621014f6438f7977758e1b2725d47a47e89cc6ffbdde153bd`.
Local receipt in the coordinated Core workspace:
`.verification-build/java-first-ieeevc-genrou-plugin-v1/verification-summary.json`.
Language and whitespace guards pass. No restricted reference artifact or
generated build output is committed.

The native extreme combined-base GENROE overflow remains an explicit Core
negative case, not an accepted finite trajectory or a false successful family
step. Full snapshot/rollback, unqualified optimized/staggered owners, broader
independent/new-engine/performance/release/CML-retirement/SIMD remain separate
gates. The object facade has no zero-allocation claim; its Core kernel has
separate warmed allocation acceptance. GENSAE's electrical realization and
Plugin-only controllers stay outside this slice.
