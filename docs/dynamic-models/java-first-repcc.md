# REPCC selected physical regulator and shunt composition

Set `ipss.dynmodel.family=REPCC` to select Core `FamilyRepcc`. Standard REPCC
schema and native name remain unchanged; REPCCU is not an inferred alias.
Original host, enabled-loop, duplicate-plant and complete nominal-shunt
provenance checks run before attachment. Existing host limitations remain.

```mermaid
flowchart LR
    D[Standard decoder and original host/provenance checks] --> H[Selected physical plant]
    H --> K[Candidate row-backed typed regulator]
    K --> S[Original physical shunt initialization]
    S --> PUB[Publish kernel boundary and offsets together]
    PUB --> E[Original accepted endpoint]
    E --> Y[Ordered switching and persistent network admittance]
```

Core `docs/dynamic-models/java-first-repcc.md` maps thirteen regulator states,
33 history/admission cells, timed freeze/recovery, current/base resolution,
command offsets, candidate publication and accepted shunt dispatch. Old and
rejected candidate rows remain separate; reclamation and full graph restart
are later gates. Mechanical slots/timers remain the original physical service,
outside regulator row checkpoint claims.

Twenty-two related Core and 47 affected Plugin methods pass. Original/selected
schema (8 each), typed composition (3 each), imported native runtime (1 each),
switching (3 each) and recorded-input kernel replay (2 each) retain all original
assertions, digests, envelopes and event rules. Eight boundary and two shunt
reference checks also pass. Three new methods include eight paired switching
networks and 7,208 receiving/endpoints at both steps, positive/negative bands,
fault/reference/trip, complete timer/slot/status/base/current observations and
persistent G/Y equality after rebuild. Trial and failed-receiving publication
guards and old-handle independence remain explicit.

Native slow-clock, discharge-lockout and precisely scoped inactive-timer
qualifications remain unchanged. No full independent conformance is inferred.
Paired Core SHA-256:
`f08a3b5abe970b61d67b70ccf9794d9970ac9cf2ae7d7519a51d6fe4b8c6ee1f`.
No full reactor repeated. Inventory is 164/173, nine remaining. Full engine/
plant/shunt bindings, graph restart, reclamation/performance and expanded
independent/release/CML-retirement/SIMD gates stay open. Plugin-only controllers
stay deferred.
