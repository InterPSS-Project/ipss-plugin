# WT1G1 explicit equation-family import and shaft attachment

The native ten-constant WT1G1 record remains Tp,Tpp,X,Xp,Xpp,Xl,E1,SE1,E2,SE2.
Default construction, parameter normalization, strict cardinality and domain
admission are unchanged. Source resistance, MVA/kV bases, identity, poles,
grounding and generator attachment remain original network data. Explicit Core
Wt1g1Models selection reuses immutable Wt1g1Data and preserves an existing shaft
and its aerodynamic owner. Plugin adds no model equations.

Core owns fixed-reactance induction physics, saturation forcing, cold slip/
flux/compensation receiving, the four-flux row and retained lifecycle. Its private
document docs/dynamic-models/java-first-wt1g1.md maps every block, state, base,
receiving/publication epoch and stage-entry speed boundary. Optional WT12T1 and
WT12A1/WT12A1B equations stay unchanged and explicitly owned.

## Adapter and validation boundary

DStabNetworkBuilder recognizes FamilyWt1g1Machine in addWt12t1 and the shared
inductionDriveTrain lookup. Later WT12T1 records replace the attached shaft in
the same way as native WT1G1; subsequent WT12A1 and the exact WT12A1U_B wrapper
attach through that explicit shaft. An aerodynamic record without a shaft still
fails instead of creating a hidden owner. Native WT1G1/WT2G1 branches are unchanged.

DynamicParameterValidator retains Wt1g1Machine identity in uncoveredModels and
preserves native activity, invalid-H reporting and non-mutating behavior. It does
not invent synchronous-machine engineering checks or claim complete induction
engineering validation. Existing CIMTR4 identity remains covered by its focused
regression. No parser/catalog/schema/alias or acceptance threshold changes.

Source/named queries remain pure with respect to cached terminal power; recorder
and attribute callbacks refresh it. Pm/Efd commands retain publication behavior
without new induction forcing. GENQE/Flux0 options do not reclassify the current
law. Named voltage keys remain E'q,E'd,E''q,E''d. Full snapshots and new family
staggered ownership remain explicitly unqualified and rejected. Direct ordinary
split-stage semantics are qualified in Core; optional shaft speed is captured
before controls/mechanics during a full stage.

## Focused acceptance: 2026-12-07

JavaFirstWt1g1PortIntegrationTest passes seventeen actual-Maven methods covering:

- Constants, bases, identity, native default and explicit selection.
- Missing/extra fields, unknown names and malformed typed data cannot silently
  replace an attached family machine.
- One/two cages, native single-cage normalization, saturation and pure
  source/recorder publication boundaries.
- Both ordinary flat/fault solvers, command edits and frequency-option separation.
- Native uncovered validator identity and immutable four-key named metadata.
- Snapshot/staggered rejection and valid native reimport.
- Late shaft/aerodynamic attachment, preservation of an existing shaft during
  selection, normal replacement with a single mass, and rejection without a shaft.
- Three existing generator/shaft/aerodynamic reference input fixtures, each with
  2,000 paired ordinary steps at 0.0005 seconds over one second. Constant-power
  real/reactive static loads and the 0.05-0.10 second Bus1 fault (reactance 0.1)
  preserve each existing experiment. No input/CSV is regenerated. These 6,000 exact
  paired steps are retained-port evidence, not newly scored independent references.

Samples compare bus voltage/frequency, machine electrical/mechanical coordinates,
source/stamp, named/recorded values and shaft/aerodynamic named states and powers.
Core separately checks private flux/start/slope/cache and shaft old-state/rate
records, controller callbacks and the pre-shaft speed discriminator.

Three affected existing methods also pass: native WT12T1 attachment to WT1G1,
WT2G1 shaft/resistance-controller solved-voltage stages, and CIMTR4 validator
identity. Total: twenty selected methods, zero failures/errors/skips. All 107
runtime JAR bytes remain stable. No full Core/Plugin suite repeats. Matching
Core packaging/install skips tests and reuses earlier focused/zero-byte evidence.

Core/Plugin remain 1.6.2-SNAPSHOT. Qualified Core library SHA-256:
eb82cb123a1b3b02675b52df29dfdeded4003297802d9718af79887a38050b8a.
Core test SHA-256:
634acdd26cc7afbdc6638f977c7790446ccaf94a47b94e3d068e292135be4178.
Core local receipt: .verification-build/java-first-wt1g1-plugin-v1.
Independent physical/source-stack, new-engine convergence, performance and
release gates remain separate and open. Plugin-only controllers stay deferred.
