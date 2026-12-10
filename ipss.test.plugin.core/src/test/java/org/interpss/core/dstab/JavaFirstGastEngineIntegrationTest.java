package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.common.DStabOutSymbol;
import com.interpss.dstab.controller.gov.gast.PsseGASTGasTurGovernor;
import com.interpss.dstab.engine.FamilyDStab;

/** Actual adapter receiving for the GAST engine binding. The 5 ms envelope is
 * the existing governor gate, separate from exact legacy port qualification.
 * Original GASTD data are used unchanged; GAST retains its nine-field prefix.
 */
class JavaFirstGastEngineIntegrationTest {
    private static final String ROOT = "testData/adpter/psse/v33/SMIB/";
    private static final double STEP = .005;
    @TempDir Path temporary;

    private com.interpss.simu.SimuContext load(boolean extended) throws Exception {
        IpssCorePlugin.init();
        Path input = Path.of(ROOT + "SMIB_v33_genrou_gastd.dyr");
        if (!extended) {
            input = temporary.resolve("gast.dyr");
            String original = Files.readString(Path.of(ROOT + "SMIB_v33_genrou_gastd.dyr"));
            Files.writeString(input, original.replace(
                    "'GASTD' 1 0.05 0.4 0.1 3.0 1.0 2.0 1.2 0.0 0.0 0.00002 -0.00003 100.0",
                    "'GAST' 1 0.05 0.4 0.1 3.0 1.0 2.0 1.2 0.0 0.0"));
            assertFalse(Files.readString(input).contains("GASTD"));
        }
        var loader = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context = loader.loadDStab(ROOT + "SMIB_v33.raw", input.toString());
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c = assertInstanceOf(PsseGASTGasTurGovernor.class,
                context.getDStabilityNet().getMachine("Bus1-mach1").getGovernor());
        assertEquals(extended ? "GASTD" : "GAST", c.getName());
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
        return context;
    }

    @Test void bothRecordSchemasReceiveWithoutConstructingNativeBlocks() throws Exception {
        for (boolean extended : new boolean[] {false, true}) {
            var net = load(extended).getDStabilityNet();
            var machine = net.getMachine("Bus1-mach1");
            var source = (PsseGASTGasTurGovernor) machine.getGovernor();
            var engine = new FamilyDStab(net, STEP);
            assertEquals(1, engine.family("GAST").size());
            var initial = engine.sample();
            engine.run(STEP, .2, sample -> initial.forEach((key, value) ->
                    assertEquals(value, sample.get(key), 1e-7, key)));
            assertNull(source.t1DelayBlock);
            assertNull(source.t2DelayBlock);
            assertNull(source.t3DelayBlock);
        }
    }

    @Test void bothImportedSchemasMeetTheExistingFaultEnvelopeOnBothReferences() throws Exception {
        for (boolean extended : new boolean[] {false, true}) for (boolean base : new boolean[] {false, true}) {
            var context = load(extended);
            var net = context.getDStabilityNet();
            var engine = new FamilyDStab(net, STEP).busFault("Bus1", new Complex(0, .2), .05, .05);
            var algo = context.getDynSimuAlgorithm();
            algo.setSimuStepSec(STEP);
            algo.setTotalSimuTimeSec(.5);
            algo.setSimuOutputHandler(new StateMonitor());
            algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1", net,
                    com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .05, .05), "Fault");
            assertTrue(algo.initialization());
            double initial = engine.sample().get("Bus1-mach1.pm"), movement = 0;
            for (int step = 0; step <= 100; step++) {
                var sample = engine.sample();
                var m = net.getMachine("Bus1-mach1");
                assertEquals(m.getAngle(), sample.get("Bus1-mach1.angle"), .01, "angle step " + step);
                assertEquals(m.getSpeed(), sample.get("Bus1-mach1.speed"), 1e-4, "speed step " + step);
                assertEquals(m.getDStabBus().getVoltageMag(), sample.get("Bus1.vmag"), 1e-3, "voltage step " + step);
                assertEquals(m.getEfd(), sample.get("Bus1-mach1.efd"), .03, "field step " + step);
                double published = ((Number) m.getGovernor().getStates(m, null).get(DStabOutSymbol.OUT_SYMBOL_GOV_PM)).doubleValue();
                assertEquals(published, sample.get("Bus1-mach1.pm"), .005, "shaft step " + step);
                movement = Math.max(movement, Math.abs(sample.get("Bus1-mach1.pm") - initial));
                if (step < 100) { engine.step(STEP); assertTrue(algo.solveDEqnStep(true)); }
            }
            assertTrue(movement > 1e-6, "the governor must respond to the fault");
        }
    }
}
