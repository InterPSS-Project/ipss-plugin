package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;

import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.engine.FamilyDStab;

/** Import-to-engine integration against the matching Core 1.6.2 artifact. */
class JavaFirstEngineIntegrationTest {
    private static final double STEP = 0.005;

    private static com.interpss.simu.SimuContext load() throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", "testData/java-first/genrou-sexs.dyr");
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
        return context;
    }

    @Test void importedModelsInitializeOnTheNewEngine() throws Exception {
        var net = load().getDStabilityNet();
        var engine = new FamilyDStab(net, STEP);
        // Imported records use the existing IEEEVC owners, including zero
        // compensation. Assert the actual imported source and physical family.
        assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine.class,
                net.getMachine("Bus1-mach1"));
        assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVcEConstMachine.class,
                net.getMachine("Bus2-mach1"));
        assertEquals(1, engine.family("IEEEVC_GENROU").size());
        assertEquals(1, engine.family("IEEEVC_GENCLS").size());
        assertEquals(1, engine.family("SEXS").size());
        var initial = engine.sample();
        engine.run(STEP, 0.2, sample -> {
            assertEquals(1.0, sample.get("Bus1-mach1.speed"), 1e-8);
            assertEquals(initial.get("Bus1-mach1.efd"), sample.get("Bus1-mach1.efd"), 1e-7);
        });
    }

    @Test void importedControllerRoleRecordingUsesSelectedDisplayNames() throws Exception {
        var engine = new FamilyDStab(load().getDStabilityNet(), STEP)
                .busFault("Bus1", new Complex(0.0, 0.2), 0.05, 0.05);
        var baseline = new FamilyDStab(load().getDStabilityNet(), STEP)
                .busFault("Bus1", new Complex(0.0, 0.2), 0.05, 0.05);
        var monitor = new StateMonitor();
        var role = com.interpss.dstab.engine.ControllerRecording.Role.EXCITER;
        monitor.addControllerMonitor("Bus1-mach1", role);
        var recording = monitor.prepareControllerMonitoring(engine, 64);
        assertEquals(5, recording.channels().size());
        monitor.recordControllers();
        int count = 1;
        for (int step = 1; step <= 40; step++) {
            engine.step(STEP); baseline.step(STEP);
            assertEquals(baseline.sample(), engine.sample());
            if (step % 2 == 0) {
                monitor.recordControllers(); count++;
                int channel = recording.channelIndex("Bus1-mach1", role,
                        com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_EXC_EFD);
                assertEquals(engine.sample().get("Bus1-mach1.efd"), recording.value(channel, count - 1));
            }
            if (step == 10) { monitor.recordControllers(); count++; }
        }
        assertEquals(22, count); assertEquals(count, recording.size());
        assertEquals(baseline.networkSolves(), engine.networkSolves());
        assertEquals(baseline.factorizations(), engine.factorizations());
        var samples = monitor.getControllerSamples("Bus1-mach1", role,
                com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_EXC_EFD);
        assertEquals(count, samples.values().length);
        var errors = monitor.getControllerSamples("Bus1-mach1", role, "Voltage error");
        assertEquals(count, errors.values().length);
        assertTrue(java.util.Arrays.stream(errors.values()).max().orElseThrow()
                - java.util.Arrays.stream(errors.values()).min().orElseThrow() > 0.001);
        assertEquals(errors.times()[5], errors.times()[6]);
        assertEquals(Double.doubleToRawLongBits(errors.values()[5]), Double.doubleToRawLongBits(errors.values()[6]));
        monitor.releaseControllerMonitoring();
        assertEquals(count, monitor.getControllerSamples("Bus1-mach1", role, "First integrator").values().length);
    }

    @Test void importedAutomaticRecordingForcesFaultSidesOnThinnedOutput() throws Exception {
        var engine = new FamilyDStab(load().getDStabilityNet(), STEP)
                .busFault("Bus1", new Complex(0.0, 0.2), 0.05, 0.05);
        var baseline = new FamilyDStab(load().getDStabilityNet(), STEP)
                .busFault("Bus1", new Complex(0.0, 0.2), 0.05, 0.05);
        var monitor = new StateMonitor();
        var role = com.interpss.dstab.engine.ControllerRecording.Role.EXCITER;
        monitor.addControllerMonitor("Bus1-mach1", role);
        var recording = monitor.prepareControllerMonitoring(engine, 32);
        monitor.runControllers(STEP, 0.12, 4);
        for (int step = 0; step < 24; step++) baseline.step(STEP);
        assertArrayEquals(new double[] {0, .02, .04, .05, .05, .06, .08, .1, .1, .12}, recording.times());
        assertEquals(baseline.sample(), engine.sample());
        assertEquals(baseline.networkSolves(), engine.networkSolves());
        assertEquals(baseline.factorizations(), engine.factorizations());
        var error = monitor.getControllerSamples("Bus1-mach1", role, "Voltage error");
        assertTrue(Math.abs(error.values()[3] - error.values()[4]) > .01);
        var efd = monitor.getControllerSamples("Bus1-mach1", role,
                com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_EXC_EFD);
        assertEquals(engine.sample().get("Bus1-mach1.efd"), efd.values()[9]);
        monitor.releaseControllerMonitoring();
    }

    @Test void importedFaultCaseMatchesTheReferenceEnvelope() throws Exception {
        var context = load();
        var net = context.getDStabilityNet();
        var engine = new FamilyDStab(net, STEP).busFault("Bus1", new Complex(0.0, 0.2), 0.05, 0.05);
        var algo = context.getDynSimuAlgorithm();
        algo.setSimuStepSec(STEP);
        algo.setTotalSimuTimeSec(1.0);
        algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(new DStabSolverImpl(algo));
        net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0.0, 0.2), null, 0.05, 0.05), "Fault");
        assertTrue(algo.initialization());
        double initialEfd = engine.sample().get("Bus1-mach1.efd");
        double maximumEfdChange = 0;
        for (int step = 0; step < 200; step++) {
            engine.step(STEP);
            assertTrue(algo.solveDEqnStep(true));
            var sample = engine.sample();
            var machine = net.getMachine("Bus1-mach1");
            assertEquals(machine.getAngle(), sample.get("Bus1-mach1.angle"), 0.01, "angle step " + step);
            assertEquals(machine.getSpeed(), sample.get("Bus1-mach1.speed"), 1e-4, "speed step " + step);
            assertEquals(machine.getEfd(), sample.get("Bus1-mach1.efd"), 0.03, "Efd step " + step);
            maximumEfdChange = Math.max(maximumEfdChange, Math.abs(sample.get("Bus1-mach1.efd") - initialEfd));
        }
        assertTrue(maximumEfdChange > 0.01, "the imported exciter responds to the fault");
    }
}
