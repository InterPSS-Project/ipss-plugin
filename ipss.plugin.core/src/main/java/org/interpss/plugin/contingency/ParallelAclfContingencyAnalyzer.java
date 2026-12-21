package org.interpss.plugin.contingency;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.interpss.fadapter.psse.monitor.MonElementHelper;
import org.interpss.fadapter.psse.monitor.MonFileParser;
import org.interpss.fadapter.psse.subsystem.SubFileParser;
import org.interpss.fadapter.psse.subsystem.SubsystemFilter;
import org.interpss.plugin.aclf.config.AclfRunConfigRec;
import org.interpss.plugin.contingency.con_fmt.mapper.ConToIpssMapper;
import org.interpss.plugin.contingency.con_fmt.parser.ConFileParser;
import org.interpss.plugin.contingency.result.AclfContingencyResultContainer;
import org.interpss.plugin.contingency.result.AclfContingencyResultRec;
import org.interpss.plugin.contingency.result.AclfContingencyDiagnostic;

import com.interpss.core.LoadflowAlgoObjectFactory;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.aclf.BaseAclfNetwork;
import com.interpss.core.algo.LoadflowAlgorithm;
import com.interpss.core.algo.contingency.aclf.AcContingencyAnalyzer;
import com.interpss.core.algo.contingency.aclf.AcContingencyReport;
import com.interpss.core.algo.contingency.aclf.AcMonitoring;
import com.interpss.core.contingency.aclf.AclfMultiOutage;
import com.interpss.core.license.EngineStudyAccess;
import com.interpss.state.snapshot.BaseAclfNetworkSnapshotFactory;

/**
 * AC contingency studies for Java and Python. File studies default to serial
 * execution with adaptive recovery. Keep the solved base read-only during a run.
 * <pre>{@code
 * var results = ParallelAclfContingencyAnalyzer.withNetwork(base)
 *         .loadConFile("study.con").loadMonFile("study.mon").loadSubFile("study.sub")
 *         .parallelism(4).adaptiveRecovery(true).run();
 * }</pre>
 *
 * @author InterPSS Team
 */
public class ParallelAclfContingencyAnalyzer<TR extends AclfContingencyResultRec>
        extends AcContingencyAnalyzer {
    private static final Logger log = LoggerFactory.getLogger(ParallelAclfContingencyAnalyzer.class);

    private final AclfContingencyConfig studyConfig = new AclfContingencyConfig();
    private Path conFile;
    private Path monFile;
    private Path subFile;
    private AcMonitoring monitors = AcMonitoring.NONE;

    private record CaseResult<T extends AclfContingencyResultRec>(
            String branchId,
            T result,
            List<AclfContingencyDiagnostic> diagnostics) {
    }

    public ParallelAclfContingencyAnalyzer(BaseAclfNetwork<?, ?> net) {
        super(net);
        super.configureLoadflow(studyConfig::applySolverOptions);
    }

    /** Create a study on a solved AC network. Keep the network read-only during the run. */
    public static ParallelAclfContingencyAnalyzer<AclfContingencyResultRec> withNetwork(AclfNetwork base) {
        return new ParallelAclfContingencyAnalyzer<>(base);
    }

    public ParallelAclfContingencyAnalyzer<TR> loadConFile(String file) {
        return loadConFile(Path.of(file));
    }

    public ParallelAclfContingencyAnalyzer<TR> loadConFile(Path file) {
        this.conFile = Objects.requireNonNull(file, "file");
        return this;
    }

    /** Read voltage, branch and interface selections at run time. Use instead of monitors(...). */
    public ParallelAclfContingencyAnalyzer<TR> loadMonFile(String file) {
        return loadMonFile(Path.of(file));
    }

    public ParallelAclfContingencyAnalyzer<TR> loadMonFile(Path file) {
        monFile = Objects.requireNonNull(file, "file");
        return this;
    }

    /** Supply subsystem definitions when the monitor file references named systems. */
    public ParallelAclfContingencyAnalyzer<TR> loadSubFile(String file) {
        return loadSubFile(Path.of(file));
    }

    public ParallelAclfContingencyAnalyzer<TR> loadSubFile(Path file) {
        subFile = Objects.requireNonNull(file, "file");
        return this;
    }

    public ParallelAclfContingencyAnalyzer<TR> monitors(AcMonitoring monitors) {
        this.monitors = Objects.requireNonNull(monitors, "monitors");
        return this;
    }

    public ParallelAclfContingencyAnalyzer<TR> loadflowProfile(AclfRunConfigRec profile) {
        studyConfig.setLoadflowProfile(profile);
        return this;
    }

    @Override
    public ParallelAclfContingencyAnalyzer<TR> parallelism(int workers) {
        super.parallelism(workers);
        return this;
    }

    @Override
    public ParallelAclfContingencyAnalyzer<TR> adaptiveRecovery(boolean enabled) {
        super.adaptiveRecovery(enabled);
        return this;
    }

    @Override
    public ParallelAclfContingencyAnalyzer<TR> orderedBatchLu(boolean enabled) {
        super.orderedBatchLu(enabled);
        return this;
    }

    @Override
    public ParallelAclfContingencyAnalyzer<TR> configureLoadflow(Consumer<LoadflowAlgorithm> initializer) {
        super.configureLoadflow(initializer);
        return this;
    }

    public AcContingencyReport run() throws IOException {
        if (conFile == null) throw new IllegalStateException("Call loadConFile before run");
        var base = aclfBase();
        if (!base.isLfConverged()) throw new IllegalStateException("A solved AC base is required");
        var input = new ConFileParser().parse(conFile, true);
        if (input.getCases().isEmpty()) throw new IllegalArgumentException("No contingencies in " + conFile);
        var mapper = new ConToIpssMapper(base);
        var outages = input.getCases().stream().map(c -> mapper.mapCase(c, true)).toList();
        return analyzeOutages(outages, resolveMonitors(base));
    }

    private AcMonitoring resolveMonitors(AclfNetwork base) throws IOException {
        if (monFile == null) {
            if (subFile != null) throw new IllegalArgumentException("loadSubFile requires loadMonFile");
            return monitors;
        }
        if (!monitors.equals(AcMonitoring.NONE)) {
            throw new IllegalArgumentException("Choose either loadMonFile or monitors");
        }
        var directives = new MonFileParser().parse(monFile, true);
        var filter = subFile == null ? null : new SubsystemFilter(new SubFileParser().parse(subFile, true));
        return new MonElementHelper(filter, base).resolveForStudy(directives);
    }

    /**
     * Perform parallel contingency analysis by removing branches one at a time.
     * This method is thread-safe and can be called from Python.
     * 
     * @param totalCases Number of contingency cases to analyze
     * @param config Configuration parameters for the analysis
     * @param useParallel Whether to use parallel processing
     * @return ContingencyResult containing analysis results
     */
    public AclfContingencyResultContainer<TR> analyzeContingencies(int totalCases, 
                                                       AclfContingencyConfig config, boolean useParallel) {
        EngineStudyAccess.require(EngineStudyAccess.AC_CONTINGENCY);
        
        long startTime = System.currentTimeMillis();
        List<AclfContingencyDiagnostic> diagnostics = new ArrayList<>();

        int caseCount = Math.min(Math.max(totalCases, 0), network.getBranchList().size());
        List<String> branchIds = new ArrayList<>(caseCount);
        for (int i = 0; i < caseCount; i++) {
            branchIds.add(network.getBranchList().get(i).getId());
        }

        boolean snapshotSupported = BaseAclfNetworkSnapshotFactory.supports(network);
        boolean runParallel = useParallel && snapshotSupported && caseCount > 1;
        if (useParallel && !snapshotSupported) {
            String message = "No parallel snapshot provider for " + network.getClass().getName()
                    + "; using sequential fallback";
            log.info(message);
            diagnostics.add(new AclfContingencyDiagnostic(
                    null, "INFO", "SNAPSHOT_PROVIDER_UNAVAILABLE", message));
        }

        List<CaseResult<TR>> caseResults;
        try {
            caseResults = runCases(branchIds, runParallel ? config.getParallelism() : 1,
                    id -> snapshotSupported ? analyzeIsolated(id, config) : analyzeOnSource(id, config));
        } catch (CancellationException ex) {
            diagnostics.add(new AclfContingencyDiagnostic(null, "WARN", "ANALYSIS_CANCELLED",
                    "Contingency analysis was cancelled"));
            caseResults = List.of();
        }
        return summarize(caseResults, diagnostics, caseCount, startTime);
    }

    /** Run a batch of typed outages against a solved AC base in the provided order. */
    @SuppressWarnings("unchecked")
    public AclfContingencyResultContainer<TR> analyzeOutages(List<AclfMultiOutage> outages,
            AclfContingencyConfig config, boolean useParallel, boolean adaptiveRecovery) {
        Objects.requireNonNull(config, "config");
        long startTime = System.currentTimeMillis();
        List<CaseResult<TR>> results = new ArrayList<>();
        List<AclfContingencyDiagnostic> diagnostics = new ArrayList<>();
        try {
            var report = super.analyzeOutages(outages, AcMonitoring.NONE, useParallel ? config.getParallelism() : 1,
                    adaptiveRecovery, config.isOrderedBatchLu(), config::applySolverOptions);
            report.cases().forEach((id, row) -> {
                var messages = row.diagnostics().stream()
                        .map(item -> new AclfContingencyDiagnostic(id, item.severity().name(), item.code(), item.message()))
                        .toList();
                var result = messages.stream().anyMatch(item -> "CONTINGENCY_FAILED".equals(item.code()))
                        ? null : new AclfContingencyResultRec(row.successful(), row.terminationReport(), row.solveNanos());
                results.add(new CaseResult<>(id, (TR) result, messages));
            });
        } catch (CancellationException ex) {
            diagnostics.add(new AclfContingencyDiagnostic(null, "WARN", "ANALYSIS_CANCELLED",
                    "Contingency analysis was cancelled"));
        }
        return summarize(results, diagnostics, outages.size(), startTime);
    }

    private AclfContingencyResultContainer<TR> summarize(List<CaseResult<TR>> caseResults,
            List<AclfContingencyDiagnostic> diagnostics, int caseCount, long startTime) {
        Map<String, TR> caResults = new LinkedHashMap<>();
        long totalSuccessCount = 0;
        for (CaseResult<TR> caseResult : caseResults) {
            if (caseResult.result() != null) {
                caResults.put(caseResult.branchId(), caseResult.result());
                if (caseResult.result().isConverged()) {
                    totalSuccessCount++;
                }
            }
            diagnostics.addAll(caseResult.diagnostics());
        }
        
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;
        
        return new AclfContingencyResultContainer<TR>(
                caResults, totalSuccessCount, caseCount, executionTime, diagnostics);
    }

    private CaseResult<TR> analyzeIsolated(String branchId, AclfContingencyConfig config) {
        try {
            BaseAclfNetwork<?, ?> copy = BaseAclfNetworkSnapshotFactory.createCopy(network);
            copy.getBranch(branchId).setStatus(false);
            return new CaseResult<>(branchId, runLoadflow(copy, config), List.of());
        } catch (Exception ex) {
            log.error("Error processing contingency {}", branchId, ex);
            return failedCase(branchId, ex);
        }
    }

    private CaseResult<TR> analyzeOnSource(String branchId, AclfContingencyConfig config) {
        boolean originalStatus = network.getBranch(branchId).isActive();
        try {
            network.getBranch(branchId).setStatus(false);
            return new CaseResult<>(branchId, runLoadflow(network, config), List.of());
        } catch (Exception ex) {
            log.error("Error processing sequential contingency {}", branchId, ex);
            return failedCase(branchId, ex);
        } finally {
            network.getBranch(branchId).setStatus(originalStatus);
        }
    }

    @SuppressWarnings("unchecked")
    private TR runLoadflow(BaseAclfNetwork<?, ?> caseNetwork,
            AclfContingencyConfig config) throws Exception {
        LoadflowAlgorithm algorithm = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(caseNetwork);
        config.applySolverOptions(algorithm);
        algorithm.setContingencyMismatchReportingEnabled(true);
        boolean converged = algorithm.loadflow();
        return (TR) new AclfContingencyResultRec(converged, algorithm.getTerminationReport());
    }

    private CaseResult<TR> failedCase(String branchId, Exception ex) {
        String message = ex.getMessage() == null ? ex.getClass().getName() : ex.getMessage();
        return new CaseResult<>(branchId, null, List.of(new AclfContingencyDiagnostic(
                branchId, "ERROR", "CONTINGENCY_FAILED", message)));
    }
    
    /**
     * Convenience method with default configuration and parallel processing enabled
     */
    public AclfContingencyResultContainer<TR> analyzeContingencies(int totalCases) {
        return analyzeContingencies(totalCases, new AclfContingencyConfig(), true);
    }
    
    /**
     * Convenience method with default configuration and configurable parallel processing
     */
    public AclfContingencyResultContainer<TR> analyzeContingencies(int totalCases, boolean useParallel) {
        return analyzeContingencies(totalCases, new AclfContingencyConfig(), useParallel);
    }
    
    /**
     * Print detailed results - useful for debugging from Python
     */
    public static <TR extends AclfContingencyResultRec> void printDetailedResults(AclfContingencyResultContainer<TR> result) {
        System.out.println("\n=== Detailed Contingency Analysis Results ===");
        System.out.println("Total Cases: " + result.getTotalCases());
        System.out.println("Successful Cases: " + result.getTotalSuccessCount());
        System.out.println("Success Rate: " + String.format("%.2f%%", result.getSuccessRate() * 100));
        System.out.println("Planning-Reportable Cases: " + result.getReportableCaseCount());
        System.out.println("Execution Time: " + result.getExecutionTimeSeconds() + " seconds");
        System.out.println("\nIndividual Results:");
        
        result.getCAResults().entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> {
                var outage = entry.getValue();
                var termination = outage.getTerminationReport();
                System.out.println("Branch " + entry.getKey() + ": " + outage.reportStatus()
                        + " reportable=" + outage.isReportable()
                        + " termination=" + termination.status()
                        + " unsettledControls=" + termination.unsettledControlCount()
                        + " details=" + termination.unsettledControlDetails());
            });
        System.out.println("============================================\n");
    }
}
