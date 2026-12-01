package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;

class Ieee300Ieee8500CoSimulationTest {
    @ParameterizedTest @ValueSource(ints = {8, 16})
    void faultContinuationRetainsCriticalBusOperatingBranch(int levels) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .14, 2, true, true,
                java.util.Set.of("Bus63", "Bus526"), true)) {
            fixture.enableFaultContinuation(levels);
            var monitor = new StateMonitor();
            monitor.addBusStdMonitor(new String[] {"Bus63", "Bus526"});
            fixture.algorithm.setSimuOutputHandler(monitor);
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .1, .02), "continuation-regression-fault");
            assertTrue(fixture.algorithm.initialization());
            var initial = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
            var sides = new java.util.ArrayList<String>();
            fixture.solver.setEventBoundaryObserver((time, before) -> sides.add(time + ":" + before));
            assertTrue(fixture.algorithm.performSimulation());
            assertEquals(4, sides.size());
            assertEquals(2, fixture.faultContinuation.switches);
            assertEquals(2L * levels, fixture.faultContinuation.solves);
            assertEquals(.14, fixture.algorithm.getSimuTime(), 1e-12);
            for (int i = 0; i < initial.size(); i++) assertTrue(Math.abs(initial.get(i).abs()
                    - fixture.transmission.getBusList().get(i).getVoltageMag()) < .02,
                    "Continuation left the original voltage branch at " + fixture.transmission.getBusList().get(i).getId());
            assertTrue(Ieee300FaultContinuation.kclResidual(fixture.transmission) < 1e-6);
        }
    }

    @Test void finalVoltageDeviationReportChecksBothSignsAndAllBuses() throws Exception {
        assertFalse(Ieee300Ieee8500CoSimulationBenchmark.exceedsFinalVoltageDeviation(.02));
        assertFalse(Ieee300Ieee8500CoSimulationBenchmark.exceedsFinalVoltageDeviation(-.02));
        assertTrue(Ieee300Ieee8500CoSimulationBenchmark.exceedsFinalVoltageDeviation(.020001));
        assertTrue(Ieee300Ieee8500CoSimulationBenchmark.exceedsFinalVoltageDeviation(-.020001));
        var initial = java.util.Map.of("drop", 1.0, "rise", 1.0, "stable", .94);
        var end = java.util.Map.of("drop", .97, "rise", 1.03, "stable", .9401);
        var lines = new java.util.ArrayList<String>();
        Ieee300Ieee8500CoSimulationBenchmark.writeFinalVoltageDeviations(initial, initial,
                end, java.util.Set.of("drop"), lines::add);
        assertEquals(4, lines.size());
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("drop,") && line.endsWith(",true,false,true")));
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("rise,") && line.endsWith(",true,false,false")));
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("stable,") && line.endsWith(",false,true,false")));
    }

    @Test void initialVoltageFlagUsesStrictThresholdAndPowerFlowSnapshot() throws Exception {
        assertTrue(Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(.949999));
        assertFalse(Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(.95));
        assertFalse(Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(.950001));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(Double.NaN));
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(0, .005, .02)) {
            assertTrue(Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(
                    fixture.initialPowerFlowVoltages.get("Bus526")));
            assertFalse(Ieee300Ieee8500DynamicFixture.isLowInitialVoltage(
                    fixture.initialPowerFlowVoltages.get("Bus63")));
            fixture.transmission.getBus("Bus63").setVoltage(new Complex(.8, 0));
            var lines = new java.util.ArrayList<String>();
            Ieee300Ieee8500CoSimulationBenchmark.writeInitialPowerFlowVoltages(
                    fixture.initialPowerFlowVoltages, java.util.Set.of("Bus526", "Bus63"), lines::add);
            assertEquals(fixture.initialPowerFlowVoltages.size() + 1, lines.size());
            assertTrue(lines.stream().anyMatch(line -> line.startsWith("Bus526,") && line.endsWith(",true,true")));
            assertTrue(lines.stream().anyMatch(line -> line.startsWith("Bus63,") && line.endsWith(",false,true")),
                    "The initial-voltage flag must use the solved power flow, not later dynamic voltages");
        }
    }

    @Test void interfaceTapIsCalculatedForEachFeederAndHeldDuringDisturbances() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .01, 1, true, true)) {
            double firstRatio = fixture.ports.get(0).boundaryVoltageGain;
            assertTrue(Math.abs(firstRatio - fixture.ports.get(1).boundaryVoltageGain) > 1e-6,
                    "Different transmission operating voltages must produce separate interface taps");
            for (var port : fixture.ports) {
                var initial = port.getDStabBus().getVoltage();
                double tap = port.boundaryVoltageGain;
                assertEquals(port.feederSourceReferenceVoltage, port.source.getVoltageMag(), 1e-10,
                        "Automatic tap must initialize the feeder at its supplied source target");
                assertTrue(port.consumedPower.subtract(port.originalPower).abs() < 1e-7,
                        "Automatic tap selection must preserve the original transmission demand");
                var disturbed = initial.multiply(new Complex(.99 * Math.cos(.01), .99 * Math.sin(.01)));
                port.evaluate(disturbed);
                assertEquals(tap, port.boundaryVoltageGain, 0,
                        "The initialized interface tap must remain fixed during the transient");
                assertTrue(port.source.getVoltage().subtract(disturbed.multiply(tap)).abs() < 1e-10,
                        "Feeder source must follow the live boundary phasor through the fixed tap");
                assertEquals(.99 * port.feederSourceReferenceVoltage, port.source.getVoltageMag(), 1e-10,
                        "Automatic initialization must not clamp the source during a disturbance");
                port.evaluate(initial);
                assertTrue(port.consumedPower.subtract(port.originalPower).abs() < 1e-7,
                        "Restoring the boundary must restore the initial feeder demand");
                System.out.println("TD_AUTO_TAP bus=" + port.getDStabBus().getId()
                        + " transmissionPu=" + initial.abs() + " feederTargetPu="
                        + port.feederSourceReferenceVoltage + " voltageRatio=" + tap);
            }
        }
    }

    @Test void boundaryResponseIsContinuousAtInitialVoltage() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(1, .005, .02, 1, true, true, "Bus526")) {
            var port = fixture.ports.get(0);
            var initial = port.getDStabBus().getVoltage();
            var power = port.consumedPower;
            for (double ratio : new double[] {1, .999999, 1.000001, .999, 1.001, .99, 1.01, .95, .9, 1}) {
                port.evaluate(initial.multiply(ratio));
                System.out.println("TD_BOUNDARY_SWEEP ratio=" + ratio + " S=" + port.consumedPower.multiply(port.transmissionMva)
                        + " I=" + port.consumedPower.divide(initial.multiply(ratio)).conjugate());
                if (Math.abs(ratio - 1) <= 1.1e-6) assertTrue(port.consumedPower.subtract(power).abs() < .001,
                        "Infinitesimal boundary voltage changes must not change load branch");
            }
        }
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2})
    void frozenMachineStatesRecoverAfterFaultRemoval(int mode) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        int count = mode == 0 ? 0 : 1;
        try (var fixture = new Ieee300Ieee8500DynamicFixture(count, .005, .14, 1, mode != 2,
                count > 0, count > 0 ? "Bus526" : "", true)) {
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .1, .02), "frozen-state-fault");
            assertTrue(fixture.algorithm.initialization());
            var initial = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
            var handler = new com.interpss.dstab.algo.defaultImpl.DynamicEventProcessor();
            assertTrue(handler.onDynamicEvent(new com.interpss.dstab.datatype.DStabSimuTimeEvent(
                    com.interpss.dstab.datatype.DStabSimuTimeEvent.ProessDynamicEvent, fixture.transmission, .1)));
            assertTrue(fixture.solver.networkSolutionStep());
            System.out.println("TD_FROZEN_FAULT mode=" + mode + " voltage=" + fixture.transmission.getBus("Bus526").getVoltage());
            assertTrue(handler.onDynamicEvent(new com.interpss.dstab.datatype.DStabSimuTimeEvent(
                    com.interpss.dstab.datatype.DStabSimuTimeEvent.ProessDynamicEvent, fixture.transmission, .12)));
            assertTrue(fixture.solver.networkSolutionStep());
            double maximum = 0;
            for (int i = 0; i < initial.size(); i++) maximum = Math.max(maximum,
                    initial.get(i).subtract(fixture.transmission.getBusList().get(i).getVoltage()).abs());
            System.out.println("TD_FROZEN_CLEAR mode=" + mode + " voltage=" + fixture.transmission.getBus("Bus526").getVoltage()
                    + " maximum=" + maximum + " kcl=" + transmissionKclResidual(fixture));
            assertTrue(maximum < 1e-6, "With no state integration, clearing must recover the original operating point");
        }
    }

    @Test void faultClearingRestoresUnfaultedTransmissionOperator() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(1, .005, .14, 1, true, true, "Bus526")) {
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .1, .02), "operator-restoration-fault");
            assertTrue(fixture.algorithm.initialization());
            int n = fixture.transmission.getYMatrix().getDimension();
            var original = new Complex[n][n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++)
                original[i][j] = fixture.transmission.getYMatrix().getA(i, j);
            fixture.transmission.formYMatrix4DStab();
            double rebuilt = matrixDifference(fixture, original);
            System.out.println("TD_UNFAULTED_REBUILD maximum=" + rebuilt);
            assertEquals(0, rebuilt, 1e-10, "Unfaulted rebuild changed the physical operator");
            fixture.solver.setEventBoundaryObserver((time, before) -> {
                double maximum = matrixDifference(fixture, original);
                System.out.println("TD_EVENT_OPERATOR time=" + time + " before=" + before
                        + " maximum=" + maximum + " boundary=" + fixture.transmission.getBus("Bus526").getVoltage());
                double kcl = transmissionKclResidual(fixture);
                System.out.println("TD_EVENT_KCL time=" + time + " before=" + before + " maximum=" + kcl);
                assertTrue(kcl < 1e-5, "Accepted event endpoint violates the physical network equation");
                if (!before && Math.abs(time - .12) < 1e-10)
                    assertEquals(0, maximum, 1e-10, "Cleared fault must restore the unfaulted operator");
            });
            assertTrue(fixture.algorithm.performSimulation());
        }
    }

    private static double matrixDifference(Ieee300Ieee8500DynamicFixture fixture, Complex[][] reference) {
        double maximum = 0;
        String leading = "";
        for (int i = 0; i < reference.length; i++) for (int j = 0; j < reference.length; j++) {
            Complex old = reference[i][j] == null ? Complex.ZERO : reference[i][j];
            Complex value = fixture.transmission.getYMatrix().getA(i, j);
            double difference = old.subtract(value == null ? Complex.ZERO : value).abs();
            if (difference > maximum) { maximum = difference; leading = i + "," + j + " old=" + old + " new=" + value; }
        }
        System.out.println("TD_MATRIX_DIFFERENCE " + maximum + " at " + leading);
        return maximum;
    }

    private static double transmissionKclResidual(Ieee300Ieee8500DynamicFixture fixture) {
        var network = fixture.transmission;
        var voltage = new Complex[network.getYMatrix().getDimension()];
        java.util.Arrays.fill(voltage, Complex.ZERO);
        for (var bus : network.getBusList()) voltage[bus.getSortNumber()] = bus.getVoltage();
        var current = network.getYMatrix().multiply(voltage);
        double maximum = 0;
        String leading = "";
        for (var bus : network.getBusList()) if (bus.isActive()) {
            try {
                var injection = bus.injCurDynamic(network.getStaticLoadModel(),
                        network.getStaticLoadSwitchVolt(), network.getStaticLoadSwitchDeadZone());
                if (network.getCustomBusCurrInjHashtable() != null
                        && network.getCustomBusCurrInjHashtable().containsKey(bus.getId()))
                    injection = injection.add(network.getCustomBusCurrInjHashtable().get(bus.getId()));
                var residual = current[bus.getSortNumber()].subtract(injection);
                if (residual.abs() > maximum) { maximum = residual.abs(); leading = bus.getId() + " residual=" + residual; }
            } catch (Exception error) { throw new RuntimeException(error); }
        }
        System.out.println("TD_KCL_RESIDUAL maximum=" + maximum + " " + leading);
        return maximum;
    }

    @Test void explicitBus526SelectionPreservesItsDemandAndOtherLoads() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(1, .005, .02, 1, true, true, "Bus526")) {
            assertEquals(1, fixture.ports.size());
            var port = fixture.ports.get(0);
            assertEquals("Bus526", port.getDStabBus().getId());
            assertEquals(145.3, port.consumedPower.getReal() * port.transmissionMva, 1e-5);
            assertEquals(-34.9, port.consumedPower.getImaginary() * port.transmissionMva, 1e-5);
            assertFalse(fixture.transmission.getBus("Bus526").isLoad());
            assertTrue(fixture.transmission.getBus("Bus138").isLoad());
            assertTrue(!fixture.transmission.getBus("Bus138").getContributeLoadList().isEmpty());
            assertTrue(port.dynamicNetworkSolver != null);
            assertTrue(port.powerflow == null);
        }
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Ieee300Ieee8500DynamicFixture(2, .005, .02, 1, true, true, "Bus526"));
    }

    @Test void dynamicAbcSolverPreservesZipResponseAndFaultTrajectory() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        var checkpoints = new java.util.ArrayList<java.util.List<Complex>>();
        var powers = new java.util.ArrayList<Complex>();
        for (boolean dynamic : new boolean[] {false, true}) {
            try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .04, 2, true, dynamic)) {
                var port = fixture.ports.get(0);
                assertEquals(dynamic, port.dynamicNetworkSolver != null);
                assertEquals(dynamic, port.powerflow == null);
                var initialVoltage = port.getDStabBus().getVoltage();
                int index = 0;
                for (double scale : new double[] {1, .9, 1.05, 1}) {
                    port.evaluate(initialVoltage.multiply(scale).multiply(new Complex(Math.cos(.03), Math.sin(.03))));
                    if (!dynamic) powers.add(port.consumedPower);
                    else assertTrue(powers.get(index).subtract(port.consumedPower).abs() < 1e-7,
                            "Dynamic ABC solver changed the supplied ZIP load response");
                    index++;
                }
                port.evaluate(initialVoltage);
                fixture.algorithm.setSimuOutputHandler(new StateMonitor());
                fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                        fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                        .01, .01), "solver-parity-fault");
                assertTrue(fixture.algorithm.initialization());
                index = 0;
                while (fixture.algorithm.getSimuTime() < .04 - 1e-12) {
                    assertTrue(fixture.algorithm.solveDEqnStep(true));
                    var values = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
                    if (!dynamic) checkpoints.add(values);
                    else for (int i = 0; i < values.size(); i++) assertTrue(
                            checkpoints.get(index).get(i).subtract(values.get(i)).abs() < 1e-7,
                            "Dynamic feeder solver changed transmission trajectory");
                    index++;
                }
                if (dynamic) assertTrue(port.dynamicNetworkSolver.linearSolves > 0);
            }
        }
    }

    @Test void machineExportPreservesPrecisionAndEventDuplicates() throws Exception {
        var samples = new java.util.LinkedHashMap<Integer, StateMonitor.MonitorRecord>();
        samples.put(0, new StateMonitor.MonitorRecord(0, 1.0000000001234567));
        samples.put(1, new StateMonitor.MonitorRecord(.05, .999999987654321));
        samples.put(2, new StateMonitor.MonitorRecord(.05, 1.0000000123456789));
        var lines = new java.util.ArrayList<String>();
        Ieee300Ieee8500CoSimulationBenchmark.writeMachineTrace(java.util.Map.of("machine", samples), lines::add);
        assertEquals(4, lines.size());
        for (int i = 0; i < 3; i++) {
            var fields = lines.get(i + 1).split(",");
            assertEquals(samples.get(i).t, Double.parseDouble(fields[0]));
            assertEquals(samples.get(i).value, Double.parseDouble(fields[1]));
        }
    }

    @ParameterizedTest @ValueSource(doubles = {.005, .001})
    void coupledPrefaultRemainsAtItsOperatingPoint(double step) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, step, .06, 2)) {
            for (var port : fixture.ports) {
                var expected = port.consumedPower;
                for (int i = 0; i < 20; i++) port.evaluate(port.getDStabBus().getVoltage());
                assertTrue(expected.subtract(port.consumedPower).abs() < 1e-7, "Frozen feeder drift");
            }
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            assertTrue(fixture.algorithm.initialization());
            var initial = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
            for (int i = 0; i < 5; i++) assertTrue(fixture.solver.networkSolutionStep());
            double algebraic = 0;
            for (int i = 0; i < initial.size(); i++) algebraic = Math.max(algebraic,
                    initial.get(i).subtract(fixture.transmission.getBusList().get(i).getVoltage()).abs());
            System.out.println("TD_ALGEBRAIC_DRIFT step=" + step + " maximum=" + algebraic);
            assertTrue(algebraic < 1e-6, "Repeated algebraic solve moved the operating point");
            assertTrue(fixture.algorithm.performSimulation());
            double dynamic = 0;
            for (int i = 0; i < initial.size(); i++) dynamic = Math.max(dynamic,
                    initial.get(i).subtract(fixture.transmission.getBusList().get(i).getVoltage()).abs());
            System.out.println("TD_PREFAULT_DRIFT step=" + step + " maximum=" + dynamic);
            assertTrue(dynamic < 1e-5, "Unforced coupled dynamic drift");
        }
    }

    @Test void directReplacementMatchesPairedNortonFormulation() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        java.util.List<Complex> pairedVoltages;
        java.util.List<Complex> pairedPowers;
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .03, 1, true)) {
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .01, .005), "parity-disturbance");
            assertTrue(fixture.algorithm.initialization());
            assertTrue(fixture.algorithm.performSimulation());
            pairedVoltages = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
            pairedPowers = fixture.ports.stream().map(port -> port.consumedPower).toList();
        }
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .03, 1, false)) {
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .01, .005), "parity-disturbance");
            assertTrue(fixture.algorithm.initialization());
            assertTrue(fixture.algorithm.performSimulation());
            for (int i = 0; i < pairedVoltages.size(); i++) {
                assertTrue(pairedVoltages.get(i).subtract(fixture.transmission.getBusList().get(i)
                        .getVoltage()).abs() < 1e-7, "Norton-pair removal changed transmission voltage");
            }
            for (int i = 0; i < pairedPowers.size(); i++) {
                assertTrue(pairedPowers.get(i).subtract(fixture.ports.get(i).consumedPower).abs() < 1e-7,
                        "Norton-pair removal changed feeder power");
                assertFalse(fixture.ports.get(i).getDStabBus().isLoad());
                assertTrue(fixture.ports.get(i).getDStabBus().getContributeLoadList().isEmpty());
            }
        }
    }
    @Test void parallelFeedersMatchSequentialEvaluation() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        java.util.List<Complex> sequentialVoltages;
        java.util.List<Complex> sequentialPowers;
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .01, 1)) {
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            assertTrue(fixture.algorithm.initialization());
            assertTrue(fixture.algorithm.performSimulation());
            sequentialVoltages = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
            sequentialPowers = fixture.ports.stream().map(port -> port.consumedPower).toList();
        }
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .01, 2)) {
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            assertTrue(fixture.algorithm.initialization());
            assertTrue(fixture.algorithm.performSimulation());
            for (int i = 0; i < sequentialVoltages.size(); i++) {
                assertTrue(sequentialVoltages.get(i).subtract(fixture.transmission.getBusList().get(i)
                        .getVoltage()).abs() < 1e-11, "Parallel transmission trajectory mismatch");
            }
            for (int i = 0; i < sequentialPowers.size(); i++) {
                assertTrue(sequentialPowers.get(i).subtract(fixture.ports.get(i).consumedPower).abs() < 1e-10,
                        "Parallel feeder power mismatch");
            }
        }
    }

    @Test void baselineWithoutPorts() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        var fixture = new Ieee300Ieee8500DynamicFixture(0, .005, .06, 1, true);
        var initial = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
        fixture.algorithm.setSimuOutputHandler(new StateMonitor());
        assertTrue(fixture.algorithm.initialization());
        assertTrue(fixture.algorithm.performSimulation());
        double maximum = 0;
        for (int i = 0; i < initial.size(); i++) maximum = Math.max(maximum,
                initial.get(i).subtract(fixture.transmission.getBusList().get(i).getVoltage()).abs());
        System.out.println("TD_BASELINE_MAX_VOLTAGE_CHANGE " + maximum);
        assertTrue(maximum < 1e-7, "The supplied transmission operating point must remain flat");
    }
    @Test
    void independentFeederPortsPreservePowerAndParticipateInDynamicSteps() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .02);
        var first = fixture.ports.get(0);
        var second = fixture.ports.get(1);
        assertNotSame(first.feeder, second.feeder);
        assertNotSame(first.powerflow, second.powerflow);
        assertTrue(first.feeder.getBusList().size() > 4000, "Use the complete feeder");
        assertEquals(first.feeder.getBusList().size(), second.feeder.getBusList().size());
        for (var port : fixture.ports) {
            assertTrue(port.consumedPower.subtract(port.originalPower).abs() < 1e-7);
            // Cancellation of the old load must leave precisely the feeder demand.
            var voltage = port.getDStabBus().getVoltage();
            var netCurrent = port.nortonAdmittance.multiply(voltage).subtract(port.output);
            assertEquals(port.consumedPower.getReal(), voltage.multiply(netCurrent.conjugate()).getReal(), 1e-8);
            assertEquals(port.consumedPower.getImaginary(), voltage.multiply(netCurrent.conjugate()).getImaginary(), 1e-8);
            assertFalse(port.powerflow.isRegulatorControlEnabled());
            assertFalse(port.powerflow.isCapacitorControlEnabled());
            long beforeGetter = port.solves;
            port.getOutputObject();
            port.getStates(null);
            assertEquals(beforeGetter, port.solves, "Getters must not solve or advance the feeder");
        }
        var monitor = new StateMonitor();
        monitor.addBusStdMonitor(first.getDStabBus().getId());
        fixture.algorithm.setSimuOutputHandler(monitor);
        assertTrue(fixture.algorithm.initialization());
        long beforeSteps = first.solves;
        while (fixture.algorithm.getSimuTime() < .02 - 1e-12) {
            assertTrue(fixture.algorithm.solveDEqnStep(true));
        }
        assertEquals(.02, fixture.algorithm.getSimuTime(), 1e-12);
        assertTrue(first.solves > beforeSteps);
        assertTrue(first.evaluatedVoltage.subtract(first.getDStabBus().getVoltage()).abs() < 1e-7);
        assertTrue(monitor.getBusVoltTable().get(first.getDStabBus().getId()).size() >= 4);
    }

    @Test
    void transmissionFaultIsAppliedAndClearedWhileFeederTracksVoltage() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        var fixture = new Ieee300Ieee8500DynamicFixture(1, .005, .06);
        var port = fixture.ports.get(0);
        var monitor = new StateMonitor();
        monitor.addBusStdMonitor("Bus1");
        fixture.algorithm.setSimuOutputHandler(monitor);
        fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                .02, .02), "transmission-disturbance");
        assertTrue(fixture.algorithm.initialization());
        var eventSides = new java.util.ArrayList<String>();
        fixture.solver.setEventBoundaryObserver((time, before) -> eventSides.add(time + ":" + before));
        assertTrue(fixture.algorithm.performSimulation());
        assertEquals(.06, fixture.algorithm.getSimuTime(), 1e-10);
        assertEquals(4, eventSides.size(), "Keep both event sides at fault application and clearing");
        var voltages = monitor.getBusVoltTable().get("Bus1").values();
        double minimum = voltages.stream().mapToDouble(record -> record.value).min().orElseThrow();
        double maximum = voltages.stream().mapToDouble(record -> record.value).max().orElseThrow();
        assertTrue(maximum - minimum > 1e-4, "Fault must produce a measurable response");
        assertTrue(port.solves > 12);
        assertTrue(port.evaluatedVoltage.subtract(port.getDStabBus().getVoltage()).abs() < 1e-7);
        System.out.println("TD_SMOKE solves=" + port.solves + " pfIterations=" + port.powerflowIterations
                + " pfSeconds=" + port.powerflowNanos / 1e9
                + " numericFactors=" + port.powerflow.getFixedPointYMatrixNumericFactorizationCount());
    }
}
