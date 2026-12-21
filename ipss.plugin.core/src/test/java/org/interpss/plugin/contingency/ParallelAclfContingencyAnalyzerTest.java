package org.interpss.plugin.contingency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.plugin.aclf.config.AclfRunConfigRec;
import org.interpss.plugin.contingency.result.AclfContingencyResultContainer;
import org.interpss.plugin.contingency.result.AclfContingencyResultRec;
import org.interpss.plugin.contingency.aux_fmt.mapper.AclfNetworkAuxBranchResolver;
import com.interpss.core.contingency.definition.ContingencyAction;
import com.interpss.core.contingency.definition.ContingencyActionType;
import com.interpss.core.contingency.definition.ContingencyDefinition;
import com.interpss.core.contingency.definition.ContingencyObjectType;
import org.interpss.plugin.contingency.util.AclfContingencyDefinitionHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.interpss.common.exp.InterpssException;
import com.interpss.core.AclfContingencyObjectFactory;
import com.interpss.core.CoreObjectFactory;
import com.interpss.core.LoadflowAlgoObjectFactory;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfGenCode;
import com.interpss.core.aclf.AclfLoadCode;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.algo.AcPowerMismatchSummary;
import com.interpss.core.algo.LoadflowTerminationReport;
import com.interpss.core.algo.LoadflowTerminationReport.Status;
import com.interpss.core.algo.LoadflowAlgorithm;
import com.interpss.core.algo.LoadflowAlgorithmInitializer;
import com.interpss.core.algo.contingency.aclf.AcContingencyReportStatus;
import com.interpss.core.algo.contingency.aclf.AcMonitoring;
import com.interpss.core.algo.contingency.aclf.AcContingencyAnalyzer;
import com.interpss.core.algo.contingency.aclf.AcContingencyStudy;
import com.interpss.opf.OpfBranch;
import com.interpss.opf.OpfBus;
import com.interpss.opf.OpfNetwork;
import com.interpss.opf.OpfObjectFactory;

class ParallelAclfContingencyAnalyzerTest {
    @BeforeAll
    static void initializeCore() {
        IpssCorePlugin.init();
    }

    @Test
    void constructorAndFluentFactorySupportCoreStudiesAndKeepLegacyOptionsLocal() throws Exception {
        var base = createAclfTriangle();
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base).loadflow());
        var branch = base.getBranchList().getFirst();
        var trip = new ContingencyDefinition("trip", List.of(new ContingencyAction(
                ContingencyObjectType.BRANCH, ContingencyActionType.OPEN, branch.getId())));
        var study = new AcContingencyStudy(List.of(trip),
                new AcMonitoring(List.of(new AcMonitoring.Bus("Bus2", .9, 1.1)), List.of()));
        var plugin = new ParallelAclfContingencyAnalyzer<AclfContingencyResultRec>(base);
        List<AcContingencyAnalyzer> analyzers = List.of(plugin, ParallelAclfContingencyAnalyzer.withNetwork(base));
        for (AcContingencyAnalyzer analyzer : analyzers) {
            analyzer.configureLoadflow(algorithm -> algorithm.setTolerance(.0002));
            var result = analyzer.analyze(study).cases().get("trip");
            assertTrue(result.successful());
            assertTrue(result.measurements().voltagePu().containsKey("Bus2"));
            assertEquals(.0002, result.terminationReport().tolerancePu(), 1e-12);
        }

        var config = new AclfContingencyConfig();
        config.setTolerance(.003);
        var outage = AclfContingencyObjectFactory.createAclfMultiOutage("trip");
        outage.getOutageEquips().add(AclfContingencyObjectFactory.createAclfBranchOutage(branch));
        var legacy = plugin.analyzeOutages(List.of(outage), config, false, false);
        assertEquals(.003, legacy.getCAResults().get("trip").getTerminationReport().tolerancePu(), 1e-12);
        assertEquals(.0002, plugin.analyze(study).cases().get("trip").terminationReport().tolerancePu(), 1e-12);
    }

    @Test
    void fluentConStudyMatchesSerialAndParallelWithoutChangingBase(@TempDir Path dir) throws Exception {
        var base = createAclfTriangle();
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base).loadflow());
        var voltage = base.getBus("Bus2").getVoltage();
        var file = Files.writeString(dir.resolve("study.con"), """
                CONTINGENCY 'z-first'
                OPEN BRANCH FROM BUS 1 TO BUS 2 CKT 1
                END
                CONTINGENCY 'a-second'
                OPEN BRANCH FROM BUS 2 TO BUS 3 CKT 1
                END
                END
                """);
        ParallelAclfContingencyAnalyzer<AclfContingencyResultRec> analyzer =
                ParallelAclfContingencyAnalyzer.withNetwork(base).loadConFile(file.toString())
                        .parallelism(4).adaptiveRecovery(true);
        var parallel = analyzer.run();
        var serial = ParallelAclfContingencyAnalyzer.withNetwork(base).loadConFile(file.toString())
                .parallelism(1).adaptiveRecovery(true).run();

        assertEquals(List.of("z-first", "a-second"), List.copyOf(parallel.cases().keySet()));
        parallel.cases().forEach((id, result) -> {
            assertTrue(result.successful(), () -> result.diagnostics().toString());
            var reference = serial.cases().get(id);
            assertTrue(reference.successful());
            assertEquals(reference.terminationReport().maxPpu(), result.terminationReport().maxPpu(), 1e-12);
            assertEquals(reference.terminationReport().maxQpu(), result.terminationReport().maxQpu(), 1e-12);
        });
        assertTrue(base.isLfConverged());
        assertEquals(voltage, base.getBus("Bus2").getVoltage());
        assertTrue(base.getBranchList().stream().allMatch(AclfBranch::isActive));
    }

    @Test
    void monFileMatchesExplicitMonitorsInSerialAndParallel(@TempDir Path dir) throws Exception {
        var base = createAclfTriangle();
        var line = base.getBranch("Bus2", "Bus3", "1");
        line.setRatingMva1(150);
        line.setRatingMva2(10);
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base).loadflow());
        var con = Files.writeString(dir.resolve("cases.con"), """
                CONTINGENCY 'load-transfer'
                OPEN BRANCH FROM BUS 1 TO BUS 2 CKT 1
                END
                CONTINGENCY 'trip'
                OPEN BRANCH FROM BUS 2 TO BUS 3 CKT 1
                END
                END
                """);
        var mon = Files.writeString(dir.resolve("elements.mon"), """
                monitor voltage range bus 2 0.90 0.95
                MONITOR BRANCH FROM BUS 3 TO BUS 2 CIRCUIT '1' / reverse
                END
                """);
        var manual = new AcMonitoring(List.of(new AcMonitoring.Bus("Bus2", .90, .95)),
                List.of(new AcMonitoring.Branch(line.getId(), 150, 10, AcMonitoring.Basis.CURRENT)));
        var expected = ParallelAclfContingencyAnalyzer.withNetwork(base).loadConFile(con).monitors(manual).run();
        var actual = ParallelAclfContingencyAnalyzer.withNetwork(base).loadConFile(con.toString()).loadMonFile(mon.toString())
                .parallelism(2).adaptiveRecovery(true).run();
        assertEquals(expected.base(), actual.base());
        assertEquals(expected.worstViolations(), actual.worstViolations());
        actual.cases().forEach((id, row) -> {
            assertTrue(row.successful());
            assertEquals(expected.cases().get(id).measurements(), row.measurements());
        });
        assertTrue(actual.cases().get("load-transfer").measurements().flows().get(line.getId()).overloaded());
        assertTrue(actual.cases().get("trip").measurements().flows().isEmpty());
    }

    @Test
    void monFileExpandsSubsystemsAndKeepsDirectedInterfaces(@TempDir Path dir) throws Exception {
        var base = createAclfTriangle();
        for (int i = 1; i <= 3; i++) base.getBus("Bus" + i).setNumber(i);
        var internal = base.getBranch("Bus1", "Bus2", "1");
        var tie = base.getBranch("Bus2", "Bus3", "1");
        tie.setRatingMva1(160);
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base).loadflow());
        var con = Files.writeString(dir.resolve("study.con"), """
                CONTINGENCY 'trip'
                OPEN BRANCH FROM BUS 1 TO BUS 2 CKT 1
                END
                END
                """);
        var sub = Files.writeString(dir.resolve("areas.sub"), """
                SUBSYSTEM 'North area'
                BUSES 1 2
                END
                END
                """);
        var mon = Files.writeString(dir.resolve("areas.mon"), """
                MONITOR BRANCHES IN SYSTEM 'North area'
                MONITOR TIES FROM SYSTEM 'North area'
                MONITOR VOLTAGE RANGE SUBSYSTEM 'North area' .9 1.1
                MONITOR VOLTAGE RANGE BUS 2 .95 .96
                MONITOR INTERFACE 'reverse' RATING 1 MW
                BRANCH FROM BUS 3 TO BUS 2 CKT 1
                BRANCH FROM BUS 1 TO BUS 2
                END
                MONITOR INTERFACE 'partial' RATING 10 MW
                BRANCH FROM BUS 3 TO BUS 2
                BRANCH FROM BUS 1 TO BUS 99
                END
                END
                """);
        var study = ParallelAclfContingencyAnalyzer.withNetwork(base).loadMonFile(mon).loadConFile(con);
        assertThrows(IllegalArgumentException.class, study::run);
        var report = study.loadSubFile(sub.toString()).run();
        assertEquals(3, report.base().flows().size());
        assertTrue(Double.isNaN(report.base().flows().get(internal.getId()).loadingPercent()));
        assertEquals(java.util.Set.of("Bus1", "Bus2"), report.base().voltagePu().keySet());
        var after = report.cases().get("trip").measurements();
        assertEquals(2, after.flows().size());
        assertEquals(160, after.flows().get(tie.getId()).ratingMva());
        assertEquals(after.flows().get(tie.getId()).to().mw(), after.interfaces().get("reverse").mw(), 1e-10);
        assertTrue(after.interfaces().get("reverse").overloaded());
        assertTrue(Double.isNaN(after.interfaces().get("partial").mw()));
        assertEquals(1, after.interfaces().get("partial").unresolvedMembers().size());
        assertTrue(after.violations().stream().anyMatch(v -> v.id().equals("Bus2") && v.threshold() == .96));
    }

    @Test
    void rejectsMissingOrPartialMonitorSelections(@TempDir Path dir) throws Exception {
        var base = createAclfTriangle();
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base).loadflow());
        var con = Files.writeString(dir.resolve("study.con"),
                "CONTINGENCY 'trip'\nOPEN BRANCH FROM BUS 1 TO BUS 2 CKT 1\nEND\nEND\n");
        var file = dir.resolve("study.mon");
        var study = ParallelAclfContingencyAnalyzer.withNetwork(base).loadConFile(con).loadMonFile(file);
        assertThrows(java.io.IOException.class, study::run);
        Files.writeString(file, "/ no monitor selections\nEND\n");
        assertThrows(IllegalArgumentException.class, study::run);
        for (String bad : List.of("MONITOR UNKNOWN", "MONITOR BRANCH FROM BUS 1 TO BUS 2 CKT",
                "MONITOR BRANCH FROM BUS 1 TO BUS 99", "MONITOR VOLTAGE RANGE BUS 99 .95 1.05",
                "MONITOR INTERFACE 'unfinished' RATING 10 MW\nBRANCH FROM BUS 2 TO BUS 3")) {
            Files.writeString(file, "MONITOR VOLTAGE RANGE BUS 2 .95 1.05\n" + bad + "\n");
            assertThrows(IllegalArgumentException.class, study::run, bad);
        }
        var sub = Files.writeString(dir.resolve("study.sub"), "SYSTEM 'valid'\nBUS 2\nEND\nEND\n");
        Files.writeString(file, "MONITOR TIES FROM SYSTEM unknown\nEND\n");
        study.loadSubFile(sub);
        assertThrows(IllegalArgumentException.class, study::run);
        Files.writeString(file, "MONITOR TIES FROM SYSTEM valid\nEND\n");
        Files.writeString(sub, "SYSTEM 'valid'\nBUS 2\nAREA invalid\nEND\n");
        assertThrows(IllegalArgumentException.class, study::run);
        Files.writeString(sub, "SYSTEM 'valid'\nBUS 2\nEND\n");
        study.monitors(new AcMonitoring(List.of(new AcMonitoring.Bus("Bus1", .9, 1.1)), List.of()));
        assertThrows(IllegalArgumentException.class, study::run);
    }

    @Test
    void fluentStudyMonitorsCompoundOutage(@TempDir Path dir) throws Exception {
        var base = createAclfTriangle();
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base).loadflow());
        var file = Files.writeString(dir.resolve("compound.con"), """
                CONTINGENCY 'compound'
                CLOSE BRANCH FROM BUS 2 TO BUS 1 CK 1
                OPEN BRANCH FROM BUS 1 TO BUS 2 CKT 1
                SET BUS 2 SHUNT TO 0.00 MVAR
                END
                END
                """);
        String trip = base.getBranch("Bus1", "Bus2", "1").getId();
        String line = base.getBranch("Bus2", "Bus3", "1").getId();
        var monitors = new AcMonitoring(List.of(new AcMonitoring.Bus("Bus2", 0, .5)),
                List.of(new AcMonitoring.Branch(trip, 100, 110), new AcMonitoring.Branch(line, 100, .01)));
        var report = ParallelAclfContingencyAnalyzer.withNetwork(base).loadConFile(file).monitors(monitors).run();
        var result = report.cases().get("compound");
        assertTrue(result.successful(), () -> result.diagnostics().toString());
        assertTrue(report.base().flows().containsKey(trip));
        assertFalse(result.measurements().flows().containsKey(trip));
        assertTrue(result.measurements().flows().get(line).overloaded());
        assertTrue(result.measurements().voltagePu().get("Bus2") > .5);
        assertEquals(2, report.worstViolations().size());
    }

    @Test
    void fluentStudyRejectsIncompleteCasesBeforeSolving(@TempDir Path dir) throws Exception {
        var base = createAclfTriangle();
        var file = dir.resolve("study.con");
        var study = ParallelAclfContingencyAnalyzer.withNetwork(base);
        assertThrows(IllegalArgumentException.class, () -> study.parallelism(0));
        assertThrows(IllegalStateException.class, study::run);
        study.loadConFile(file.toString());
        assertThrows(IllegalStateException.class, study::run);
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(base).loadflow());
        assertThrows(java.io.IOException.class, study::run);
        Files.writeString(file, "COM no contingencies\nEND\n");
        assertThrows(IllegalArgumentException.class, study::run);
        for (String badAction : List.of("UNKNOWN ACTION", "OPEN BRANCH FROM BUS 2 TO BUS 99 CKT 1",
                "IGNORE OPEN BUS 2", "OPEN BRANCH FROM BUS 2 TO BUS 3 CK 99", "OPEN BRANCH FROM BUS 2 TO BUS 3 CKT")) {
            Files.writeString(file, """
                    CONTINGENCY 'compound'
                    OPEN BRANCH FROM BUS 1 TO BUS 2 CKT 1
                    %s
                    END
                    """.formatted(badAction));
            var error = assertThrows(IllegalArgumentException.class, study::run);
            assertTrue(error.getMessage().contains("compound"));
        }
        Files.writeString(file, "CONTINGENCY 'incomplete'\nOPEN BUS 2\n");
        assertThrows(IllegalArgumentException.class, study::run);
    }

    @Test
    void reportsUnsettledAndEligibleNearSolutionsForPlanning() {
        var unsettled = new AclfContingencyResultRec(false, new LoadflowTerminationReport(
                Status.CONTROLS_UNSETTLED, 6, 0.003, 0.001, "load", 0.002, "load",
                0, 1, List.of("SHUNT|load")));
        var near = new AclfContingencyResultRec(false, new LoadflowTerminationReport(
                Status.MAX_ITERATIONS, 6, 0.003, 0.004, "load", 0.002, "load",
                0, 0, List.of(), new AcPowerMismatchSummary(0.4, 0.2, 1.1)));
        var excessiveSystemMismatch = new AclfContingencyResultRec(false, new LoadflowTerminationReport(
                Status.MAX_ITERATIONS, 6, 0.003, 0.004, "load", 0.002, "load",
                0, 0, List.of(), new AcPowerMismatchSummary(0.4, 0.2, 5.1)));
        var results = new AclfContingencyResultContainer<>(
                Map.of("unsettled", unsettled, "near", near, "non-converged", excessiveSystemMismatch),
                0, 3, 0);

        assertEquals(AcContingencyReportStatus.CONTROLS_UNSETTLED, unsettled.reportStatus());
        assertEquals(List.of("SHUNT|load"), unsettled.getTerminationReport().unsettledControlDetails());
        assertEquals(AcContingencyReportStatus.TREATED_AS_CONVERGED, near.reportStatus());
        assertEquals(Status.MAX_ITERATIONS, near.getTerminationReport().status());
        assertFalse(excessiveSystemMismatch.isReportable());
        assertEquals(2, results.getReportableCaseCount());
        assertEquals(0, results.getTotalSuccessCount());
    }

    @Test
    void typedOutagesInheritTheImportedProfileAndPreserveSourceAndOrder() throws Exception {
        AclfNetwork network = createAclfTriangle();
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(network).loadflow());
        network.getExtraInfo().put(LoadflowAlgorithmInitializer.NETWORK_EXTRA_INFO_KEY,
                (LoadflowAlgorithmInitializer) (algorithm, workingCase) -> {
                    algorithm.setInitBusVoltage(false);
                    algorithm.setMaxIterations(40);
                    algorithm.setTolerance(0.002);
                });
        var first = AclfContingencyObjectFactory.createAclfMultiOutage("z-first");
        first.getOutageEquips().add(AclfContingencyObjectFactory.createAclfBranchOutage(
                network.getBranchList().get(0)));
        var second = AclfContingencyObjectFactory.createAclfMultiOutage("a-second");
        second.getOutageEquips().add(AclfContingencyObjectFactory.createAclfBranchOutage(
                network.getBranchList().get(1)));
        var config = new AclfContingencyConfig();
        config.setParallelism(2);
        var analyzer = new ParallelAclfContingencyAnalyzer<AclfContingencyResultRec>(network);
        assertTrue(config.isOrderedBatchLu());
        for (boolean parallel : List.of(false, true)) {
            // This triangle has no augmented replay factors. Batch preparation must fall back cleanly.
            config.setOrderedBatchLu(parallel);
            var result = analyzer.analyzeOutages(List.of(first, second), config, parallel, true);
            assertEquals(List.of("z-first", "a-second"), new ArrayList<>(result.getCAResults().keySet()));
            assertEquals(2, result.getTotalSuccessCount(), () -> result.getDiagnostics().toString());
            for (var entry : result.getCAResults().values()) {
                assertTrue(entry.getSolveNanos() > 0);
                assertEquals(0.002, entry.getTerminationReport().tolerancePu(), 1e-12);
            }
        }
        assertTrue(network.isLfConverged());
        assertTrue(network.getBranchList().stream().allMatch(AclfBranch::isActive));
    }

    @Test
    void sharedLoadflowProfileReachesTypedOutagesAndPreservesExplicitStudyOverrides() throws Exception {
        AclfNetwork network = createAclfTriangle();
        assertTrue(LoadflowAlgoObjectFactory.createLoadflowAlgorithm(network).loadflow());
        network.getExtraInfo().put(LoadflowAlgorithmInitializer.NETWORK_EXTRA_INFO_KEY,
                (LoadflowAlgorithmInitializer) (algorithm, workingCase) -> {
                    algorithm.setInitBusVoltage(false);
                    algorithm.setMaxIterations(40);
                    algorithm.setTolerance(0.002);
                });
        var outage = AclfContingencyObjectFactory.createAclfMultiOutage("shared-profile");
        outage.getOutageEquips().add(AclfContingencyObjectFactory.createAclfBranchOutage(
                network.getBranchList().getFirst()));
        var analyzer = new ParallelAclfContingencyAnalyzer<AclfContingencyResultRec>(network);
        var config = new AclfContingencyConfig();

        config.setLoadflowProfile(AclfRunConfigRec.fromJson("{\"schemaVersion\":1}"));
        var inherited = analyzer.analyzeOutages(List.of(outage), config, false, true);
        assertEquals(1, inherited.getTotalSuccessCount(), () -> inherited.getDiagnostics().toString());
        assertEquals(0.002, inherited.getCAResults().get("shared-profile").getTerminationReport().tolerancePu(), 1e-12);

        var profile = AclfRunConfigRec.fromJson("{\"schemaVersion\":1,\"tolerance\":0.1,\"tolUnitType\":\"mVA\"}");
        config.setLoadflowProfile(profile);
        profile.tolerance = 8.0;
        var configured = analyzer.analyzeOutages(List.of(outage), config, false, true);
        assertEquals(1, configured.getTotalSuccessCount(), () -> configured.getDiagnostics().toString());
        assertEquals(0.001, configured.getCAResults().get("shared-profile").getTerminationReport().tolerancePu(), 1e-12);

        config.setTolerance(0.004);
        var overridden = analyzer.analyzeOutages(List.of(outage), config, false, true);
        assertEquals(1, overridden.getTotalSuccessCount(), () -> overridden.getDiagnostics().toString());
        assertEquals(0.004, overridden.getCAResults().get("shared-profile").getTerminationReport().tolerancePu(), 1e-12);
        assertTrue(network.getBranchList().stream().allMatch(AclfBranch::isActive));
    }

    @Test
    void aclfParallelResultsMatchSequentialAndPreserveInputOrder() throws Exception {
        AclfNetwork network = createAclfTriangle();
        assertEquivalentAndUnchanged(network);
    }

    @Test
    void opfParallelResultsMatchSequentialAndPreserveSourceNetwork() throws Exception {
        OpfNetwork network = createOpfTriangle();
        assertEquivalentAndUnchanged(network);

        String branchId = network.getBranchList().get(0).getId();
        assertTrue(new AclfNetworkAuxBranchResolver(network).resolve(branchId).isPresent());
        ContingencyDefinition definition = new ContingencyDefinition(
                "opf-outage",
                List.of(new ContingencyAction(
                        ContingencyObjectType.BRANCH,
                        ContingencyActionType.OPEN,
                        branchId)));
        assertEquals(branchId, new AclfContingencyDefinitionHelper(network)
                .createAclfMultiOutage(definition)
                .getOutageEquips().get(0)
                .getOutageEquip().getId());
    }

    @Test
    void copiedContingenciesInheritImportedSolverOptionsUnlessExplicitlyOverridden() throws Exception {
        AclfNetwork network = createAclfTriangle();
        String key = LoadflowAlgorithmInitializer.NETWORK_EXTRA_INFO_KEY;
        network.getExtraInfo().put(key, (LoadflowAlgorithmInitializer) (algorithm, workingCase) -> {
            algorithm.setMaxIterations(1);
            algorithm.setTolerance(1.0e-10);
        });
        var analyzer = new ParallelAclfContingencyAnalyzer<AclfContingencyResultRec>(network);
        var inherited = new AclfContingencyConfig();
        inherited.setParallelism(2);
        for (boolean parallel : List.of(false, true)) {
            var result = analyzer.analyzeContingencies(3, inherited, parallel);
            assertEquals(0, result.getTotalSuccessCount());
            assertEquals(3, result.getCAResults().size());
            assertTrue(result.getDiagnostics().isEmpty());
        }
        inherited.setMaxIterations(30);
        for (boolean parallel : List.of(false, true)) {
            var result = analyzer.analyzeContingencies(3, inherited, parallel);
            assertEquals(3, result.getTotalSuccessCount());
            for (var outage : result.getCAResults().values()) {
                assertEquals(AcContingencyReportStatus.CONVERGED, outage.reportStatus());
                assertNotNull(outage.getTerminationReport().acPowerMismatch());
            }
            assertTrue(result.getDiagnostics().isEmpty());
        }
        assertTrue(network.getBranchList().stream().allMatch(AclfBranch::isActive));
    }

    @Test
    void contingencyAdjustmentRequestHonorsImportedCategoriesAndExplicitLock() throws Exception {
        AclfNetwork network = createAclfTriangle();
        var algorithms = new ConcurrentLinkedQueue<LoadflowAlgorithm>();
        network.getExtraInfo().put(LoadflowAlgorithmInitializer.NETWORK_EXTRA_INFO_KEY,
                (LoadflowAlgorithmInitializer) (algorithm, workingCase) -> {
                    var voltage = algorithm.getLfAdjAlgo().getVoltAdjConfig();
                    voltage.setSwitchedShuntAdjust(true);
                    voltage.setXfrTapControl(false);
                    algorithms.add(algorithm);
                });
        var analyzer = new ParallelAclfContingencyAnalyzer<AclfContingencyResultRec>(network);
        var inherited = new AclfContingencyConfig();
        inherited.setParallelism(2);
        var allowed = new AclfContingencyConfig();
        allowed.setApplyAdjustAlgo(true);
        allowed.setParallelism(2);
        var locked = new AclfContingencyConfig();
        locked.setApplyAdjustAlgo(false);
        locked.setParallelism(2);
        for (boolean parallel : List.of(false, true)) {
            for (var config : List.of(allowed, locked, inherited)) {
                algorithms.clear();
                var result = analyzer.analyzeContingencies(3, config, parallel);
                assertEquals(3, result.getCAResults().size());
                assertTrue(result.getDiagnostics().isEmpty());
                assertEquals(3, algorithms.size());
                for (var algorithm : algorithms) {
                    assertNotSame(network, algorithm.getNetwork());
                    var adjust = algorithm.getLfAdjAlgo();
                    assertEquals(config.isApplyAdjustAlgo(), adjust.isApplyAdjustAlgo());
                    assertTrue(adjust.getVoltAdjConfig().isSwitchedShuntAdjust());
                    assertFalse(adjust.getVoltAdjConfig().isXfrTapControl());
                }
            }
        }
        assertTrue(network.getBranchList().stream().allMatch(AclfBranch::isActive));
    }

    private static void assertEquivalentAndUnchanged(
            com.interpss.core.aclf.BaseAclfNetwork<?, ?> network) {
        List<String> expectedOrder = network.getBranchList().stream().map(AclfBranch::getId).toList();
        List<Boolean> originalStatuses = network.getBranchList().stream()
                .map(AclfBranch::isActive)
                .toList();
        AclfContingencyConfig config = new AclfContingencyConfig();
        config.setParallelism(2);

        ParallelAclfContingencyAnalyzer<AclfContingencyResultRec> analyzer =
                new ParallelAclfContingencyAnalyzer<>(network);
        AclfContingencyResultContainer<AclfContingencyResultRec> sequential =
                analyzer.analyzeContingencies(expectedOrder.size(), config, false);
        AclfContingencyResultContainer<AclfContingencyResultRec> parallel =
                analyzer.analyzeContingencies(expectedOrder.size(), config, true);

        assertEquals(expectedOrder, new ArrayList<>(sequential.getCAResults().keySet()));
        assertEquals(expectedOrder, new ArrayList<>(parallel.getCAResults().keySet()));
        assertEquals(sequential.getTotalSuccessCount(), parallel.getTotalSuccessCount());
        for (String branchId : expectedOrder) {
            assertEquals(sequential.getCAResults().get(branchId).isConverged(),
                    parallel.getCAResults().get(branchId).isConverged());
        }
        assertEquals(originalStatuses, network.getBranchList().stream()
                .map(AclfBranch::isActive)
                .toList());
        assertTrue(parallel.getDiagnostics().isEmpty());
    }

    private static AclfNetwork createAclfTriangle() throws InterpssException {
        AclfNetwork network = CoreObjectFactory.createAclfNetwork();
        network.setId("aclf-triangle");
        network.setBaseKva(100000.0);

        AclfBus bus1 = CoreObjectFactory.createAclfBus("Bus1", network).orElseThrow();
        bus1.setGenCode(AclfGenCode.SWING);
        bus1.setGenP(1.2);
        bus1.setVoltageMag(1.0);
        bus1.setBaseVoltage(138000.0);
        AclfBus bus2 = CoreObjectFactory.createAclfBus("Bus2", network).orElseThrow();
        bus2.setLoadCode(AclfLoadCode.CONST_P);
        bus2.setLoadP(0.5);
        bus2.setVoltageMag(1.0);
        bus2.setBaseVoltage(138000.0);
        AclfBus bus3 = CoreObjectFactory.createAclfBus("Bus3", network).orElseThrow();
        bus3.setLoadCode(AclfLoadCode.CONST_P);
        bus3.setLoadP(0.7);
        bus3.setVoltageMag(1.0);
        bus3.setBaseVoltage(138000.0);

        addAclfBranch(network, "Bus1", "Bus2", 0.10);
        addAclfBranch(network, "Bus2", "Bus3", 0.12);
        addAclfBranch(network, "Bus1", "Bus3", 0.15);
        return network;
    }

    private static void addAclfBranch(
            AclfNetwork network,
            String fromBusId,
            String toBusId,
            double reactance) throws InterpssException {
        AclfBranch branch = CoreObjectFactory.createAclfBranch();
        branch.setZ(new Complex(0.0, reactance));
        network.addBranch(branch, fromBusId, toBusId, "1");
    }

    private static OpfNetwork createOpfTriangle() throws InterpssException {
        OpfNetwork network = OpfObjectFactory.createOpfNetwork();
        network.setId("opf-triangle");
        network.setBaseKva(100000.0);

        OpfBus bus1 = OpfObjectFactory.createOpfGenBus("Bus1", network);
        bus1.setGenCode(AclfGenCode.SWING);
        bus1.setGenP(1.2);
        bus1.setVoltageMag(1.0);
        bus1.setBaseVoltage(138000.0);
        bus1.getOpfGen().setId("Gen1");
        bus1.getOpfGen().setGen(new Complex(1.2, 0.0));
        OpfBus bus2 = OpfObjectFactory.createOpfBus("Bus2", network);
        bus2.setLoadCode(AclfLoadCode.CONST_P);
        bus2.setLoadP(0.5);
        bus2.setVoltageMag(1.0);
        bus2.setBaseVoltage(138000.0);
        OpfBus bus3 = OpfObjectFactory.createOpfBus("Bus3", network);
        bus3.setLoadCode(AclfLoadCode.CONST_P);
        bus3.setLoadP(0.7);
        bus3.setVoltageMag(1.0);
        bus3.setBaseVoltage(138000.0);

        addOpfBranch(network, "Bus1", "Bus2", 0.10);
        addOpfBranch(network, "Bus2", "Bus3", 0.12);
        addOpfBranch(network, "Bus1", "Bus3", 0.15);
        return network;
    }

    private static void addOpfBranch(
            OpfNetwork network,
            String fromBusId,
            String toBusId,
            double reactance) throws InterpssException {
        OpfBranch branch = OpfObjectFactory.createOpfBranch();
        branch.setZ(new Complex(0.0, reactance));
        network.addBranch(branch, fromBusId, toBusId, "1");
    }
}
