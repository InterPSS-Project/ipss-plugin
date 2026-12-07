package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.test.TestConfig;
import org.junit.jupiter.api.Test;

import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.mach.Machine;

/** Explicit algebraic diagnostic; never advances differential states or physical time. */
public class Ieee300Ieee8500VoltageAuditBenchmark {
    private static final TestConfig CONFIG = TestConfig.load(
            "/test-config/ipss.plugin.3phase.json", "Ieee300Ieee8500CoSimulationBenchmark");

    @Test void auditInitialVoltageAndFrozenStateRecovery() throws Exception {
        auditFrozenStateRecovery(true, 1.0);
    }

    @Test void auditDirectCurrentFrozenStateRecovery() throws Exception {
        auditFrozenStateRecovery(false, 1.0);
    }

    @Test void auditDampedNortonFrozenStateRecovery() throws Exception {
        auditFrozenStateRecovery(true, .5);
    }

    @Test void auditContinuedNortonFrozenStateRecovery() throws Exception {
        auditFrozenStateRecovery(true, 1.0, 8);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1, 8})
    void auditCriticalPairAdmittanceContinuation(int steps) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        var root = Path.of(CONFIG.string("outputDirectory", "target/td-ieee300-ieee8500"));
        Files.createDirectories(root);
        var directory = Files.createTempDirectory(root, "voltage-audit-pair-" + steps + "-");
        System.out.println("TD_PAIR_AUDIT_OUTPUT " + directory.toAbsolutePath());
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .5, 2, true, true,
                java.util.Set.of("Bus63", "Bus526"), true);
                var csv = new Ieee300Ieee8500CoSimulationBenchmark.LimitedCsv(directory.resolve("continuation.csv"))) {
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            assertTrue(fixture.algorithm.initialization());
            var bus = fixture.transmission.getBus("Bus1");
            int row = bus.getSortNumber();
            var matrix = fixture.transmission.getYMatrix();
            var diagonal = matrix.getA(row, row);
            csv.line("stage,fault_fraction,transmission_bus,voltage_pu,p_mw,q_mvar");
            for (int direction : new int[] {1, -1}) for (int i = 1; i <= steps; i++) {
                double fraction = direction == 1 ? i / (double) steps : 1 - i / (double) steps;
                matrix.setA(diagonal.add(new Complex(0, -2 * fraction)), row, row);
                fixture.transmission.setYMatrixDirty(true);
                boolean solved = fixture.solver.networkSolutionStep();
                for (var port : fixture.ports) {
                    csv.line(String.format(Locale.ROOT, "%s,%.12g,%s,%.12g,%.12g,%.12g",
                            direction == 1 ? "applying" : "clearing", fraction,
                            port.getDStabBus().getId(), port.getDStabBus().getVoltageMag(),
                            port.consumedPower.getReal() * port.transmissionMva,
                            port.consumedPower.getImaginary() * port.transmissionMva));
                    System.out.println("TD_PAIR_CONTINUATION steps=" + steps + " fraction=" + fraction
                            + " bus=" + port.getDStabBus().getId() + " voltage="
                            + port.getDStabBus().getVoltageMag() + " converged=" + solved);
                }
                assertTrue(solved);
            }
            assertEquals(0, fixture.algorithm.getSimuTime(), 0);
        }
    }

    private void auditFrozenStateRecovery(boolean useFeederNorton, double relaxationFactor) throws Exception {
        auditFrozenStateRecovery(useFeederNorton, relaxationFactor, 1);
    }

    private void auditFrozenStateRecovery(boolean useFeederNorton, double relaxationFactor,
            int continuationLevels) throws Exception {
        IpssCorePlugin.configureSparseSolver(CONFIG.string("sparseSolver", "java-klu"));
        var root = Path.of(CONFIG.string("outputDirectory", "target/td-ieee300-ieee8500"));
        Files.createDirectories(root);
        var prefix = continuationLevels > 1 ? "voltage-audit-continued-" : relaxationFactor < 1 ? "voltage-audit-damped-"
                : useFeederNorton ? "voltage-audit-" : "voltage-audit-direct-";
        var directory = Files.createTempDirectory(root, prefix);
        System.out.println("TD_VOLTAGE_AUDIT_OUTPUT " + directory.toAbsolutePath());
        try (var fixture = new Ieee300Ieee8500DynamicFixture(CONFIG.integer("feederCount", 100),
                Double.parseDouble(CONFIG.string("stepSeconds", "0.005")),
                Double.parseDouble(CONFIG.string("durationSeconds", "0.5")),
                CONFIG.integer("feederWorkers", 8), useFeederNorton, CONFIG.bool("dynamicFeederSolver", true),
                CONFIG.string("replacementBusId", ""), CONFIG.bool("preserveFeederSourceVoltage", true));
                var csv = new Ieee300Ieee8500CoSimulationBenchmark.LimitedCsv(directory.resolve("frozen-state.csv"));
                var metrics = new Ieee300Ieee8500CoSimulationBenchmark.LimitedCsv(directory.resolve("metrics.csv"))) {
            Ieee300Ieee8500CoSimulationBenchmark.writeInitialPowerFlowReport(directory, fixture);
            fixture.enableFaultContinuation(continuationLevels);
            fixture.solver.setNetworkRelaxationFactor(relaxationFactor);
            System.out.println("TD_VOLTAGE_AUDIT_RELAXATION " + relaxationFactor);
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            double start = Double.parseDouble(CONFIG.string("faultStartSeconds", "0.1"));
            double duration = Double.parseDouble(CONFIG.string("faultDurationSeconds", "0.02"));
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent(
                    CONFIG.string("faultBus", "Bus1"), fixture.transmission, SimpleFaultCode.GROUND_3P,
                    new Complex(0, Double.parseDouble(CONFIG.string("faultReactancePu", "0.5"))), null,
                    start, duration), "frozen-voltage-audit-fault");
            assertTrue(fixture.algorithm.initialization());
            var initial = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
            var powers = fixture.ports.stream().map(port -> port.consumedPower).toList();
            var machines = fixture.transmission.getBusList().stream()
                    .flatMap(bus -> bus.getContributeGenList().stream())
                    .map(gen -> ((DStabGen) gen).getDynamicGenDevice())
                    .filter(Machine.class::isInstance).map(Machine.class::cast).toList();
            var angles = machines.stream().map(Machine::getAngle).toList();
            var speeds = machines.stream().map(Machine::getSpeed).toList();
            int n = fixture.transmission.getYMatrix().getDimension();
            var operator = new Complex[n][n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++)
                operator[i][j] = fixture.transmission.getYMatrix().getA(i, j);
            csv.line("stage,transmission_bus,voltage_pu,p_mw,q_mvar");
            metrics.line("metric,value");
            sample(csv, fixture, "initialized");
            var handler = fixture.algorithm.getDynamicEventHandler();
            for (double time : new double[] {start, start + duration}) {
                assertTrue(handler.onDynamicEvent(new com.interpss.dstab.datatype.DStabSimuTimeEvent(
                        com.interpss.dstab.datatype.DStabSimuTimeEvent.ProessDynamicEvent,
                        fixture.transmission, time)));
                assertTrue(fixture.solver.networkSolutionStep());
                sample(csv, fixture, time == start ? "faulted" : "cleared");
            }
            double matrixError = 0;
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                var a = operator[i][j];
                var b = fixture.transmission.getYMatrix().getA(i, j);
                matrixError = Math.max(matrixError, (a == null ? Complex.ZERO : a)
                        .subtract(b == null ? Complex.ZERO : b).abs());
            }
            metrics.line("cleared_matrix_maximum_difference," + matrixError);
            assertEquals(0, matrixError, 1e-10);
            metrics.line("cleared_maximum_complex_voltage_change_pu," + voltageError(fixture, initial));
            if (continuationLevels > 1) {
                assertTrue(voltageError(fixture, initial) < 1e-6,
                        "Continuation did not retain the original operating branch");
                assertEquals(2, fixture.faultContinuation.switches);
                assertEquals(2L * continuationLevels, fixture.faultContinuation.solves);
            }
            double powerError = 0;
            for (int i = 0; i < fixture.ports.size(); i++) {
                var port = fixture.ports.get(i);
                port.evaluate(initial.get(fixture.transmission.getBusList().indexOf(port.getDStabBus())));
                powerError = Math.max(powerError, port.consumedPower.subtract(powers.get(i)).abs());
            }
            metrics.line("initial_voltage_port_power_repeat_error_pu," + powerError);
            // Separate diagnostic restart, after recording the untouched clearing result.
            // Only algebraic voltages are changed; this is not part of the transient run.
            for (int i = 0; i < initial.size(); i++) fixture.transmission.getBusList().get(i).setVoltage(initial.get(i));
            assertTrue(fixture.solver.networkSolutionStep());
            sample(csv, fixture, "initial_voltage_restart");
            metrics.line("restart_maximum_complex_voltage_change_pu," + voltageError(fixture, initial));
            double stateError = 0;
            for (int i = 0; i < machines.size(); i++) {
                stateError = Math.max(stateError, Math.abs(machines.get(i).getAngle() - angles.get(i)));
                stateError = Math.max(stateError, Math.abs(machines.get(i).getSpeed() - speeds.get(i)));
            }
            metrics.line("maximum_machine_angle_speed_change," + stateError);
            metrics.line("integrated_time_seconds," + fixture.algorithm.getSimuTime());
            assertEquals(0, stateError, 0);
            assertEquals(0, fixture.algorithm.getSimuTime(), 0);
            System.out.println("TD_VOLTAGE_AUDIT_FINISHED matrixError=" + matrixError
                    + " powerRepeatError=" + powerError + " machineStateError=" + stateError);
        }
    }

    private static double voltageError(Ieee300Ieee8500DynamicFixture fixture,
            java.util.List<Complex> initial) {
        double maximum = 0;
        for (int i = 0; i < initial.size(); i++) maximum = Math.max(maximum,
                initial.get(i).subtract(fixture.transmission.getBusList().get(i).getVoltage()).abs());
        return maximum;
    }

    private static void sample(Ieee300Ieee8500CoSimulationBenchmark.LimitedCsv csv,
            Ieee300Ieee8500DynamicFixture fixture, String stage) throws java.io.IOException {
        for (var port : fixture.ports) csv.line(String.format(Locale.ROOT, "%s,%s,%.12g,%.12g,%.12g",
                stage, port.getDStabBus().getId(), port.getDStabBus().getVoltageMag(),
                port.consumedPower.getReal() * port.transmissionMva,
                port.consumedPower.getImaginary() * port.transmissionMva));
        System.out.println("TD_VOLTAGE_AUDIT_STAGE " + stage);
    }
}
