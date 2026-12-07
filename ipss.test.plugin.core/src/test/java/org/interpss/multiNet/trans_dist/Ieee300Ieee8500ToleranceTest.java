package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.junit.jupiter.api.Test;

import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.mach.Machine;

class Ieee300Ieee8500ToleranceTest {
    private record Frame(double time, String side, List<Complex> voltages, double[] angles, double[] speeds) { }
    private record Trajectory(List<Frame> frames, int observedSolves, double maximumKcl) { }

    @Test void rejectsInvalidTolerances() {
        for (double value : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
            assertThrows(IllegalStateException.class,
                    () -> Ieee300Ieee8500DynamicFixture.requireValidTolerance(value));
        Ieee300Ieee8500DynamicFixture.requireValidTolerance(1e-4);
    }

    @Test void observerPreservesStrictTrajectoryAndHybridCaseRecovers() throws Exception {
        var reference = trajectory(false, 1e-9, 1e-7, 1e-6);
        var observed = trajectory(true, 1e-9, 1e-7, 1e-6);
        assertEquals(reference.frames.size(), observed.frames.size());
        assertTrue(observed.observedSolves > 28 * 3);
        assertTrue(observed.maximumKcl < 1e-6);
        for (int n = 0; n < reference.frames.size(); n++) {
            var a = reference.frames.get(n);
            var b = observed.frames.get(n);
            assertEquals(a.time, b.time, 0);
            assertEquals(a.side, b.side);
            for (int i = 0; i < a.voltages.size(); i++)
                assertTrue(a.voltages.get(i).subtract(b.voltages.get(i)).abs() < 1e-12,
                        "Residual observation changed a transmission voltage");
            assertArrayEquals(a.angles, b.angles, 1e-12);
            assertArrayEquals(a.speeds, b.speeds, 1e-12);
        }
        var loose = trajectory(true, 1e-6, 1e-4, 1e-4);
        assertEquals(reference.frames.size(), loose.frames.size());
        double voltageError = 0, angleError = 0, speedError = 0;
        for (int n = 0; n < reference.frames.size(); n++) {
            var a = reference.frames.get(n);
            var b = loose.frames.get(n);
            assertEquals(a.time, b.time, 0);
            assertEquals(a.side, b.side);
            for (int i = 0; i < a.voltages.size(); i++)
                voltageError = Math.max(voltageError, Math.abs(a.voltages.get(i).abs() - b.voltages.get(i).abs()));
            for (int i = 0; i < a.angles.length; i++) {
                angleError = Math.max(angleError, Math.abs(a.angles[i] - b.angles[i]));
                speedError = Math.max(speedError, Math.abs(a.speeds[i] - b.speeds[i]));
            }
        }
        assertTrue(loose.maximumKcl <= 1e-4);
        assertTrue(voltageError <= 1e-4, "Mixed tolerances exceeded the voltage-accuracy target");
        System.out.println("TD_TOLERANCE_PAIR maximumVoltageErrorPu=" + voltageError
                + " maximumAngleErrorDegrees=" + Math.toDegrees(angleError)
                + " maximumSpeedErrorPu=" + speedError + " maximumKclPu=" + loose.maximumKcl);
    }

    @Test void coarseOuterToleranceIsRejectedBeforeFault() throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .14, 2, true, true,
                java.util.Set.of("Bus63", "Bus526"), true)) {
            fixture.enableFaultContinuation(8);
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .1, .02), "coarse-tolerance-fault");
            assertTrue(fixture.algorithm.initialization());
            fixture.configureTransientTolerances(1e-4, 1e-4, 1e-4);
            boolean solved = true;
            while (solved && fixture.algorithm.getSimuTime() < .14 - 1e-12)
                solved = fixture.algorithm.solveDEqnStep(true);
            assertFalse(solved, "The known coarse-profile failure was not reproduced");
            assertTrue(fixture.algorithm.getSimuTime() < .1);
            System.out.println("TD_COARSE_TOLERANCE_REJECTED time=" + fixture.algorithm.getSimuTime());
        }
    }

    private static Trajectory trajectory(boolean observe, double voltage, double current, double kcl)
            throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .14, 2, true, true,
                java.util.Set.of("Bus63", "Bus526"), true)) {
            fixture.enableFaultContinuation(8);
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .1, .02), "tolerance-fault");
            assertTrue(fixture.algorithm.initialization());
            var machines = fixture.transmission.getBusList().stream()
                    .flatMap(bus -> bus.getContributeGenList().stream())
                    .map(gen -> ((DStabGen) gen).getDynamicGenDevice())
                    .filter(Machine.class::isInstance).map(Machine.class::cast).toList();
            var frames = new ArrayList<Frame>();
            frames.add(frame(fixture, machines, 0, "initial"));
            fixture.configureTransientTolerances(voltage, current, kcl);
            assertEquals(frames.get(0).voltages,
                    fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList());
            assertEquals(current, fixture.ports.get(0).currentTolerancePu, 0);
            assertEquals(kcl, fixture.faultContinuation.currentBalanceTolerancePu, 0);
            int[] calls = {0};
            double[] maximumKcl = {0};
            if (observe) {
                fixture.faultContinuation.observer = level ->
                        maximumKcl[0] = Math.max(maximumKcl[0], level.kclResidualPu());
                fixture.observeNetworkSolutions((stage, time, iterations, residual, converged) -> {
                    assertTrue(converged);
                    assertTrue(residual <= current);
                    calls[0]++;
                });
            }
            fixture.solver.setEventBoundaryObserver((time, before) -> frames.add(
                    frame(fixture, machines, time, before ? "event_left" : "event_right")));
            while (fixture.algorithm.getSimuTime() < .14 - 1e-12) {
                assertTrue(fixture.algorithm.solveDEqnStep(true));
                frames.add(frame(fixture, machines, fixture.algorithm.getSimuTime(), "step"));
            }
            assertEquals(.14, fixture.algorithm.getSimuTime(), 1e-12);
            assertEquals(16, fixture.faultContinuation.solves);
            var last = frames.get(frames.size() - 1);
            for (int i = 0; i < last.voltages.size(); i++) assertTrue(Math.abs(last.voltages.get(i).abs()
                    - frames.get(0).voltages.get(i).abs()) < .02);
            return new Trajectory(frames, calls[0], maximumKcl[0]);
        }
    }

    private static Frame frame(Ieee300Ieee8500DynamicFixture fixture, List<Machine> machines,
            double time, String side) {
        return new Frame(time, side, fixture.transmission.getBusList().stream()
                .map(bus -> bus.getVoltage()).toList(), machines.stream().mapToDouble(Machine::getAngle).toArray(),
                machines.stream().mapToDouble(Machine::getSpeed).toArray());
    }
}
