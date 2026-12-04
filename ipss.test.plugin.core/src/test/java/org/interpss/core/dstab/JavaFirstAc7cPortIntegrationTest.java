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
import com.interpss.dstab.controller.exc.ac7c.Ac7cExciter;
import com.interpss.dstab.controller.exc.ac7c.Ac7cModels;
import com.interpss.dstab.mach.Machine;

/** Imported AC7C typed data can opt into the Core ports with unchanged trajectories and diagnostics. */
class JavaFirstAc7cPortIntegrationTest {
    private static final double STEP = .005;

    private static List<Map<String, Double>> run(String type, boolean family, boolean baseSolver, boolean fault, int sw1, int sw2) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",
                        "testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + type.toLowerCase(java.util.Locale.ROOT) + ".dyr");
        var net = context.getDStabilityNet();
        Machine machine = net.getMachine("Bus1-mach1");
        var decoded = assertInstanceOf(Ac7cExciter.class, machine.getExciter());
        decoded.getData().setSw1(sw1); decoded.getData().setSw2(sw2);
        decoded.getData().setVosLocation(sw1); decoded.getData().setSpdmlt(sw2 == 2 ? 1 : 0);
        if (family) {
            var imported = (Ac7cExciter) machine.getExciter();
            var data = imported.getData();
            String id = imported.getId();
            machine.getControllerList().remove(imported);
            Ac7cModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY),
                    id, data, machine);
            var controller = assertInstanceOf(FamilyController.class, machine.getExciter());
            assertEquals(type, controller.getFamily().name());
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
        for (String type : new String[] {"AC7C"}) {
            for (int sw1 : new int[] {1, 2}) for (int sw2 : new int[] {1, 2})
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var reference = run(type, false, base, fault, sw1, sw2);
                assertEquals(reference, run(type, true, base, fault, sw1, sw2), type + ", SW1=" + sw1 + ", SW2=" + sw2 + ", base solver=" + base + ", fault=" + fault);
                double initial = reference.get(0).get("Efd");
                double movement = reference.stream().mapToDouble(row -> Math.abs(row.get("Efd") - initial)).max().orElseThrow();
                if (fault) assertTrue(movement > 1e-4, "the imported controller responds to the fault");
                else assertTrue(movement < 1e-7, "the imported unfaulted operating point holds");
            }
        }
    }
}
