# HYGOVR family import and LCFB1 compatibility

HYGOVR, HYGOVR1 and HYGOVRU retain the 26-value native record. Catalog canonical
name is HYGOVR; existing builder controller name is HYGOVR1. Case import and
native defaults remain unchanged. Explicit `HygovrModels.install` replacement
preserves id, name, category, native bean identity and prepared-staggered support.
Core owns the ten-state lead-lag/hydraulic graph; its
`docs/dynamic-models/java-first-hygovr.md` maps every record slot, block,
coordinate, frozen correction and physical/accepted-history boundary.

Only the exact family type maps to the existing `PsseHygovrGovernor` uncovered
validator identity; no validation rule or inactive-policy change. Native BSG
NORMAL/UNSUPPORTED_MODEL reporting for repeated records remains unchanged. Two existing
Core LCFB1 branches also recognize the family: terminal-power scale is machine
MVA/entered turbine rating when positive, and receiving uses its direct speed
reference. Terminal versus swing-power measurement remains unchanged.

Thirteen distinct selected Plugin tests pass with no failures/errors/skips:
seven import/runtime/validator/BSG cases, two new paired LCFB1 analytic cases,
two affected native LCFB1 methods, and two native record/positive-water-time
builder methods. Coupled samples cover all three retained solvers, faults,
reference commands, bypass/short-time/rating/deadband/travel profiles and LCFB1.
They compare machine/bus channels, public raw-state/effective getters, recorder
output and all 62 current/start/rate, effective/configuration, accepted/cache
and held-input histories. Separate unequal-base stator tests distinguish
terminal from swing power and preserve the direct speed-reference contract.

The first gate passed ten cases; three new history cases stopped at an incorrect
name expectation. Only those three methods reran after expecting the unchanged
HYGOVR1 builder name. The catalog remains canonical HYGOVR. Production code,
record constants and numerical thresholds were unchanged by that correction;
first reports/sources are retained separately.

Core feature `9ab628031ef3d947fc3bbb43fb4bce67245608c9` is paired with this
integration. Both repositories use 1.6.2-SNAPSHOT. Only the exact already-tested
Core JAR pair was installed and its bytes stayed stable throughout the gates.
Core retains 28 distinct model checks and 32 zero-byte ordinary/prepared-staggered
hot-path measurements. No full Core/Plugin sweep, unrelated model test or
external reference regeneration was repeated. No elapsed-performance or
exclusive-host claim follows. Independent new-engine/reference, hard-case and
performance/release gates remain open.
