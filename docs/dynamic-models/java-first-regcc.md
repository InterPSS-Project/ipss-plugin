# REGCC selected physical owner

Set `ipss.dynmodel.family=REGCC` to select Core `FamilyRegcc` through
`RenewableModels.createRegcc`. Default construction remains `RegccModel`.
Exact native decoding and generator/machine/occupied-device/source/transformer
checks remain before row allocation. Existing typed electrical and plant
discovery continues through the original physical host type.

```mermaid
flowchart LR
    D[Exact native REGCC record] --> G[Original host and source guards]
    G --> S[Core REGCC selector]
    S --> F[FamilyRegcc row banks and local endpoint replay]
    F --> C[Original REEC and plant controller ports]
    F --> N[Physical current Norton and P/Q boundary]
```

Core `docs/dynamic-models/java-first-regcc.md` maps all nine states to the model
blocks and all 61 driver-memory cells to accepted/trial/first-rate/local banks,
pending interval and complex start samples. It describes callback/failure
publication, exact local interpolation, H-based preparation and observations.

Thirty-two affected Plugin methods pass: 12 original/12 selected model-schema
checks, one original/one selected state-terminal reference gate, two original/
two selected smooth-derivative/local-substep gates, and two paired admission/
network methods. All old assertions, fixture hashes, tolerances and native
bounded-versus-diagnostic labels remain unchanged. Selected contexts assert
actual family ownership; diagnostic profiles do not gain native acceptance.

Eight paired networks compare 6,408 receiving/endpoints through both retained
runtimes, fixed commands or REECD1/REPCA1, faults/Paux/trip and frozen history.
All nine states, effective TE, P/Q/Norton, electrical/plant states and accepted
commands and complex bus voltages match by raw bits. The ordinary runtime uses
one local step and the two-step runtime four. Existing REGCC has no weak-grid/
inertia attachment port: a copied new fixture requesting those ports was
rejected, retained and corrected; only that class reran. No port was added.

Paired Core library SHA-256:
`35674785183527a3c7df961f5910e851c9135c29bff7d0e9956e98dbaadf4a8b`.
Core passes twelve related methods; no full reactor repeated. Inventory is
159/173. New-engine/local-policy bindings, complete graph restart, expanded
independent acceptance and performance/release/CML-retirement/SIMD remain open.
Plugin-only controllers remain deferred.
