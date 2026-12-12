# EXELI engine integration

Core owns the eight-state block equations, native interval preparation, receiving
and independent coupled-reference gates in `docs/dynamic-models/java-first-engine-exeli-network.md`.
This checkpoint separately tests exact record and installed-library integration.
The retained runtime equality gate remains distinct.

The supplied sixteen-field record is imported without fixture changes and
receives a flat point without retained numerical initialization. Thirteen typed
profiles match the Core set: stabilizer/sensor/lag/washout/follow-up bypasses,
wide dead zone, short and boundary optional times, and signed gains. Fault
sparse/dense agreement and public replay use 5 ms, except the fast active-time
profile explicitly uses .625 ms as qualified in Core. This is an integration
check, not a new physical-reference or accuracy claim at 5 ms for fast times.

Unequal MVA/voltage bases and nonzero stator resistance distinguish terminal
power from loss-inclusive power. GENROU TERMINAL_P is already on machine MVA
base, and LADIFD is already on exciter current base; neither receives a second
conversion. EFD returns to the selected generator. Nine diagram channels are
read-only. Source edits and old numerical configuration do not alter attached
rows. Invalid data, incompatible literal EFD rails and non-default retained
time multipliers reject explicitly. No source equations are copied to Plugin.

Five new engine methods, two affected schema/import methods and one catalog
method are selected. Supplied fixtures and runtime dependencies are hash-bound.
No full Core/Plugin suite is rerun. Execution status: all eight selected methods pass with zero failures/errors/skips.
Core `8481e4720` supplies the exact tested library; its SHA-256 is
`11aaf82abff959d70e094333c5a4794a465ddc541c0a8a0f611b176d4ef57b47`.
Installed dependency and supplied fixture bytes stay unchanged throughout the
accepted Plugin run. No Core test suite is repeated during artifact installation. Earlier coarse-step/contact-reference failures
remain retained in Core. Wider contact/sensor/controller compositions and
system/performance/release gates remain open.
