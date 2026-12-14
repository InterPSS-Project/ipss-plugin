# Original IEEE39 FullModel retained-port qualification

The original FullModel workflow now has an executed native/Family port gate.
It preserves the three original inputs and all original receiving, simulation,
monitor and reference settings. This is adapter parity, not physical-engine
accuracy or agreement with an external simulator.

## Original workflow

| Setting | Preserved value |
|---|---|
| Source method | DStab_IEEE39Bus_Test#test_IEEE39Bus_Dstab_fullModel (its historical annotation remains commented) |
| Inputs | IEEE39bus_v30.raw, IEEE39bus_v30.seq, IEEE39bus.dyr under the original module fixture directory; byte hashes asserted |
| Load flow | Existing default method/iterations; tolerance 1e-6 |
| Dynamic solver | Loader-attached DefaultDynamicSimulationSolver |
| Integration | Modified Euler, 0.005 s, 10 s |
| Fault | Actual Bus28 bolted three-phase fault at 1 s for 0.07 s; original label still says 3phaseFault@Bus17 |
| Output | Every 10 steps |
| Machine monitors | Bus30, Bus37, Bus34, Bus38 and Bus39, machine 1 |
| Bus monitors | Bus17, Bus18, Bus15, Bus16 and Bus28 |
| Rotor reference | No explicit reference; algorithm reference remains null and rotor angles are absolute |

The original 28 records attach without skips or failures: nine GENROU, one
IEEEVC GENCLS, nine IEEET1, one GAST, three TGOV1, two IEESGO and three IEEEG1
(mapped through the existing TCDR adapter). Both arms initialize 28 actual
active machine/controller owners. Family owners are distinct concrete adapter
classes before initialization, with identical entered primitive data.

There are 48 nonempty original channels: four dynamic machines times seven,
five classical-machine fields, and five buses times three. Classical Bus39 has
no EFD/IFD table entries; zero channels are not fabricated. Each channel retains
204 records: 201 nominal 50 ms points, application POST at 1 s, and clearing
PRE/POST at 1.07 s between nominal output points. Integration remains on the
original 5 ms grid; output decimation does not remove those event sides.

## Shared API and model mapping

```text
Original RAW + SEQ + full DYR
  -> public explicit immutable import selection
  -> existing native or Family machine/controller factories
  -> original retained solver initialization and Modified Euler
  -> original Bus28 event and standard monitor tables
  -> all 48 channels / 204 records
  -> exact native/Family bits, times, indices and measured flags
```

OriginalIeee39FullModelProfile owns the original settings, exact input hashes,
actual cold/initialized roster, complete channel inventory and bounded optional
exports. It reuses the existing fixture-root location and common loader/factory
interfaces. OriginalIeee39FullModelNativeFamilyPortTest compares both fresh arms
and checks that a detached one-value corruption is detected. Neither modifies
accepted inputs/results or repeats a simulation for the counterfactual.

The earlier cold factory map remains in java-first-original-ieee39-qualification.md.
Existing OnlyGen helpers, 41-by-403 receipt and numerical settings remain unchanged.
No Core production equation, integration default, source schema or factory data
changes are introduced by these two test files.

## Executed evidence and reproduction

One selected JUnit method passes on the frozen actual Maven runtime:
OriginalIeee39FullModelNativeFamilyPortTest#originalFullModelFiveMillisecondTenSecondProfilePreservesAllFortyEightActualChannels.
All 48-by-204 paired values, raw time bits, record indices and measured flags
match exactly; both arms assert 28 initialized owners. The detached corruption
control passes. Receipt: Core
.verification-build/original-ieee39-full-model-port-run-v1/receipt.json.
The same selected method also passes the ordinary offline Maven gate with zero
failures/errors/skips, using the installed Core 1.6.2 dependency. Receipt:
`.verification-build/original-ieee39-full-model-port-maven-v1/receipt.json`.
Its `delivery-proof.json` confirms every channel/value/time bit/index/flag in
both arms is identical to the run on current tested Maven Core classes. No
model catalog or full suite executed, and no artifact was installed by either
test run. These sources and this evidence map form one atomic tested slice.

This maintained test is self-contained from normal module fixture paths; it
requires no opt-in flag, private cached reference or resource-manifest properties.
Optional interpss.ieee39FullModelPort.evidence controls diagnostic exports only,
with a 16 MiB file bound and 2 GiB disk reserve.

```text
mvn -B -pl ipss.test.plugin.core -am "-Dtest=OriginalIeee39FullModelNativeFamilyPortTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

The physical FullModel arm remains pending. OnlyGen physical comparisons retain
the original default-reference failure; later converged-reference diagnostic
passes do not replace that reference or settle its acceptance policy. The eight
external flat/fault tuples, unavailable independent reference, historical strict
ME failures, 170/172 policy and allocation/performance/release gates remain separate.
