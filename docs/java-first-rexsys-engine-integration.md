# REXSYS selected physical engine integration

Core owns the ten-state physical model, block/state/input mapping, row-owned
time preparation, native references and independent coupled integration.
See Core `docs/dynamic-models/java-first-engine-rexsys-coupled.md` and
`java-first-engine-rexsys-optional-blocks.md`. Plugin owns unchanged 31-CON
typed/native attachment and the installed-library import-to-engine path.

At the selected 5 ms outer interval, six engine methods cover all 31 entered
fields and cold equilibrium; sixteen moving-fault profiles with sparse/dense
agreement and exact checkpoint replay; field-current/MVA counterfactuals and
separate EC/VT edges; source mutation and pure eleven-channel recording;
literal receiving and admission failures; and three exact native imports.
One related catalog method checks the unchanged 31-CON schema and alias policy.

EC and VT independently receive the coherent machine terminal voltage in the
selected equal-voltage-base, zero-compensation domain. IFD is already on the
exciter field base; no extra MVA or mutual-reactance factor is applied. EFD
feeds GENROU. VS is disconnected at zero. No old retained state or physical
callback supplies the engine state. TR/TA/TP preparation uses the declared
interval; zero TB1/TB2/TF2 bypass their whole blocks, while positive lead times
remain literal. TF and TE must remain positive.

All seven selected methods pass on tested Core `6440061dc` (production
binding `b71f700b4`) at 5 ms, with packaged classes and runtime dependencies
hash-bound. The native-import and catalog methods passed initially; five
other methods passed after correcting only the fixture to use integer selector
setters. The failed initial attempt is retained. Native
fast positive-time and high-gain screens retain their existing failures and
are not admitted by these structural checks. Larger system, performance,
release and retirement gates remain open. The catalog LOADABLE status and
public 31-CON/10-STATE/0-VAR schema do not change.

The installed library SHA-256 is `c1c88abab41009f767c4b5161253f4922cbf3fd69e5cb5c21e1ff40e276a7803`. All 4,546
packaged classes match tested output. Installation reran no tests and left
the installed Core test artifact unchanged. The selected Plugin run changed
no dependency bytes. No broad suite was repeated for this slice.
