# WT3E1 retained port checkpoint

Core and Plugin use 1.6.2-SNAPSHOT. Core commits `0b7f2c90c`, `93c47f96a`,
`c875ee0e8` and `b31670ddd` provide the primitive equations, ten-coordinate row,
transactional physical owner, candidate preview and explicit converter/shaft
ownership/factory. Core `docs/dynamic-models/java-first-wt3e1.md` maps the block
diagram, six-ICON/31-CON schema, units, receiving-base arithmetic, raw states,
selectors, history, diagnostic columns and publication epochs.

Plugin keeps exactly 40 flat WT3E1 tokens: bus/model/id, six ICONs and 31 CONs.
The parser dispatches through `addWt3e1Source`; only canonical selection changes
the owner. The existing typed electrical builder stays native regardless of
the importer property. The pitch builder uses the explicit electrical source
and pitch/electrical tuple, accepting native or selected WT3E1. Its pitch model
remains native. Missing-generator/Type-3-host guards, schema order and native
reference files are unchanged. Source inversion restores the previous parser,
electrical builder and native pitch bridge exactly. Electrical reparse alone
keeps an existing shaft tuple; an explicit pitch attachment rebinds it.

Twenty-seven focused methods pass on the first numerical run, with no failures,
errors or skips: fourteen new import/actual-graph/reference checks and thirteen
existing electrical, shared-state, pitch and independent-conformance consumers.
Actual graph profiles cover all nine reactive/voltage selector pairs, flat/
fault, both ordinary runtimes and three host realizations: native WT3G1,
selected WT3G1 and native WT3G2. Further profiles cover zero/threshold lags,
signed gains, remote sensing, selected shaft/pitch composition and complete
native WT3G2 shared groups. Exact endpoint comparisons include converter,
electrical/mechanical/pitch states, derivative snapshots, output/recorder maps,
power and bus voltage/frequency. Fault feedback must move. Invalid records
preserve the selected row, missing/wrong hosts add no row, families stay
network-local, and prepared shared-owner replacement rejects before advancing.

Four full one-second WT3G1 fault comparisons run native and selected converter
realizations under both ordinary runtimes. Every selected electrical trace
matches its native counterpart at all 2,001 endpoints. Each then retains all
sixteen original ceilings at the seven original independent checkpoints, with
the original interpolation:

`[.14,.016,.00085,.00012,.011,.00030,.0125,.036,.16,.014,.011,.0095,.042,.072,.85,1.10]`.

The original native conformance method also passes. These independent points
belong to WT3G1; the WT3G2 shared graphs establish retained parity without
claiming a new independent WT3G2 reference. Both WT3G1 shared paths and selected
shaft/pitch native managed bundles retain explicit unsupported admission.

Private receipts are in Core `.verification-build/java-first-wt3e1-plugin-v1`:
exact source/runtime identities, method counts, four selected-reference maxima
and source inversion. Qualified Core artifacts were installed with tests
skipped. Actual runtime SHA-256 identities:

- Core library: `b18e588a7d756e924cc9e6eabc316e923543585979dd8724ac1edae04931e040`
- Core test support: `e175d7640d0cfab218ed3654307e78f994e7db42457363001a6fcc80ae0fa9cb`

Core retains 72 primitive, 72 row and 72 owner warmed zero-byte profiles with
escape analysis disabled. Ownership attachment preserves numerical owner
instructions, so its component allocation evidence is reused. These profiles
exclude maps, construction and complete network simulation. No broad suite,
allocation rerun, reference/threshold change or end-to-end performance claim
accompanies this adapter port. Expanded independent physical coverage,
new-engine/nonlinear-network, end-to-end performance/release, CML retirement
and SIMD remain open. Plugin-only controllers remain deferred.
