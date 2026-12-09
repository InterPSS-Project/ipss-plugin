# Selected composite tap history: import and physical solver qualification

CMLDBLU1 and CMLDZNU2 direct import now pass the same import-time selector to
Core's existing algebraic-leaf selector and its independent tap-history
selector. Only `COMPOSITE_TAP` (or the normal `ALL` fallback) chooses tap history
on shared storage. Defaults retain the existing timer. Roots, physical tap-port
identity, record schemas, constants, allocations and device attachments stay
unchanged. Plugin-only controllers remain deferred.

## Adapter-to-model map

```mermaid
flowchart LR
    B[CMLDBLU1 validated explicit load allocation] --> S[One import-time selector snapshot]
    Z[CMLDZNU2 validated zone targets] --> S
    S --> A[Existing algebraic-leaf selection]
    S --> T[Core setTapControlSelector]
    T --> R[Existing physical receiving and tap port]
    R --> F[One shared history row after successful tap receiving]
    F --> P[Existing physical solvers and transformer lifecycle]
```

`PSSEDStabDirectParser.procCmldblu1` and `procCmldznu2` are the only changed
production sites. Both now call `setTapControlSelector` beside the existing
leaf selector, using the same selector object. Reversing these two declaration/
call bridges reproduces the prior parser exactly. No solver changes are needed:
the existing supported physical tap-port class remains the same.

Numeric blocks, memory layout and equations are documented in private Core's
`docs/dynamic-models/java-first-composite-tap.md`. They are not duplicated here.
The selector is frozen when Core receiving starts, including rejected attempts.
Changing the process property after import cannot change the imported choice.

## Behavioral qualification

The 19 new `JavaFirstCompositeTapPortIntegrationTest` cases cover import scope,
selector snapshots, malformed records, partial initialization, and eight
parameterized cases each for ordinary/faulted operation and capacity actions.
Eight existing directly affected schema/scope/default consumers also pass.

The comparison comprises 24 complete retained/selected network pairs, each
with initialization and 100 paired endpoints (2,400 paired endpoints):

- two dialects, four physical solvers, flat and faulted profiles: 16 pairs;
- two dialects and four physical solvers with a fault, 25% capacity reduction
  and full removal: eight pairs.

Every pair compares time; bus voltage, frequency, activity, load and shunt;
branch activity, impedance and taps; leaf power, normalization, load change,
recording, named states and integration histories; machine angle, speed,
power, field and current; root capacity/target identity; and every sparse
matrix entry. Comparisons are exact. Explicit witnesses require advancing
time, tap movement during faulted runs, and a real fault-window voltage dip.
The declared clock-total check retains its existing roundoff tolerance.
Full removal freezes tap history and disables the owned distribution/leaves
while keeping the parent bus energized. Flat runs need not move the tap.

Unprepared network initialization is explicitly distinguished from a failed
individual tap-receiving call. Both retained and selected networks reject the
unprepared profile. Existing network initialization continues into later leaf
receiving after root failure; the later tap call succeeds and registers a row,
while the overall initialized flag remains false. Partial root/tap histories
remain equal. No network-wide rollback or missing-cache repair is claimed.
Core separately proves that an individual failed tap-receiving call registers
nothing. Malformed import records create neither a root nor any family row.

Three separately compiled fault controls fail assertions when either direct
import omits the tap choice or when Core reads the live property instead of
using the captured selector. No numerical setting, source fixture or acceptance
threshold is changed to obtain a match.

## Evidence and limits

Matching Core: `5cc52de0b`, artifact `1.6.2-SNAPSHOT`. The local installation
skips test execution; Plugin tests bind the focused-tested Core JAR and verify
its class bytes against actual Maven output. All runtime JAR hashes stay fixed
through accepted runs. No full Core reactor or broad Plugin suite is repeated.

Private receipts under Core `.verification-build/` include
`java-first-composite-tap-artifacts-v1`, `java-first-composite-tap-plugin-v1/v2/v3`,
`java-first-composite-tap-plugin-capacity-v1`,
`java-first-composite-tap-plugin-diagnosis`,
`java-first-composite-tap-plugin-counterfactual-v1` and
`java-first-composite-tap-plugin-checkpoint.json`. Ten unchanged new cases reuse
v2; one corrected partial-initialization witness qualifies in v3; eight added
capacity cases qualify separately; eight existing consumers reuse v1.
Source inversion proves those unchanged test bodies and all shared helpers,
fixtures and production sources retain their qualified identities.

The earlier failures are retained: a flat-run movement assumption, an
incorrect no-row assumption after a rejected whole-network initialization,
and an incorrect intermediate guess about dialect prerequisites. Diagnosis
shows identical rejection in both dialects and later successful tap receiving.
The trajectory and matrix comparisons were not weakened. These rejected test
witnesses are not numerical model failures or accepted evidence.

This closes selected tap importer/retained physical-solver coupling. Core
inventory remains144/173: it does not credit the still incomplete composite
roots, distribution receiving or capacity implementation. Common-engine system
qualification, independent reference, performance, serialization/release,
CML retirement and SIMD remain separate gates.
