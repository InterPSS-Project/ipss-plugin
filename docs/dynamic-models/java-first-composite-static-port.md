# Selected composite static ports: import and physical-engine checks

Both validated composite import scopes pass their existing captured selector to
Core's `setStaticPortSelector`. `COMPOSITE_STATIC_PORT` and the normal `ALL`
fallback select the shared solve-scoped static port where the legacy composite
requires one. Zone and mixed-motor composites retain their unrelated leaf
factories. Default behavior stays retained. Removing the two added parser calls
reproduces the preceding parser exactly; schemas, parameter order, units and
physical solver algorithms are unchanged.

## Adapter and modeling flow

```mermaid
flowchart LR
    E[Validated explicit load scope] --> S[Captured import-time selector]
    Z[Validated zone scope] --> S
    S --> C[Core static-port choice]
    C --> F[Legacy whole-static factory]
    F --> P[Shared polynomial row]
    F --> H[Shared preparation/current/stamp history]
    H --> N[Existing physical network callbacks]
    N --> R[Existing physical simulation solvers]
```

`getStaticPortImplementation` reports the captured choice, not successful model
or network qualification. A later property change cannot alter the choice;
receiving freezes it even if the network subsequently rejects initialization.
The exact selected port class and its shared history row must actually exist
on the whole-static legacy path. An early schema/record rejection creates no
root or family. A later tap receiving rejection can leave an already-received
static port and its row: this partial publication matches the retained path
and is not converted into a global rollback.

All numerical equations, history layout, units, physical publication/failure
order, cache identities and checkpoint limitations remain private Core material,
documented in `docs/dynamic-models/java-first-composite-static-preparation.md`.
This adapter contains no duplicate numerical implementation.

## Focused physical qualification

Twenty-six Plugin cases pass with zero skips: eighteen new static-port import/
physical cases, two affected selector/schema cases and six existing composite
import/default consumers. The coupled set has 64 complete retained/selected
network pairs and 6,400 paired endpoints:

- 32 pairs cover four physical solvers and four special-port topologies, each
  with flat and faulted traces;
- 16 pairs cover faults, partial capacity reduction and full removal;
- 16 pairs compose ALL selection with selected receiving, electronic leaves,
  tap and capacity histories through the same physical events.

The four profiles are collapsed, distributed with active tap, omitted transformer
and omitted feeder. They reuse the existing synthetic constants and fixtures.
Every endpoint compares physical bus/branch/leaf and machine values, named and
integration histories, capacity, matrix dirty status and every matrix entry.
The selected port's row must be present and its preparation/distributed scopes
must have exited after each completed step. Faulted cases require a real voltage
dip; full removal retains the parent bus and stops owned equipment/tap history.
ALL checks require actual selected child implementations.

Six further parameter cases run the existing rollback/rebuild/receiving checks
on both retained and selected paths: two solvers crossed with three represented
distribution topologies. They require a deep trial to change the numerical
stamp, exact accepted-history preservation on failure, matching matrix/current
stamp deltas, restored stamp/matrix after failure, retained preparation on
acceptance, clean matrix rebuild and repeated leaf initialization without
registration duplication. These cases are included in the eighteen new cases.

Three separately compiled controls fail assertions when either import scope
omits selection or when the captured-choice accessor resamples the live
property. Core's independent physical controls separately prove selected numeric
execution and failure-prefix behavior. Only affected tests run; no full reactor
or broad Plugin suite repeats.

## Existing independent collapsed-static reference

The immutable existing archive is located in another registered checkout and
matches its recorded SHA-256 identity. The selected path passes all 56 existing
collapsed-static trajectory cases: 28 profiles under both existing methods,
80,184 compared nonnegative frames, and the original eleven electrical,
machine and static-history channel checks. Source timestamps, event-side
samples, initial checks and every original tolerance remain unchanged. No new
reference is generated and no threshold or input coefficient is adjusted.

The private runner changes only the existing reference archive location in a
classpath settings copy. Two observer assertions in the recording utility
require the captured choice and actual selected port class; stripping those
assertions reproduces the original recording source exactly. Numerical classes
remain on the qualified actual Maven artifacts. The original archive and frozen
runtime JAR bytes remain unchanged before/after the checks. Complete actual
recordings/comparisons remain in the existing private artifact channel.

This proves the existing collapsed-static reference gate. The archive's
represented-distribution profiles are outside this existing comparison method;
their independent acceptance remains open. Retained/selected coupling and the
rollback/rebuild checks above cover represented distribution without claiming
new independent-reference qualification.

## Reproduction and remaining work

Paired Core commit: `03589c818`; both artifacts use `1.6.2-SNAPSHOT`. Installation
reuses the passed focused Core tests. Seven installed Core root/port/circuit
class files match actual Maven output and accepted runs bind source, fixture
and runtime identities. Private Core receipts use prefixes
`java-first-family-composite-static-port-artifacts-`,
`java-first-composite-static-port-plugin-` and
`java-first-composite-static-port-independent-`.

Static-port importer routing and retained physical-engine component coupling
are closed. Inventory remains 144/173. Parent composite/base completion, the
other 29 models, represented-distribution independent references, common-engine/
system, performance, serialization/release, CML retirement and SIMD gates remain
open. Plugin-only controllers remain deferred. No default switch or end-to-end
performance claim follows from these functional checks.
