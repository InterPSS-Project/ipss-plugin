# Imported AC7B / ESAC7B engine qualification

`JavaFirstAc7bEngineIntegrationTest` receives the original AC7B constants
under strict import. ESAC7B receives a separately labeled temporary reorder
of those constants into its existing 28-field schema. It is not an independent
ESAC7B simulator fixture. Original RAW/DYR bytes and primary 27-field schema
remain unchanged; the production factory stays on the retained runtime.

Flat runs leave native state uninitialized. Both original/reordered faults
and the typed full-bypass/speed profile compare both retained solvers at the
same 5 ms endpoints. Bounds remain angle .01 rad, speed 1e-4 pu, voltage
1e-3 pu and actual published EFD .03 pu, with nonzero response required.
Typed data edits occur after strict import and remain explicitly labeled.

The imported known IEEE provider is exercised at a nonuniform machine rated
voltage. Normalized sensing must differ from physical supply voltage; all
five current views, authoritative speed and reverse EFD are checked. Unknown
providers reject before callback and nonzero compensation remains unsupported.

Eight affected Plugin cases pass: four new engine, two existing import, one
native independent SMIB reference and one schema/cardinality check. Core
qualifies 110 distinct standard cases plus two component allocation cases.
Eleven final engine cases run fresh; thirteen generic and 86 receiving/native/
equation/retained-port results, plus the two allocation results, reuse exact
unchanged source/class/runtime identities. The initial flat-test API misuse
is retained; no numerical source or threshold changed for its correction.
Packaging/install skips Core tests and preserves every qualified class byte.
Both repositories remain aligned on 1.6.2. No full catalog, allocation suite
or timing campaign repeats.

Core private pages map the complete six-state diagram, coordinates, receiving,
dialect-specific limits, physical bases and separate evaluation/forcing/
projection/publication inputs. Native directional and reordered tracking
rules remain separate. Checked algebraic admission retains the original
candidate and raw-memory feedback rather than inventing another field graph.
Seven diagram channels per owner do not invent native semantic state names
or extend automatic event-side recording scope.

Evidence covers 76 added row choices, 64 selected mixed faults, sparse/dense
agreement, original-data refinement, active integral limits, physical maps/
source freezing, pure recording, invalid candidates/correctors and public
replay. A separate independent component reference spans 64 dialect/inner-gain/
bypass combinations. Component and native references are not independent
engine/network or external-simulator qualification. Network checks start at
nominal load-flow speed. Caller parameter edits require repair before restore.

Receipts java-first-ac7b-engine-receiving-v1/v4,
java-first-ac7b-engine-receiving-allocation-v2, java-first-ac7b-engine-v1/v2,
java-first-ac7b-engine-artifacts-v1 and java-first-ac7b-engine-plugin-v1 bind
sources, classes, XML classpaths, runtime JARs and artifacts. Pending AC3C/PSS2A
work stays excluded and preserved. Wider provider/compensation/PSS compositions,
non-nominal system and external references, recording costs, whole-run
performance, release and CML retirement remain open.
