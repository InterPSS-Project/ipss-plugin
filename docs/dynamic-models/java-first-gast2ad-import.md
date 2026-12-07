# GAST2AD family import compatibility

The existing GAST2AD/GAST2ADU record remains a native 33-value import. Catalog,
parser, builder, factory defaults and source parameter values are unchanged.
Explicit replacement through Core `Gast2adModels.install` attaches a family
controller to the imported machine, preserving id, name, category and bean
identity. It supports the two retained modified-Euler solvers and rejects
staggered use. Core owns the seven-state equations, prepared constants,
accepted transport histories, receiving observations and numerical stepping.
Its `docs/dynamic-models/java-first-gast2ad.md` maps every block/state and
physical boundary to code and records independent qualification limits.

`DynamicParameterValidator` maps only the exact family adapter to the native
`PsseGast2adGovernor` display identity. Both remain uncovered by that validator;
this change adds neither validation rules nor data inspection. Native subtypes
retain their own uncovered identity without additional bean reads. Existing
inactive-controller, BSG unsupported-policy and LCFB1 companion behavior stays
covered by differential tests.

Nine selected tests pass with no failures, errors or skips:

- Seven `JavaFirstGast2adPortIntegrationTest` cases cover record/alias identity,
  flat/faulted command histories on both solvers, both speed modes, lag bypass,
  minimum-time/rating/deadband profiles, validator identity and inactive policy,
  native subtype inspection, LCFB1 and duplicate BSG reports.
- Two affected `DStabNetworkBuilderGast2adTest` methods cover native alias-field
  import/receiving and rejection of invalid selector/physical parameters.

Every coupled sample compares machine channels, bus voltage, named/recorded
views and raw current/start/first-rate coordinates plus clocks and memory.
Core feature revision is `f7f966261cec220899e9f3fc4685c151ecf83e4f`.
Core and Plugin remain on 1.6.2-SNAPSHOT. The already-tested exact Core artifact
pair was installed; its bytes remained unchanged throughout the Plugin gate.
No full Core/Plugin sweep or independent reference regeneration was repeated.
This is retained-runtime port evidence, not new-engine or release acceptance.
