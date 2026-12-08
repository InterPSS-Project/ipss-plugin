# Composite algebraic leaf selection checkpoint

Core and Plugin use 1.6.2-SNAPSHOT. Both existing composite import dialects now
pass the normal dynamic-model selector to Core before subtree initialization.

| Key | Plain leaves selected |
|---|---|
| `CMLDZNU2_ALGEBRAIC` | Ordinary static and electronic leaves |
| `LEGACY_STATIC` | Legacy-PF plain static leaf |
| `COMPOSITE_ALGEBRAIC` | Both groups |
| `ALL` | Both groups through the existing selector fallback |

Defaults retain the existing implementation. Composite roots, motors and
specialized low-voltage/distribution/tap ports keep their identities and
transactions. Selection is captured at import, freezes before initialization
and cannot replace an already constructed subtree. Rows share one Core family
per network. DYR schema, load scope/priority, validation and reporting stay on
their existing paths. Private equations and block/column maps remain in Core's
`docs/dynamic-models/java-first-composite-algebraic-loads.md`.

Seven focused import methods qualify 30 complete paired parent networks across
three runtimes: mixed motor flat/fault behavior, prepared electronic ports,
collapsed/partly collapsed topology, tap movement and accepted timing, capacity
scaling and full trip. Each pair compares initialization plus 100 endpoints,
including bus/branch/machine channels and child recording/history/caches.
Malformed inputs retain rejection status without allocating family rows.

The tap fixture explicitly seeds its parent power cache before composite
preparation. The retained tap reads that cache before the ordinary bus-cache
initialization pass. A separate test preserves the identical unprepared
initialization rejection; no production initialization fix is claimed here.

Final scoped Maven result: 15 passed, zero failures/errors, 20 existing optional
private-reference cases skipped across 35 selected cases. All seven new methods
and six existing zone-model cases pass without skips. Missing independent
reference captures remain unrun gates. No full suite or benchmark was repeated.

Core inventory advances to 143/173 for the two plain leaf classes only. Composite
roots and remaining Core models, independent engine/system/performance and
release gates remain open. Plugin-only controllers remain deferred.
