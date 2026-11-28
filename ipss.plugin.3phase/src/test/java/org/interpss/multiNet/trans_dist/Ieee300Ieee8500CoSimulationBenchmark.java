package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.test.TestConfig;
import org.junit.jupiter.api.Test;

import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.mach.Machine;

/** Explicitly selected large dynamic benchmark; excluded from default test discovery. */
public class Ieee300Ieee8500CoSimulationBenchmark {
    static final double FINAL_VOLTAGE_DEVIATION_LIMIT = .02;
    private static final TestConfig CONFIG = TestConfig.load(
            "/test-config/ipss.plugin.3phase.json", "Ieee300Ieee8500CoSimulationBenchmark");

    @Test
    void simulateConfiguredLoadReplacements() throws Exception {
        simulateConfiguredLoadReplacements(CONFIG);
    }

    static void simulateConfiguredLoadReplacements(TestConfig CONFIG) throws Exception {
        System.out.println(IpssCorePlugin.configureSparseSolver(CONFIG.string("sparseSolver", "java-klu")).message());
        int count = CONFIG.integer("feederCount", 100);
        assertTrue(count >= 1 && count <= 100);
        int workers = CONFIG.integer("feederWorkers", 8);
        boolean dynamicFeederSolver = CONFIG.bool("dynamicFeederSolver", false);
        String replacementBusId = CONFIG.string("replacementBusId", "");
        boolean preserveSourceVoltage = CONFIG.bool("preserveFeederSourceVoltage", true);
        double step = Double.parseDouble(CONFIG.string("stepSeconds", "0.005"));
        double duration = Double.parseDouble(CONFIG.string("durationSeconds", "0.2"));
        assertTrue(Double.isFinite(step) && step > 0 && Double.isFinite(duration) && duration > step);
        var root = Path.of(CONFIG.string("outputDirectory", "target/td-ieee300-ieee8500"));
        Files.createDirectories(root);
        var directory = Files.createTempDirectory(root, "run-");
        System.out.println("TD_DYNAMIC_OUTPUT " + directory.toAbsolutePath());
        var start = System.nanoTime();
        System.out.println("TD_FEEDER_SOLVER " + (dynamicFeederSolver ? "DYNAMIC_ABC_ZIP_COMPENSATED" : "STATIC_POWER_FLOW"));
        try (var fixture = new Ieee300Ieee8500DynamicFixture(count, step, duration, workers, true,
                dynamicFeederSolver, replacementBusId, preserveSourceVoltage)) {
            assertEquals(count, fixture.ports.size());
            int maximumIterations = CONFIG.integer("maximumCouplingIterations", 48);
            assertTrue(maximumIterations >= 2 && maximumIterations <= 48);
            fixture.solver.setMaxIterationTimes(maximumIterations);
            fixture.enableFaultContinuation(CONFIG.integer("faultContinuationSteps", 1));
            writeInitialPowerFlowReport(directory, fixture);
            long distributionBuses = fixture.ports.stream().mapToLong(p -> p.feeder.getBusList().size()).sum();
            long distributionBranches = fixture.ports.stream().mapToLong(p -> p.feeder.getBranchList().size()).sum();
            var monitor = new StateMonitor();
            monitor.addBusStdMonitor(fixture.ports.stream().map(p -> p.getDStabBus().getId()).toArray(String[]::new));
            var machines = fixture.transmission.getBusList().stream()
                    .flatMap(bus -> bus.getContributeGenList().stream())
                    .map(gen -> ((DStabGen) gen).getDynamicGenDevice())
                    .filter(Machine.class::isInstance).map(Machine.class::cast).toList();
            assertTrue(!machines.isEmpty(), "IEEE 300 must contain dynamic machines");
            monitor.addGeneratorStdMonitor(machines.stream().map(m -> m.getId()).toArray(String[]::new));
            fixture.algorithm.setSimuOutputHandler(monitor);
            String faultBus = CONFIG.string("faultBus", "Bus1");
            double faultStart = Double.parseDouble(CONFIG.string("faultStartSeconds", "0.05"));
            double faultDuration = Double.parseDouble(CONFIG.string("faultDurationSeconds", "0.02"));
            double faultReactance = Double.parseDouble(CONFIG.string("faultReactancePu", "0.5"));
            assertTrue(fixture.transmission.getBus(faultBus) != null, "Unknown fault bus");
            assertTrue(faultStart > 0 && faultDuration > 0 && faultStart + faultDuration < duration);
            assertTrue(Double.isFinite(faultReactance) && faultReactance > 0);
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent(faultBus,
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, faultReactance), null,
                    faultStart, faultDuration), "transmission-disturbance");
            assertTrue(fixture.algorithm.initialization(), "Dynamic initialization failed");
            var initialVoltages = new java.util.LinkedHashMap<String, Double>();
            for (var bus : fixture.transmission.getBusList()) if (bus.isActive())
                initialVoltages.put(bus.getId(), bus.getVoltageMag());
            for (var port : fixture.ports) {
                assertTrue(port.consumedPower.subtract(port.originalPower).abs() < 1e-7,
                        "Initial P/Q mismatch: " + port.getId());
            }
            double voltageTolerance = Double.parseDouble(CONFIG.string("transmissionVoltageTolerancePu", "1e-9"));
            double currentTolerance = Double.parseDouble(CONFIG.string("interfaceCurrentTolerancePu", "1e-7"));
            double currentBalanceTolerance = Double.parseDouble(CONFIG.string("continuationKclTolerancePu", "1e-6"));
            double prefaultDriftLimit = Double.parseDouble(CONFIG.string("prefaultVoltageDriftLimitPu", "1e-5"));
            Ieee300Ieee8500DynamicFixture.requireValidTolerance(prefaultDriftLimit);
            // Keep the operating point and device initialization identical across tolerance trials.
            fixture.configureTransientTolerances(voltageTolerance, currentTolerance, currentBalanceTolerance);
            boolean primaryInterfaceVoltage = CONFIG.bool("primaryInterfaceVoltageGuard", false);
            if (primaryInterfaceVoltage) fixture.enablePrimaryInterfaceVoltageGuard();
            boolean endpointReuse = CONFIG.bool("reuseCorrectedEndpoint", false);
            fixture.configureCorrectedEndpointReuse(endpointReuse);
            System.out.println("TD_ENDPOINT_REUSE enabled=" + endpointReuse);
            System.out.println("TD_TRANSIENT_TOLERANCES voltagePu=" + voltageTolerance
                    + " interfaceCurrentPu=" + currentTolerance + " continuationKclPu=" + currentBalanceTolerance
                    + " feederVoltagePu=1.0E-10 initialization=STRICT");
            if (primaryInterfaceVoltage) System.out.println("TD_PRIMARY_INTERFACE_VOLTAGE tolerancePu="
                    + Ieee300Ieee8500DynamicFixture.interfaceVoltageTolerancePu(voltageTolerance)
                    + " transmissionFraction=0.5 norm=" + fixture.solver.getVoltageConvergenceNorm());
            try {
                try (var boundary = new LimitedCsv(directory.resolve("boundary.csv"));
                        var mapping = new LimitedCsv(directory.resolve("mapping.csv"));
                        var transmissionVoltage = new LimitedCsv(directory.resolve("transmission-voltage.csv"));
                        var continuation = new LimitedCsv(directory.resolve("fault-continuation.csv"));
                        var residual = new LimitedCsv(directory.resolve("network-residual.csv"));
                        var interfaceVoltage = primaryInterfaceVoltage
                                ? new LimitedCsv(directory.resolve("interface-voltage-guard.csv")) : null) {
                    residual.line("stage,time_seconds,iterations,interface_current_residual_pu,converged");
                    fixture.observeNetworkSolutions((stage, time, iterations, current, converged) ->
                            residual.line(stage + "," + time + "," + iterations + "," + current + "," + converged));
                    if (interfaceVoltage != null) {
                        interfaceVoltage.line("stage,time_seconds,maximum_voltage_change_pu,interface_voltage_tolerance_pu,converged");
                        fixture.observeInterfaceVoltages((stage, time, change, tolerance, converged) ->
                                interfaceVoltage.line(stage + "," + time + "," + change + "," + tolerance + "," + converged));
                    }
                    boundary.line("time_seconds,side,transmission_bus,voltage_pu,angle_rad,p_mw,q_mvar,feeder_solves,feeder_source_voltage_pu");
                    transmissionVoltage.line("time_seconds,side,transmission_bus,voltage_pu,angle_rad");
                    continuation.line("time_seconds,level,levels,iterations,voltage_correction_pu,kcl_residual_pu");
                    if (fixture.faultContinuation != null) fixture.faultContinuation.observer = level ->
                            continuation.line(level.time() + "," + level.index() + "," + level.count() + ","
                                    + level.iterations() + "," + level.voltageCorrectionPu() + "," + level.kclResidualPu());
                    mapping.line("transmission_bus,feeder_id,buses,branches,power_scale,target_mw,target_mvar,compensation_mvar,norton_g_pu,norton_b_pu,feeder_source_reference_pu,boundary_voltage_gain");
                    for (var port : fixture.ports) {
                        mapping.line(String.format(Locale.ROOT, "%s,%s,%d,%d,%.12g,%.12g,%.12g,%.12g,%.12g,%.12g,%.12g,%.12g",
                                port.getDStabBus().getId(), port.getId(), port.feeder.getBusList().size(),
                                port.feeder.getBranchList().size(), port.scale,
                                port.originalPower.getReal() * port.transmissionMva,
                                port.originalPower.getImaginary() * port.transmissionMva,
                                port.reactiveCompensation * port.transmissionMva,
                                port.nortonAdmittance.getReal(), port.nortonAdmittance.getImaginary(),
                                port.feederSourceReferenceVoltage, port.boundaryVoltageGain));
                    }
                    fixture.solver.setEventBoundaryObserver((time, before) -> {
                        try { sample(boundary, transmissionVoltage, fixture, time, before ? "event_left" : "event_right"); }
                        catch (IOException failure) { throw new UncheckedIOException(failure); }
                    });
                    sample(boundary, transmissionVoltage, fixture, 0, "initial");
                    while (fixture.algorithm.getSimuTime() < duration - 1e-12) {
                        boolean solved = fixture.algorithm.solveDEqnStep(true);
                        if (!solved) fixture.ports.stream().sorted(java.util.Comparator
                                .comparingDouble((Ieee300Ieee8500DynamicFixture.FeederPort p) -> p.currentResidual)
                                .reversed()).limit(5).forEach(port -> System.out.println("TD_FAILURE_PORT "
                                        + port.getId() + " currentResidual=" + port.currentResidual
                                        + " solves=" + port.solves));
                        assertTrue(solved, "Dynamic step failed at " + fixture.algorithm.getSimuTime());
                        if (fixture.algorithm.getSimuTime() < faultStart - 1e-12) {
                            for (var port : fixture.ports) assertEquals(Math.sqrt(port.nominalVoltageSquared),
                                    port.getDStabBus().getVoltageMag(), prefaultDriftLimit,
                                    "Prefault drift at " + port.getDStabBus().getId());
                        }
                        sample(boundary, transmissionVoltage, fixture, fixture.algorithm.getSimuTime(), "step");
                    }
                }
                assertEquals(duration, fixture.algorithm.getSimuTime(), 1e-10);
                System.out.println("TD_ENDPOINT_REUSE_SUMMARY reused=" + fixture.reusedCorrectedEndpoints());
                if (endpointReuse) assertTrue(fixture.reusedCorrectedEndpoints() > 0,
                        "The endpoint-reuse profile must exercise the qualified path");
                var finalVoltages = new java.util.LinkedHashMap<String, Double>();
                for (var bus : fixture.transmission.getBusList()) if (bus.isActive())
                    finalVoltages.put(bus.getId(), bus.getVoltageMag());
                assertEquals(initialVoltages.keySet(), finalVoltages.keySet());
                var attached = fixture.ports.stream().map(port -> port.getDStabBus().getId())
                        .collect(java.util.stream.Collectors.toSet());
                try (var csv = new LimitedCsv(directory.resolve("final-voltage-deviations.csv"))) {
                    writeFinalVoltageDeviations(fixture.initialPowerFlowVoltages, initialVoltages,
                            finalVoltages, attached, csv::line);
                }
                double maximumDeviation = initialVoltages.entrySet().stream().mapToDouble(entry ->
                        Math.abs(finalVoltages.get(entry.getKey()) - entry.getValue())).max().orElseThrow();
                System.out.println("TD_FINAL_VOLTAGE_DEVIATION maximumPu=" + maximumDeviation
                        + " limitPu=" + FINAL_VOLTAGE_DEVIATION_LIMIT);
                assertTrue(!exceedsFinalVoltageDeviation(maximumDeviation),
                        "Final transmission voltage deviation exceeds " + FINAL_VOLTAGE_DEVIATION_LIMIT + " pu");
            } finally {
                fixture.observeNetworkSolutions(null);
                fixture.observeInterfaceVoltages(null);
                try (var speeds = new LimitedCsv(directory.resolve("machine-speed.csv"));
                        var angles = new LimitedCsv(directory.resolve("machine-angle.csv"))) {
                    writeMachineTrace(monitor.getMachSpeedTable(), speeds::line);
                    writeMachineTrace(monitor.getMachAngleTable(), angles::line);
                }
                System.out.println("TD_FEEDER_DYNAMIC_LINEAR_SOLVES " + fixture.ports.stream()
                        .filter(port -> port.dynamicNetworkSolver != null)
                        .mapToLong(port -> port.dynamicNetworkSolver.linearSolves).sum());
            }
            assertTrue(monitor.getMachSpeedTable().values().stream().allMatch(samples -> !samples.isEmpty()
                    && samples.values().stream().allMatch(record -> Double.isFinite(record.value))));
            System.out.printf(Locale.ROOT,
                    "TD_DYNAMIC_SUMMARY feeders=%d transmissionBuses=%d distributionBuses=%d distributionBranches=%d duration=%.6f step=%.6f elapsedSeconds=%.3f%n",
                    count, fixture.transmission.getBusList().size(), distributionBuses, distributionBranches,
                    duration, step, (System.nanoTime() - start) / 1e9);
            System.out.println("TD_DYNAMIC_ACCELERATION updates=" + fixture.solver.getNetworkAccelerationApplications());
            if (fixture.faultContinuation != null) {
                assertEquals(2, fixture.faultContinuation.switches);
                System.out.println("TD_DYNAMIC_CONTINUATION solves=" + fixture.faultContinuation.solves
                        + " iterations=" + fixture.faultContinuation.iterations);
            } else if (count == 100) assertTrue(fixture.solver.getNetworkAccelerationApplications() > 0,
                    "The full coupled case must exercise the qualified mixing path");
            if (primaryInterfaceVoltage) System.out.println("TD_INTERFACE_VOLTAGE_SUMMARY voltageOnlyPortCorrections="
                    + fixture.interfaceVoltageOnlyCorrections());
        }
    }

    @FunctionalInterface
    interface TraceLineWriter { void line(String line) throws IOException; }

    static boolean exceedsFinalVoltageDeviation(double deviation) {
        assertTrue(Double.isFinite(deviation), "Invalid final voltage deviation");
        return Math.abs(deviation) > FINAL_VOLTAGE_DEVIATION_LIMIT;
    }

    static void writeFinalVoltageDeviations(java.util.Map<String, Double> powerFlow,
            java.util.Map<String, Double> initial, java.util.Map<String, Double> finalVoltages,
            java.util.Set<String> attached, TraceLineWriter writer) throws IOException {
        writer.line("transmission_bus,initial_power_flow_voltage_pu,initial_dynamic_voltage_pu,final_voltage_pu,"
                + "voltage_change_pu,absolute_voltage_change_pu,exceeds_0p02_pu,initial_below_0p95_pu,feeder_attached");
        for (var entry : initial.entrySet()) {
            var bus = entry.getKey();
            double difference = finalVoltages.get(bus) - entry.getValue();
            writer.line(bus + "," + powerFlow.get(bus) + "," + entry.getValue() + "," + finalVoltages.get(bus)
                    + "," + difference + "," + Math.abs(difference) + "," + exceedsFinalVoltageDeviation(difference)
                    + "," + Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(powerFlow.get(bus))
                    + "," + attached.contains(bus));
        }
    }

    static void writeInitialPowerFlowReport(Path directory, Ieee300Ieee8500DynamicFixture fixture)
            throws IOException {
        var attached = fixture.ports.stream().map(port -> port.getDStabBus().getId())
                .collect(java.util.stream.Collectors.toSet());
        try (var csv = new LimitedCsv(directory.resolve("initial-power-flow.csv"))) {
            writeInitialPowerFlowVoltages(fixture.initialPowerFlowVoltages, attached, csv::line);
        }
        long low = fixture.initialPowerFlowVoltages.values().stream()
                .filter(Ieee300Ieee8500DynamicFixture::isLowInitialVoltage).count();
        long lowAttached = attached.stream().filter(id -> Ieee300Ieee8500DynamicFixture
                .isLowInitialVoltage(fixture.initialPowerFlowVoltages.get(id))).count();
        System.out.println("TD_INITIAL_VOLTAGE_SUMMARY thresholdPu="
                + Ieee300Ieee8500DynamicFixture.INITIAL_VOLTAGE_WARNING_THRESHOLD
                + " flaggedBuses=" + low + " flaggedAttachments=" + lowAttached);
    }

    static void writeInitialPowerFlowVoltages(java.util.Map<String, Double> voltages,
            java.util.Set<String> attached, TraceLineWriter writer) throws IOException {
        writer.line("transmission_bus,initial_power_flow_voltage_pu,below_0p95_pu,feeder_attached");
        for (var entry : voltages.entrySet()) writer.line(entry.getKey() + ","
                + Double.toString(entry.getValue()) + ","
                + Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(entry.getValue()) + ","
                + attached.contains(entry.getKey()));
    }

    static void writeMachineTrace(java.util.Map<String, ? extends java.util.Map<Integer,
            StateMonitor.MonitorRecord>> table, TraceLineWriter writer) throws IOException {
        var ids = table.keySet().stream().sorted().toList();
        assertTrue(!ids.isEmpty(), "Machine traces must contain channels");
        var indices = new java.util.TreeSet<Integer>();
        table.values().forEach(samples -> indices.addAll(samples.keySet()));
        writer.line("time_seconds," + String.join(",", ids));
        for (int index : indices) {
            var first = table.get(ids.get(0)).get(index);
            assertTrue(first != null, "Machine channels must share sample indices");
            var line = new StringBuilder(Double.toString(first.t));
            for (var id : ids) {
                var record = table.get(id).get(index);
                assertTrue(record != null && record.t == first.t && Double.isFinite(record.value),
                        "Missing or inconsistent machine sample: " + id + " at index " + index);
                line.append(',').append(Double.toString(record.value));
            }
            writer.line(line.toString());
        }
    }

    private static void sample(LimitedCsv csv, LimitedCsv transmissionVoltage, Ieee300Ieee8500DynamicFixture fixture,
            double time, String side) throws IOException {
        for (var port : fixture.ports) {
            var voltage = port.getDStabBus().getVoltage();
            assertTrue(voltage.subtract(port.evaluatedVoltage).abs() < 1e-6,
                    "Stale feeder boundary: " + port.getId());
            csv.line(String.format(Locale.ROOT, "%.12g,%s,%s,%.12g,%.12g,%.12g,%.12g,%d,%.12g", time, side,
                    port.getDStabBus().getId(), voltage.abs(), voltage.getArgument(),
                    port.consumedPower.getReal() * port.transmissionMva,
                    port.consumedPower.getImaginary() * port.transmissionMva, port.solves, port.source.getVoltageMag()));
        }
        csv.writer.flush();
        for (var bus : fixture.transmission.getBusList()) if (bus.isActive()) {
            var voltage = bus.getVoltage();
            transmissionVoltage.line(String.format(Locale.ROOT, "%.12g,%s,%s,%.12g,%.12g",
                    time, side, bus.getId(), voltage.abs(), voltage.getArgument()));
        }
        transmissionVoltage.writer.flush();
        System.out.println("TD_DYNAMIC_SAMPLE time=" + time + " side=" + side);
    }

    static final class LimitedCsv implements AutoCloseable {
        private final Path path;
        private final BufferedWriter writer;
        private long bytes;
        LimitedCsv(Path path) throws IOException {
            this.path = path;
            checkSpace();
            writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8);
        }
        private void checkSpace() throws IOException {
            if (Files.getFileStore(path.toAbsolutePath().getParent()).getUsableSpace() < 2L * 1024 * 1024 * 1024)
                throw new IOException("T&D trace requires a 2 GiB free-space reserve");
        }
        void line(String line) throws IOException {
            checkSpace();
            long next = bytes + line.getBytes(StandardCharsets.UTF_8).length + 1;
            if (next > 512L * 1024 * 1024) throw new IOException("T&D trace exceeds 512 MiB: " + path);
            writer.write(line);
            writer.write('\n');
            bytes = next;
        }
        @Override public void close() throws IOException { writer.close(); }
    }
}
