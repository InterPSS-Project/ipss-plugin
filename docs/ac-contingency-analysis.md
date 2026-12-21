# AC contingency analysis

Build Plugin against a matching Core revision that contains `AcContingencyAnalyzer`.
`base` is the intact `AclfNetwork` before any contingency is applied. The AC
load flow writes the solution back to that network. If you already have a
solved network, pass it directly to `withNetwork(base)` and keep it read-only during
the batch. Otherwise, load and solve the RAW case first.

The example uses a shared load-flow profile and requires settled base controls.
The analyzer itself checks `base.isLfConverged()` before running the cases.
By default, it uses one worker and enables adaptive recovery.

```java
import com.interpss.core.LoadflowAlgoObjectFactory;
import com.interpss.core.aclf.AclfNetwork;
import org.interpss.fadapter.psse.PSSEDirectParser;
import org.interpss.plugin.aclf.config.AclfRunConfigRec;
import org.interpss.plugin.contingency.ParallelAclfContingencyAnalyzer;

AclfNetwork base = new PSSEDirectParser().parse("study.raw");
var profile = AclfRunConfigRec.loadAclfRunConfig("config.json");
var loadflow = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base);
profile.applyTo(loadflow);
if (!loadflow.loadflow() || !loadflow.getTerminationReport().controlsSettled()) {
    throw new IllegalStateException("Base did not settle " + loadflow.getTerminationReport());
}

var report = ParallelAclfContingencyAnalyzer.withNetwork(base)
        .loadflowProfile(profile)
        .loadConFile("study.con")
        .loadMonFile("study.mon")
        .loadSubFile("study.sub")
        .parallelism(4)
        .adaptiveRecovery(true)
        .run();
```

`run()` returns an `AcContingencyReport`. See [Reading the report](#reading-the-report)
for examples that use the `report` variable above.

All three file methods accept a string or a `Path`. The files are read by
`run()`, so their order in the chain does not matter. Supply the SUB file when
the MON file references named systems. For individual branch and bus selections
and interfaces alone, omit `.loadSubFile(...)`. Omit both monitoring files for solve
status and diagnostics only. To use default settings, omit the three lines
that reference `profile`. Handle or propagate `InterpssException` and `IOException`.
Unrecognized actions, unresolved outage equipment,
missing case terminators and duplicate case IDs fail before the batch starts.
When a branch is switched repeatedly, its last command determines its final state.

`ParallelAclfContingencyAnalyzer` is the Plugin entry point for Java and Python.
It extends Core's `AcContingencyAnalyzer` and accepts a Core study via
`analyze(study)`. Core owns serial and parallel execution. Plugin adds file
parsing, profile handling and the existing constructor and batch methods.
Options supplied to a legacy call apply only to that call.

## Monitor selections

A MON file can select individual buses and branches, internal branches, breakers,
ties and directed MW interfaces. For example, the following file uses a named
system defined in the SUB file.

```text
MONITOR VOLTAGE RANGE SYSTEM 'North' 0.95 1.05
MONITOR VOLTAGE RANGE BUS 2 0.98 1.02
MONITOR BRANCHES IN SYSTEM 'North'
MONITOR TIES FROM SYSTEM 'North'
MONITOR BRANCH FROM BUS 1 TO BUS 2 CKT 1
MONITOR INTERFACE 'North export' RATING 120 MW
    BRANCH FROM BUS 2 TO BUS 3 CKT 1
END
END
```

```text
SUBSYSTEM 'North'
    BUSES 1 2
END
END
```

- The adapter resolves selections against the solved base. Overlapping voltage
  ranges use their intersection. Internal three-winding star buses are excluded
  from voltage monitoring. Repeated branch selections count once.
- File-based branch monitoring uses rating 1 for the base and rating 2 for
  contingencies, falling back to rating 1 if rating 2 is unavailable. Transformer
  loading uses MVA and other branches use current. When the applicable rating
  is absent, power is recorded, loading percent is `NaN` and no overload is raised.
- `measurements().interfaces()` gives the signed MW sum at the terminals named
  first in each member record. Inactive members contribute zero. The absolute
  sum is compared with the interface rating. Unresolved members are listed in
  `unresolvedMembers()` and the interface total is `NaN` for incomplete groups.
- Unsupported directives, unknown systems, missing standalone equipment and empty
  monitor selections fail before the batch starts. Use only one source of monitors.

To specify limits in Java, replace both file selections with `.monitors(monitors)`
using the network's actual IDs and limits.

```java
import java.util.List;
import com.interpss.core.algo.contingency.aclf.AcMonitoring;

var monitors = new AcMonitoring(
        List.of(new AcMonitoring.Bus("Bus2", .95, 1.05, .05)),
        List.of(new AcMonitoring.Branch("Bus1->Bus2(1)", 100, 120, AcMonitoring.Basis.CURRENT)));
```

For a bus monitor, the three-argument form applies the same voltage range before
and after the outage. The optional fourth argument limits the voltage drop in pu.
For separate ranges use `Bus(id, baseMin, baseMax, postMin, postMax, maxDrop)`.

## Core studies without files

```java
import java.util.List;
import com.interpss.core.algo.contingency.aclf.AcContingencyAnalyzer;
import com.interpss.core.algo.contingency.aclf.AcContingencyStudy;
import com.interpss.core.contingency.definition.*;

var trip = new ContingencyDefinition("outage-1", List.of(new ContingencyAction(
        ContingencyObjectType.BRANCH, ContingencyActionType.OPEN, "Bus2->Bus3(1)")));
var study = new AcContingencyStudy(List.of(trip), monitors);
var report = new AcContingencyAnalyzer(base).parallelism(4).analyze(study);
```

Generic definitions support branch OPEN and CLOSE. For compound AC cases
including bus, device or DC-link changes, use `analyzeOutages(outages, monitors)`
with resolved `AclfMultiOutage` objects. The CON adapter uses this same path.

## Reading the report

Both entry points return `com.interpss.core.algo.contingency.aclf.AcContingencyReport`.
The report keeps the selected measurements and solver results without retaining
a network copy for every outage. The examples below continue from `report` above.

| Accessor | What it returns |
| --- | --- |
| `report.base()` | Intact voltages, branch and interface flows, and base violations |
| `report.cases()` | Cases in input order, keyed by CON label or Core contingency name |
| `row.terminationReport()` | Solver status, iteration count, mismatch, tolerance and control details |
| `row.reportStatus()` | Planning classification, which can include a near solution |
| `row.diagnostics()` | Severity, code, object ID and message for each diagnostic |
| `row.solveNanos()` | Elapsed solve time for that case, including retries, before monitoring |
| `row.measurements()` | The same measurement fields as `report.base()`, after the outage |
| `report.worstViolations()` | Worst case and occurrence count for each element and limit type |

### Count converged cases and investigate failures

Use `equationsConverged()` for the electrical pass rate. A case with unsettled
controls can still meet the power mismatch tolerance. A planning classification
of `TREATED_AS_CONVERGED` does not change the solver result.

```java
var cases = report.cases();
long electrical = cases.values().stream()
        .filter(c -> c.terminationReport().equationsConverged()).count();
long settled = cases.values().stream()
        .filter(c -> c.terminationReport().controlsSettled()).count();
System.out.printf("Cases %d, electrically converged %d, controls settled %d%n",
        cases.size(), electrical, settled);

cases.forEach((id, c) -> {
    var t = c.terminationReport();
    if (!t.controlsSettled()) {
        System.out.printf("%s  %s  iterations %d  max P/Q %.6g pu  tolerance %.6g pu  %.3f s%n",
                id, t.status(), t.iteration(), t.maxEquationMismatchPu(),
                t.tolerancePu(), c.solveNanos() / 1e9);
        t.unsettledControlDetails().forEach(System.out::println);
    }
    c.diagnostics().forEach(d -> System.out.printf("%s  %s  %s  %s  %s%n",
            id, d.severity(), d.code(), d.objectId(), d.message()));
});
```

For the buses with the largest active and reactive residuals, use
`t.maxPBusId()` with `t.maxPpu()` and `t.maxQBusId()` with `t.maxQpu()`.
The auxiliary equation residual is available separately in
`t.maxAuxiliaryMismatchPu()`. Parallel cases overlap, so summing
`solveNanos()` does not give the batch wall time.

### Compare one case with the base

This example picks the first case. To select a specific contingency, assign
its exact label to `caseId`, for example `String caseId = "outage-1";`.
Use the network's bus and branch IDs for individual lookups.

```java
String caseId = report.cases().keySet().iterator().next();
var row = report.cases().get(caseId);
if (row == null) throw new IllegalArgumentException("Unknown case " + caseId);
var before = report.base();
var after = row.measurements();

System.out.printf("%s  solver %s  planning %s%n",
        caseId, row.terminationReport().status(), row.reportStatus());
after.voltagePu().entrySet().stream()
        .min(java.util.Map.Entry.comparingByValue())
        .ifPresent(bus -> {
            Double v0 = before.voltagePu().get(bus.getKey());
            System.out.printf("Lowest voltage %s  %.5f pu%n", bus.getKey(), bus.getValue());
            if (v0 != null) System.out.printf("Base %.5f pu  drop %.5f pu%n",
                    v0, v0 - bus.getValue());
        });
```

For a named bus use `after.voltagePu().get("Bus2")`. An absent key returns
`null`. Offline elements and lines with offline terminal buses are omitted.
An empty measurement set can mean no monitors were selected, the electrical
solve failed, or monitoring failed. Check `row.diagnostics()` for
`MONITORING_FAILED` before interpreting an empty violation list as a clean case.

### Extract branch and interface flows

The next examples use `after` from the selected case. This finds the most
heavily loaded rated branch. For a known branch use
`after.flows().get("Bus1->Bus2(1)")` and check for `null`.

```java
after.flows().entrySet().stream()
        .filter(e -> Double.isFinite(e.getValue().loadingPercent()))
        .max(java.util.Comparator.comparingDouble(e -> e.getValue().loadingPercent()))
        .ifPresent(e -> {
            var flow = e.getValue();
            System.out.printf("%s  %.2f%%  basis %s  rating %.1f MVA  limiting end %s%n",
                    e.getKey(), flow.loadingPercent(), flow.basis(), flow.ratingMva(),
                    flow.fromLimiting() ? "FROM" : "TO");
            System.out.printf("From %.2f MW  %.2f Mvar  %.2f MVA%n",
                    flow.from().mw(), flow.from().mvar(), flow.from().mva());
            System.out.printf("To   %.2f MW  %.2f Mvar  %.2f MVA%n",
                    flow.to().mw(), flow.to().mvar(), flow.to().mva());
        });

after.interfaces().forEach((id, flow) -> {
    if (flow.unresolvedMembers().isEmpty()) {
        System.out.printf("%s  %.2f MW  limit %.2f MW  %.2f%%%n",
                id, flow.mw(), flow.ratingMw(), flow.loadingPercent());
    } else {
        System.out.printf("%s  missing members %s%n", id, flow.unresolvedMembers());
    }
});
```

MW and Mvar are signed injections into the branch at each end. MVA loading
uses the larger terminal magnitude. Current loading compares the larger
terminal MVA divided by its own pu voltage against the nominal-voltage rating.

### List violations and find the worst outages

`after.violations()` covers the selected case. Use `before.violations()` for
the intact network. Voltage magnitudes and drops are in pu. Branch and
interface overloads are percentages of the applicable rating.

```java
for (var v : after.violations()) {
    String unit = switch (v.limit()) {
        case OVERLOAD, INTERFACE_OVERLOAD -> "%";
        default -> "pu";
    };
    System.out.printf("%s  %s  %s  actual %.4f %s  limit %.4f %s%n",
            caseId, v.id(), v.limit(), v.actual(), unit, v.threshold(), unit);
}

for (var worst : report.worstViolations()) {
    var v = worst.violation();
    System.out.printf("%s  %s  worst case %s  affected cases %d  actual %.4f  limit %.4f%n",
            v.id(), v.limit(), worst.caseId(), worst.count(), v.actual(), v.threshold());
}
```

Only values strictly outside the limits count. The summary includes violations
that already existed in the base if they also occur after an outage. The base
itself contributes no count. The first input case wins ties for the largest
excess. A single case can violate multiple limits. To count distinct affected
cases, count the rows with a nonempty violation list.
