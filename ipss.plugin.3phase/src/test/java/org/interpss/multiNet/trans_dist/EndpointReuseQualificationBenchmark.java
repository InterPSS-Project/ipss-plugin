package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.threePhase.basic.dstab.DStab3PBus;
import org.interpss.threePhase.dynamic.DStabNetwork3Phase;
import org.interpss.threePhase.dynamic.algo.DynamicEventProcessor3Phase;
import org.interpss.threePhase.dynamic.model.impl.SinglePhaseACMotor;
import org.interpss.threePhase.model.TestSinglePhaseACMotorModel;
import org.interpss.threePhase.util.ThreePhaseObjectFactory;
import org.junit.jupiter.api.Test;

import com.interpss.core.acsc.PhaseCode;
import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.core.net.NetworkType;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.DynamicSimuAlgorithm;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.mach.Machine;

/** Explicit paired qualification; excluded from ordinary test discovery. */
class EndpointReuseQualificationBenchmark {
    private record Frame(double time, String side, List<Complex> voltage, double[] machine, double[] motor) { }
    private record Run(List<Frame> frames, long reused, int networkCalls, long feederSolves) { }

    @Test void transmissionOnly() throws Exception { compare("T_ONLY", transmission(0, false), transmission(0, true)); }
    @Test void transmissionDistribution() throws Exception { compare("T_D", transmission(2, false), transmission(2, true)); }
    @Test void distributionOnly() throws Exception { compare("D_ONLY", distribution(false, false), distribution(true, false)); }
    @Test void distributionMotorProtection() throws Exception {
        compare("D_PROTECTION", distribution(false, true), distribution(true, true));
    }
    @Test void unbalancedDistribution() throws Exception {
        compare("D_UNBALANCED", distribution(false, false, true), distribution(true, false, true));
    }
    @Test void unbalancedDistributionMotorProtection() throws Exception {
        compare("D_UNBALANCED_PROTECTION", distribution(false, true, true), distribution(true, true, true));
    }

    @Test void positiveSequenceCertificateRejectsChangedCurrentVoltageAndMatrix() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var f = new Ieee300Ieee8500DynamicFixture(0, .005, .5)) {
            f.algorithm.setSimuOutputHandler(new StateMonitor());
            assertTrue(f.algorithm.initialization());
            assertTrue(f.algorithm.solveDEqnStep(true));
            var capture = com.interpss.dstab.algo.defaultImpl.AbstractDStabSolver.class
                    .getDeclaredMethod("captureCorrectedEndpointState");
            capture.setAccessible(true);
            Object certificate = capture.invoke(f.solver);
            assertNotNull(certificate);
            assertEquals(certificate, capture.invoke(f.solver));
            var telemetry = DStabSolverImpl.class.getDeclaredField("lastNetworkSolutionDiagnostics");
            telemetry.setAccessible(true);
            var accepted = f.solver.getLastNetworkSolutionDiagnostics();
            telemetry.set(f.solver, new DStabSolverImpl.NetworkSolutionDiagnostics(accepted.stage(),
                    accepted.stepStartTime(), accepted.evaluationTime(), accepted.iterations(), accepted.iterationLimit(),
                    1e-4, 1e-5, accepted.leadingBusId(), accepted.previousVoltage(), accepted.voltage(), true, "CONVERGED"));
            double originalTolerance = f.solver.getVoltageTolerance();
            f.solver.setVoltageTolerance(1e-4);
            assertNull(capture.invoke(f.solver), "Loose convergence cannot certify an under-refined endpoint");
            f.solver.setVoltageTolerance(originalTolerance); telemetry.set(f.solver, accepted);
            var proxy = (com.interpss.dstab.DStabilityNetwork) java.lang.reflect.Proxy.newProxyInstance(
                    com.interpss.dstab.DStabilityNetwork.class.getClassLoader(),
                    new Class<?>[] {com.interpss.dstab.DStabilityNetwork.class},
                    (instance, method, arguments) -> method.invoke(f.transmission, arguments));
            var unknownBackend = new DStabSolverImpl(DStabObjectFactory.createDynamicSimuAlgorithm(proxy));
            telemetry.set(unknownBackend, accepted);
            assertNull(capture.invoke(unknownBackend), "An unqualified backend must retain its network solve");
            var unknownSolver = new DStabSolverImpl(f.algorithm) {
                @Override public boolean networkSolutionStep() throws com.interpss.dstab.common.DStabSimuException {
                    return super.networkSolutionStep();
                }
            };
            telemetry.set(unknownSolver, accepted);
            assertNull(capture.invoke(unknownSolver), "An unqualified solver override must retain its network solve");
            var bus = f.transmission.getBus("Bus526");
            Complex voltage = bus.getVoltage();
            bus.setVoltage(voltage.multiply(new Complex(1, 1e-5)));
            assertNotEquals(certificate, capture.invoke(f.solver));
            bus.setVoltage(voltage);
            assertEquals(certificate, capture.invoke(f.solver));
            var custom = f.transmission.getCustomBusCurrInjHashtable();
            assertNotNull(custom);
            Complex previous = custom.get(bus.getId());
            custom.put(bus.getId(), (previous == null ? Complex.ZERO : previous).add(new Complex(.001, 0)));
            assertNotEquals(certificate, capture.invoke(f.solver));
            if (previous == null) custom.remove(bus.getId()); else custom.put(bus.getId(), previous);
            assertEquals(certificate, capture.invoke(f.solver));
            var matrix = f.transmission.getYMatrix();
            int row = bus.getSortNumber();
            Complex original = matrix.getA(row, row);
            matrix.setA(original.add(new Complex(.001, 0)), row, row);
            assertNotEquals(certificate, capture.invoke(f.solver));
            matrix.setA(original, row, row);
            assertNotEquals(certificate, capture.invoke(f.solver), "A matrix revision must invalidate even if values return");
        }
    }

    private static void reuse(DStabSolverImpl solver, boolean enabled) throws Exception {
        solver.getClass().getMethod("setReuseCorrectedEndpoint", boolean.class).invoke(solver, enabled);
        try {
            // This fixture owns the static feeders and its read-only observers.
            solver.getClass().getMethod("setCorrectedEndpointReuseEligibility", java.util.function.BooleanSupplier.class)
                    .invoke(solver, (java.util.function.BooleanSupplier) () -> true);
        } catch (NoSuchMethodException unguardedTrial) {
            // Retain the initial, deliberately unguarded experiment for comparison.
        }
    }
    private static long reused(DStabSolverImpl solver) throws Exception {
        return (long) solver.getClass().getMethod("getReusedCorrectedEndpoints").invoke(solver);
    }

    private static Run transmission(int count, boolean reuse) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var f = new Ieee300Ieee8500DynamicFixture(count, .005, .5, 2, true, true,
                count == 0 ? Set.of() : Set.of("Bus63", "Bus526"), true)) {
            f.enableFaultContinuation(8);
            f.algorithm.setSimuOutputHandler(new StateMonitor());
            f.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", f.transmission,
                    SimpleFaultCode.GROUND_3P, new Complex(0, .5), null, .1, .02), "endpoint-fault");
            assertTrue(f.algorithm.initialization());
            f.configureTransientTolerances(1e-6, 1e-4, 1e-4);
            f.enablePrimaryInterfaceVoltageGuard();
            reuse(f.solver, reuse);
            List<Frame> frames = new ArrayList<>();
            int[] calls = {0};
            f.observeNetworkSolutions((stage, time, iterations, current, converged) -> {
                assertTrue(converged); calls[0]++;
            });
            f.observeInterfaceVoltages((stage, time, change, tolerance, converged) -> {
                assertTrue(converged && Double.isFinite(change) && change <= tolerance);
                assertEquals(5e-7, tolerance, 0);
            });
            frames.add(frame(f.transmission, 0, "initial", List.of()));
            f.solver.setEventBoundaryObserver((time, before) ->
                    frames.add(frame(f.transmission, time, before ? "left" : "right", List.of())));
            while (f.algorithm.getSimuTime() < .5 - 1e-12) {
                assertTrue(f.algorithm.solveDEqnStep(true));
                frames.add(frame(f.transmission, f.algorithm.getSimuTime(), "step", List.of()));
            }
            assertEquals(105, frames.size());
            return new Run(frames, reused(f.solver), calls[0], f.ports.stream().mapToLong(p -> p.solves).sum());
        }
    }

    private static Run distribution(boolean reuse, boolean protection) throws Exception {
        return distribution(reuse, protection, false);
    }
    private static Run distribution(boolean reuse, boolean protection, boolean unbalanced) throws Exception {
        IpssCorePlugin.init();
        IpssCorePlugin.configureSparseSolver("java-klu");
        // Reuse the existing electrical fixture without changing its test API.
        var factory = TestSinglePhaseACMotorModel.class.getDeclaredMethod("create2BusSys");
        factory.setAccessible(true);
        var net = (DStabNetwork3Phase) factory.invoke(new TestSinglePhaseACMotorModel());
        net.setNetworkType(NetworkType.DISTRIBUTION);
        assertTrue(ThreePhaseObjectFactory.createDistPowerFlowAlgorithm(net).powerflow());
        var bus = net.getBus("Bus1");
        List<SinglePhaseACMotor> motors = new ArrayList<>();
        int n = 0;
        for (var phase : new PhaseCode[] {PhaseCode.A, PhaseCode.B, PhaseCode.C}) {
            var motor = new SinglePhaseACMotor(bus, "M" + n);
            motor.setLoadPercent(unbalanced ? new double[] {25, 30, 20}[n] : 25);
            motor.setPhase(phase); motor.setMvaBase(25); n++;
            motors.add(motor);
        }
        bus.getPhaseADynLoadList().add(motors.get(0));
        bus.getPhaseBDynLoadList().add(motors.get(1));
        bus.getPhaseCDynLoadList().add(motors.get(2));
        var algorithm = DStabObjectFactory.createDynamicSimuAlgorithm(net);
        algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);
        algorithm.setSimuStepSec(.005); algorithm.setTotalSimuTimeSec(.5);
        algorithm.setSimuOutputHandler(new StateMonitor());
        algorithm.setDynamicEventHandler(new DynamicEventProcessor3Phase());
        net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                SimpleFaultCode.GROUND_3P, new Complex(0, protection ? .005 : .5), null, .1,
                protection ? .06 : .02), "distribution-fault");
        var solver = (DStabSolverImpl) algorithm.getSolver();
        solver.setVoltageTolerance(1e-9);
        // The severe unbalanced clearing control itself needs more than 48 iterations.
        // Use the same budget and strict tolerance on both sides of that pair.
        solver.setMaxIterationTimes(unbalanced && protection ? 200 : 48);
        assertTrue(algorithm.initialization());
        reuse(solver, reuse);
        List<Frame> frames = new ArrayList<>();
        frames.add(frame(net, 0, "initial", motors));
        solver.setEventBoundaryObserver((time, before) ->
                frames.add(frame(net, time, before ? "left" : "right", motors)));
        while (algorithm.getSimuTime() < .5 - 1e-12) {
            assertTrue(algorithm.solveDEqnStep(true));
            frames.add(frame(net, algorithm.getSimuTime(), "step", motors));
        }
        assertEquals(105, frames.size());
        if (protection) assertTrue(motors.stream().anyMatch(m -> m.getStage() != 1), "Protection must operate");
        return new Run(frames, reused(solver), -1, 0);
    }

    private static Frame frame(BaseDStabNetwork<?, ?> net, double time, String side, List<SinglePhaseACMotor> motors) {
        List<Complex> v = new ArrayList<>();
        List<Double> states = new ArrayList<>();
        for (var bus : net.getBusList()) {
            if (bus instanceof DStab3PBus abc) {
                var p = abc.get3PhaseVotlages(); v.add(p.a_0); v.add(p.b_1); v.add(p.c_2);
            } else v.add(bus.getVoltage());
            for (var gen : bus.getContributeGenList()) {
                var device = ((DStabGen) gen).getDynamicGenDevice();
                if (device instanceof Machine machine) { states.add(machine.getAngle()); states.add(machine.getSpeed()); }
            }
        }
        List<Double> motorStates = new ArrayList<>();
        var fields = java.util.Arrays.stream(SinglePhaseACMotor.ModelState.class.getFields())
                .filter(field -> !java.lang.reflect.Modifier.isStatic(field.getModifiers()))
                .sorted(java.util.Comparator.comparing(java.lang.reflect.Field::getName)).toList();
        for (var motor : motors) {
            var snapshot = new SinglePhaseACMotor.ModelState(motor);
            for (var field : fields) try {
                Object value = field.get(snapshot);
                if (value instanceof Number number) motorStates.add(number.doubleValue());
                else if (value instanceof Boolean flag) motorStates.add(flag ? 1. : 0.);
            } catch (IllegalAccessException failure) { throw new IllegalStateException(failure); }
        }
        return new Frame(time, side, v, states.stream().mapToDouble(Double::doubleValue).toArray(),
                motorStates.stream().mapToDouble(Double::doubleValue).toArray());
    }

    private static void compare(String name, Run reference, Run candidate) {
        assertEquals(reference.frames.size(), candidate.frames.size());
        assertEquals(0, reference.reused);
        assertTrue(candidate.reused > 0, "Ordinary steps must actually omit INITIAL");
        double dv = 0, da = 0, ds = 0, dm = 0;
        for (int n = 0; n < reference.frames.size(); n++) {
            var a = reference.frames.get(n); var b = candidate.frames.get(n);
            assertEquals(a.time, b.time, 0); assertEquals(a.side, b.side);
            for (int i = 0; i < a.voltage.size(); i++) dv = Math.max(dv, a.voltage.get(i).subtract(b.voltage.get(i)).abs());
            for (int i = 0; i < a.machine.length; i += 2) {
                da = Math.max(da, Math.abs(a.machine[i] - b.machine[i]));
                ds = Math.max(ds, Math.abs(a.machine[i+1] - b.machine[i+1]));
            }
            for (int i = 0; i < a.motor.length; i++) dm = Math.max(dm, Math.abs(a.motor[i] - b.motor[i]));
        }
        System.out.println("ENDPOINT_PAIR case=" + name + " complexVoltageErrorPu=" + dv
                + " angleErrorDegrees=" + Math.toDegrees(da) + " speedErrorPu=" + ds + " motorError=" + dm
                + " reused=" + candidate.reused + " networkCalls=" + reference.networkCalls + "/" + candidate.networkCalls
                + " feederSolves=" + reference.feederSolves + "/" + candidate.feederSolves);
        assertTrue(dv <= 1e-4 && Math.toDegrees(da) <= .01 && ds <= 1e-5 && dm <= 1e-4,
                "Endpoint reuse must preserve voltage, machine and motor trajectories");
    }
}
