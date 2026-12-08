# GENQEJU explicit equation-family receiving

The exact existing USRMDL GENQEJU wrapper remains native by default. Its header
is 1 1 1 16 6 1, followed by the native integer saturation selector and sixteen
constants ending in Kis. Flat GENQEJ input remains unsupported. GENQECU stays
separate. No parser, catalog, normalization, input default or schema changes.
Plugin-only controllers remain deferred.

The explicit consumer calls Core `GenqejModels` with GENQEJ and the same
immutable native `GenqejData` before initialization. It preserves machine data,
identity, status, poles, grounding, generator and IEEEVC metadata, and rebinds
imported SEXS/TGOV1 controls. Core owns the current-feedback equations and
private histories; the private Core document
`docs/dynamic-models/java-first-genqej.md` maps the diagram, magnetic epochs,
bases and electrical-first lifecycle. Plugin adds no physical equations.

## Validation and runtime boundary

The validator recognizes final `FamilyGenqejMachine` as native GenqejMachine
for report identity. The shared GENQE facade supplies the same normalized
compound-data view used for retained ordering and the removed-q-transient
condition. Thresholds, severity, activity treatment and non-mutating checks
stay unchanged. KIS is magnetic current feedback; it is not GENQEC Kw.
Source resistance remains RAW data, D uses 100/network-Hz conversion, and
typed saturation factors do not become inherited percent fields.

Both ordinary solvers use explicit GENQEJ owner-frequency policy. The existing
GENQEC run-level option remains separate and cannot clear or enable GENQEJ.
Full snapshots and staggered execution explicitly reject. No optimized-owner
or new-engine admission is implied.

## Focused acceptance: 2026-12-07

`JavaFirstGenqejPortIntegrationTest` executes thirteen methods:

- Wrapper cardinality, units, native identity, KIS and machine/base metadata.
- Exact flat/fault trajectories on both ordinary solvers with imported controls.
- Controller status and Pm edits preserve publication order.
- Missing/extra fields cannot displace an attached facade.
- Native validator identity, inactive/invalid-time reports and data preservation.
- GENQECU remains native GENQEC; flat GENQEJ cannot replace an attached facade.
- Snapshot/staggered rejection.
- Constructor correction, nonfinite and zero-primary-time admission.
- Removed q-transient and retained compound ordering preserve reports.
- IEEEVC attachment before/after selection preserves metadata and sensing.
- Explicit enabled owner frequency on both ordinary solvers.
- Native named coordinates/sign and immutable observation view.
- Existing SMIB_v33 RAW/GENQEJU fixture compares exactly through 4,000 paired
  steps at .00025 seconds over one second, with its three-cycle fault at .05
  seconds. No reference input or CSV is regenerated. This paired fixture test
  does not newly score an independent simulator trajectory.

Every sample compares bus voltage/frequency, machine electrical and mechanical
coordinates, source/stamp, terminal-power cache, both field-current bases,
named states, compensated sensing and imported controller outputs/records.
The existing GENQEC validator method and three unchanged compound-winding
validation methods guard adjacent behavior: **17 selected tests**, zero
failures/errors/skips. Core kernel/facade/allocation evidence is reused;
packaging/install skips tests. No full Core or Plugin suite repeats.

Core and Plugin remain **1.6.2-SNAPSHOT**. Core lib SHA-256:
`2ef0765ce523b29311cc31bcee3675ef09fe8591a980856c23880ddab7b8d873`.
Core test SHA-256:
`bc45ba9caec13bcdb8f661da696d6c9d613153dc8dd241297c953723f4a831df`.
All 107 runtime JAR contents stay unchanged during the accepted run. Local
receipt: `.verification-build/java-first-genqej-plugin-v1` in Core. Independent
source/physical stability, new-engine convergence, performance and release
qualification remain separate open gates.
