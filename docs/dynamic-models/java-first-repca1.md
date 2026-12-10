# REPCA1 native import selection

## Core block mapping

Core `docs/dynamic-models/java-first-repca1.md` maps the plant diagram, six
incremental coordinates, parameters, physical inputs and stored outputs to
`Repca1Equations` and `FamilyRepca1`. Core owns the equations and retained
complete-step/staged/history APIs. Plugin owns vendor record decoding and host
attachment; no vendor parser enters the numerical kernel.

```mermaid
flowchart LR
    D[Native REPCA1 record] --> P[Strict parser and deferred host resolution]
    P --> S[addRepca1Source selector]
    S --> G[Existing host port admission]
    G --> F[Core RenewableModels factory]
    F --> R[Retained plant or FamilyRepca1 row]
    R --> H[Existing electrical or grid-forming plant port]
```

## Selection and physical boundary

The strict parser calls `addRepca1Source`. The REPCA1 selector chooses the family;
explicit `addRepca1` continues to construct the original native plant. REGCA,
REGCB, REGCC, REGFMA and REGFMB retain their original role-specific host and
attachment order. The host supplies branch orientation, machine-base feedback,
regulated voltage/current, compensation and missing-branch fallback metadata.
No DYR column, compensation convention, units or measurement policy changes.

Selected attachment checks the existing occupied auxiliary/plant guards or late
REGFMB initialization guard before allocating a persistent family row. Null-data
priority, REGCC duplicate rejection, unrestricted REGFMA attachment and existing
replacement policies remain intact. Unsupported custom selected electrical ports
reject before allocation; explicit retained paths preserve their behavior.
Replacement/removal activation and complete new-engine bindings remain later
qualification work.

## Focused verification

The original 33-method plant gate and its selected subclass both pass, with the
same fixtures, assertions and trajectory thresholds. Construction seams select
the implementation; actual imported family classes are asserted in reference
contexts. Existing native staged/history and branch-fallback replays remain
separate from complete-family acceptance.

Three integration methods pass. Eight paired Q/V fault/optional-trip networks
cover both retained runtimes and 6,408 receiving/endpoints, comparing plant
states, native slots, derivative observations, full converter named values and
complex bus voltages by raw bits. Their actual converter/electrical hosts remain
REGCA1/REECA1; this does not claim selected family-host composition. Additional
actual REGCA/REGCB/REGCC/REGFMA/REGFMB imports compare native receiving metadata
and direct callbacks, without extending grid-forming network acceptance. Occupied
auxiliary and initialized REGFMB cases reject before row registration.

The initial gate ran 68 methods. After extracting equivalent Core setter guards
and adding importer preflight, only the two affected integration methods reran
on the final installed Core library, for 69 distinct methods overall. Source
audits preserve original reference assertions and prove unchanged legacy
numerical/guard behavior. Final Core library SHA-256:
`c039b09cb602d4c708c860d21393170b3ec5087c832cca12c4fe9f2b2377dcec`.
No full Core or Plugin reactor repeated. Source/XML/runtime identities are in
Core's ignored `java-first-repca1-plugin-{v1,v2}` verification receipts.

Inventory is 153/173. Full owner-history restart, new-engine binding/staggered
qualification, selected family-host composition, expanded independent whole-stack
acceptance, allocation/performance and release/CML-retirement/SIMD remain open.
Plugin-only controllers stay deferred.
