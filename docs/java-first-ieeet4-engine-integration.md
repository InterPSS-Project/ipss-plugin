# IEEET4 selected physical engine integration

Core owns the two-state equations, block map, continuous cold preparation,
native replay and independent coupled integration. Its acceptance map is
`docs/dynamic-models/java-first-engine-ieeet4-network.md` in Core. Plugin owns
typed/native attachment and installed-library integration; no source equations
are copied here.

The selected outer interval is .625 ms. The original Core coupled checks at
5/2.5/1.25 ms retain failures; this receipt does not qualify those intervals.
Six engine methods cover eleven typed fields and cold equilibrium, twelve
moving-fault profiles with sparse/dense agreement and exact replay, unequal
voltage/MVA bases, frozen setup/read-only three-channel recording, separate
bad-data/receiving failures, and both IEEET4 and EXDC4 eleven-field imports.
The typed builder preserves the EXDC4 display name, while native import
normalizes that alias to canonical IEEET4. Both retain the exact source class;
the alias is not a separate native reference model. One existing catalog method checks unchanged
cardinality, alias and support status.

Actual installed Core classes, runtime JARs, Plugin sources and public template
bytes are hash-bound. All seven selected methods qualify on Core `79e959430` with no remaining
failures, errors or skips. Six unchanged passing checks are reused from the
first run; only the native-import method reran after correcting a new fixture
assertion about alias display naming. The initial failure/source are retained;
no adapter behavior, schema or numerical gate changed. No broad Core/Plugin sweep is needed. Wider system/performance/release
and external composition/variant gates remain open.
