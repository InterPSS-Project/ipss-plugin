# Selected composite distribution receiving: adapter and solver checks

Both direct CMLDBLU1/CMLDZNU2 import scopes now supply Core's existing captured
selector to `setDistributionSelector`, beside the existing leaf/tap choices.
`COMPOSITE_DISTRIBUTION` or the normal `ALL` fallback chooses the new receiver.
Default receiving remains retained. Schemas, constants, allocations, root and
physical-port identities and solver algorithms are unchanged.

## Adapter-to-model flow

```mermaid
flowchart LR
    B[Validated explicit bus/load scope] --> S[Existing import-time selector snapshot]
    Z[Validated zone targets] --> S
    S --> D[Core distribution receiving choice]
    S --> L[Independent leaf and tap choices]
    D --> R[Existing physical composite initialization]
    R --> N[Existing four physical solvers]
    D --> A[Read-only captured implementation diagnostic]
```

Only two production calls are added in `PSSEDStabDirectParser`; removing them
reproduces the preceding parser exactly. Numeric implementation, unit and
publication/failure order remain private Core material, documented there in
`docs/dynamic-models/java-first-composite-distribution.md`.

Core's `getDistributionImplementation` reports the captured choice without
exposing private state. It is not a model/network verification status. The
choice remains captured after a rejected initialization. Setting another
selector after receiving begins is rejected. A process-property change after
import cannot change the imported choice or select unrelated child families.

## Focused acceptance

Twenty new `JavaFirstCompositeDistributionPortIntegrationTest` cases and eight
existing directly affected import/default consumers pass: 28 Plugin cases,
zero skips. Core's two focused diagnostic/selector cases pass separately. No
full Core reactor or broad Plugin suite is repeated.

The coupled set contains 136 complete retained/selected network pairs, each
with initialization and 100 paired endpoints (13,600 paired endpoints):

- 80 pairs cover both dialects, four physical solvers, flat/faulted runs and
  five existing-fixture profiles: distributed mixed load, fully collapsed,
  distributed with active tap, omitted transformer, and omitted feeder;
- 40 pairs cover those dialects/solvers/profiles with a fault, 25% reduction
  and full trip, including owned compensation/shunt removal and tap-clock stop;
- 16 pairs compose `ALL` selection with selected child models in mixed and
  tap-enabled profiles, with a fault, capacity reduction and full trip.

The omitted-feeder profile uses the existing tap-enabled fixture with only its
explicit feeder omission fields changed. No new model coefficients or reference
traces are introduced. Other profiles and helper comparisons reuse existing
adapter fixtures.

Every paired endpoint compares time; bus voltage/frequency/activity/load/shunt;
branch activity/impedance/taps; leaf power, normalization, recording, named and
integration histories; machine angle/speed/power/field/current; parent capacity
and load targets; dirty-matrix status and every sparse matrix entry. Comparisons
are exact. Fault traces require a real event-window voltage dip, enabled taps
must move under faults, and integration time must advance. Full removal leaves
the parent bus energized and stops the owned components. The selected composition
checks require actual family-backed leaves/compressor/tap history where present.

Malformed schema/allocation/nonfinite records cannot create a root or family.
Unprepared whole-network initialization retains its rejection and false network
flag, selected-choice diagnostic and equivalent partial state. This preserves
the existing continued leaf receiving after root rejection; it adds no global
rollback or missing-cache repair.

Three compiled controls fail assertions if either import scope omits the choice
or if the choice accessor rereads the live property. Core's prior independent
receiver controls separately prove the selected numerical path executes and
cannot pass by falling back to the retained path.

## Reproducibility and remaining work

Core and Plugin use `1.6.2-SNAPSHOT`. The local Core installation skips repeat
test execution. Accepted receipts bind exact source, fixture and runtime JAR
hashes and confirm the installed receiver/root class bytes equal actual Maven
output. Reversing only the added ALL-composition method reproduces the earlier
qualified test source; the 27 passing earlier cases are reused exactly.

Private evidence under Core `.verification-build/`:
`java-first-composite-distribution-api-v1`,
`java-first-composite-distribution-api-checkpoint.json`,
`java-first-composite-distribution-artifacts-v1`,
`java-first-composite-distribution-plugin-v1`,
`java-first-composite-distribution-plugin-all-v1`,
`java-first-composite-distribution-plugin-counterfactual-v1` and
`java-first-composite-distribution-plugin-checkpoint.json`.

This closes selected distribution importer and retained physical-solver coupling
only. Inventory remains144/173. Remaining composite distribution/base-composite,
capacity/root implementation, common-engine system, independent reference,
performance, serialization/release, CML retirement and SIMD gates remain open.
Plugin-only controllers remain deferred. No end-to-end performance claim follows
from these functional checks.

Paired Core revision: `603db43ee` (receiver plus captured-choice API),
artifact `1.6.2-SNAPSHOT`.

Capacity selection/import and retained physical-engine coupling are now recorded
in [the capacity component checkpoint](java-first-composite-capacity-port.md).
The parent composite and broader migration gates remain open.
