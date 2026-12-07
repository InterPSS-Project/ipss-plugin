# PSS4C serialized dialect and Core family qualification

`DStabNetworkBuilder.addPss4c` keeps its 94-numeric-value typed Core record,
native return type, default construction and attachment behavior. Caller-array
edits do not change the immutable record. This migration adds explicit private
Core family selection in consumer tests; it changes no parser or schema.

## Typed data versus serialized extension

The two 94-slot boundaries represent different data:

| Boundary | Retained interpretation |
| --- | --- |
| Typed model array | 75 shared PSS4B-compatible numeric values followed by 19 very-low-band values |
| Serialized extension | CLI, object reference, DLI, object reference, then typed values 2–91 |
| Typed very-low bounds | Values 92–93 are caller-supplied and retained |
| Serialized very-low bounds | Omitted by the existing dialect; reader supplies +0.01 and -0.01 |
| Wrong serialized count | Catalog rejection in strict and lenient import, retaining the attached controller |

The serialized object references are not additional model coefficients or a
new remote-observation capability. PSS4C remains the existing vendor extension;
it is not relabeled as a different native schema. Typed-array lengths 93/95,
missing machines and serialized cardinality rejection preserve attachment.
The new strict-import test distinguishes ignored object-reference slots and
defaulted bounds from all 94 typed values before/after explicit selection.

## Explicit Core selection and model mapping

`Pss4cModels.install` uses family key `PSS4C`. Paired consumers retain the
complete record object, identifier, name, category, status, public output and
reference metadata when replacing a native instance before receiving. PSS4C
has its own concrete typed controller, while its physical observation/history
owner is shared with PSS4B. The inherited generic row does not substitute a
PSS4B record or transformed-coordinate API for PSS4C.

All model equations, receiving and numerical advancement remain in private
Core. Core `docs/dynamic-models/java-first-pss4c.md` records the inspected
published diagram, 94-slot layout, all 38 coordinates and history/cache slots,
high-frequency rewrite, units and detached-engine/late-band receiving order.
Plugin contains no copied filter or integration law.

The canonical validator mapping identifies the selected family as
`Ieee2016PSS4CStabilizer`, retains an explicit uncovered count and does not
receive the graph or change raw data. The PSS4B canonical-identity and metadata
consumer tests remain selected after extraction of the shared Core owner.
This adds no parameter correction or validator-coverage claim.

## Verification scope

The paired gate passes **16 cases, zero failures/errors/skips**: eleven new
consumer methods, two existing PSS4C
builder/import checks, one existing independent-reference trajectory check
and two PSS4B consumer regressions. Receipt `java-first-pss4c-plugin-v1` binds
Plugin source/fixture/runtime identities and the installed exact tested Core
1.6.2-SNAPSHOT artifacts:

- Library SHA-256 `c14118899f2f0dd8387ce9250421a164b60f31795dd9cb5c6a722192e3598ebf`.
- Test artifact SHA-256 `9d0082b747ed9f523492c3a4b6ef26d53e75309acc25485d12028e4996a4ac36`.

Consumer comparisons cover both ordinary solvers, flat/fault trajectories,
active/bypass/reduced/signed graphs, unit-coefficient high-frequency rewrite,
very-low receiving corrections, reactivation and public output writes. They
compare all 38 named memories and first slopes, four cached band outputs, Vs,
machine state, all bus voltages/frequencies and exciter/legacy recording at
each accepted boundary. The unchanged reference fixture is also paired in both
ordinary solvers through flat and three-cycle-fault runs.

The existing independent checker retains its input/reference values and
thresholds: machine/exciter/boundary channels, Vs and eighteen low/intermediate/
very-low band states. It is not broadened into a claim that every variant or
all 38 states have independent simulator qualification. Full new-engine,
application-performance, release, CML retirement and SIMD gates stay separate.

The first local diagnostic retained a copied 32-state assertion and reversed
fixture expectations for asymmetric bound normalization. Correcting those
expectations to the retained 38-state/native normalization behavior required
no equation, coefficient or numerical-tolerance change. The failed source,
classes and logs are retained separately.

Only affected classes/functions run. Qualified Core artifacts are installed
without a rebuild or Core-suite rerun. Plugin uses bounded offline Maven;
owned heavy processes use CPUs 0–7 and 16–23. Shared-host functional runs make
no performance claim. Plugin-only controllers remain deferred.
