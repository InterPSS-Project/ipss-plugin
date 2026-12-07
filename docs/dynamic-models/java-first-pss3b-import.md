# PSS3B native record and Core family qualification

The native reader and `DStabNetworkBuilder.addPss3b` retain their existing
return type, default native construction, attachment and record order:
four ICONs (ICS1, REMBUS1, ICS2, REMBUS2), then seventeen CONs (KS1, T1, TW1,
KS2, T2, TW2, TW3, A1–A8, VSTMAX, VSTMIN). Local overloads retain zero remote
identifiers. Bus-based selectors resolve their remote bus; machine-based
selectors retain local machine observations even when a remote identifier is
present. No parser alias, schema, production dependency or builder change is
introduced. PSS3C remains a distinct record/model and earns no migration credit
from this checkpoint.

Explicit selection uses private Core `Pss3bModels.install` with `PSS3B` family
selection. The tests replace the native controller only when requested,
retaining the immutable data object, identifier, name, category, active status,
public gain and resolved bus objects. Core owns equations, receiving rules,
accepted-step histories and numerical advancement. Its modeling document
`docs/dynamic-models/java-first-pss3b.md` maps these to the published block
diagram and retained reference; no equation implementation is copied here.

## Consumer mapping

| Boundary | Retained contract |
| --- | --- |
| Native reader | Exact 21-value record before explicit selection; strictly complete native import |
| Builder | All 36 supported selector pairs map directly; remote-bus objects and raw identifiers remain distinct |
| Admission | Invalid selectors, negative transducer times and unresolved bus-based measurements leave an existing controller attached |
| Selector zero | Existing outer builder accepts zero; receiving retains the native unsupported-selector exception rather than inventing a disabled channel |
| Validator | Family identity maps to `Ieee2005PSS3BStabilizer`; coverage remains explicitly uncovered, including inactive devices; validation neither receives nor edits data |
| Recorder | Nine existing named observations, existing legacy PSS symbol, physical machine/exciter observations and exact numerical histories |
| Runtime | Both ordinary solvers, all six selectors, flat/fault traces, remote voltage/frequency/derivative history, bypass/reduced/signed profiles, negative main washout, live clamps and inactive/reactivated publication |

## Affected verification

Core commit `12c592c4974a15ac94b7de133178e8d3ae4c54ec` passed 29 physical/
coupled tests and 32 zero-byte actual-Maven physical allocation profiles.
Kernel/common numerical bytecode is unchanged; accepted 21 kernel tests and
32 kernel allocation profiles are reused. The paired Plugin gate passes
**23 tests, zero failures/errors/skips**: ten new integration cases and thirteen
existing directly related builder/import cases. Receipt:
`java-first-pss3b-plugin-v1`. Each selected test result is enumerated and source,
runtime-JAR and installed-Core identities are checked before/after the run.

The native/family trace comparison observes all nine raw states and predictor
slopes, nine named values, Vs, legacy output, machine Pm/Pe/speed/angle/Efd,
terminal voltage/frequency and exciter recording at every accepted step.
Fault controls require electrical-power movement. Immutable record values
remain unchanged after receiving and simulation. Reference fixtures and
acceptance thresholds are unchanged.

Only the new integration class and six related existing test methods run.
No full Core/Plugin suite or unrelated model regression is repeated. Exact
previously tested Core artifacts are installed without rebuilding; Plugin runs
use offline Maven and bounded launchers. Heavy owned processes remain on CPUs
0–7 and 16–23. No performance claim follows from shared-host functional runs.

This completes retained-runtime paired port qualification. Independent
simulator/new-engine, performance/release, CML retirement and SIMD gates remain
separate. Plugin-only controllers remain deferred.
