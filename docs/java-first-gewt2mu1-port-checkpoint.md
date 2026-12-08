# GEWT2MU1 retained port checkpoint

Core and Plugin use 1.6.2-SNAPSHOT. Core commits `3b13cda4b` and `b335dcc9b`
provide the selected wrapper over a qualified direct-torque shaft row and its
explicit converter attachment. The original five GE constants map to the shared
WT12T1 equations with generator speed-ratio normalization explicitly disabled.
The selected wrapper owns no native shaft or native wrapper delegate. Core
`docs/dynamic-models/java-first-gewt2mu1.md` maps the block diagram, parameters,
coordinates, callback epochs and remaining gates.

No Plugin production parser, catalog, builder, constructor or default changes
were needed. The existing GE wrapper record allocation (twelve parser fields,
five model constants) remains native until explicit post-import selection.
Valid reimport restores that native route. Late wind records preserve the shaft
owner; malformed cardinalities, allocation headers and constants cannot displace
the selected owner. Only tests and this receipt are added in this Plugin slice.

All twenty-two focused methods pass on the first run: twelve selected import/
full-stack/analytic methods, three original native shaft schema/equation methods,
five original complete-group methods and two direct wind-source integration
consumers. Both ordinary runtimes and native shared groups qualify paired native/
selected one/two-mass traces. Every accepted endpoint compares all joint
coordinates, named/recorder states, converter output/current/P/Q, shaft channels,
wind clock/cache and bus voltage/frequency. Fault cases keep the native fixture's
voltage-depression assertion and active electrical controller. Pure preparation/
rate queries, receiving, owner replacement, network isolation and canonical
selection also pass. The selected shaft retains the original analytic stiffness,
predictor and corrector equations and their unchanged 1e-15/1e-14 ceilings.

Actual tested Core JARs and runtime dependencies stay byte-identical through the
gate; sources and all accepted XML are retained in Core
`.verification-build/java-first-gewt2mu1-plugin-v1`. Core packaging/install skipped
tests after its focused qualification. No broad suite, numerical tolerance,
reference data or production implementation changed in this Plugin checkpoint.

This earns retained-runtime migration credit after the Core ledger update. It
preserves the existing native direct-torque discriminator documented in Core
`docs/dynamic-models/wt12t1-shaft-transfer.md`; it does not create a new independent
full-shaft simulator trajectory or upgrade the support matrix's physical status.
Independent physical/source qualification, new-engine/nonlinear-network,
performance/release, CML retirement and SIMD gates remain separate and open.
Existing native stack limitations are retained; this is not a new stress-profile
or throughput claim. Plugin-only controllers remain deferred.
