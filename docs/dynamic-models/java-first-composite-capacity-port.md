# Selected composite capacity: import and physical-engine checks

Both validated direct composite import scopes now pass the existing captured
selector to Core's `setCapacitySelector`. `COMPOSITE_CAPACITY` and the normal
`ALL` fallback select the shared capacity owner. Other selectors preserve the
default capacity implementation. There are two production call additions;
removing them reproduces the preceding parser exactly. No record schema,
parameter order, source scope, electrical units or solver algorithm changes.

## Adapter and modeling boundary

```mermaid
flowchart LR
    E[Validated explicit load scope] --> S[Existing selector snapshot]
    Z[Validated zone targets] --> S
    S --> C[Independent Core capacity choice]
    C --> R[Successful physical receiving]
    R --> F[Network-local capacity family row]
    F --> A[Core live ownership and physical actions]
    A --> N[Existing physical simulation solvers]
```

The captured implementation accessor reports a choice, not a qualification
status. No capacity row exists before successful receiving. Import-time choice
cannot change with a later process property update; changing the selector after
receiving starts throws. The selected Core owner maintains capacity histories
and executes physical actions. Numeric equations, block/action phases, ownership
lifetimes, failure prefixes and checkpoint limitations are documented privately
in Core `docs/dynamic-models/java-first-composite-capacity.md`; they are not
reimplemented in this adapter.

## Focused evidence

Nineteen selected cases pass with zero skips: eleven new capacity import/
physical-engine cases, two affected selector/schema cases and six existing
composite import/default consumers. The strengthened ALL case passes separately;
exact removal of its added assertions reproduces the earlier qualified test
source, so the other eighteen cases are reused without another run.

The coupled set contains 56 complete retained/selected network pairs and 5,600
paired endpoints. Forty pairs cover both dialects, four existing physical
solvers and five fixture profiles: distributed mixed load, collapsed load,
active tap, omitted transformer and omitted feeder. Sixteen pairs compose ALL
selection with selected distribution receiving, algebraic/compressor leaves and
tap history on the mixed and active-tap profiles. No new coefficients or reference
traces are introduced.

Every pair initializes, encounters a real fault voltage dip, accepts a 25 percent
capacity reduction, accepts full removal and continues to its final endpoint.
Comparisons include physical bus/branch/leaf and machine values, named and
integration histories, remaining capacity, matrix dirty flag and every matrix
entry. The capacity row must exist, remain the only capacity row and agree with
the public remaining-capacity diagnostic at every endpoint. Full removal keeps
the parent energized, deactivates owned equipment, stops the tap clock and
rejects further decrement. Time must advance. ALL checks require actual selected
child implementations, not just selector diagnostics.

The unprepared whole-network path retains its rejection, false network flag,
equivalent partial named state and captured choice, without a capacity row.
Existing malformed-schema/allocation consumers retain rejection. Three compiled
controls fail assertions when either import scope omits selection or when the
captured accessor resamples the process property. Core's separate physical-action
controls establish that selected execution cannot fall back to the retained
capacity body while satisfying those tests.

## Reproduction and remaining gates

Paired Core commit: `3252d93c6`; Core and Plugin use `1.6.2-SNAPSHOT`. Installation
reuses the focused passed Core tests without repeating the reactor. Runtime JAR
hashes are frozen and actual installed capacity/root classes equal Maven output.
Private Core receipts use prefixes `java-first-family-composite-capacity-artifacts-`
and `java-first-composite-capacity-plugin-` (v1, all-v1, counterfactual-v1 and
source-proof.json). Only the directly affected tests run; no full Core reactor,
broad Plugin suite, default switch or performance claim is added.

This closes capacity importer routing and retained physical-engine coupling for
the component. Inventory stays 144/173. Parent composite/base migration, the other
29 models, independent references, common-engine/system, performance,
serialization/release, CML retirement and SIMD gates remain open. Plugin-only
controllers remain deferred.

The selected static-port import and physical/reference checkpoint is documented
in [the static-port component](java-first-composite-static-port.md). Parent
composite/base and broader migration gates remain open.
