# Composite root receiving integration

Core `CompositeRootReceiver` owns MVA resolution, system-base transformer/feeder
and shunt arithmetic, incoming current and publication order before the existing
distribution and motor receivers. Physical network/source ownership stays in
`DynLoadCMPLDWImpl`. Core documentation `docs/dynamic-models/java-first-composite-root.md`
maps the block diagram, boundary, units and zero differential/discrete coordinates.

Both direct import scopes pass their already captured selector to the independent
`COMPOSITE_ROOT` choice. The read-only accessor preserves that import-time choice;
unrelated family choices and later property mutation cannot replace it. Direct
default construction and original virtual dialect hooks remain retained.

The focused gate passes 28 cases without failures/errors/skips:20 new root
integration and 8 affected default/schema cases. There are 132 successful paired
networks / 13,200 paired endpoints spanning both dialects, five topology profiles,
all four physical solvers for root-only selection, flat/fault and capacity/full
trip trajectories, plus supported ALL composition. Full physical/device/machine,
named/integration/recorded histories and every matrix entry are compared.
Captured choices, rejection and partial receiving are explicit controls.

ALL also selects the existing modified-Euler-only three-phase family motor.
Four mixed-motor ALL slots explicitly verify its existing rejection by the two
retained staggered adapters. Those are negative admission controls, not completed
trajectories. Motor-free ALL profiles qualify through both staggered adapters;
both ordinary solvers qualify all tested ALL profiles. Root-only selection
qualifies every profile on all four solvers with independently retained motors.
No numerical law, solver admission, old test, fixture or threshold changed.

The retained first run exposed that existing family-motor capability boundary;
a second run corrected an overly broad motor-free rejection expectation. Final
source/JAR identities and JUnit receipts are in the Core checkout's ignored
`java-first-composite-root-plugin-v1/v2/v3` directories. The preceding twelve
focused Core cases qualify the receiver itself; its tested 1.6.2-SNAPSHOT artifacts
were installed without retesting. No broad reactor or performance claim.

Inventory remains 169/173; this is a root receiving prerequisite, not completed
parent migration or private independent native qualification. Parent execution,
source-data disposition and broader engine/restart/reclamation/performance/
release/CML-retirement/SIMD gates remain open. Plugin-only controllers are deferred.
