# PSS1A typed builder and Core family qualification

The typed PSS1A path remains `DStabNetworkBuilder.addPss1a`: one selector and
thirteen real values, with selectors 1–6 and positive T6 required for selector
6. Its return type, native class, attachment and default construction remain
unchanged. A native `PSS1A` dynamic record is deliberately unsupported; the
existing native alternative uses a different parameter layout. This checkpoint
adds no parser alias, record schema or production dependency.

Explicit family selection uses Core `Pss1aModels.install` with selector
`PSS1A`. The paired test replaces the typed native instance only when requested,
retaining its data object, identifier, name, category, active status and public
gain overrides. Model equations, receiving rules and numerical advancement
remain in private Core. The Core modeling document supplies the block diagram
and state/input/observation mapping.

## Consumer mapping

| Boundary | Retained contract |
| --- | --- |
| Typed builder | All thirteen real fields and six selectors map directly; unsupported selectors and nonpositive selector-6 T6 leave the existing device attached |
| Dynamic reader | Strict and lenient modes retain unsupported-record reports without replacing a previously selected family controller |
| Data edits | Bypass, first-order/algebraic, signed-gain and zero-washout profiles retain Core typed behavior; a later bean edit is not a new builder admission rule |
| Validator | Family identity maps to `Ieee1992PSS1AStabilizer`; existing native coverage remains explicitly uncovered, including inactive or malformed data |
| Recorder | Six existing named keys and the existing legacy PSS output symbol; the torsional second coordinate is not an invented semantic key |
| Coupled runtime | Both retained modified-Euler solvers preserve machine, terminal, exciter, PSS state and predictor-rate observations |

Validator dispatch does not initialize the model, change its data, add new
validation rules or claim that uncovered parameters have passed validation.
It prevents the generic family class name from obscuring the native coverage
boundary. Independent trajectory classifications and fixtures are unchanged.

## Paired verification

Core checkpoint `c21e0ca398b062923c369668ce0920721ed0ab7f` supplies the tested
1.6.2-SNAPSHOT library and test artifacts. Qualification binds their hashes
before and after Plugin checks. Core's accepted 31 physical/coupled cases,
22 kernel cases and allocation evidence are reused rather than rerun here.

The affected Plugin gate passes **17 tests with zero failures/errors/skips**:
nine new integration cases and eight existing
PSS1A builder/reader checks (including four strict/attachment combinations).
Only these classes/methods execute; no broad Plugin suite or full Core reactor
is requested. The new cases retain every sample over 0.08 s at 0.25 ms, with
an optional terminal fault from 0.017 to 0.026 s. All six selectors run flat and
faulted on both ordinary solvers. Further profiles exercise data-edited bypass,
first-order/algebraic torsional, signed gains, zero main washout, live cutoff
changes and inactive/reactivated publication.

Each sample compares seven stored coordinates and seven predictor slopes,
the six named states, PSS legacy output, exciter table, machine channels and
terminal voltage/frequency. Metadata, failed receiving and validator
nonmutation are separate controls. The builder's original selector/time
admission and native-reader rejection policy remain intact.

Receipt: `java-first-pss1a-plugin-v1`. The wording and diff guards apply to this
slice. Numerical work uses CPUs 0–7 and 16–23; no timing claim is made.
Staggered/new-engine adaptation, independent reference acceptance,
performance/release, CML retirement and SIMD remain separate gates.
