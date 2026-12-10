# SVSMO3T2 selected physical owner

Core `docs/dynamic-models/java-first-svsmo3t2.md` maps the numerical blocks,
coordinates, explicit current bases, all 158 history/observation cells and
physical publication/rollback boundaries. Numerical implementation stays in Core.

## Canonical importer selection and coupled consumer qualification

`SvcModels.createSvsmo3t2` now selects `FamilySvsmo3t2` when
`ipss.dynmodel.family=SVSMO3T2`. Default construction retains the original
model. The named FACTS record, its 20 ICON/44 CON allocation and existing
canonical decoding remain unchanged. Plugin still resolves the unique named
static owner and remote bus, rejects inactive/missing/ambiguous owners and
rejects duplicate controllers before factory construction. Core validates
selected factory inputs before allocating a row; accepted devices share only
their own network's canonical family.

```mermaid
flowchart LR
    RECORD[Original named FACTS record] --> DECODE[Original typed decode]
    DECODE --> LOOKUP[Unique active owner and remote lookup]
    LOOKUP --> SELECT[Canonical SVSMO3T2 factory]
    SELECT --> ROW[Six coordinates and 158 history cells]
    ROW --> ORD[Ordinary local and sampled paths]
    ROW --> STAG[Shared staggered local state access]
    ORD --> TRIAL[Physical publication and rollback]
    STAG --> TRIAL
    TRIAL --> ACCEPT[Accepted protection and clock]
    ACCEPT --> MSS[Prepared physical MSS and peer event hooks]
    MSS --> NETWORK[Individual shunt stamps and network solution]
```

Thirty-four affected Core methods pass with zero failures/errors/skips: the
33 equation, owner and analytic methods above plus factory input validation,
network registry sharing/isolation and default construction. The focused-tested
Core library was installed for consumer verification without rerunning a full
reactor. Its SHA-256 is
`26ab6c8c9ebc3f853feb91c507e5dcfeed8f36ce9bc355944ec4987f2a235c5a`.

Plugin qualification has **155 invocations: 149 pass, zero failures/errors and
six paired pre-existing optional skips**. The original and selected versions
of 17 affected classes account for 152 invocations, preserving three optional
inner-band skips on each side. The missing optional archive is not treated as
qualified independent evidence. The remaining three new integration methods
all pass. The retained gate covers parser/ownership, source preparation,
analytic and recorded-input replay, complete deadband pulse comparisons,
coupled limiter diagnostics, production local refinement, both outer runtimes,
physical publication/discard, MSS kernels/replay, trip ordering and prepared
ownership metadata. Existing partial runtime qualification remains unchanged.

Retained test changes only assert actual selected ownership, route explicit
test construction through the same factory, and write the selected row's
accepted clock for the existing binary32 endpoint-clock diagnostic. The clock
observer checks its semantic field name; baseline models retain their private
field write. The source-resolution helper retains its existing one-local-step
setting and now asserts the owner type. Source normalization verifies that
every original test assertion, reference row, event duplicate, tolerance and
diagnostic distinction is unchanged. Source-only tests remain source-only;
their selected counterparts do not imply additional runtime qualification.

Sixteen new paired imported networks cover ordinary/staggered runtimes,
one/default-ten local steps, .5 ms/quarter-cycle outer intervals, faults and
optional individual MSS banks. All 5,424 receiving, reference/auxiliary-event
and accepted endpoints match exactly. The comparison includes every scalar,
flag, active/backup numerical bank, raw current/backup monitor buffer, current,
MVAr, reference, named/output map, bus voltage and Y diagonal. Physical MSS
susceptance/discharge/active arrays, clock, pickup/breaker state, attempts and
completions also match. At least one real bank switch is required. Both local
resolutions separately replay a family checkpoint with pending correction and
event history after receiving/configuration mutation, then continue exactly.
Builder checks retain missing/inactive/null-data/duplicate behavior without
extra row allocation.

The first paired test attempt serialized the named FACTS identity without its
required quotes, so its MSS fixture was rejected by the unchanged parser. The
rejected source/XML remain retained. Only fixture serialization was corrected;
the three new methods were rerun without repeating the already-passed 152
consumer invocations. The final three-method gate passes; no numerical or
reference criterion changed.

Ignored receipts are `java-first-svsmo3t2-selection-v1`,
`java-first-svsmo3t2-selection-artifacts-v1`,
`java-first-svsmo3t2-plugin-v1` and
`java-first-svsmo3t2-integration-v1/v2`. Exact sources, runtime JARs, method
identities, paired optional skips and installed class bytes are audited before
commit. Inventory is **167/173**, six remaining. Prior prerequisite counts
describe their historical checkpoints.

Exact compatibility does not replace independent native source/diagram or
unqualified limiter/step/long-duration acceptance. The original partial status,
optional evidence gaps and declared diagnostic boundaries remain. Whole-graph
restart must include MSS, network and solver histories outside the regulator
row. Full engine binding, reclamation, allocation/performance and
release/CML-retirement/SIMD gates remain open. Plugin-only controllers stay
deferred and the complete goal remains active.
