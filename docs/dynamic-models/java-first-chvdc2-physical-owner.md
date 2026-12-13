# CHVDC2 consistent conducting profile through the Core physical engine

Plugin retains record import at its boundary; the physical row, equations,
accepted histories, Norton injections and shared network epochs live in Core.
This profile requires an explicit electrical policy. Existing constructors do
not admit an active CHVDC2 marker as an implicit new-engine implementation.

```java
var engine = new FamilyDStab(network, NetworkSolver.Backend.SPARSE, 0.0005,
        NetworkIteration.converged(80, 1e-10), 16, FamilyNumerics.ordinary(),
        LccElectricalPolicy.CONSISTENT_HELD_GAMMA_CONDUCTING_RL);
```

The selected CHVDC2U1 flags 0/1/1, C=0 profile has 16 real Modified Euler states:
measurement filters, order/error lags, AC limiters, current PI/angle lags, RAML
washout and physical RL current. Accepted/working 15-cell finite histories retain
the source BINARY32 protection clock and exact acceptance/revision identities.
The immutable row does not retain source, network or native-runtime callbacks.

Both AC and DC faces use the same current and declared held-gamma epoch. Literal
line/smoothing R/L, converter copper losses and stored magnetic energy form an
explicit conservation identity. This separately named policy is not native
NATIVE_MODEL/ten-stage STORE or legacy electrical equivalence. Short requests,
nonpositive current, unsupported capacitive/flag/lag variants and mixed observed
owners reject. The native legacy boundary-power mismatch remains documented in
the Core model documentation; it is not silently corrected in imported models.

The integration fixture genuinely imports the Kundur RAW equipment. Its retained
recipe deactivates Bus8 and attaches four GENCLS H=99999 records. The unchanged 48
CHV constants and marker are attached programmatically AFTER solved load flow.
These tests provide actual RAW/link/bus identity coverage, not native CHV DYR
decoding/import coverage. Converter physical V/A, detailed signed power units,
system bases and aggregate external-power replacement are certified by Core.
Ordinary busload is never reduced a second time.

`Chvdc2ConsistentPhysicalEngineTest` contains two public API checks:

* `actualImportedTerminalsColdPowerAndTwentyNominalSteps` checks explicit-option
  admission, initial PQ, independent original branch/shunt/load KCL, nominal
  equilibrium and converter/R/L energy accounting.
* `conductingFaultEnergyRollbackNoopsAndSourcePoisonReplay` exercises a material
  j5 pu fault/clear, same-time/no-op handling, actual predictor-stage energy
  quadrature, late whole-step rollback and exact public replay after original
  source/equipment/base/phasor poisoning.

The shared LCC integration gate also reruns the six affected CDC public API
methods because the common cold roster/FD facade changed. It compiles only these
Plugin helpers and the two unchanged PSSE adapter mains against the actual tested
Core JAR; no Core source overlay is permitted. Runtime origins/class payloads,
dependencies and original RAW bytes are checked before/after. Historical failed
observer, compilation and allocation probes remain retained separately; no
physical threshold or source law was loosened to admit them.

Run the selected Plugin class from the repository root with the matching tested
Core artifact installed:

```text
mvn -B -pl ipss.test.plugin.core -am -Dtest=Chvdc2ConsistentPhysicalEngineTest -Dsurefire.failIfNoSpecifiedTests=false test
```

This bounded profile does not qualify all CHVDC2 variants, shorted operation,
native numerical equivalence or default admission. Core's model block diagram,
state/history maps and complete physical policy are in
`docs/dynamic-models/java-first-engine-chvdc2-consistent.md` in the Core checkout.

The final actual-JAR gate uses Core commit `cad18943396b7e945531a0184990c29bddbc38ce` (JAR SHA-256 `9ebefc919fc3c30a0869340bd2d16fdaaacd3623ca76a74a6eab851e19cfd903`). All eight selected Plugin methods pass; all 28 checked Core origins and the complete 4,950-class payload match the tested JAR. No Core source overlay is present. The original RAW, compiled Plugin source inputs, dependencies and Core test artifacts remain unchanged. This is functional qualification of the stated profile, with no timing claim.
