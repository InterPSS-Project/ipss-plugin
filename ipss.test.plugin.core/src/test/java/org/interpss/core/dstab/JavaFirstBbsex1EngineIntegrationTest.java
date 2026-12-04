package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;

import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.bbsex1.Bbsex1Exciter;
import com.interpss.dstab.engine.FamilyDStab;

/** Imported BBSEX1 data uses the existing 5 ms engine envelope: angle .01 rad,
 * speed 1e-4 pu, voltage 1e-3 pu and published field voltage .03 pu.
 * No reference parameter, sample time or acceptance threshold is fitted.
 */
class JavaFirstBbsex1EngineIntegrationTest {
    private static final double STEP = .005;

    private static com.interpss.simu.SimuContext load() throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",
                        "testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_bbsex1.dyr");
        // Resolve the equilibrium more tightly than the 1e-7 flat-operation gate.
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
        assertInstanceOf(Bbsex1Exciter.class, context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        return context;
    }

    @Test void importedFamilyHoldsTheOperatingPointWithoutInitializingLegacyModels() throws Exception {
        var net = load().getDStabilityNet();
        var machine = net.getMachine("Bus1-mach1");
        double angle = machine.getAngle(), field = machine.getEfd();
        var engine = new FamilyDStab(net, STEP);
        assertEquals(1, engine.family("GENROU").size());
        assertEquals(1, engine.family("GENCLS").size());
        assertEquals(1, engine.family("BBSEX1").size());
        var initial = engine.sample();
        engine.run(STEP, .5, sample -> initial.forEach((key, value) -> assertEquals(value, sample.get(key), 1e-7, key)));
        assertEquals(angle, machine.getAngle());
        assertEquals(field, machine.getEfd());
    }

    @Test void importedFaultCaseMatchesPublishedSignalsOnBothReferenceSolvers() throws Exception {
        for (boolean base : new boolean[] {false, true}) {
            var context = load();
            var net = context.getDStabilityNet();
            var engine = new FamilyDStab(net, STEP).busFault("Bus1", new Complex(0, .2), .05, .05);
            var algo = context.getDynSimuAlgorithm();
            algo.setSimuStepSec(STEP);
            algo.setTotalSimuTimeSec(1);
            algo.setSimuOutputHandler(new StateMonitor());
            algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1", net,
                    com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .05, .05), "Fault");
            assertTrue(algo.initialization());
            double initial = engine.sample().get("Bus1-mach1.efd"), movement = 0;
            for (int step = 0; step <= 200; step++) {
                var sample = engine.sample();
                var machine = net.getMachine("Bus1-mach1");
                assertEquals(machine.getAngle(), sample.get("Bus1-mach1.angle"), .01, "angle step " + step);
                assertEquals(machine.getSpeed(), sample.get("Bus1-mach1.speed"), 1e-4, "speed step " + step);
                assertEquals(machine.getDStabBus().getVoltageMag(), sample.get("Bus1.vmag"), 1e-3, "voltage step " + step);
                // Observe the current command, including event endpoints; getEfd() is the last consumed stage value.
                double published = ((Number) machine.getExciter().getStates(machine, null)
                        .get(com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_EXC_EFD)).doubleValue();
                assertEquals(published, sample.get("Bus1-mach1.efd"), .03, "field step " + step);
                movement = Math.max(movement, Math.abs(sample.get("Bus1-mach1.efd") - initial));
                if (step < 200) { engine.step(STEP); assertTrue(algo.solveDEqnStep(true)); }
            }
            assertTrue(movement > .01, "the imported exciter responds to the fault");
        }
    }
}
