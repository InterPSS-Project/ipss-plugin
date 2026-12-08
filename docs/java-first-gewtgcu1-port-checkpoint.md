# GEWTGCU1 imported converter checkpoint

## Scope and route

Core commit `3f4b2fec7` supplies the qualified physical converter, common
`Gewtgcu1Converter` attachment interface and canonical factory on
**1.6.2-SNAPSHOT**. The adapter selects that existing Core implementation; model
equations, block/state/parameter/unit/epoch maps remain in the private Core
document `docs/dynamic-models/java-first-gewtgcu1.md`.

`DStabNetworkBuilder.addGewtgcu1Source` selects the canonical converter through
the standard selector. `addGewtgcu1` retains its complete typed native body.
The corresponding electrical, shaft, aerodynamic, wind, pitch and Type-3/Type-4
auxiliary source entries attach to either converter through the Core boundary.
Native/default entries fall back to the original typed builder when its native
host is present. A selected converter can retain any mixture of native and
selected children; attachment does not initialize a model.

| Imported record | Adapter operation | Core ownership port |
| --- | --- | --- |
| GEWTGCU1 | addGewtgcu1Source | Converter factory / generator attachment |
| GEWTECU1 | addGewtecu1Source | Electrical source and command host |
| GEWT2MU1 | addGewt2mu1Source | Shaft model |
| GEWTARU1 | addGewtaru1Source | Aerodynamic source |
| GEWTGDU1 | addGewtgdu1Source | Wind source |
| GEWTPTU1 | addGewtptu1Source | Pitch control |
| REAX3BU1 / REAX4BU1 | Corresponding auxiliary source entry | Auxiliary source with retained alias metadata |

Late PLNTBU1 attachment recognizes the common converter and uses the existing
auxiliary plant-source port. Non-GE auxiliary-host routing stays on its original
typed path. There is no new production dependency, solver policy or model
equation in Plugin. The private Core physical block diagram documents the
receiving, child-callback, mechanical feedback and prepared-clock ordering.

## Preserved input and compatibility contract

The GEWTGCU1 wrapper remains `101 1 2 18 3 3`: two ICONs, eighteen CONs and
thirty tokens including record/allocator fields. The catalogue parameter count
remains 26. All twenty typed data components and the three-coordinate converter
contract are unchanged. Strict cardinality, allocator, selector, rating,
reactance, time and curve validation precede replacement or persistent-row
creation. The data/catalogue and supplied fixtures are unchanged.

The parser differs only in seven builder call targets; every decoding function,
validation condition and parameter position source-inverts exactly. The whole
builder also inverts to its prior source after removing additive source entries,
restoring the former electrical source wrapper and narrowing the one late-plant
target back to its prior native type. All original typed builder methods retain
their complete bodies. Existing typed APIs continue constructing native models
even when explicit importer selection is enabled.

One existing electrical-selector test now observes GEWTGCU1/ALL through the
common converter, because those choices can legitimately select the converter.
Its other checks and all other existing test bodies are unchanged.

## Focused imported acceptance

All **39 distinct selected methods** qualify:

- Fifteen new converter-import methods.
- Five existing native converter methods and five existing shared-group methods.
- Thirteen existing electrical model methods and the directly affected
  electrical-selector method.

The new tests compare **234 complete native/family network pairs**, each at
receiving and 24 exact step endpoints. They cover both converter modes, all
three existing runtimes, flat/fault behavior, zero/EPS sensors, partial stacks,
and all **64 actually imported child-selection masks** in each runtime. Mixed
graphs receive nonzero auxiliary signal/reference changes. Four additional
plant-linked cases within that total cover before/after attachment, both
auxiliary aliases and selected plant ownership, including complete plant
state/derivative/output comparisons during execution. Six ALL-selector fault
cases also qualify the complete imported graph across all three runtimes
and both converter modes. The companion infinite-bus machine follows its
retained typed builder path; this is not a selected-machine claim.

Two separate just-above-EPS converter pairs compare 200 prescribed-input
stages each at `1e-15 s`; these local tests make no tiny-step full-network claim.
Twelve typed profiles retain every component/column, and fifteen malformed
converter records reject without replacing the owner or adding a row.
Default/near-name/ALL selection, missing/wrong targets, per-network storage,
native/selected reimport, noncopy of old children, pure repeated shared queries,
prepared replacement, wind clocks and receiving/history reset qualify too.

Network samples include raw converter state, commands, pending starts/first
slopes, physical/source/cache observations, all named states, auxiliary and wind
observations, and every bus voltage/frequency. Plant cases additionally compare
plant named states, derivative snapshots and published commands. Partial stacks
retain the native zero-wind receiving and uninitialized-wind preparation
rejections; those are rejection gates rather than successful event trajectories.

The original 39-method run passed. The plant-link method was strengthened
from initialization to complete execution with plant observations, and the ALL
selector method gained six complete network comparisons. Only those methods
reran. The other 37 results remain source-bound and unchanged. No broad
Core/Plugin suite or acceptance threshold was changed or repeated.

## Runtime binding and receipts

Core was installed with tests skipped, reusing qualified numerical evidence.
All accepted Plugin runs verify exact 1.6.2 runtime dependency bytes:

- Core library SHA-256:
  `f4c17a21891bb0ba54311266d8e5a870d3f4ac0faede38ae8f2dd864b9a58060`
- Core test artifact SHA-256:
  `e175d7640d0cfab218ed3654307e78f994e7db42457363001a6fcc80ae0fa9cb`

Local source/runtime/report receipts are retained in the Core workspace under
`.verification-build/java-first-gewtgcu1-selection-artifacts-v1`,
`java-first-gewtgcu1-plugin-edit-v1` and `java-first-gewtgcu1-plugin-v1/v2/v3`.
Functional work used the verified modeling CPU partition and bounded owned
processes; it makes no comparative performance claim.

This is retained-implementation migration acceptance. Independent reference,
new-engine/full-event qualification, performance/release, CML-retirement and
SIMD gates remain separate. Plugin-only controllers remain deferred.
