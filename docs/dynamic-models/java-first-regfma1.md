# REGFMA1 selected physical owner

Set `ipss.dynmodel.family=REGFMA1` to select Core `FamilyRegfma1` through the
existing native/legacy/typed builder. Default construction stays retained.
Exact decoding, parameter conventions, generator lookup and replacement
behavior are unchanged. Existing typed plant and solver inspection works
through the original physical host type.

```mermaid
flowchart LR
    R[Exact native legacy or typed record] --> D[Original decoding and validation]
    D --> S[Core REGFMA1 selector]
    S --> F[FamilyRegfma1 row state and predictor history]
    F --> P[Original ordinary plant callback]
    F --> N[Original physical current limit Norton and P/Q boundary]
    F --> O[Original named and native observations]
```

Core `docs/dynamic-models/java-first-regfma1.md` maps all nine coordinates,
native/typed limiter conventions, twenty predictor-history cells, cached source
outputs, receiving failures and ordinary/staggered publication. Staggered
plant coupling remains unsupported and rejected. Native pre-current-limit
source magnitude and device-base current observations keep their labels.

One hundred thirty-two related Plugin methods pass: original/selected model
and schema, fifteen-profile ordinary/shared native checkpoints, additional
full-row lower/PQ-PI and independent replay gates, shared lifecycle and typed
trajectory, plus two paired network/admission methods. Original assertions,
digests, limiter activity and channel bounds are unchanged. Selected contexts
assert actual family ownership. Coarse default residuals, historical full-row
current discrepancies and instantaneous event-post exclusions stay explicit;
no complete native/system acceptance is inferred.

Six paired networks compare 4,806 receiving/endpoints with bare converter in
both runtimes or ordinary REPCA1 coupling, faults, reference excursions and
optional trip. All states, native/named views, physical outputs, plant values
and bus voltages match exactly; tripped history freezes. Missing-data/target
and original replacement policies remain. Core passes twelve related methods.

Paired Core library SHA-256:
`f94c53ef3085a9720c3ad98e055e68911bdf4bc64f65844b42af7968d09a06b5`.
No full reactor repeated. Inventory is 160/173, with 13 remaining. New-engine/
graph-restart and expanded independent/performance/release/CML-retirement/
SIMD gates remain open. Plugin-only controllers remain deferred.
