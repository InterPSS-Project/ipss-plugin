# ESST3A selected physical engine integration

Core owns the four-state model, block/state/input mapping, optional preparation,
native references and independent coupled integration. Its acceptance map is
`docs/dynamic-models/java-first-engine-esst3a-coupled.md` in Core. Plugin owns
the unchanged 21-field typed/native record attachment and installed-library
integration; no model equations are duplicated here.

The selected outer interval is 5 ms. Six engine methods cover all 21 typed
fields and cold equilibrium, twelve moving-fault profiles with sparse/dense
agreement and exact checkpoint replay, machine-current/field bases, frozen
source setup and pure five-channel recording, separate rejection boundaries,
and three exact-schema native imports. One existing catalog method checks
unchanged cardinality, unrelated-alias rejection and support status.

Selected graph inputs use one coherent machine stator point. Terminal current
is already on the machine base and field current already uses the exciter
base; neither receives another conversion. Unequal voltage bases, combined
bypasses and custom retained preparation policies reject explicitly. The
combined all-small-time native feedback-epoch discrepancy remains outside this
selected delivery and its retained Core diagnostics are unchanged.

The actual installed library, packaged class bytes, runtime dependencies and
public input templates are hash-bound. All seven selected methods pass on tested Core `9fce6e52a` (network binding
`13235dacb`) at 5 ms, with zero failures, errors or skips. Wider domain, system, performance, release and retirement
work remains open; the catalog LOADABLE label is unchanged. No broad suite or
production adapter/schema change is needed by this slice.


The 1.6.2-SNAPSHOT library SHA-256 is `db65ab99d378c06d6f6feda9c8fd614d6b69ef0408e58acb15499484414f7b00`.
All 4,546 packaged Core classes match tested output byte-for-byte. Installation
reran no tests and installed or changed no Core test artifact. Runtime JAR and
source/template identities remain unchanged through the focused Plugin run.

This is selected paired integration. No production adapter, schema, alias or
catalog classification changes. Wider Core domains and full system,
performance, release and retirement gates remain as recorded in the Core plan.
