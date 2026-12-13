# Original IEEE39 cold selection and retained port qualification

This slice connects existing equation-model adapters through the common
multi-file loader and qualifies the original OnlyGen native/Family port.
It does not qualify the physical-engine IEEE39 arm or all IEEE39 workflows.

## Cold factory and model-data map

```text
Original RAW (+ original SEQ for fullModel) + original DYR
 -> PSSEMultiFileLoader.setDynamicModelSelector(explicit choices)
 -> immutable ImportedFamilySelection
 -> PSSEDStabDirectParser (unchanged plain-record coordinates)
 -> DStabNetworkBuilder cold source factory
 -> existing Core native or Family owner
 -> original machine/controller attachment and strict import report
```

The default loader remains native even when an ambient Family property is set.
The explicit selection copies its choices and creates network-local registries.
The builder does not initialize, step or copy an already initialized machine.

| Original record / selector | Builder receiving and Core factory | Entered coordinates retained |
|---|---|---|
| GENCLS / IEEEVC_GENCLS | `addGencls` → `IeeeVcGenclsModels.create` | Rating, voltage, H, damping, Ra, Xd'; IEEEVC classical law is distinct from generic GENCLS |
| TGOV1 / TGOV1 | `addGovTgov1Source` → `Tgov1Models.install` | R,T1,VMAX,VMIN,T2,T3,Dt; existing R<=0 rejection retained |
| GAST / GAST | `addGovGastSource` → `GastModels.install` | R,T1,T2,T3,AT,KT,VMAX,VMIN,DTURB |
| IEESGO / IEESGO | `addGovIeesgoSource` → `IeesgoModels.install` | T1,T2,T3,T4,T5,T6,K1,K2,K3,PMAX,PMIN |

Existing IEEEVC_GENROU, IEEEVC_SALIENT, IEEET1 and TCDR selections remain.
Concrete-returning legacy governor builder methods and their extended aliases
remain native. This slice does not claim selected GASTD/TGOV1D/IEESGOD import.
The plain IEESGO parser now honors a null factory result instead of reporting
attachment unconditionally. Unknown/missing source records are not waived.

Implementation files are `ImportedFamilySelection` and `DStabNetworkBuilder`
under `org.interpss.fadapter.builder`, and `PSSEDStabDirectParser` under
`org.interpss.fadapter.psse`. Core equations/factories are unchanged.
Their model block diagrams remain in Core's existing modeling documents:
`docs/dynamic-models/java-first-ieeevc-gencls.md`, `java-first-tgov1.md`,
`java-first-gast.md` and `java-first-ieesgo.md`. This map describes the cold
receiving boundary; physical-engine qualification remains separate.

## Original OnlyGen workflow

| Original setting | Preserved value |
|---|---|
| Source method | `DStab_IEEE39Bus_Test#test_IEEE39Bus_Dstab_OnlyGen` |
| Inputs | `testData/adpter/psse/v30/IEEE39Bus/IEEE39bus_v30.raw` and `IEEE39bus_onlyGen.dyr`; hashes asserted by maintained helper |
| Loadflow | Existing default method and iterations, tolerance1e-6 |
| Dynamic solver | Existing DefaultDynamicSimulationSolver, Modified Euler, H.005s,10s total |
| Disturbance | Bus17 bolted3P at1s for.05s; original event label retained |
| Reference/output | Bus39-mach1; every5 steps |
| Machine monitors | Bus30/31/34/39-mach1 |
| Bus monitors | Bus17/18/15/16/28 |
| Actual owners | Nine saturated GENROU plus one IEEEVC classical GENCLS39; ten active initialized machine owners per arm |
| Actual channels |41 nonempty: three dynamic machines×7, classical machine×5, five buses×3 |
| Points/channel |403:401 nominal25ms points plus both additional event sides |

Classical39 has no native EFD/IFD table entries. The test explicitly requires
their absence; it does not manufacture zero channels or drop a real channel.
Both original event-side records remain in every available channel.

Each arm independently loads, receives and initializes its own original source.
Native and actual Family class identities differ before initialization. All
41×403 paired values, time bits, record indices and measured flags agree exactly.
A detached one-value corruption is detected without editing inputs or accepted
results and without repeating a simulation. This is exact retained-port parity,
not an independent physical-accuracy result or a replacement for external data.

## Maintained test and evidence map

All named Java tests/helpers below are in
`ipss.test.plugin.core/src/test/java/org/interpss/core/dstab/`.

| Test/helper | Contract |
|---|---|
| `OriginalIeee39FamilyImportSelectionTest` (four methods) | Native defaults despite ambient property; actual10/28 attached original records; exact entered primitive data and attachment; copied choices/network isolation; null/droop/missing-target and parser-null rejection |
| `OriginalIeee39OnlyGenProfile` | Original inputs/settings, ten cold/initialized owners,41 actual channels/403 records, hashes/provenance and bounded optional evidence |
| `OriginalIeee39OnlyGenNativeFamilyPortTest` (one method) | Exact original two-arm trajectory plus detached corruption counterfactual |
| Existing `OriginalIeee9FamilyImportSelectionTest` (four controls) | Prior selected factory defaults, aliases/characteristics and registries remain intact |

The first isolated importer gate retained seven passes and one failed negative
fixture. The parser defaults `ignoreMissingHosts=true`; strict import therefore
intentionally accepts the missing-host skip rather than throwing. The negative
fixture now explicitly selects `setIgnoreMissingHosts(false)` on its two
test parsers. Production defaults did not change. A separate controlled
factory-null test on a valid original IEESGO host exercises the corrected
parser-return branch and rejects attachment. The failed receipt remains retained.

The focused continuation executes only that repaired method and the original
OnlyGen port method: **two pass, zero failures/errors/skips**, using installed
Core main JAR SHA-256
`3852379413fc0ee9a734d1d700aea371507782ca364ee71856a1e5cd529af6ae`.
Inputs and dependencies remain unchanged, with no install, normal-output write
or full-suite run. Receipt: Core
`.verification-build/original-ieee39-port-maven-v1/receipt.json`.
The seven earlier passing methods are not rerun; their compiled-main/test
equivalence and reuse proof is **PASS (nine distinct successful methods)**, retaining their original
attempt `.verification-build/original-ieee39-importer-maven-v1/attempt.json`
and its Surefire XML. The reconciliation proof is
`.verification-build/original-ieee39-port-maven-v1/aggregate-receipt.json`:
all prior production/helper class and resource payloads, cached dependencies,
and the existing IEEE9 test class match exactly; the new IEEE39 import test
changes only the two policy calls in the repaired method. No seven-test rerun
was needed. These sources and this evidence map form one atomic slice.

Focused reproducer after the matching source/artifact is available:

```text
mvn -B -pl ipss.test.plugin.core -am "-Dtest=OriginalIeee39FamilyImportSelectionTest,OriginalIeee39OnlyGenNativeFamilyPortTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

Optional `interpss.ieee39OnlyGenPort.evidence` controls diagnostic export only;
normal module fixture paths and all assertions work without it. Each export is
limited to16MiB and requires2GiB free space. No elapsed-performance claim follows.

## Remaining IEEE39 scope

The commented fullModel workflow remains distinct: original RAW+SEQ+full DYR,
5ms/10s, Bus28 bolted3P at1s for.07s, original monitor set/outputPer10.
Its cold source28-record receiving is checked here; its full trajectory is not.
The extended exporter retains all eight tuples: ordinary ME and retained
staggered integration, .00025/.004333s, flat/fault, original rounded endpoints,
Bus17 j.01 fault,5s and246 mapped channels. None is replaced by OnlyGen.

The physical-engine arm still needs saturated field-current/source-observation
and classical terminal-current/Q mapping, then original full-system checks.
The historical strict-ME fault failures (18 channels at.25ms;128 at4.333ms)
remain FAILED, and unavailable external raw reference remains unavailable.
No source setting, reference point or threshold is fitted. The selected ledger
remains170/172; broader system, allocation/performance and release gates remain.
