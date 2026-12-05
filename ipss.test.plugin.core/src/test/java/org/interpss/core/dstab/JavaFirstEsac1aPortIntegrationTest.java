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
import com.interpss.dstab.controller.exc.esac1a.Esac1aExciter;
import com.interpss.dstab.controller.exc.esac1a.Esac1aModels;
import com.interpss.dstab.mach.Machine;

/** Imported ESAC1A typed data can opt into the Core ports with unchanged trajectories and diagnostics. */
class JavaFirstEsac1aPortIntegrationTest {
    private static final double STEP = .005;

    private static List<Map<String, Double>> run(String type, boolean family, boolean baseSolver, boolean fault, boolean speed, boolean bypass) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",
                        "testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + type.toLowerCase(java.util.Locale.ROOT) + ".dyr");
        var net = context.getDStabilityNet();
        Machine machine = net.getMachine("Bus1-mach1");
        var decoded = assertInstanceOf(Esac1aExciter.class, machine.getExciter());
        decoded.getData().setSpdmlt(speed ? 1 : 0);
        if (bypass) {
            decoded.getData().setTr(0); decoded.getData().setTb(0); decoded.getData().setTa(0);
        }
        if (family) {
            var imported = (Esac1aExciter) machine.getExciter();
            var data = imported.getData();
            String id = imported.getId();
            machine.getControllerList().remove(imported);
            Esac1aModels.install(DynModelSelector.legacy().use("ESAC1A", DynModelSelector.Implementation.FAMILY),
                    id, data, machine);
            var controller = assertInstanceOf(FamilyController.class, machine.getExciter());
            assertEquals("ESAC1A", controller.getFamily().name());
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
        double[] normalized, inputs;
        if (machine.getExciter() instanceof Esac1aExciter c) {
            normalized = c.getStateSnapshot(); inputs = c.getStateInputSnapshot();
        } else {
            var c = (Esac1aModels.Controller) machine.getExciter();
            normalized = c.getStateSnapshot(); inputs = c.getStateInputSnapshot();
        }
        for (int k = 0; k < normalized.length; k++) {
            values.put("normalized." + k, normalized[k]); values.put("input." + k, inputs[k]);
        }
        return Map.copyOf(values);
    }

    @Test void importedPortsMatchBothReferenceSolversAndRecorderChannels() throws Exception {
        for (String type : new String[] {"ESAC1A", "ESAC1A_kf01"}) {
            for (boolean speed : new boolean[] {false, true}) for (boolean bypass : new boolean[] {false, true})
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var reference = run(type, false, base, fault, speed, bypass);
                var candidate = run(type, true, base, fault, speed, bypass);
                String profile = type + ", speed=" + speed + ", bypass=" + bypass + ", base solver=" + base + ", fault=" + fault;
                assertEquals(reference.size(), candidate.size(), profile + " sample count");
                for (int row = 0; row < reference.size(); row++) {
                    assertEquals(reference.get(row).keySet(), candidate.get(row).keySet(), profile + " channel names");
                    for (String key : reference.get(row).keySet())
                        assertEquals(reference.get(row).get(key), candidate.get(row).get(key), profile + ", row=" + row + ", channel=" + key);
                }
                double initial = reference.get(0).get("Efd");
                double movement = reference.stream().mapToDouble(row -> Math.abs(row.get("Efd") - initial)).max().orElseThrow();
                if (fault) assertTrue(movement > 1e-4, "the imported controller responds to the fault");
                else assertTrue(movement < 1e-7, "the imported unfaulted operating point holds");
            }
        }
    }
}
