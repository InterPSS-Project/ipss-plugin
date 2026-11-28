package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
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
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;

/** Additional paired checks at the engine's default 1e-4 network tolerance. */
class EndpointDefaultToleranceBenchmark {
    private static final java.lang.reflect.Method FRAME;
    private static final java.lang.reflect.Method COMPARE;
    private static final java.lang.reflect.Constructor<?> RUN;
    static {
        try {
            FRAME = EndpointReuseQualificationBenchmark.class.getDeclaredMethod("frame",
                    BaseDStabNetwork.class, double.class, String.class, List.class);
            FRAME.setAccessible(true);
            Class<?> run = Class.forName(EndpointReuseQualificationBenchmark.class.getName() + "$Run");
            RUN = run.getDeclaredConstructor(List.class, long.class, int.class, long.class); RUN.setAccessible(true);
            COMPARE = EndpointReuseQualificationBenchmark.class.getDeclaredMethod("compare", String.class, run, run);
            COMPARE.setAccessible(true);
        } catch (ReflectiveOperationException failure) { throw new ExceptionInInitializerError(failure); }
    }
    @Test void transmissionAtDefaultTolerance() throws Exception {
        COMPARE.invoke(null, "T_DEFAULT_1E4", transmission(false), transmission(true));
    }
    @Test void unbalancedProtectionAtDefaultTolerance() throws Exception {
        COMPARE.invoke(null, "D_DEFAULT_1E4", distribution(false), distribution(true));
    }
    private static Object frame(BaseDStabNetwork<?, ?> net, double time, String side, List<SinglePhaseACMotor> motors) {
        try { return FRAME.invoke(null, net, time, side, motors); }
        catch (ReflectiveOperationException failure) { throw new IllegalStateException(failure); }
    }
    private static void reuse(DStabSolverImpl solver, boolean enabled) throws Exception {
        solver.getClass().getMethod("setReuseCorrectedEndpoint", boolean.class).invoke(solver, enabled);
    }
    private static Object run(List<Object> frames, DStabSolverImpl solver) throws Exception {
        return RUN.newInstance(frames, (long)solver.getClass().getMethod("getReusedCorrectedEndpoints").invoke(solver), -1, 0L);
    }
    private static Object transmission(boolean enabled) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var f = new Ieee300Ieee8500DynamicFixture(0, .005, .5)) {
            f.algorithm.setSimuOutputHandler(new StateMonitor());
            f.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", f.transmission,
                    SimpleFaultCode.GROUND_3P, new Complex(0,.5), null, .1,.02), "default-tolerance-fault");
            assertTrue(f.algorithm.initialization());
            f.configureTransientTolerances(1e-4,1e-4,1e-4); reuse(f.solver,enabled);
            List<Object> frames = new ArrayList<>(); frames.add(frame(f.transmission,0,"initial",List.of()));
            f.solver.setEventBoundaryObserver((time,left) -> frames.add(frame(f.transmission,time,left?"left":"right",List.of())));
            while (f.algorithm.getSimuTime()<.5-1e-12) {
                assertTrue(f.algorithm.solveDEqnStep(true));
                frames.add(frame(f.transmission,f.algorithm.getSimuTime(),"step",List.of()));
            }
            return run(frames,f.solver);
        }
    }
    private static Object distribution(boolean enabled) throws Exception {
        IpssCorePlugin.init(); IpssCorePlugin.configureSparseSolver("java-klu");
        var factory = TestSinglePhaseACMotorModel.class.getDeclaredMethod("create2BusSys"); factory.setAccessible(true);
        var net = (DStabNetwork3Phase)factory.invoke(new TestSinglePhaseACMotorModel());
        net.setNetworkType(NetworkType.DISTRIBUTION);
        assertTrue(ThreePhaseObjectFactory.createDistPowerFlowAlgorithm(net).powerflow());
        var bus = net.getBus("Bus1"); List<SinglePhaseACMotor> motors = new ArrayList<>();
        int n=0;
        for (var phase : new PhaseCode[] {PhaseCode.A,PhaseCode.B,PhaseCode.C}) {
            var motor = new SinglePhaseACMotor(bus,"M"+n);
            motor.setLoadPercent(new double[]{25,30,20}[n++]); motor.setPhase(phase); motor.setMvaBase(25); motors.add(motor);
        }
        bus.getPhaseADynLoadList().add(motors.get(0)); bus.getPhaseBDynLoadList().add(motors.get(1));
        bus.getPhaseCDynLoadList().add(motors.get(2));
        var a = DStabObjectFactory.createDynamicSimuAlgorithm(net); a.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);
        a.setSimuStepSec(.005); a.setTotalSimuTimeSec(.5); a.setSimuOutputHandler(new StateMonitor());
        a.setDynamicEventHandler(new DynamicEventProcessor3Phase());
        net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,SimpleFaultCode.GROUND_3P,
                new Complex(0,.005),null,.1,.06),"default-distribution-fault");
        var solver = (DStabSolverImpl)a.getSolver(); assertEquals(1e-4,solver.getVoltageTolerance(),0);
        solver.setMaxIterationTimes(200); assertTrue(a.initialization()); reuse(solver,enabled);
        List<Object> frames = new ArrayList<>(); frames.add(frame(net,0,"initial",motors));
        solver.setEventBoundaryObserver((time,left) -> frames.add(frame(net,time,left?"left":"right",motors)));
        while (a.getSimuTime()<.5-1e-12) {
            assertTrue(a.solveDEqnStep(true)); frames.add(frame(net,a.getSimuTime(),"step",motors));
        }
        return run(frames,solver);
    }
}
