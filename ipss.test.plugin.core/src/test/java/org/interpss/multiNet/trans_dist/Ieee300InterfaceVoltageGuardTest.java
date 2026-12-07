package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.junit.jupiter.api.Test;

import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl.VoltageConvergenceNorm;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.mach.Machine;

class Ieee300InterfaceVoltageGuardTest {
    private record Frame(double time, String side, List<Complex> voltages, double[] angles, double[] speeds) { }
    private record Trajectory(List<Frame> frames, int observedCalls, double maximumVoltageChange,
            double maximumKcl, long voltageOnlyCorrections) { }

    @Test void interfaceToleranceTracksHalfTheTransmissionTolerance() {
        for (double tolerance : new double[] {1e-9, 1e-6, 1e-4, Double.MAX_VALUE})
            assertEquals(tolerance / 2, Ieee300Ieee8500DynamicFixture.interfaceVoltageTolerancePu(tolerance), 0);
    }

    @Test void rejectsInvalidOrUnderflowedTransmissionTolerance() {
        for (double value : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.MIN_VALUE})
            assertThrows(IllegalStateException.class,
                    () -> Ieee300Ieee8500DynamicFixture.interfaceVoltageTolerancePu(value));
    }

    @Test void phasorChangeIncludesAnglesAndUsesTheTransmissionNorm() {
        var rotated = new Complex(Math.cos(6e-7), Math.sin(6e-7));
        assertEquals(1, rotated.abs(), 1e-15);
        assertTrue(Ieee300Ieee8500DynamicFixture.interfaceVoltageChangePu(Complex.ONE, rotated,
                VoltageConvergenceNorm.MAX_COMPONENT) > 5e-7, "A phase-only change must not pass");
        var step = new Complex(6e-7, 6e-7);
        assertEquals(6e-7, Ieee300Ieee8500DynamicFixture.interfaceVoltageChangePu(Complex.ZERO, step,
                VoltageConvergenceNorm.MAX_COMPONENT), 1e-20);
        assertEquals(Math.sqrt(2) * 6e-7, Ieee300Ieee8500DynamicFixture.interfaceVoltageChangePu(Complex.ZERO,
                step, VoltageConvergenceNorm.COMPLEX_MAGNITUDE), 1e-20);
        assertEquals(Double.POSITIVE_INFINITY, Ieee300Ieee8500DynamicFixture.interfaceVoltageChangePu(null,
                Complex.ONE, VoltageConvergenceNorm.MAX_COMPONENT));
        assertThrows(IllegalStateException.class, () -> Ieee300Ieee8500DynamicFixture.interfaceVoltageChangePu(
                Complex.ONE, Complex.NaN, VoltageConvergenceNorm.MAX_COMPONENT));
    }

    @Test void voltagePrimaryFaultTrajectoryMatchesStrictControlThroughHalfASecond() throws Exception {
        var reference = trajectory(false);
        var guarded = trajectory(true);
        assertEquals(105, reference.frames.size());
        assertEquals(reference.frames.size(), guarded.frames.size());
        assertEquals(322, guarded.observedCalls);
        assertTrue(guarded.voltageOnlyCorrections > 0, "The voltage guard must independently request correction");
        assertTrue(guarded.maximumVoltageChange <= 5e-7);
        assertTrue(guarded.maximumKcl < 1e-4);
        double voltageError = 0, complexError = 0, angleError = 0, speedError = 0;
        for (int n = 0; n < reference.frames.size(); n++) {
            var a = reference.frames.get(n);
            var b = guarded.frames.get(n);
            assertEquals(a.time, b.time, 0);
            assertEquals(a.side, b.side);
            for (int i = 0; i < a.voltages.size(); i++) {
                voltageError = Math.max(voltageError, Math.abs(a.voltages.get(i).abs() - b.voltages.get(i).abs()));
                complexError = Math.max(complexError, a.voltages.get(i).subtract(b.voltages.get(i)).abs());
            }
            for (int i = 0; i < a.angles.length; i++) {
                angleError = Math.max(angleError, Math.abs(a.angles[i] - b.angles[i]));
                speedError = Math.max(speedError, Math.abs(a.speeds[i] - b.speeds[i]));
            }
        }
        assertTrue(voltageError <= 1e-4 && complexError <= 1e-4);
        assertTrue(Math.toDegrees(angleError) <= .01 && speedError <= 1e-5);
        System.out.println("TD_PRIMARY_VOLTAGE_PAIR maximumVoltageErrorPu=" + voltageError
                + " maximumComplexErrorPu=" + complexError + " maximumAngleErrorDegrees=" + Math.toDegrees(angleError)
                + " maximumSpeedErrorPu=" + speedError + " maximumAcceptedInterfaceChangePu="
                + guarded.maximumVoltageChange + " voltageOnlyPortCorrections=" + guarded.voltageOnlyCorrections);
    }

    private static Trajectory trajectory(boolean primaryVoltage) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .5, 2, true, true,
                Set.of("Bus63", "Bus526"), true)) {
            fixture.enableFaultContinuation(8);
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", fixture.transmission,
                    SimpleFaultCode.GROUND_3P, new Complex(0, .5), null, .1, .02), "primary-voltage-fault");
            assertTrue(fixture.algorithm.initialization());
            var machines = fixture.transmission.getBusList().stream()
                    .flatMap(bus -> bus.getContributeGenList().stream())
                    .map(gen -> ((DStabGen) gen).getDynamicGenDevice())
                    .filter(Machine.class::isInstance).map(Machine.class::cast).toList();
            var frames = new ArrayList<Frame>();
            frames.add(frame(fixture, machines, 0, "initial"));
            fixture.configureTransientTolerances(primaryVoltage ? 1e-6 : 1e-9,
                    primaryVoltage ? 1e-4 : 1e-7, primaryVoltage ? 1e-4 : 1e-6);
            int[] observed = {0};
            double[] maximumChange = {0}, maximumKcl = {0};
            if (primaryVoltage) {
                fixture.enablePrimaryInterfaceVoltageGuard();
                fixture.observeInterfaceVoltages((stage, time, change, tolerance, converged) -> {
                    assertTrue(converged);
                    assertEquals(.5 * fixture.solver.getVoltageTolerance(), tolerance, 0);
                    assertTrue(Double.isFinite(change) && change <= tolerance,
                            "Accepted a boundary voltage outside half the transmission tolerance");
                    maximumChange[0] = Math.max(maximumChange[0], change);
                    observed[0]++;
                });
            }
            fixture.faultContinuation.observer = level ->
                    maximumKcl[0] = Math.max(maximumKcl[0], level.kclResidualPu());
            fixture.solver.setEventBoundaryObserver((time, before) ->
                    frames.add(frame(fixture, machines, time, before ? "event_left" : "event_right")));
            while (fixture.algorithm.getSimuTime() < .5 - 1e-12) {
                assertTrue(fixture.algorithm.solveDEqnStep(true));
                frames.add(frame(fixture, machines, fixture.algorithm.getSimuTime(), "step"));
            }
            assertEquals(.5, fixture.algorithm.getSimuTime(), 1e-12);
            assertEquals(16, fixture.faultContinuation.solves);
            var last = frames.get(frames.size() - 1);
            for (int i = 0; i < last.voltages.size(); i++)
                assertTrue(Math.abs(last.voltages.get(i).abs() - frames.get(0).voltages.get(i).abs()) < .02);
            return new Trajectory(frames, observed[0], maximumChange[0], maximumKcl[0],
                    fixture.interfaceVoltageOnlyCorrections());
        }
    }

    private static Frame frame(Ieee300Ieee8500DynamicFixture fixture, List<Machine> machines,
            double time, String side) {
        return new Frame(time, side, fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList(),
                machines.stream().mapToDouble(Machine::getAngle).toArray(),
                machines.stream().mapToDouble(Machine::getSpeed).toArray());
    }
}
