# REGCB1 selected physical converter owner

Core `docs/dynamic-models/java-first-regcb1.md` maps the five regulator
coordinates, accepted/trial/first-slope banks, active view, receiving/source
phases, live inner voltage and staggered physical ownership to
`Regcb1Equations` and `FamilyRegcb1`.

```mermaid
flowchart LR
    R[REGCB1 flat or REGCBU1 wrapper] --> P[Existing exact native decoding]
    P --> B[Original generator lookup and replacement policy]
    B --> S[Core createRegcb1 selector]
    S --> H[Retained host or FamilyRegcb1 subtype]
    H --> EC[Original electrical plant auxiliary wind and inertia ports]
    H --> N[Original Norton current and hardware-blocking boundary]
```

Set `ipss.dynmodel.family=REGCB1` to select the row-backed physical host.
Default construction remains retained. Existing flat/wrapper schema,
allocation, parameter order, unsupported-record rejection and generator
replacement behavior are unchanged. Missing targets and invalid required data
reject before allocating a selected row. All typed REGCB1 discovery continues
through the original host type.

Forty-six affected tests pass: original/selected 8-method model/schema suites,
5-method staggered suites, 2-method independent native fault suites and
7-method REECE native-import suites, plus two paired integration methods.
Existing native nine-channel ceilings, interpolation/event exclusions and
resources are unchanged. The native ordinary and staggered comparisons both
pass and assert actual selected converter ownership. This retains their
existing acceptance scope rather than adding all-event-side qualification.

Twelve paired networks compare 9,612 receiving/endpoints through both runtimes,
bare or REECD1/plant/weak-grid/inertia compositions, faults, external Paux,
active remote-speed/inertial response and trip freeze. Converter states,
effective Tg, physical P/Q and Norton output, upstream/electrical accepted
values and complex bus voltages match by raw bits. Original replacement and
rejected-data/target allocation rules pass separately. Core passes fifteen
distinct focused numerical/facade/owner/factory methods.

Paired Core library SHA-256:
`21dabd97e36819cd544ef57f4c958e36d7e4bca0b8e19e6951b83bad68b6540f`.
Core ignored `java-first-regcb1-plugin-*` receipts bind source, XML and runtime.
No full reactor repeated. Inventory is 158/173. New-engine/bank/restart binding,
expanded independent and owner qualification, allocation/performance and
release/CML-retirement/SIMD gates remain open. Plugin-only controllers stay
deferred.
