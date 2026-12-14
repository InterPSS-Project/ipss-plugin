# Explicit Family selection for imported synchronous models

The multi-file dynamic loader can explicitly select the existing Core Family adapters for
four audited factory seams. Its default remains native. This selects the
retained solver's model implementation; it does not select the new physical
engine or change a model equation, input record, integration method or event.

```java
var selected = DynModelSelector.legacy()
        .use("IEEEVC_GENROU", DynModelSelector.Implementation.FAMILY)
        .use("IEEEVC_SALIENT", DynModelSelector.Implementation.FAMILY)
        .use("IEEET1", DynModelSelector.Implementation.FAMILY)
        .use("TCDR", DynModelSelector.Implementation.FAMILY);
var loader = new PSSEMultiFileLoader().setDynamicModelSelector(selected);
var context = loader.loadDStab(rawFile, sequenceFile, dynamicFile);
```

The loader copies these choices when configured. Later edits to the caller's
selector cannot change an import. These four seams do not infer selection from
an ambient `ipss.dynmodel.family` property. Other model factories keep their
existing contracts and are outside this initial explicit selection.

## Source aliases and block ownership

| Entered source | Explicit Core key | Unchanged model boundary |
| --- | --- | --- |
| GENROU / GENROE | IEEEVC_GENROU | Round-rotor states, Flux0 swing and stator/IEEEVC observations; GENROE retains its separate exponential-saturation flag |
| GENSAL | IEEEVC_SALIENT | Salient field and damper states, Flux0 swing and IEEEVC observation |
| IEEET1 | IEEET1 | Voltage sensor, regulator, exciter field and feedback washout; original switch/cardinality validation stays in the parser |
| IEEEG1 | TCDR | Speed/droop filter, rate-limited valve and turbine/reheater stages with the original source weights and travel limits |

IEEEG1's actual Core adapter key is TCDR; it is not WSIEG1. Source aliases and
entered data remain visible in import reports. The importer preserves identity,
machine bases, parameter assignment order, controller attachment, source
reference choice and network-local Family registries. No native initialization,
post-import device replacement or numerical model-name dispatch is introduced.

The shared cold implementation is
[ImportedFamilySelection](../ipss.plugin.core/src/main/java/org/interpss/fadapter/builder/ImportedFamilySelection.java).
[DStabNetworkBuilder](../ipss.plugin.core/src/main/java/org/interpss/fadapter/builder/DStabNetworkBuilder.java)
uses the existing Core machine factories. Its existing typed native controller
methods retain their signatures and behavior; additive selected parser entries
return the common `MachineController` interface, because Family controllers are
siblings of the native implementation classes. The
[direct parser](../ipss.plugin.core/src/main/java/org/interpss/fadapter/psse/PSSEDStabDirectParser.java)
assigns GENROU/GENROE saturation through the shared cold boundary, without a
native-class cast. The
[loader](../ipss.plugin.core/src/main/java/org/interpss/fadapter/psse/PSSEMultiFileLoader.java)
passes the explicit selection into each new builder.

This change is independent of physical-engine fault/measurement selection and
registered governor-policy replay. Those APIs and policies are not modified.

## Focused qualification

[OriginalIeee9FamilyImportSelectionTest](../ipss.test.plugin.core/src/test/java/org/interpss/core/dstab/OriginalIeee9FamilyImportSelectionTest.java)
has four cold-import checks: native defaults under ambient ALL, actual distinct
Family owners and unchanged entered primitive metadata, copied selection and
network-local registries, and native/Family GENROU/GENROE characteristic control.
Every load requires all nine original dynamic records ATTACHED, no errors or
skips, exact model counts, and the expected concrete owner classes. A source
record count alone is not accepted as an initialized inventory.

The four checks pass in the isolated source-bound candidate gate
`original-ieee9-lg-v1/family-import-run-v3`: actual Core ground-LG build classes,
frozen Plugin dependencies, AP2 and modeling CPU partition, with no Plugin write
or Maven installation. The first candidate's missing dependency and the second
candidate's caught native GENROU cast errors remain retained. Its three green
assertions were explicitly marked unqualified; the stricter report checks close
that test gap.

The unchanged original IEEE9 BASIC retained native/true-Family port also passes:
ordinary modified Euler, 5 ms, 15 seconds, Bus5 GROUND_LG at 1 s for 50 ms,
default loader solver, reference Bus2-mach1 and output every five steps. All
30 original monitor channels match at 603 actual points per arm: 601 nominal
points plus two event-side points, with zero raw-bit, time, index or flag
differences. Both arms report nine initialized active model owners. The full
profile test is
`OriginalIeee9NativeFamilyPortTest#originalFiveMillisecondFifteenSecondLgProfilePreservesThirtyChannelsAcrossDistinctOwners`;
the source/runtime-bound receipt is Core
`.verification-build/original-ieee9-port-run-v1/receipt.json`. No source fixture,
channel selection or acceptance threshold changed to obtain the result.

This is retained-runtime port evidence. The original physical-engine arm remains
pending its coupled system gate. GENSAL's default owner interval remains at most
2.5 ms; a separate explicit 5 ms integration selection is implemented in the Core
follow-on, with twelve affected checks passing and focused Maven qualification
in progress. This importer slice does not qualify that physical selection.
Independent physical-equation, source-owned KCL/VI, all-channel reference and
whole-run performance gates remain separate. The port result does not qualify
other public system variants or unselected model families.

An affected Maven gate, using a matching Core 1.6.2 dependency, is:

```text
mvn -B -pl ipss.test.plugin.core -am "-Dtest=OriginalIeee9FamilyImportSelectionTest,PSSEDStabDirectParserReportTest,Ieeet1SwitchImportTest,DStabNetworkBuilderIeeeg1dTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

Check the named Surefire summaries. This is a targeted importer/default-path
gate; it does not rerun the complete model catalog or establish performance.


## Executed maintained-source Maven gate

The exact maintained-source export passes all 30 selected Maven tests: four
new selection checks, twenty existing direct-parser report checks, five
exciter-switch import checks and one governor-builder control. There are zero
failures, errors or skips. The maintained neutral-wording check also passes.
The existing Core 1.6.2 dependency and all cached dependency bytes remain
unchanged; no artifact is installed and no complete model catalog is rerun.
Private receipt: Core `.verification-build/original-ieee9-plugin-maven-v3/receipt.json`.

Two setup-only attempts are retained: a status-parser whitespace error before
any build, and the wording check finding one earlier integration-test comment.
That comment now uses neutral wording; no test behavior, model fixture or
numerical acceptance threshold changed.
## Reproducible original-profile port test

[OriginalIeee9NativeFamilyPortTest](../ipss.test.plugin.core/src/test/java/org/interpss/core/dstab/OriginalIeee9NativeFamilyPortTest.java)
preserves the unchanged original source profile and checks all thirty channels
across genuinely distinct native and Family owners. It runs from the normal
test-module directory and reads the original `testData/adpter/psse/v30/IEEE9Bus`
fixtures by default. No private input path or enablement flag is required.
Optional `interpss.ieee9Port.evidence` exports private diagnostic receipts and
complete traces with a 512 MiB per-file limit; omitting it writes no evidence
files and changes no comparison or acceptance check.

The maintained form passes one isolated test on actual Maven-built Core and
Plugin production classes, with no production overlays: 30 channels × 603
actual points per arm, zero raw-bit/time/index/flag differences and nine
initialized active owners in each arm. The module-default fixture paths are
verified without an input override or private full-run flag. All bound
dependencies, compiled classes and original input bytes remain unchanged.
Private receipt: Core
`.verification-build/original-ieee9-maintained-port-v2/receipt.json`.
A setup-only directory-cardinality guard rejected the first launcher before
compilation; it incorrectly treated the normal fixture directory's other public
variants as unexpected inputs. Those files remain untouched, and the corrected
launcher binds exactly the three original named inputs. No numerical trial or
test threshold was changed or discarded.

Run this focused retained-runtime port gate normally:

```text
mvn -B -pl ipss.test.plugin.core -am "-Dtest=OriginalIeee9NativeFamilyPortTest" "-Dsurefire.failIfNoSpecifiedTests=false" "-DargLine=-Xmx2g" test
```

At that retained-port checkpoint, the original physical-engine coupled
physical/reference gate and whole-run performance gate remained pending. The
newest explicit-selection section below records the later numerical delivery;
whole-run performance remains separate. A passing retained port
test is not evidence that the physical arm or other public-system variants pass.


## Retained reactive observation contract

`Ieee9ReactiveObservationContractTest` checks the retained reactive-power
observation contract without advancing simulation time. The two passing methods,
`freshElectricalObservationDoesNotPublishCachedReactivePowerAtZeroTime` and
`explicitNetworkChangeAveragingIsSeparateFromFalseStagePublication`, cover all
three original machine owners using the unchanged IEEE9 inputs and monitor
configuration. A fresh electrical-current observation refreshes the physical
terminal point, while the reported `Qgen` remains the last value published by
`MachineImpl.updateAttributes`: `false` publishes the current value and `true`
averages the previous and current values. The integration-stage publication
occurs before its following network solve (`DStabSolverImpl`1388 and
`AbstractDStabSolver`499–506); final network and zero-time event observations do
not republish that cached scalar. `DynamicMachineImpl`371 exports the cache.
These are distinct observation phases, rather than a fitted time delay. The
contract tests preserve rotor states and the simulation clock and do not replace
independent settled-terminal VI/KCL checks. The separate physical full-case
comparison remains failed on its retained Qgen differences; these focused
contracts do not change its30-channel criteria or results.


Focused command: `mvn -B -pl ipss.test.plugin.core -am "-Dtest=Ieee9ReactiveObservationContractTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`.
Private source/runtime receipt: Core `.verification-build/native-q-plugin-adaptation-v1/run-v1/receipt.json`.


The maintained-source Maven gate executes only these two methods, both passing with zero failures/errors/skips. No simulation step, full-suite run or installation occurs. Installed Core/dependency bytes are unchanged. Private receipt: Core `.verification-build/native-q-plugin-maven-v1/receipt.json`.


## Explicit physical-engine selections and original-system gate

The loader now forwards three independent cold selections through the physical
factory. Existing overloads retain empty observation/fault selections and the
retained model-domain policy. All overloads preserve the latest-successful-import
ownership check, registered governor travel replay, and source-located reports.

| Selection | Default | Explicit purpose |
| --- | --- | --- |
| `EngineMeasurementSelection` | No additional observations | Bus frequencies and a distinct corrector-stage machine reactive-power monitor |
| `EngineFaultSelection` | No selected fault equivalents | Original-source single-line-to-ground equivalents at requested buses |
| `PhysicalModelPolicies` | Retained profiles | Audited domain selections, including IEEEVC salient Modified Euler at exactly 5 ms |

The longest public overload is
`prepareFamilyDStab(context, backend, step, iteration, measurements, faults, physicalPolicies)`.
The six-method `JavaFirstPhysicalSelectionApiTest` checks default equivalence,
forwarding, policy replay, foreign/obsolete contexts, admission failures and atomic
reports. Its first private gate passes all six methods on actual Core Maven
classes: Core `.verification-build/plugin-physical-selection-api-run-v1/receipt.json`.

The maintained system fixture shares one original profile across
`OriginalIeee9NativeFamilyPortTest` and `OriginalIeee9PhysicalEngineLgTest`:
15 s, 5 ms Modified Euler, Bus5 single-line-to-ground fault at 1 s for 50 ms,
original loader settings and Bus2 reference machine. Both methods pass using
normal module fixture paths and the public loader API: 30 channels at all 603
actual nominal/event-side points, nine initialized active owners per arm, exact
native/Family port comparison, and independent physical-network KCL/fresh-terminal
VI checks. Private receipt: Core
`.verification-build/ieee9-physical-plugin-candidate-v1/run-v1/receipt.json`.
The corrector-stage reactive-power monitor is a separate source-compatible
observation; settled physical VI remains independently checked. The earlier
failed full-case Q comparison remains retained as a historical failed attempt.

The supported reproducer selects only
`JavaFirstPhysicalSelectionApiTest,OriginalIeee9NativeFamilyPortTest,OriginalIeee9PhysicalEngineLgTest,JavaFirstFamilyGovernorPolicyIntegrationTest`
with `-Dsurefire.failIfNoSpecifiedTests=false` in the normal Plugin Maven reactor.
The exact maintained-source Maven export now passes all twelve selected methods:
six API contracts, the native/Family port, the physical-engine LG comparison and
four existing governor-policy controls, with zero failures, errors or skips.
Private receipt: Core
`.verification-build/plugin-physical-selection-maven-v1/receipt.json`.
This gate uses the installed Core main JAR from commit `afe10780e`, SHA-256
`510ca3e28d51615abb62fca7eb36ac60d722e2e7a39d9eed94fd7c6463bbffe5`;
all cached dependency bytes stay unchanged during the gate. It uses normal public
preparation methods and fixture paths, with no Core production overlay or private
preparation wrapper. The paired Plugin main JAR is now packaged from exactly the tested output;
all 985 class payloads match, without recompilation, test reruns or installation.
SHA-256: `410d51e95bb2f64f3365ecb97f620301ee482f8365c5a80c3849655cc575c27c`.
Receipt: Core `.verification-build/plugin-physical-selection-package-v1/receipt.json`.
See the [original-system block and test map](java-first-original-ieee9-physical-qualification.md).
These receipts do not qualify the remaining system inventory, unavailable external
references, or whole-run performance requirements. The model ledger remains
170 of 172 selected equation-model profiles; the history-policy decision for
REECD and attached inertia remains open.

## Public recording after physical preparation

The existing longest loader preparation overload and its explicit
measurement/fault/physical-policy selections remain unchanged. After successful
cold preparation, the original LG fixture uses the returned `FamilyDStab` to
prepare an `EngineRecording` from immutable `RecordChannel` descriptors and calls
`recording.run(h, total, outputPerSteps)`. The wrapper owns the existing automatic
recording schedule and event-side batch; no private recorder attachment is
needed. Raw columns retain model units and published-output semantics. Display
names and physical unit/reference conversion remain explicit fixture logic.

The receiving check is the one original physical LG method, preserving all
30 original channels and 603 actual nominal/event-side points, independent
nine-bus KCL and settled terminal VI. Result: **PASS: one selected method; zero failures/errors/skips**;
receipt `.verification-build/plugin-public-raw-maven-v1/receipt.json`.
It uses installed Core main JAR
`3852379413fc0ee9a734d1d700aea371507782ca364ee71856a1e5cd529af6ae`
from `b3ed02c5b`. The earlier twelve-method preparation gate and its older
packaged artifacts retain their historical scope. Cold metadata and independent
circuit reflection remain test instrumentation; this change removes only the
private automatic-recording attachment, not every reflected fixture access.
See the public recording workflow in
[the original-system map](java-first-original-ieee9-physical-qualification.md).

Offline full-capture comparison also passes: all 54 raw columns and 603
ordered records, the 30-channel trajectory and reference comparisons match
the prior qualified BASIC capture exactly (71,246 numeric values compared as
raw double bits). Per-run source images remain exact. Cross-process object
identity and cold-metadata strings are kept outside that mathematical equality;
no physical column, event side, unit conversion or tolerance is excluded.
Comparison: `.verification-build/plugin-public-raw-recording-v1/raw-migration-comparison.json`.
The initial Windows newline preflight rejected before Maven or simulation;
its setup receipt remains retained.

## Original IEEE39 explicit selections and retained port

The common cold selector now forwards IEEEVC_GENCLS, GAST, TGOV1 and IEESGO
through their existing Core factories, in addition to the earlier
IEEEVC_GENROU/IEEEVC_SALIENT/IEEET1/TCDR selections. Native defaults and concrete
legacy governor factories/extended aliases remain unchanged. Plain-record
entered values and original machine/controller attachment are preserved;
the plain IEESGO parser now rejects a null factory result honestly.

The original OnlyGen source workflow now has a distinct native/Family gate:
5ms Modified Euler/10s, original Bus17 fault, Bus39 reference and unchanged
four-machine/five-bus monitors. Ten initialized owners per arm yield all
41 actual channels×403 actual nominal/event-side points with exact value/time
bits, indices and measured flags. Classical39 EFD/IFD are explicitly absent,
not fabricated zero channels. A copied-value corruption control rejects.

The initial cold gate retains seven passes and a negative-fixture failure from
the existing ignoreMissingHosts=true default. The corrected test explicitly
requests false; the production default is unchanged. Only that method and the
new actual port are executed in the passing two-method continuation, on the
installed Core385 artifact. Earlier seven-pass equivalence/reuse proof passes, yielding nine distinct
successful methods. Production/helper class/resource payloads and dependencies
are identical; the old IEEE9 test class is byte-identical and the IEEE39 change
is confined to the repaired method's two parser-policy calls. Proof: Core
`.verification-build/original-ieee39-port-maven-v1/aggregate-receipt.json`.
Receipt: Core `.verification-build/original-ieee39-port-maven-v1/receipt.json`.
See [the original IEEE39 model/data/workflow map](java-first-original-ieee39-qualification.md).
This is not the physical-engine arm, fullModel trajectory or eight external
flat/fault tuples; those scopes and historical failed channels remain open.


## Original IEEE39 FullModel retained port

The separate original FullModel profile now passes one self-contained retained
native/Family method: 5 ms Modified Euler for 10 s, original RAW+SEQ+full DYR,
actual Bus28 three-phase fault at 1 s for 70 ms, output every ten steps and the
original five-machine/five-bus monitor lists. No rotor reference is introduced;
the original null reference and absolute rotor-angle convention remain.

All 28 machine/controller owners initialize in each distinct arm. All 48 actual
channels and 204 nominal/event-side records agree in raw value/time bits, record
indices and measured flags, and the detached corruption control rejects. The
classical EFD/IFD fields remain absent. The test runs with normal module fixture
paths and needs no opt-in property or private reference bundle.

Receipt: Core .verification-build/original-ieee39-full-model-port-run-v1/receipt.json.
The ordinary offline single-method Maven gate also passes; its receipt and
cross-runtime exact channel proof are under Core
`.verification-build/original-ieee39-full-model-port-maven-v1/`.
See
[java-first-original-ieee39-full-model-qualification.md](java-first-original-ieee39-full-model-qualification.md)
for the original profile, block/API map and single-method reproducer. This is
retained-port qualification; the physical FullModel arm, OnlyGen reference-policy
question and eight external tuples are not replaced or marked passing here.
