# Paired private delay-row rollback qualification

Core's `FamilyRowCheckpoint` now captures time-pruned transport histories and
fixed accepted-sample rings, independently of public family checkpoints. The
Core block/transaction map is `docs/dynamic-models/java-first-delay-row-rollback.md`.
It documents actuator/shaft latches, corrector-only sample acceptance, physical
observation clocks, immutable sample ownership and ring cursor/slot capture.
This shared prerequisite does not add a delayed governor to the engine catalog.
Version-one detached row payloads remain delay-free and reject delayed export.

Seven selected Plugin cases pass on exact installed Core 1.6.2 artifacts:
the four generic engine cases, two BBSEX1 engine cases and the registered
motor predictor/corrector network-failure rollback/retry method. Only that
affected motor method was selected, rather than its whole integration class.
Core qualification covers 90 affected functional tests and one allocation
case, including mixed-policy pending corrector replay, public/private save
interleaving, neighboring rows/store growth, unchanged value-state rejection
and a represented six-state DEGOV1D component's transport/latch history.

Prepared mixed-delay and delay-free frames report [0,0,0] allocated bytes in
three fixed 20,000-cycle batches with escape analysis disabled. A zero scalar
harness and positive escaping full-history-copy control pass. This excludes
stepping/pushes, receiving, exports and initial/growing storage. The first
shorter warm-up shape retained a 64-byte transient; no-TLAB JFR places the
allocations in the harness run loop at its OSR compilation boundary. Warm-up
now uses the same fixed 20,000-cycle shape, with no production or threshold
change. Both failed runs/diagnostics remain retained. Only the allocation test
reran; source/runtime and byte-identical production classes bind the 90 reused
functional cases, and installed JAR classes match both Core exports.

Local receipts under Core's `.verification-build` are `java-first-delay-row-v1`,
`java-first-delay-row-v2`, `java-first-delay-row-v3`, the two
`java-first-delay-row-allocation-diagnostic-v1/v2` directories,
`java-first-delay-row-artifacts-v1` and `java-first-delay-row-plugin-v1`.
No broad catalog/reactor or elapsed-performance benchmark reran. Delayed-owner
engine bindings/reference gates, wider systems/actions, cost ledger and
release/CML-retirement remain open; pending PSS2A work is excluded.
