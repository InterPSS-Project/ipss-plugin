# REPCGFMC1U selected dedicated plant owner

Set `ipss.dynmodel.family=REPCGFMC1U` to select Core `FamilyRepcgfmc1`.
Combine with REGFMC1U to select both plant and converter. Selection is
independent, and inventory spelling REPCGFMC1 is not an importer alias.
Original wrapper/cardinality/character-circuit decoding and non-overwriting
host checks remain in Plugin; no new schema is introduced.

```mermaid
flowchart LR
    D[Exact decoder and original host checks] --> H[Core selected physical plant]
    H --> M[Original branch voltage frequency and base resolution]
    M --> K[Fresh row-backed typed kernel]
    K --> C[Four original machine-base reference increments]
    C --> G[Retained or selected REGFMC1U]
```

Core `docs/dynamic-models/java-first-repcgfmc1.md` maps fifteen coordinates,
42 history/admission cells, accepted FFR clock/phase, measurement fallback,
base conversions, old-handle independence and physical failure publication.
Rows allocate at kernel construction, not record decode. Old typed handles
remain independent after owner receiving creates a new row. Reclamation and
complete graph/engine binding remain later gates.

Twenty-four related Core and 41 affected Plugin methods pass. Original,
converter-only, plant-only and both-selected schema (5 each) and native import
(2 each) retain all existing assertions, hashes, bounds and event rules.
Original/selected recorded-input fifteen-state replay contributes 5 each.
Three integration methods include 24 paired networks and 21,624 receiving/
endpoints at both steps, ordinary/plant-base/fallback profiles, mixed converter
selection, fault/reference/threshold/trip and frozen history. States, complete
plant outputs, commands/clock, physical measurements/powers/Norton and bus
voltages match exactly. Existing native qualifications remain unchanged.

Paired Core SHA-256:
`9bb218a0f35524ae806e5b18e5d749ff7c6789ca6ae41d95ee4f4a3464764a1e`.
No full reactor repeated. Inventory is 163/173, ten remaining. New-engine/
active-handle/plant bindings, full graph restart, reclamation/performance and
expanded independent/release/CML-retirement/SIMD gates remain open.
Plugin-only controllers stay deferred.
