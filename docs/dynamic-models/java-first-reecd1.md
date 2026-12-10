# REECD1 electrical-owner selection and native boundary

Core `docs/dynamic-models/java-first-reecd1.md` maps every electrical block,
coordinate, discrete slot, history update and physical callback to
`Reecd1Equations` and `FamilyReecd1`. Plugin retains exact vendor decoding.

```mermaid
flowchart LR
    R[REECD or REECD1 flat / REECDU1 wrapper] --> P[Existing strict schema and allocation checks]
    P --> B[addReecd1 host admission]
    B --> S[Core createReecd1 selector]
    S --> O[Retained controller or family electrical row]
    O --> H[REGCA / REGCB / REGCC host]
    O --> U[Plant / auxiliary / wind / weak-grid / inertia owners]
```

Set `ipss.dynmodel.family=REECD1` to select the row. The original native
6-ICON/77-CON/7-state/20-VAR wrapper and accepted flat/typed cardinalities,
parameter order, flags and defaults remain unchanged. Missing or unsupported
hosts and occupied REGCC ports reject before family allocation. REGCA/REGCB
replacement behavior remains unchanged. Core stays vendor-neutral.

Thirty-two focused Plugin methods pass with no skips: twelve original and
twelve selected schema/control methods, three original and three selected
native Paux methods, plus two integration methods. Existing equation/reference
assertions, fixtures, channel ceilings, event sides, step-halving and inactive
storage exclusions are unchanged. Selected reference contexts assert actual
family ownership. Independent acceptance remains scoped to active Paux channels.

Eight paired plant or weak-grid/inertia fault/trip networks compare 6,408
receiving/endpoints across both runtimes, including an active physical remote
speed change, external Paux and frozen tripped state. All electrical, upstream,
converter and complex-voltage observations match by raw bits. Three actual host
roles, direct callbacks and admission/replacement rules pass separately; complete
REGCB/REGCC network qualification is still open. Core passes eighteen distinct
focused kernel/facade/history/owner/factory methods.

The first focused compile rejected an undefined local selector name; only that
construction reference changed, and the failed attempt is retained. No full
reactor repeated or acceptance threshold changed. Paired Core library SHA-256:
`52c438506038b8b3091f5e231c92aa343858aee65de6b7e7adb870e34872b81e`.
Core ignored `java-first-reecd1-plugin-*` receipts bind source, XML and runtime.

Inventory is 156/173. New-engine/restart/staggered bindings, expanded independent
and converter/network acceptance, allocation/performance and release/
CML-retirement/SIMD gates remain open. Plugin-only controllers stay deferred.
