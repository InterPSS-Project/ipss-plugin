# WT4E1 retained port checkpoint

Core and Plugin use 1.6.2-SNAPSHOT. Core commits `425241dfa`, `3620c9a70`,
`ebc223859` and `e4199a03f` provide the primitive equations, common live
projection policy, ten-coordinate row, physical owner, native WT4G1 attachment
and explicit network factory. The block diagram, units, four-ICON/23-CON map,
state coordinates, limit/gating rules and signal/publication epochs are in
Core `docs/dynamic-models/java-first-wt4e1.md`.

Plugin's parser preserves exactly 30 flat tokens: bus/model/id, four ICONs and
23 CONs. Only its builder call changes to `addWt4e1Source`. That source-returning
entry reads canonical WT4E1 selection and uses the Core factory; the original
typed `addWt4e1` entry always constructs native ownership. Both preserve the
original missing-generator/WT4G1 guard. Parser and builder source inversion
reconstructs their previous native bodies, with no schema or reference change.

Seventeen focused methods pass on the first numerical run, with no failures,
errors or skips: nine new selected-import/actual-graph/reference checks, six
existing parser/receiving/sensor/envelope/reinitialization checks and both
original native conformance methods. The new matrix covers both ordinary
runtimes and native shared complete groups, flat/fault cases, filtered/zero/
threshold time constants, signed gains, remote sensing and missing-remote
fallback. Native and selected graphs match at all compared endpoints, including
bus voltage/frequency, electrical current coordinates, physical P/Q, LVPL and
HVRC-related publication, recorder/output maps and all named controller states.
Fault cases must produce nonzero electrical feedback movement. Invalid short/
long records preserve ownership; missing/wrong hosts add no family row; native
reparse replaces selected ownership; prepared shared-owner replacement rejects
before advancement. Registries remain network-local.

Each selected full one-second fault trajectory matches its native counterpart
at 2,001 endpoints for `DStabSolverImpl`, `DynamicSimulationSolverBase` and
shared integration. All three then pass the same seven original independent
checkpoints and all nineteen original channel ceilings. The ceilings remain:

`[.0057,.0026,.0023,.0049,.00056,.000050,.00055,.0028,.0015,.00013,.0039,.016,.0015,.0024,.0026,.0057,.0028,.28,.28]`.

The original interpolation and checkpoint data remain untouched. This is a
retained port acceptance, not expanded independent physical coverage or a new
engine qualification. The existing WT4G1 converter remains native.

Private receipts are in Core `.verification-build/java-first-wt4e1-plugin-v1`,
with source/runtime identities, method counts, trajectory maxima and builder/
parser inversion. Qualified Core artifacts were installed with tests skipped.
Actual runtime SHA-256 identities:

- Core library: `6c6a7dc591da3540e9c8470080a01e3de1c3fb2aac3d8efcc16818f14aafbb79`
- Core test support: `306eb0e62b0c511d0f0d6e6df9f27e80dae65cb16d9260645b2f0dec38703eac`

Core retains 64 primitive, 64 row and 64 actual-host owner warmed zero-byte
profiles with escape analysis disabled. These separate component claims exclude
maps, construction and complete network simulation; no end-to-end performance
claim follows. No broad Core/Plugin suite, equation, reference fixture or
acceptance-threshold change accompanied this port. Independent physical
coverage beyond these profiles, new-engine/nonlinear-network, end-to-end
performance/release, CML retirement and SIMD remain open. Plugin-only
controllers remain deferred.
