# Typed PSS5C consumer qualification

`DStabNetworkBuilder.addPss5c` retains the exact 21-value typed data record,
native return type and default attachment behavior. This differs from the
30-value native PSS5C record and its schema. Explicit Core selection uses
`Pss5cTypedModels.install` with `PSS5C_TYPED`; choosing `PSS5C` alone does not
select this typed family. No parser, factory, published schema or dependency
changes. Caller-array mutation and invalid lengths (including 30) preserve the
existing typed data/attachment contract.

All equations and integration remain in private Core. Its
`docs/dynamic-models/java-first-pss5c-typed.md` maps the published block diagram,
21 constants, thirteen canonical coordinates, two transducer outputs, eight
scaled band observations, cache/history columns and receiving callbacks.
Plugin copies no filter/integration law. Explicit replacement preserves the
record object, identifier, name, category, status, public output and reference
metadata before receiving.

The validator reports the family as `Ieee2016PSS5CStabilizer`, retaining its
explicit uncovered status without initializing/correcting the graph. This is
identity preservation, not added parameter-validation coverage. Two affected
PSS4C identity/metadata consumer methods are selected alongside the new tests.

## Accepted paired gate

Receipt `java-first-pss5c-typed-plugin-v1` records **14 selected cases**, zero
failures/errors/skips: eight new consumer methods, three existing typed-builder
response/correction methods, one unchanged independent-reference trajectory
method and two affected PSS4C consumers. Exact Core 1.6.2-SNAPSHOT artifacts:

- Library SHA-256 `b4bccc58302607741dccdbbfa61e5a7f023d10be2f45e236435f6ee9e14491e4`.
- Test artifact SHA-256 `64175cedf1568edd17b29b30421b1bcd2dbcdeed262f696103d452eb4d2ec3a0`.

These are the packaged Core classes already qualified by 30 physical/coupled
tests and 48 zero-allocation profiles. Installing those exact JARs does not
rebuild or repeat Core tests. The accepted kernel has a separate 21-test,
32-profile receipt; it is not repeated for the consumer slice.

The consumer matrix checks both ordinary solvers, flat/fault trajectories,
active/bypassed/signed bands, inactive/reactivation and public-write timing.
All thirteen first slopes, 23 named observations, four band outputs, Vs,
machine/bus/exciter and recorded channels remain exact. The same parameter
values used by the independent fixture are paired in both ordinary solvers.
The unchanged independent checker retains its original tolerance/boundary
scope: machine/exciter/network channels, two transducer outputs, eight scaled
band observations and Vs. This does not label every canonical coordinate or
all parameter variants as independently qualified.

The first fast compile retained a copied test-helper name for a nonexistent
builder API; it failed before numerical execution. The corrected test uses
the existing `addPss5c` method. No production numerical law, fixture or tolerance
changed. Source, fixtures and runtime JAR hashes bind the accepted receipt.
Only affected classes/functions run; no full Core/Plugin suite. Heavy work uses
CPUs 0–7 and 16–23 on the shared host and makes no performance claim.

The ledger advances to **100/173 ports** (7/15 stabilizers), **73 remaining**.
Native 30-value PSS5C and independent new-engine/performance/release gates
remain separate. CML retirement and SIMD remain open; Plugin-only controllers
stay deferred.
