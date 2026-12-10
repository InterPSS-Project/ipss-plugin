# CHVDC2 canonical prepared consumers

Core owns equations, physical receiving, row storage, native history and terminal
transactions. Plugin keeps record decoding and integration/reference consumers.
The Core mapping is `docs/dynamic-models/java-first-chvdc2.md`: its block diagrams,
coordinate tables and canonical-selection flow define the implementation.

The `CHVDC2` selector key covers both CHVDC2 and CHVDC2U1 source dialects without
altering the three flags, 48 constants, 18 native states or 24 native variables.
Preparation captures one choice per imported network batch. Ports inherit their
prepared runtime choice; source JSON stays independent of execution selection.
Native/shared ownership, clock and callback partitioning remain explicit.

`JavaFirstChvdc2Ownership` observes construction only; all numerical laws stay in
Core. Three selected subclasses inherit original numerical assertions, fixtures,
thresholds and workloads. The original tests use the same construction observer
with legacy selection. **144 invocations pass**, zero failures/errors/skips:
14 DYR import, 16 solved-network preparation and 114 terminal invocations.
This includes both integration solvers, imported flat/fault trajectories,
re-preparation, source copy, equilibrium/losses, command/event histories, local
1/4/10 partitions, clocks, failed-network retry and native accepted-history
allocation contracts. Core's affected selector/line/terminal gate passes 31
invocations. Core and Plugin use matching 1.6.2-SNAPSHOT artifacts; no full
reactor was repeated for this slice.

Independent reference qualification is unavailable in this checkout. The paired
initialization classes and two selected terminal controls abort in four existing
BeforeAll containers because the required controller captures.zip is absent.
Surefire reports zero executed invocations, not passing reference methods.
The original controller/fixed-angle archive hashes, comparison limits and native
gates remain intact. No native VERIFIED or performance-win claim is made.
Exact JUnit/source/JAR receipts are in the Core checkout's ignored
`java-first-chvdc2-plugin-v1` and `java-first-chvdc2-reference-v1` evidence folders.

Core inventory is 169/173 legacy-equivalent ports. Four composite/distribution
owners and broader engine/restart/reclamation/performance/release/CML-retirement/
SIMD gates remain. Plugin-only controllers remain deferred.
