# REGFMC1U selected physical and typed kernel owner

Set `ipss.dynmodel.family=REGFMC1U` to select Core `FamilyRegfmc1`.
REGFMC1 is not an importer alias. Original record decoding, wrapper allocation,
host/transformer checks and dedicated REPCGFMC1U attachment remain unchanged.

```mermaid
flowchart LR
    W[Exact wrapper and original decoder] --> H[Selected Core physical host]
    H --> K[Fresh row-backed typed kernel at receiving]
    P[Dedicated plant old and new command phases] --> K
    K --> N[Original hybrid current and Norton boundary]
    K --> O[Immutable semantic states]
```

Core `docs/dynamic-models/java-first-regfmc1.md` maps eleven coordinates,
26 history/admission cells, deferred Te, exact matching-duration admission,
raw feedback/shared current limit, physical bases and dedicated plant stages.
Old typed handles remain independent after receiving a new physical kernel.
Unsupported staggered integration still rejects both implementations.

Twelve related Core and 47 affected Plugin methods pass. Original/selected
converter schema (8 each), plant schema (5 each), converter native import
(2 each), partial native replay (5 each) and plant native import (2 each) retain
all original assertions, resource hashes, bounds and event rules. Three new
integration/admission/runtime methods include eight paired networks and 9,608
receiving/endpoints at both steps, bare or dedicated plant, fault/reference/trip.
Converter/plant states, commands/clock, physical outputs and bus voltages match
exactly. Existing native qualifications remain; no new full native acceptance
or numerical plant-migration credit is inferred.

Paired Core SHA-256:
`7e4f3cb2bc422989e2a03d5378f6a106554a6f9578a0333dd3af827a4b6d7c0d`.
No full reactor repeated. Inventory is 162/173, eleven remaining. New-engine/
active-handle/plant bindings, full graph restart, reclamation/performance and
expanded independent/release/CML-retirement/SIMD gates remain open.
Plugin-only controllers stay deferred.
