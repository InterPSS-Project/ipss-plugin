# ST1C Core engine/import qualification

This pairs with Core commit c31236d7cc4314c5726d47f9c60ebd6f2ab1dd24 on the dynamic-equation migration
branch. It adds no Plugin-only controller. The existing parser still imports
the exact ST1C record (three selectors and eighteen constants) into the native
Core model and requests the native algebraic sampling policy. The explicit
physical-engine constructor receives that cold source into Core-owned rows.
Native factory/parser selection is unchanged.

```mermaid
flowchart LR
  DYR[Original ST1C DYR] --> IMPORT[Strict Plugin import]
  IMPORT --> COLD[Cold native Core data and sampling request]
  COLD --> ENGINE[Core ST1C receiving and checkpointed sample owner]
  GEN[GENROU VT and LADIFD] --> ENGINE
  ENGINE --> EFD[Physical EFD]
  EFD --> GEN
```

The paired Core documents `docs/dynamic-models/java-first-st1c.md` and
`java-first-engine-st1c.md` map the block diagram, raw coordinates, named views,
physical bases, feedback certificate and network rows. Separate receiving,
independent-reference and sample-owner documents define the component gates.

## Import and engine checks

[JavaFirstSt1cEngineIntegrationTest](../ipss.test.plugin.core/src/test/java/org/interpss/core/dstab/JavaFirstSt1cEngineIntegrationTest.java)
adds four passing cases:

- Original strict record, flat receiving and no native initialization.
- Original fault trace against both retained solvers.
- Three explicit typed variants: sensor/feedback bypass, fully bypassed sampled
  regulator, and equal-time lead-lag sampled regulator. The original DYR is not
  rewritten, and the parser request is preserved in each case.
- Original and sampled nonunit voltage bases, distinguishing normalized supply
  from physical bus magnitude and checking both exciter-current input maps.

The interval is the original ST1C conformance study's 0.5 ms, with the same
angle 0.01 rad, speed 1e-4, voltage 1e-3 and published EFD 0.03 engine envelopes.
No interval or tolerance is selected from a failing comparison. Input slots
EC/EC_RATE/physical VT receive normalized GENROU VT within the admitted zero-
IEEEVC profile. IFD/IFD_CAP receive exciter-base LADIFD with no extra base or
speed conversion. The existing engine rejection of nonzero compensation and
unprepared voltage callbacks remains explicit.

Fourteen additional selected ST1C schema, native sampling, compensated-ceiling
and independent-reference cases pass (18 total). The independent native SMIB
reference remains a separate claim from the engine comparison. The long
multi-profile retained-port catalog and unrelated Plugin/Core catalogs are not
rerun. Core already qualifies 45 mixed flat choices, 80 fixed fault profiles,
both exact retained ports, replay/rollback, limits, row isolation and typed
recording. Its unchanged component/reference/allocation evidence is reused.

## Artifact identity and limits

Both repositories use 1.6.2-SNAPSHOT. The exact qualified Core export is installed
with tests skipped; installed JAR entries match tested class files, and the
Plugin classpath has one Core owner. Library SHA-256: 795063a8ff5b9b7db48259719ce4eeffa744c1bebe8af82acde6264e502be4fe.
Test-library SHA-256: 789386b326f9b5e562537aa50ea73fc1ee8c36d59fb888ff6c7710038eb1b6e7. Source, original RAW/DYR, runtime dependencies
and selected test identities are retained in the local qualification receipt.
Documentation-only commit saving does not trigger another build or test run.

No native numerical equation, simulator fixture, parser schema, published
threshold or production Plugin dependency is changed. All 24 Core recording
channels per exciter preserve their native/diagram origins; sampled EFD and
live diagnostics retain their distinct epochs. Wider compensation/stabilizer
support, whole-run performance and overall migration release/CML-retirement
gates remain open. No performance win or full-plan completion is claimed.
