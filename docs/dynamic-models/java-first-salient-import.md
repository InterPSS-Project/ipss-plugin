# Generic salient-pole explicit Java-first consumer

The named GENSAL parser still creates `IeeeVcSalientPoleMachine`; GENSAE still
creates `GensaeMachine`. Their swing/electrical/saturation variants are not
aliases for the generic `SalientPoleMachineImpl` port. No parser, schema,
catalog, builder, model default or named-model equation changes occur here.

The scoped consumer first reads native GENSAL data, then explicitly configures
**both** comparison arms as generic salient machines: native generic on one
side, `FamilySalientPoleMachine` through Core's `SALIENT` selector on the other.
It preserves the imported machine data, identity, type, active flag, poles,
grounding and attached controllers before initialization. This tests receiving
and Plugin consumers of the generic configuration; it is not parity against the
named IEEEVC GENSAL swing law. The generator identity is captured before EMF
detaches the old machine during replacement.

Core owns all five-coordinate equations, quadratic saturation, stator algebra,
field-base observations, receiving and retained numerical histories. Its private
modeling document is `docs/dynamic-models/java-first-salient.md`, with a block
diagram and code/state/input/output/base mapping. No equations are copied into
Plugin. The one production edit preserves `SalientPoleMachineImpl` as the
parameter-validator report identity for the final family facade; existing
machine checks, severities, active handling and non-mutating behavior remain.

## Receiving and validation boundaries

GENSAL retains twelve native constants and the existing rating, source
resistance, damping and grounding conversion. Saturation fractions are converted
to internal percent (for example .08 becomes 8); generic electrical equations
convert them back at their existing boundary. Missing/extra fields reject before
replacing an attached family. The retained parser admits physical ordering,
zero-time and nonfinite numeric values for the existing parameter validator to
report. Tests preserve and expose that behavior without adding a parser rule or
relaxing a validator check. A new model's stronger receiving contract cannot be
inferred from the word strict in the existing importer.

## Focused acceptance: 2026-12-07

`JavaFirstSalientPolePortIntegrationTest` passes eight actual-Maven cases:

- Twelve-constant native import and explicit generic configuration preserve
  units, identity, data and five-state layout.
- Both ordinary retained solvers keep exact generic flat/fault trajectories
  with imported SEXS and TGOV1 controls.
- Exciter status and mechanical-power edits retain publication/event order.
- Missing/extra record fields preserve an already attached generic family.
- Active/inactive and invalid-time validator reports keep generic native
  identity and do not mutate parameters.
- GENSAL and GENSAE receiving retain their distinct native classes.
- Full machine snapshots and family staggered use remain explicitly rejected.
- Physical ordering, zero time and nonfinite receiving values remain visible
  to existing validator checks without data normalization.

Paired observations include bus voltage/frequency, machine angle/speed, Pe/Pm/
Efd, all salient coordinates and flux aliases, the complete 29-field electrical
record, mechanical history, current/admittance, both field-current bases,
numeric recorder channels and controller outputs/records. Faults must move
power; paired traces use no added tolerance. The named IEEEVC/GENSAE classes are
negative-scope controls, not migrated models in this checkpoint.

One existing classical validator method also runs because report identity
selection changed: **nine tests, zero failures/errors/skips**, against matching
Core/Plugin **1.6.2-SNAPSHOT**. Runtime identity checks bind all 107 JARs, including
the exact qualified Core lib/test artifacts. Core packaging/install skips tests;
no full-suite repeat. The new test initially exposed fixture assumptions about
percent units, EMF detachment and parser validation scope; failed attempts are
retained locally. Final production numerical/source-import behavior is unchanged.

Local receipt in the coordinated Core workspace:
`.verification-build/java-first-salient-plugin-v4/verification-summary.json`.
Core lib SHA-256: `e13a63b07b56f350e32ecc4fccdcc68fd02e541193d9185c3768257ac544f16f`.
Core test SHA-256: `2d5368eb613eea741f3f60dc3c39543488bb69fee4ceef0e7193fbc3b111af27`.

This qualifies generic retained-runtime consumption only. Named IEEEVC salient
and GENSAE ports, independent simulator/new-engine acceptance, full snapshots,
owned/off-nominal/staggered adapters and application performance remain separate.
The object facade has no zero-allocation claim; its Core kernel has separately
accepted warmed allocation evidence. No private reference material or generated
build output is committed here.
