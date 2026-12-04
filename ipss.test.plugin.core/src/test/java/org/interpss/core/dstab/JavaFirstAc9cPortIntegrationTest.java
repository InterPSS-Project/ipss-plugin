package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;

import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyController;
import com.interpss.dstab.controller.exc.ac9c.Ac9cExciter;
import com.interpss.dstab.controller.exc.ac9c.Ac9cModels;
import com.interpss.dstab.mach.Machine;

/** Imported AC9C typed data can opt into the Core ports with unchanged trajectories and diagnostics. */
class JavaFirstAc9cPortIntegrationTest {
    private static final double STEP = .005;

    private static List<Map<String, Double>> run(String type, boolean family, boolean baseSolver, boolean fault, int sw1, int stage) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",
                        "testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + type.toLowerCase(java.util.Locale.ROOT) + ".dyr");
        var net = context.getDStabilityNet();
        Machine machine = net.getMachine("Bus1-mach1");
        var decoded = assertInstanceOf(Ac9cExciter.class, machine.getExciter());
        decoded.getData().setSw1(sw1); decoded.getData().setSct(stage == 3 ? 1 : 0);
        if (stage < 3) {
            decoded.getData().setVlim1(stage == 0 ? -20 : stage == 1 ? 20 : 30);
            decoded.getData().setVlim2(stage == 0 ? -30 : stage == 1 ? -20 : 20);
        }
        decoded.getData().setSpdmlt(stage % 2);
        if (family) {
            var imported = (Ac9cExciter) machine.getExciter();
            var data = imported.getData();
            String id = imported.getId();
            machine.getControllerList().remove(imported);
            Ac9cModels.install(DynModelSelector.legacy().use("AC9C", DynModelSelector.Implementation.FAMILY),
                    id, data, machine);
            var controller = assertInstanceOf(FamilyController.class, machine.getExciter());
            assertEquals("AC9C", controller.getFamily().name());
            assertEquals(1, controller.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm();
        assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(STEP);
        algo.setTotalSimuTimeSec(.5);
        algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(baseSolver ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,
                new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        var samples = new ArrayList<Map<String, Double>>();
        samples.add(sample(machine));
        for (int step = 0; step < 100; step++) {
            assertTrue(algo.solveDEqnStep(true));
            samples.add(sample(machine));
        }
        return samples;
    }

    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed());
        values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) ->
                values.put("recorded." + key, ((Number) value).doubleValue()));
        ((ICMLStateProvider) machine.getExciter()).getNamedStates().forEach((key, value) ->
                values.put("named." + key, value));
        return Map.copyOf(values);
    }

    @Test void importedPortsMatchBothReferenceSolversAndRecorderChannels() throws Exception {
        for (String type : new String[] {"AC9C"}) {
            for (int sw1 : new int[] {1, 2}) for (int stage : new int[] {0, 1, 2, 3})
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var reference = run(type, false, base, fault, sw1, stage);
                assertEquals(reference, run(type, true, base, fault, sw1, stage), type + ", SW1=" + sw1 + ", stage=" + stage + ", base solver=" + base + ", fault=" + fault);
                double initial = reference.get(0).get("Efd");
                double movement = reference.stream().mapToDouble(row -> Math.abs(row.get("Efd") - initial)).max().orElseThrow();
                if (fault) assertTrue(movement > 1e-4, "the imported controller responds to the fault");
                else assertTrue(movement < 1e-7, "the imported unfaulted operating point holds");
            }
        }
    }
}
