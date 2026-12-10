# REECB1 native import and host selection

Core `docs/dynamic-models/java-first-reecb1.md` maps the electrical diagram,
coordinates, parameters, histories and physical boundaries to `Reecb1Equations`
and `FamilyReecb1`. Plugin retains vendor decoding and attachment; Core owns
all numerical behavior.

```mermaid
flowchart LR
    D[REECB1 or REECBU1 record] --> P[Existing strict parser]
    P --> S[addReecb1Source]
    S --> H[Existing REGCA or REGCC host lookup and admission]
    H --> F[Core RenewableModels factory]
    F --> C[Retained REECB1 or selected family owner]
```

The selector controls native import only. Explicit `addReecb1` preserves the
retained implementation. Parameter order, aliases, defaults and rejection
criteria are unchanged. REGCC retains duplicate rejection before row allocation;
REGCA retains its original electrical replacement policy. Missing host targets
create no row. The selected class preserves typed REECB1 inspection, plant/
auxiliary/weak-grid capability and the two-step contract.

Forty-two distinct focused Plugin tests pass: original/selected controller,
voltage-feedback and history tests plus two integration tests. Construction and
history-inspection seams preserve original fixtures, assertions and bounds.
Eight paired Q/V fault/trip networks across both retained runtimes compare 6,408
receiving/endpoints, electrical/accepted commands, plant observations, converter
values and bus voltages by raw bits. Actual retained REGCA, selected REECB1 and
selected REPCA1 types are asserted. Generic REGCC direct callbacks/duplicate and
missing-host admission pass separately; this does not add complete REGCC network
acceptance. The existing catalog LOADABLE classification remains unchanged.

The initial PLL fixture spelling mismatch is retained; only its failed method
reran. After a final Core inactive-signal capture change, only 22 affected selected
tests reran on final Core library SHA-256
`2ae133dcac8e81139f3a0d978dc9d834d91bd5ed511483f7e4e85bf0dee582ac`.
No full Core/Plugin reactor repeated. Source/XML/runtime receipts live in Core's
ignored `java-first-reecb1-plugin-*` verification directories.

Inventory is 154/173. Full engine binding/staggered/restart, expanded selected-host
composition and independent whole-stack acceptance, allocation/performance and
release/CML-retirement/SIMD remain open. Plugin-only controllers remain deferred.
