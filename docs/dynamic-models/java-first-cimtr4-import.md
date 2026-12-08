# CIMTR4 explicit equation-family receiving

The existing thirteen-constant CIMTR4 record and native default constructor
remain unchanged. Constants retain native order: Tpo, Tppo, H, X, Xp, Xpp,
Xl, E1, SE1, E2, SE2, D, SynT. Source resistance and machine rating/voltage
remain network data. No parser, catalog, schema, alias or native normalization
changes. Plugin-only controllers remain deferred.

Explicit Core Cimtr4Models selection uses the imported immutable Cimtr4Data
and preserves MachData, identity, status, poles, grounding and generator
attachment before receiving. Core owns the one/two-cage circuit, cold slip
search, reactive compensation, six-state row and retained lifecycle. Its private
modeling document docs/dynamic-models/java-first-cimtr4.md maps the block diagram,
state/parameter/output columns, units, receiving and update epochs. Plugin adds
no model equations. Single-cage normalization keeps the native zero-Tppo or
zero-Xpp rule. Typed model admission rejects unsupported parameter domains.

## Runtime and validation boundary

CIMTR4 has its own induction current law. Existing GENQE and Flux0 frequency
options do not reclassify it, and synchronous-machine IEEEVC APIs do not apply.
Source and named-state queries remain pure; terminal-power publication refreshes
at the retained recorder/update boundary. Pm/Efd commands preserve native
publication without becoming invented induction forcing terms. Snapshot and
staggered routes remain explicitly rejected.

DynamicParameterValidator identifies the family as Cimtr4Machine while retaining
the native uncoveredModels classification. It does not introduce synchronous
H/reactance engineering checks for an induction model. Active/inactive/invalid-H
reports and non-mutating behavior remain paired with native behavior. This is
identity preservation, not complete engineering-validation coverage.

## Focused acceptance: 2026-12-07

JavaFirstCimtr4PortIntegrationTest passes fourteen actual-Maven methods covering
exact constants/bases/identity, native default and explicit selection, strict
record cardinality, unknown-name rejection, one/two cages, saturation, normalized
single-cage data, typed-domain rejection, validation identity, named-state
capitalization/offsets, pure observations versus cached power, Pm/Efd edits,
frequency-option separation and rejected snapshot/staggered routes.

Both ordinary solvers preserve exact native/family flat/fault trajectories.
Samples compare bus voltage/frequency, machine coordinates and electrical/mechanical
outputs, source/stamp, named/recorded channels and retained mechanical history.
Core separately checks all private flux/start/slope/cache coordinates and
controller callbacks. The imported motor fixture has no attached real controls.

The existing motor reference inputs also run 2,000 paired ordinary steps at
0.0005 seconds over one second, including the Bus1 fault at 0.05-0.10 seconds
with 0.1 fault reactance and the unchanged default load policy. No fixture/CSV
is regenerated. This exact paired comparison is not a newly scored independent
simulator trajectory.

The original sampler attempted a field-current query on the classical reference
machine, whose API rejects it. That failed run is retained; the sampler now
queries field current only for CIMTR4. All fourteen corrected methods pass.
The adjacent GENTPJ1 validator identity check already passed in that first run;
its test/validator and all 107 runtime JAR bytes stayed unchanged, so it is reused
without rerunning: fifteen distinct selected passing methods, no failures/errors/
skips in the accepted evidence. No threshold or production equation changed for
the sampler correction. No full Core or Plugin suite repeats.

Core/Plugin remain 1.6.2-SNAPSHOT. Packaging/install skips tests and reuses
accepted Core circuit, receiving, kernel, facade, coupled and allocation evidence.
Core library SHA-256:
1a758f9c7a61f7b8f0c5542af257c53610ec4f842f7d0ac31c8748e348dc03ea.
Core test SHA-256:
6a87259beaf5d81b200ee3fad77f9100cb1b839665dfbd8b8dbee697205231ac.
Core local receipts: .verification-build/java-first-cimtr4-plugin-v1 and -v2;
v2/combined-acceptance.json binds the reused adjacent check.
Independent physical/source-stack, new-engine, performance and release gates
remain separate and open.
