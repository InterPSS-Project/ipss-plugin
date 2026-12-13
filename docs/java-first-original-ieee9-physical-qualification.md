# Original IEEE9 physical-engine qualification

This is the selected original BASIC profile, not qualification of all IEEE9
variants or all model parameters. Core `afe10780e` and Plugin `5318bc0be`
pass twelve affected Maven methods with the installed Core 1.6.2-SNAPSHOT main
JAR (SHA-256 `510ca3e28d51615abb62fca7eb36ac60d722e2e7a39d9eed94fd7c6463bbffe5`).
No complete model catalog is rerun.

## Source-to-engine and block mapping

```mermaid
flowchart LR
    RAW[Original RAW / SEQ / DYR] --> Loader[PSSEMultiFileLoader]
    Loader --> Native[Native machine / exciter / governor owners]
    Loader --> Family[Retained Family owners]
    Loader --> Factory[PsseFamilyDStabFactory]
    Factory --> Cold[Cold Core receiving and explicit policies]
    Cold --> Physical[FamilyDStab physical network]
    Physical --> V[Terminal voltage and speed observations]
    V --> Exc[IEEET1 field regulator]
    V --> Gov[IEEEG1 / TCDR governor]
    Exc --> Efd[Field command]
    Gov --> Pm[Mechanical power command]
    Efd --> Machine[One GENSAL and two GENROU physical owners]
    Pm --> Machine
    Machine --> I[Machine-base current / system-base conversion]
    I --> Physical
    Physical --> Fresh[Settled terminal VI and independent KCL]
    Machine --> Stage[Explicit corrector-stage Q observation]
    Stage --> Hold[Checkpointed hold across final and event solves]
```

The equations and machine/controller block diagrams remain owned by Core's
modeling documents. The Plugin code decodes records and forwards common ports;
it does not duplicate model differential equations. The additional Q role maps
the source's cached reporting phase, independently of fresh terminal power.
Core's `java-first-machine-stage-q-observation.md` documents its state/phase/base
map and rollback. Original physical equations and all existing raw trajectories
remain unchanged by that observation role.

| Maintained test/helper | Responsibility |
| --- | --- |
| `OriginalIeee9Profile` | Shared original input hashes, owner inventory, retained native/Family runs, monitor channels and unchanged profile |
| `OriginalIeee9NativeFamilyPortTest` | Exact native/Family values, times, indices and event-side flags |
| `OriginalIeee9PhysicalEngineLgTest` | Public cold preparation, physical run, channel bounds, source immutability and independent circuit checks |
| `OriginalIeee9PhysicalChannels` | Explicit angle/reference, field, power-base and frequency conversion; no fitted offset |
| `IndependentIeee9Network` | Independent branch/tap/shunt and load-law circuit equations, sequence-fault dense solve, KCL and fresh VI |
| `OriginalIeee9SourceImage` | Cold metadata priming disclosure and unchanged native-source images during physical runtime |
| `JavaFirstPhysicalSelectionApiTest` | Observation/fault/policy forwarding, defaults, import ownership and atomic policy-report failures |

All named Java files are in `ipss.test.plugin.core/src/test/java/org/interpss/core/dstab/`.
Production forwarding lives in `ipss.plugin.core` under
`org.interpss.fadapter.psse`. Existing overloads keep their defaults and registered
governor-policy replay; explicit selections are separate capabilities.

## Unchanged profile and acceptance

The three original `testData/adpter/psse/v30/IEEE9Bus` inputs are
`ieee9.raw`, `ieee9.seq` and `ieee9_dyn_fullModel_v33.dyr`. Each arm keeps
15 seconds, 5 ms Modified Euler, Bus2-mach1 rotor reference and the actual Bus5
GROUND_LG fault at 1 second for 50 ms. The legacy event label contains
"3phase" but is not used to reinterpret the fault. Active constant-current and
reactive constant-impedance loads remain outside the admittance matrix.

There are nine initialized machine/controller owners per retained arm.
Thirty original monitored channels retain all 603 nominal/event-side points.
Native/Family port comparison is exact. Physical bounds are 0.01 rad rotor/bus
angle, 1e-4 pu speed/frequency, 1e-3 pu voltage and machine-base Pe/Pm/Q,
0.03 field-voltage pu, and 0.03/abs(Xd-Xl) field-current pu in this unsaturated
profile. The separate fresh terminal-Q identity is checked within 2e-12 and
the nine-bus KCL within 1e-8. Angle references and machine/system bases are
converted explicitly. No channel, event side or near-event sample is dropped.

The earlier fresh-Q-to-cached-Q comparison failed thirteen observations and is
retained as FAILED. The explicit corrector-stage view is a separate declared
observation contract; it does not relax those bounds or rewrite the failed run.
The maintained physical test also checks settled VI independently at every side.

## Focused reproducer

From the Plugin root with the matching Core artifact installed:

```text
mvn -B -pl ipss.test.plugin.core -am "-Dtest=JavaFirstPhysicalSelectionApiTest,OriginalIeee9NativeFamilyPortTest,OriginalIeee9PhysicalEngineLgTest,JavaFirstFamilyGovernorPolicyIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" "-DargLine=-Xmx2g" test
```

The accepted gate executes exactly twelve methods, with zero failures/errors/skips.
The two system methods create distinct native/Family/physical arms; they do not
reuse initialized native state to start the physical engine. No private fixture
override or enablement flag is required. Optional evidence export properties are
diagnostic only; leaving them unset omits files, not assertions.

Private receipts are Core `.verification-build/plugin-physical-selection-maven-v1/receipt.json`
and `plugin-physical-selection-static-origins-v1/receipt.json`. The latter scans
the actual test classpath and proves the four changed Core definitions occur
uniquely in the pinned installed JAR; it is not another simulation run.
Other public-system variants, external references, whole-run performance and
release/switch-back gates remain separate. The model ledger stays 170/172;
REECD and its attached inertia still await the history-policy decision.

## Exact packaged Plugin handoff

The Plugin main JAR has SHA-256 `410d51e95bb2f64f3365ecb97f620301ee482f8365c5a80c3849655cc575c27c`.
All 985 class payloads match the tested Maven output, and class timestamps and
Surefire reports remain unchanged. Direct metadata/packaging goals perform no
compilation, test execution, installation or deployment. Receipt: Core
`.verification-build/plugin-physical-selection-package-v1/receipt.json`.
This is a local binary handoff, not a release or a new performance qualification.
