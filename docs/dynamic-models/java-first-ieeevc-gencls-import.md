# IEEEVC classical explicit Java-first receiving

The native GENCLS parser and builder continue to construct `IeeeVcEConstMachine`
by default. GENCLS keeps its two constants H/D; IEEEVC keeps its two constants
Rc/Xc. Native rating/voltage receiving, damping conversion, grounding/pole
configuration and source-resistance/reactance lookup are unchanged. The existing
large-inertia missing-reactance fallback is retained. No parser, record catalog,
alias or default changes are introduced.

The explicit consumer creates `FamilyIeeeVcGenclsMachine` through private Core
`IeeeVcGenclsModels` with the IEEEVC_GENCLS selector. It copies native machine
data, identity, type, status and pole count before initialization, preserves the
IEEEVC metadata object and rebinds the attached governors. Both the primary
and reference classical machines are selected explicitly in the paired cases.
This key is distinct from generic GENCLS, whose swing law differs.

Core owns the power-to-torque equation, constant-emf stator, IEEEVC sensing,
predictor lifecycle and governed facade. Its private modeling document is
`docs/dynamic-models/java-first-ieeevc-gencls.md`, including the diagram,
state/input/output columns, bases, stage order and remaining gates. Plugin adds
no equation implementation. The only Plugin production change keeps the
native IeeeVcEConstMachine identity in parameter-validation reports for the
final family facade. Existing H/rating/D/Ra/X'd checks, severity, active-status
handling and non-mutating behavior are preserved.

## Focused acceptance

`JavaFirstIeeeVcGenclsPortIntegrationTest` passes nine actual-Maven cases:

- Native record and direct builder receiving over three rating/voltage-base
  profiles, including damping, resistance/reactance, grounding and identity.
- IEEEVC attachment before or after selection, preserving sensing metadata.
- Both ordinary solvers through exact imported native-governor flat/fault traces.
- Family TGOV1 with governor status, compensation and shaft-power edits.
- Strict GENCLS/IEEEVC cardinality and malformed compensation preserving an
  already attached family and its compensation data.
- Existing classical validation rules/identity across active/inactive and
  invalid H, D, Ra and X'd profiles without mutating parameters.
- Public CDC6T ordinary coupling, retaining machine/network/DC port states;
  a physical initial load preserves shaft power and visible acceleration.
- The native large-inertia source-reactance fallback.
- Explicit family staggered/full-snapshot rejection.

The paired traces compare all bus complex voltages/frequencies, classical
machine angle/speed/E/Pe/Pm and Norton current, private mechanical slopes and
predicted speed, initial shaft-power reference, IEEEVC sensed voltage,
numeric recorder channels and governor outputs/named states. Fault cases
require moving electrical power. The CDC6T pair additionally checks all three
DC runtime states exactly. No tolerance is added to paired trajectories.
The physical initial-action discriminator retains the existing load/current
stimulus and its physical-balance envelope; it does not rebase shaft power.

Two unchanged `Cdc6tCoupledNetworkTest` native compatibility cases also execute
(ordinary and staggered). Family CDC6T pairing is ordinary only: its staggered
preflight still rejects explicitly. Final result: **eleven tests, zero failures,
errors or skips** on matching Core/Plugin **1.6.2-SNAPSHOT**. One production and
two affected test classes compile; all 107 runtime JAR identities remain
unchanged during the accepted run. Core installation used qualified output
with tests skipped. No full Core or Plugin suite repeats.

The local private acceptance receipt is
`.verification-build/java-first-ieeevc-gencls-plugin-v1/verification-summary.json`
in the coordinated Core workspace. The optional private CDC6T transfer archive
was absent; no new qualification is claimed for that campaign. The public
consumer, physical initial-action pair and Core closed-source startup-preparation
gates supply the stated evidence boundaries.

The retained-runtime migration does not establish full family snapshot copying,
staggered/off-nominal/owned-machine optimization support, independent physical
base/equation qualification or new-engine performance. Those remain separate
gates. The object-valued facade has no zero-allocation claim; its unchanged Core
equation kernel has accepted allocation evidence. No restricted reference
material or generated build output is added here.
