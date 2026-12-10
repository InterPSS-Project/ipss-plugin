# REECC1 native electrical-owner selection

Core `docs/dynamic-models/java-first-reecc1.md` maps battery electrical blocks,
coordinates, histories, observations and physical boundaries to `Reecc1Equations`
and `FamilyReecc1`. Plugin retains native decoding and host attachment.

```mermaid
flowchart LR
    D[REECC1 flat or REECCU1 wrapper] --> P[Existing strict parser and allocation validation]
    P --> S[addReecc1Source selector]
    S --> H[Original REGCA or generic REGCC host admission]
    H --> F[Core factory]
    F --> C[Retained electrical controller or selected family row]
```

Explicit `addReecc1` preserves the reference class. Native source selection
preserves original field count/order, flags, defaults, wrapper allocation,
REGCC duplicate rejection and REGCA replacement policy. Missing targets allocate
no row. The selected owner retains typed inspection, plant/auxiliary/weak-grid
ports, immutable named states, seven-rate observations and accepted-versus-
refreshed command behavior.

Twenty-six focused public tests pass without skips: original/selected nine-test
schema/control gates, original/selected three-test native fault gates and two
integration tests. The original assertions, fixtures, 15 channel ceilings and
fault/startup exclusions are unchanged; selected reference contexts assert the
actual family class. Native checks cover default, staggered matched tolerance
and staggered default tolerance.

Eight paired Q/V fault/trip networks compare 6,408 receiving/endpoints, all
electrical/energy/SOC/accepted values and rate observations, plant/converter
states and complex bus voltages. Actual retained REGCA and selected REECC1/
REPCA1 owners are asserted. Generic REGCC direct callbacks and admission are
separate component evidence, with complete network acceptance still open.
Core also passes 16 distinct focused kernel/facade/host methods.

Private charge/discharge, selector and plant/remote/active-bound captures are
not installed; their replay/network gates remain unavailable for this revision.
No full reactor repeated. Paired Core library SHA-256:
`fcbab5bc9294cc7d1084a556bbb081180225907af89e6c262313cca78d922b63`.
Core's ignored `java-first-reecc1-plugin-*` receipts bind source, XML and runtime.

Inventory is 155/173. Full owner-history restart, new-engine/staggered binding,
expanded selected-host and independent acceptance, unavailable private gates,
allocation/performance and release/CML-retirement/SIMD remain open. Plugin-only
controllers remain deferred.
