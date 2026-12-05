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
import com.interpss.dstab.controller.exc.esurry.EsurryExciter;
import com.interpss.dstab.controller.exc.esurry.EsurryModels;
import com.interpss.dstab.mach.Machine;

/** Imported ESURRY typed data can opt into the Core ports with unchanged trajectories and diagnostics. */
class JavaFirstEsurryPortIntegrationTest {
    @org.junit.jupiter.api.io.TempDir java.nio.file.Path temporary;
    private static final double STEP = .0005;

    private List<Map<String, Double>> run(String type, boolean family, boolean baseSolver, boolean fault, double kd, boolean bypass) throws Exception {
        IpssCorePlugin.init();
        var fixture = java.nio.file.Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_esurry.dyr");
        var input = fixture;
        if (type.equals("EXAC1M")) {
            input = java.nio.file.Files.createTempFile(temporary, "alias-", ".dyr");
            java.nio.file.Files.writeString(input, java.nio.file.Files.readString(fixture).replace("'ESURRY'", "'EXAC1M'"));
        }
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", input.toString());
        var net = context.getDStabilityNet();
        Machine machine = net.getMachine("Bus1-mach1");
        var decoded = assertInstanceOf(EsurryExciter.class, machine.getExciter());
        decoded.getData().setKd(kd);
        if (bypass) {
            decoded.getData().setTr(0); decoded.getData().setTb(0); decoded.getData().setTd(0); decoded.getData().setT1(0);
        }
        if (family) {
            var imported = (EsurryExciter) machine.getExciter();
            var data = imported.getData();
            String id = imported.getId();
            machine.getControllerList().remove(imported);
            EsurryModels.install(DynModelSelector.legacy().use("ESURRY", DynModelSelector.Implementation.FAMILY),
                    id, data, machine);
            var controller = assertInstanceOf(FamilyController.class, machine.getExciter());
            assertEquals("ESURRY", controller.getFamily().name());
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
        for (int step = 0; step < 1000; step++) {
            assertTrue(algo.solveDEqnStep(true));
            samples.add(sample(machine));
        }
        return samples;
    }

    private static double[] nativeInputs(EsurryExciter c) {
        String[] names = {"transducer", "leadLag1", "leadLag2", "regulator", "fieldIntegrator", "vfeFilter", "washout", "rectifier"};
        double[] values = new double[names.length];
        for (int k = 0; k < names.length; k++) {
            String name = names[k];
            var block = c.getFieldWrapperList().stream().filter(w -> w.getFieldName().equals(name)).findFirst().orElseThrow().getField();
            values[k] = ((com.interpss.dstab.controller.cml.field.ICMLStaticBlock) block).getU();
        }
        return values;
    }
    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed());
        values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) ->
                values.put("recorded." + key, ((Number) value).doubleValue()));
        ((ICMLStateProvider) machine.getExciter()).getNamedStates().forEach((key, value) ->
                values.put("named." + key, value));
        double[] outputs, inputs;
        if (machine.getExciter() instanceof EsurryExciter c) {
            outputs = new double[] {c.getInternalFieldVoltage(), c.getSensedVoltage(), c.getFilteredFeedbackVoltage(),
                    c.getRateFeedback(), c.getSecondLeadLagOutput(), c.getFirstLeadLagOutput()};
            inputs = nativeInputs(c);
        } else {
            var c = (EsurryModels.Controller) machine.getExciter();
            outputs = new double[] {c.getInternalFieldVoltage(), c.getSensedVoltage(), c.getFilteredFeedbackVoltage(),
                    c.getRateFeedback(), c.getSecondLeadLagOutput(), c.getFirstLeadLagOutput()};
            inputs = c.getStateInputSnapshot();
        }
        for (int k = 0; k < outputs.length; k++) values.put("diagram." + k, outputs[k]);
        for (int k = 0; k < inputs.length; k++) values.put("input." + k, inputs[k]);
        return Map.copyOf(values);
    }

    @Test void importedPortsMatchBothReferenceSolversAndRecorderChannels() throws Exception {
        for (String type : new String[] {"ESURRY", "EXAC1M"}) {
            for (double kd : new double[] {0, .1}) for (boolean bypass : new boolean[] {false, true})
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var reference = run(type, false, base, fault, kd, bypass);
                var candidate = run(type, true, base, fault, kd, bypass);
                String profile = type + ", KD=" + kd + ", bypass=" + bypass + ", base solver=" + base + ", fault=" + fault;
                assertEquals(reference.size(), candidate.size(), profile + " sample count");
                for (int row = 0; row < reference.size(); row++) {
                    assertEquals(reference.get(row).keySet(), candidate.get(row).keySet(), profile + " channel names");
                    for (String key : reference.get(row).keySet())
                        assertEquals(reference.get(row).get(key), candidate.get(row).get(key), profile + ", row=" + row + ", channel=" + key);
                }
                double initial = reference.get(0).get("Efd");
                double movement = reference.stream().mapToDouble(row -> Math.abs(row.get("Efd") - initial)).max().orElseThrow();
                if (fault) assertTrue(movement > 1e-4, "the imported controller responds to the fault");
                else if (kd == 0) assertTrue(movement < 1e-7, "the imported KD=0 operating point holds");
                else assertTrue(movement > 1e-6, "native mixed-base startup remains explicit");
            }
        }
    }
    @Test void canonicalAndAliasRecordsKeepTheNativeTwentyFieldSchema() {
        for (String type : new String[] {"ESURRY", "EXAC1M"}) {
            var descriptor = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(type).orElseThrow();
            assertEquals(20, descriptor.parameterCount()); assertTrue(descriptor.recordSchema().accepts(20));
            assertFalse(descriptor.recordSchema().accepts(19)); assertFalse(descriptor.recordSchema().accepts(21));
            assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE, descriptor.supportStatus());
        }
    }
}