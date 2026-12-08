# Native GENTPJ1 explicit equation-family receiving

The native GENTPJ1 sixteen-constant record and default Gentpj1Machine stay
unchanged. Constants retain native order: Tdop, Tdopp, Tqop, Tqopp, H, D, Xd, Xq,
Xdp, Xqp, Xdpp, Xqpp, Xl, S1, S12, Kis. Source resistance remains RAW data; D retains
100/network-Hz conversion. No parser, catalog, schema, alias, input default or
native parameter normalization changes. Plugin-only controllers stay deferred.

The explicit consumer calls Core Gentpj1Models with GENTPJ1 and the same
immutable Gentpj1Data before initialization. It preserves machine attributes,
identity, status, poles, grounding, generator and IEEEVC metadata, and rebinds
imported SEXS/TGOV1 controls. Core owns the Type-J voltage-state equations,
implicit saturation/current boundary and private histories. The private Core
modeling document docs/dynamic-models/java-first-gentpj1.md maps the diagram,
bases, receiving epochs and coherent stage voltage. Plugin adds no equations.

## Parameter and runtime boundary

The validator recognizes the final facade as native Gentpj1Machine and reads
its native Gentpj1Data for the existing retained-Type-J-order warning. It also
recognizes the same removed-q-transient condition. It never consumes the
normalized GENQEC compatibility view for physical admission. Thresholds, severity,
activity and non-mutating behavior remain unchanged. Entered Xqpp>Xqp can be
nonsingular and retained; removed-q data must not acquire compound-circuit
reactance/leakage corrections. Kis=0 remains valid and unchanged.

Both ordinary solvers preserve Type-J's separate boundary. Existing GENQEC
and Flux0 frequency options do not reclassify it. Deferred-current publication
remains false. Full snapshot, public split and retained staggered routes reject;
new-engine/optimized-owner acceptance remains separate.

## Focused acceptance: 2026-12-07

JavaFirstGentpj1PortIntegrationTest executes thirteen methods covering:

- Native record cardinality, units, Kis, identity, bases and grounding.
- Exact flat/fault traces with imported controls on both ordinary solvers.
- Controller status/Pm edits and publication order.
- Missing/extra constants cannot displace an attached facade.
- Native validation identity, inactive/invalid-time reports and no data mutation.
- Distinct compound model receiving and unknown-name rejection.
- Snapshot/staggered rejection.
- Retained source values/zero Kis and unsupported/nonfinite domain rejection.
- Removed-q and unusual q-axis ordering with identical native reports.
- IEEEVC attachment before/after selection and sensing.
- Separate GENQE/Flux0 run-level frequency options.
- Native eight compatibility state names and ordered six voltage coordinates.
- Existing SMIB RAW/GENTPJ1 fixture through 4,000 paired steps at .00025 seconds
  over one second, with its three-cycle fault at .05 seconds. Constant-MVA real/
  reactive loads and load-in-Y disabled match the existing reference study.
  No input or CSV is regenerated; paired fixture parity is not a newly scored
  independent simulator trajectory.

Each sample compares bus voltage/frequency, machine electrical/mechanical
coordinates, source/stamp, field bases, terminal cache, named states, compensated
voltage, recorders and controller outputs/records. Core separately checks every
private coordinate/start/slope/cache and pending-stage field.

The adjacent GENQEJ identity method and all four existing
Gentpj1ParameterPreservationTest methods also pass: **18 selected tests**, zero
failures/errors/skips. All 107 runtime JAR hashes stay stable during the run.
Core packaging/install skips tests; accepted circuit/kernel/facade/coupled and
allocation evidence is reused. No full Core or Plugin suite repeats.

Core/Plugin remain 1.6.2-SNAPSHOT. Core library SHA-256:
8e053f48c38b4f4de6a360c10e9bf86a51fdf4613fdc761e27532768535beca9.
Core test SHA-256:
5a6562c0a4944497bfb9e553005024fbb25c2731d47b98d444fb58d796663b0e.
Local Core receipt: .verification-build/java-first-gentpj1-plugin-v1.
Independent source/physical stability, new-engine convergence, performance and
release gates remain separate and open.
