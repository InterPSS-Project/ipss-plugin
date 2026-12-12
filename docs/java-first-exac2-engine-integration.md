# EXAC2 engine integration

Core owns the block diagram, equations, five state coordinates, literal receiving
limits and independent coupled reference checks. See Core documentation
`docs/dynamic-models/java-first-engine-exac2-network.md` and
`docs/dynamic-models/java-first-engine-exac2-receiving.md`.

The adapter checks import all 23 original fields without rewriting the supplied
record. The original record receives a flat point without controller numerical
initialization. Twelve explicitly selected profiles match the Core profile set:
ordinary, continuous saturation, sensor/lead/regulator bypasses, disabled
feedback, frozen minimum times, original record, low selector and two rectifier
loadings. Sparse/dense moving fault traces and exact checkpoint replay are
checked for each. These checks supplement the independent Core fault references.

The graph supplies normalized terminal sensing and exciter-base field current
directly from the coherent generator point. Unequal machine MVA and voltage bases
and a wrong-current-base counterfactual are checked. No speed or stator phasor
edge is introduced. Source data, preparation policy and reference are frozen;
read-only six-channel recording must preserve samples and network solve work.

Negative-intercept saturation is deliberately rejected at attachment because its
discontinuous cutoff lacks a qualified integration policy. Invalid time constants
and literal receiving limits also reject. The cutoff diagnosis and native replay
failures remain recorded in Core; this integration does not waive those gates.

Five new checks plus selected related parser, current-base and catalog checks
are run against the exact qualified installed Core library. Retained solver port
identity remains a separate earlier gate. Execution status: all eight selected methods pass with zero failures/errors/skips.
Core `3aee551e6` supplies the exact tested library; its SHA-256 is
`4ae8036e4dd9e8d3785b4e43e5fb275cc9b7bd420c2cca950311e28e42aea782`.
Installed dependency and supplied fixture bytes stay unchanged throughout the
accepted Plugin run. No Core test suite is repeated during artifact installation. broader system/performance/release work remains.
