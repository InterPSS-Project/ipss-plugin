# PSS4B native record and Core family qualification

The native PSS4B reader and `DStabNetworkBuilder.addPss4b` retain their existing
75-real-value schema, native return type, default construction and attachment.
The record groups are sixteen input-transducer values, three nineteen-value
bands and two final output bounds. Strict and lenient native import retain
cardinality rejection without replacing an already selected family controller.
Wrong-length arrays and missing machines also retain their attachment boundary.
Caller-array edits do not alter the immutable Core data record.

Explicit selection uses private Core `Pss4bModels.install` with family key
`PSS4B`. The paired tests replace the native instance only when requested,
retaining its data object, identifier, name, category, active status, public
output value and reference-point metadata. Receiving and numerical advancement
remain in Core. Its modeling document `docs/dynamic-models/java-first-pss4b.md`
provides the inspected block diagram and full state/input/observation mapping.
No implementation equations or transfer advancement are duplicated in Plugin.

## Consumer mapping

| Boundary | Retained contract |
| --- | --- |
| Native reader/builder | All 75 real values map in exact order; native schema/defaults remain unchanged |
| Rejection | 74/76-value records fail in strict/lenient modes without replacement; wrong-length/null arrays and absent machines return the existing builder outcome |
| Raw/effective data | Receiving corrections leave immutable source data unchanged; correction ownership remains in Core |
| Validator | Family reports canonical `Ieee2005PSS4BStabilizer`; coverage stays explicitly uncovered, even for inactive or malformed data; validation neither receives nor edits data |
| Recorder | All 32 ordered named memories, 32 reference-simulator observation coordinates, saved predictor rates and the existing legacy PSS output symbol |
| Runtime | Both ordinary solvers, flat/fault traces, active/bypassed/signed/reduced profiles, inactive/reactivated publication and public output writes |
| Immediate observation | Zero-lag output reads keep native immediate response without advancing dormant memories |
| Metadata | Name/category/status, public output and reference point survive explicit replacement; receiving preserves the native reference-point metadata |
| PSS4C boundary | Its existing 94-slot dialect/import test retains a distinct native PSS4C model; no alias or migration credit is added |

## Affected verification

Core `019a579f0b6313b2dd11ad2357c33451825a7966` supplies matching
**1.6.2-SNAPSHOT** artifacts. It accepts 50 distinct focused cases and 80
zero-byte allocation profiles; unchanged source/method bytecode permits reuse
after the final reference-point metadata API addition. Installed lib/test JAR
SHA-256 values are respectively
`775889b801723596579bfc2d15e9c252c3792bf53261fff1ae8e0fa12b0668a7` and
`cbe9204c7b0deb18e72afca9b0e69b212dd577ab229b321129d7d1c0e6f05e87`.

The paired Plugin gate passes **18 cases, zero failures/errors/skips**:
ten new integration methods, five directly related PSS4B builder/import tests,
one PSS4C schema-separation case and the two existing PSS4B native-reference
tests. Receipt `java-first-pss4b-plugin-v1` enumerates every selected case and
binds Plugin Java/POM/fixture inputs, runtime JARs and installed Core hashes.
The first diagnostic compile's bus-type fixture error is retained; it was
corrected before any integration solve in that attempt.

Native/family comparisons include full flat and three-cycle-fault traces on the
unchanged native-reference fixture in both solvers. They compare all 32 named
memories, reference-simulator coordinates and predictor slopes, Vs, legacy output, machine
Pm/Pe/speed/angle/Efd, all bus voltages/frequencies and exciter recording at each
accepted step. Other profiles exercise algebraic/dormant branches, signed gains
and output publication. Fault cases require power movement. Raw record values
remain unchanged after receiving and simulation.

The two existing reference cases retain their embedded native reference-simulator values,
source fixtures, coordinate mapping and declared thresholds. Passing those
gates does not qualify every model variant, new-engine policy or full-system
profile, and this checkpoint does not regenerate or relabel reference evidence.

Only the selected affected classes/methods run; no full Core/Plugin suite is
repeated. Previously tested Core artifacts are installed without a rebuild.
Plugin uses bounded offline Maven. Heavy owned processes use CPUs 0–7 and
16–23; functional shared-host runs make no timing claim.

This completes paired retained-runtime port qualification. Independent
reference/new-engine, performance/release, CML retirement and SIMD gates remain
separate. Plugin-only controllers stay deferred.
