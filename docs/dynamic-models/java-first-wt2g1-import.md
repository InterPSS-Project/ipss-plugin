# WT2G1 explicit family import, shaft and rotor-controller attachment

The native nineteen-constant WT2G1 record remains XA,XM,X1,R_ROT_MACH,R_ROT_MAX,
E1,SE1,E2,SE2,five POWER_REF values and five SLIP values. Native construction,
strict cardinality,typed-domain admission,curve normalization and source defaults
stay unchanged. Ra,MVA/kV,identity,poles,grounding and generator attachment remain
original network data. Explicit Core Wt2g1Models selection reuses immutable
Wt2g1Data and preserves existing shaft/aerodynamic and WT2E1 owner objects.

Core owns the saturated stator fixed point, entered-Rmax command scale, actual-
voltage cold resistance receiving, two-flux row and retained lifecycle. The private
Core document docs/dynamic-models/java-first-wt2g1.md maps each block,state,column,
base and receiving/publication epoch. Optional WT12T1/aerodynamic and WT2E1
equations remain unchanged,explicit model owners. Plugin adds no model equations.

## Adapter and validator boundary

DStabNetworkBuilder accepts FamilyWt2g1Machine in addWt2e1,addWt12t1 and the shared
inductionDriveTrain lookup. Later rotor/shaft records replace their explicit owner
in native order. WT12A1 and the exact WT12A1U_B wrapper attach through the existing
shaft lookup; a missing shaft still rejects without creating hidden ownership.
Native WT1G1/WT2G1 and the earlier WT1G1 family branches remain unchanged.

DynamicParameterValidator retains Wt2g1Machine identity in uncoveredModels,
including native activity/invalid-H/non-mutating behavior. It adds no synchronous
engineering checks and claims no complete induction-validator coverage. WT1G1's
identity and late shaft/aerodynamic paths have focused adjacent regression checks.
No parser,catalog,schema,alias,threshold or dependency change occurs.

Current/named queries remain pure with respect to power/torque/Q caches; recorder
and attribute callbacks refresh them. WT2E1 applies its command only in its
mechanical callback epoch, after shaft advancement and before electrical rates.
Entered R_ROT_MAX scales the external contribution, rather than clamping total
resistance. Named states remain E'q,E'd,Internal (the last is native zero).
GENQE/Flux0 options do not reclassify this current law. Full snapshots and new
family staggered ownership remain explicitly unqualified and rejected.

## Focused acceptance: 2026-12-07

JavaFirstWt2g1PortIntegrationTest passes twenty actual-Maven methods covering
record constants/cardinality,curves,bases/identity/defaults,explicit selection,
malformed/unknown/domain rejection,saturation and curve variants,pure source/
recorder publication,both ordinary flat/fault solvers,command/frequency policy,
validator identity,immutable metadata,snapshot/staggered rejection,valid native
reimport,late shaft/aerodynamic/rotor attachment,existing-owner preservation and
replacement,missing-shaft rejection,filtered/bypassed/corrected WT2E1 limits and
combined imported owner fault history.

Two existing WT2G1/WT2E1 reference-input fixtures each preserve 2,000 exact paired
ordinary steps at 0.0005 seconds over one second,with constant-power real/reactive
static loads and the original 0.05-0.10 second Bus1 fault (reactance 0.1). These 4,000
paired steps compare network/machine/source/stamp/recorder/shaft/rotor channels.
No fixture or CSV is regenerated and no newly scored independent reference
qualification is claimed. Core separately checks every private electrical/
shaft/controller history and current-slip/resistance stage ordering.

Three affected existing methods also pass: WT1G1 late shaft/aerodynamic attachment,
WT1G1 validator identity and native WT2E1 record attachment/initialization. Total:
twenty-three selected methods,zero failures/errors/skips. All 107 runtime JAR
bytes stay stable. No full Core/Plugin suite repeats. Matching Core package/
install skips tests and reuses earlier focused and zero-byte finite evidence.

Core/Plugin remain 1.6.2-SNAPSHOT. Qualified Core library SHA-256:
f4b4fca91cd87c89188aaf5757ecc59b55a109a92b7162d6034a4bc0bce8ed2d.
Core test SHA-256:
9162d3095204a1ce54d157cd3c02ead951a9ae6476808bd6ee4b20d4d5e72c90.
Core local receipt: .verification-build/java-first-wt2g1-plugin-v1.
Independent physical/source-stack,new-engine convergence,performance and release
gates remain separate and open. Plugin-only controllers stay deferred.
