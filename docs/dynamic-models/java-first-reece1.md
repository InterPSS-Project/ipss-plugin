# REECE selected electrical owner and native boundary

Core `docs/dynamic-models/java-first-reece1.md` maps all eight electrical
coordinates, staged limit samples, clocks, prepared reference, cached commands
and physical plant boundaries to `Reece1Equations` and `FamilyReece1`.

```mermaid
flowchart LR
    R[Standard native REECE: 8 ICON and 79 CON] --> P[Existing strict parser and deferred source ordering]
    P --> H[Active REGCA / REGCB / REGCC with unused electrical port]
    H --> S[Core createReece selector]
    S --> O[Retained controller or selected electrical row]
    O --> PL[Original plant attachment and staged callbacks]
```

Set `ipss.dynmodel.family=REECE` to select the Core family. Default construction
remains retained. The standard 87-value record, selector/constant order, no-
defaults decoding, unsupported alias/wrapper rejection, duplicate handling,
GNET/removal and source-order behavior are unchanged. The builder checks active
host/empty port before allocating a selected row. Core remains vendor-neutral.

Sixty-six affected tests pass: original/selected 15-method schema suites,
4-method runtime reference suites, 3-method REGCB reference suites, 3-method
typed network suites, 7-method native-import network suites and two new paired
integration methods. Native fixtures, per-channel ceilings, event sides and
step-halving rules are unchanged. Actual selected classes are asserted.

Twelve paired REGCA/REGCB networks at two steps compare 14,412 receiving/
endpoints, including reference/Paux changes, selected plant, fault, trip freeze
and restart. All electrical, upstream, converter and complex bus-voltage values
match by raw bits. Actual REGCC import/admission is component evidence;
its complete network acceptance remains open. Core passes twelve focused
kernel/facade/owner/factory methods without repeating unchanged retained suites.

The native event-post prepared-reference discrepancy remains explicitly
UNACCEPTED, and reference tests still require that discrepancy. Supported
standard-name import and selected-owner parity do not promote unproved aliases
or complete native trajectory acceptance.

Paired Core library SHA-256:
`1e4c3c7592befdf29d26ed33708f52457d54e264b664bbddd90ea6ed4dc9f709`.
Core ignored `java-first-reece1-plugin-*` receipts bind source, XML and runtime.
No full reactor repeated. Inventory is 157/173; new-engine/restart/staggered,
expanded independent and selected-host acceptance, allocation/performance and
release/CML-retirement/SIMD gates remain open. Plugin-only controllers stay
deferred.
