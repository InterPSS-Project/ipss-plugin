# LD1PAC selected import and physical-runtime integration

This adapter checkpoint selects the Core LD1PAC family implementation without
moving record decoding into Core. Core's modeling and block-to-code document
is `docs/dynamic-models/java-first-ld1pac.md` in the private Core repository.
Equations, coefficients and equation-bearing evidence remain there.

## Import flow and code map

```mermaid
flowchart LR
    A[ACMTBLU1 record] --> B[Existing validation and host allocation]
    B --> C[Ld1pacModels.createAcmtblu1]
    C --> D[Default retained or selected family physical model]
    D --> E[Existing 35 constant assignments and common policies]
    E --> F[Receiving: register shared row with terminal -1]
    F --> G[Existing physical solver callbacks]
```

`PSSEDStabDirectParser.procAcmtblu1` retains record width, finite-value, host,
allocation and duplicate handling. It chooses through Core's factory only
after validation. Canonical `LD1PAC` selects compressors across source scopes;
`ACMTBLU1` selects this record scope alone. The default remains retained.

The common `CompressorLoad` policy boundary maps to legacy-composite
characteristic, binary32 terminal-phase frequency, accepted-endpoint electrical
input and binary32 accepted timers. All constant assignments are unchanged.
The Core composite paths also honor canonical selection, independently of
their three-phase motor selection. Plugin-only composite controllers are
still deferred.

`PsseStaggeredEulerSolver` adds the exact selected class to its existing
admission whitelist. No solver arithmetic, event ordering or tolerance changes.
Core receiving registers selected rows only on success. Terminal index -1 is
explicitly unconnected; an owning batch engine must bind its vector index
before preparing inputs. Physical callbacks do not guess that index.

## Focused verification

`JavaFirstLd1pacPortIntegrationTest` has seven cases: exact imported constants,
policies and allocation; five malformed variants with no partial model/row;
four parameterized solver cases, each flat and faulted with load changes; and
Core zone/legacy composite coupling. Each trace advances 100 steps, comparing
complete physical network/device values, state/history/monitor maps and
currents exactly. Time progression and a fault-window voltage dip are explicit
witnesses. Frequency-event notification preserves the existing capability of
each solver, including its absence in the minimal Core solver.

Four strengthened cases pass in the final focused run. Three unchanged cases
and fourteen existing `Acmtblu1SharedSmibTest` record/schema consumers reuse
the earlier passing run, with source-hash inversion proving the test-only
changes. Four compiled parser mutations fail assertions when selection,
frequency precision, timer precision or characteristic is wrong. The initial
mutation runner's fixture-path failure is retained as unqualified; a later
runner reaches the intended assertions. A rejected event witness initially
assumed a callback capability in the minimal Core solver and was corrected
without changing the numerical comparison.

Private Core `.verification-build/java-first-ld1pac-plugin-v1/v2/v3` and
`java-first-ld1pac-plugin-counterfactual-v1/v2` receipts bind source and actual
Core JAR hashes. Existing fixture data is not copied into this document.
No broad Plugin suite or full Core reactor was rerun for this adapter slice.
Core inventory is now144/173; independent reference, engine/network,
performance, release/serialization, CML retirement and SIMD gates remain open.
