# SVSMO1T2 selected physical owner

Core `docs/dynamic-models/java-first-svsmo1t2.md` maps the five equation
coordinates, all parameters/bases, 32 accepted/history cells and ordinary/
staggered/MSS boundaries. Numerical implementation stays in Core.

## Canonical selection and affected consumer qualification

Set `ipss.dynmodel.family=SVSMO1T2` to select `FamilySvsmo1t2` through
`SvcModels.createSvsmo1t2`. The existing T2 schema and T3 record alias both
decode to that canonical factory. The alias is not a second selection key.
Default construction retains the original model. Record allocation, parameter
interpretation and shunt/remote-bus lookup remain unchanged.

```mermaid
flowchart LR
    T2[Canonical record] --> DECODE[Original decoder and builder lookup]
    T3[Existing alias record] --> DECODE
    DECODE --> SELECT[Canonical SVSMO1T2 factory]
    SELECT --> ROW[Five-state regulator and 32 history cells]
    ROW --> ORD[Ordinary held endpoint and cached first rates]
    ROW --> STAG[Staggered held voltage and candidate projection]
    ORD --> ACCEPT[Accepted timers and firing constraints]
    STAG --> ACCEPT
    ACCEPT --> MSS[Original physical MSS boundary]
    ROW --> NET[Incremental Norton current and live-voltage MVAr]
    MSS --> NET
```

The factory rejects missing selected inputs before registry/row allocation.
The original builder returns null for missing host, remote bus or matching
shunt, and retains its existing null-data behavior. It did not reject repeated
construction for the same shunt; this migration adds no duplicate policy.
Selected devices share a family within one network, allocating one row per
construction. Both repeated objects retain the original attachment predicate.
Row reclamation and binding only actively dispatched owners remain separate
engine gates.

Fourteen affected Core methods and 27 affected Plugin methods pass, with zero
failures/errors/skips. Core covers the six equation and seven owner methods
above plus canonical factory validation, registry sharing and attachment policy.
Plugin runs the original and selected nine-method schema/physical/MSS/staggered
class, the original and selected three-method recorded-reference diagnostic
class, and three new integration methods. Actual family ownership is asserted
at existing model lookup sites. The one private timer observer reads the same
semantic selected row cells rather than dormant superclass fields. All original
test assertions, reference ceilings, residual bounds and event exclusions remain
unchanged; source normalization verifies that restriction.

Eight paired imported networks cover ordinary and staggered runtimes, .5 ms
and quarter-cycle steps, faults, and optional individual MSS banks. All 2,696
receiving/accepted endpoints match exactly: coordinates, named and output maps,
Norton current, MVAr, bus voltages, Y diagonals, accepted regulator timers,
active stage history, held-input validity, substeps, revision halves and receiving
references. MSS pickup arrays, breaker requests/deadlines, clocks, operation
counts, bank nominal admittances, active state and discharge timestamps also
match. The test requires a real MSS operation. Existing selected MSS tests
separately retain conductance-plus-susceptance stamping and discharge/rearm
assertions.

Imported-owner replay restores a pending correction, held voltages and receiving
references after changed receiving, then compares rates and continuation.
Builder witnesses retain missing-host/shunt, null-data and repeated-object
behavior, and show canonical-only selection. Existing alias parsing assertions
also run under selection. A new test helper initially missed its checked
exception declaration; compilation stopped before any consumer test ran.
The corrected helper and all 27 tests pass; the rejected source and compile
receipt remain retained. No numerical code or acceptance threshold changed
for that correction.

Paired Core library SHA-256:
`f88d6d0d69cf48e5f3a554c94b2cd30d64ae3340a918711c3e2bf3c3c0e93deb`.
Ignored receipts are `java-first-svsmo1t2-selection-v1`,
`java-first-svsmo1t2-selection-artifacts-v1` and
`java-first-svsmo1t2-plugin-v1/v2`. Only the focused-tested Core artifacts were
installed for consumer checks; no full reactor repeated.

Inventory is 166/173, seven remaining. Earlier prerequisite counts describe
their own commits. The recorded-reference test remains a diagnostic envelope
with the previously documented initial-shunt/transient discrepancies and event
exclusions. Exact compatibility does not establish missing independent native
source/diagram or full event-side acceptance. Whole-graph restart must include
physical MSS/network state; a regulator row checkpoint alone does not.
Full engine binding, active-row reclamation, allocation/performance and
release/CML-retirement/SIMD gates remain open. Plugin-only controllers remain
deferred and the complete migration objective remains active.
