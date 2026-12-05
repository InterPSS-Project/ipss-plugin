package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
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
import com.interpss.dstab.controller.exc.st6c.St6cExciter;
import com.interpss.dstab.controller.exc.st6c.St6cData;
import com.interpss.dstab.controller.exc.st6c.St6cModels;
import com.interpss.dstab.mach.Machine;

/** Imported flat/wrapper public-API observations and retained solver trajectories. */
class JavaFirstSt6cPortIntegrationTest {
    private static Path record(String type) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + (type.equals("ST6C") ? "st6c" : "st6cu1") + ".dyr");
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals("ST6C", imported.getName());
        St6cData data = assertInstanceOf(St6cExciter.class, imported).getData();
        if (profile > 0 && profile != 8) {
            String[] fields = {"tr", "kpa", "kia", "kda", "tda", "vamax", "vamin", "kff", "km", "kci", "klr", "ilr", "vrmax", "vrmin", "kg", "tg", "vmmax", "vmmin", "ta", "kp", "ki", "xl", "thetap", "kc", "vbmax"};
            double[] values = {.02, 3, 4, .05, .1, 10, -10, 1, .5, 1, 1, 100, 10, -10, .1, .2, 10, -10, .1, 1, 0, 0, 0, 0, 10};
            for (int k = 0; k < fields.length; k++) data.setValue(fields[k], values[k]); data.setOel(1); data.setUel(1); data.setScl(1); data.setSw1(1);
        }
        if (profile == 1) data.setTr(0);
        if (profile == 2) data.setTg(0);
        if (profile == 3) data.setTa(0);
        if (profile == 4) { data.setTr(0); data.setTg(0); data.setTa(0); data.setTda(0); data.setSw1(2); }
        if (profile == 5) { data.setKi(.2); data.setXl(.1); data.setThetaP(23); data.setKc(.1); }
        if (profile == 6) { data.setTr(.0003); data.setTg(.0003); data.setTa(.0003); data.setTda(.0003); }
        if (profile == 7) { data.setOel(3); data.setUel(3); data.setScl(3); }
        if (family) {
            machine.getControllerList().remove(imported);
            St6cModels.install(DynModelSelector.legacy().use("ST6C", DynModelSelector.Implementation.FAMILY), imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals("ST6C", c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(profile == 8 ? .00025 : .0005); algo.setTotalSimuTimeSec(profile == 8 ? 1 : .5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003;
            int[] coordinates = {com.interpss.dstab.controller.exc.st6c.St6cEquations.TR, com.interpss.dstab.controller.exc.st6c.St6cEquations.TG, com.interpss.dstab.controller.exc.st6c.St6cEquations.TA, com.interpss.dstab.controller.exc.st6c.St6cEquations.TDA};
            String[] fields = {"tr", "tg", "ta", "tda"};
            for (int k = 0; k < fields.length; k++) {
                double required = k == 3 ? .0003 : expected;
                if (machine.getExciter() instanceof St6cModels.Controller c) assertEquals(required, c.getFamily().store().p[coordinates[k]][c.getRow()]);
                else assertEquals(required, machine.getExciter().getClass().getField(fields[k]).getDouble(machine.getExciter()));
            }
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < (profile == 8 ? 4000 : 1000); k++) {
            if (profile == 8 && (k == 200 || k == 400)) machine.getExciter().setRefPoint((double) machine.getExciter().getClass().getMethod("getRefPoint").invoke(machine.getExciter()) + (k == 200 ? .001 : -.001));
            if (profile == 7 && k == 200) {
                machine.getExciter().getClass().getMethod("setVuel", double.class).invoke(machine.getExciter(), .02);
                machine.getExciter().getClass().getMethod("setVoel", double.class).invoke(machine.getExciter(), -.01);
                machine.getExciter().getClass().getMethod("setVsclUel", double.class).invoke(machine.getExciter(), .005);
            }
            if (profile == 7 && k == 600) {
                machine.getExciter().getClass().getMethod("clearVuel").invoke(machine.getExciter());
                machine.getExciter().getClass().getMethod("clearVoel").invoke(machine.getExciter());
            }
            assertTrue(algo.solveDEqnStep(true)); samples.add(sample(machine));
        }
        return samples;
    }
    private static Map<String, Double> sample(Machine machine) throws Exception {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed()); values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) -> values.put("recorded." + key, ((Number) value).doubleValue()));
        ((ICMLStateProvider) machine.getExciter()).getNamedStates().forEach((key, value) -> values.put("named." + key, value));
        Object c = machine.getExciter();
        String[] methods = {"getSensedVoltage", "getRegulatorInput", "getVaOutput", "getVgOutput", "getInnerRegulatorOutput", "getCurrentLimitOutput", "getVmInput", "getVmOutput", "getPotentialSource", "getAvailableBridge", "getRegulatorDerivativeState", "getRefPoint"};
        for (String method : methods) values.put("view." + method, (double) c.getClass().getMethod(method).invoke(c)); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations() throws Exception {
        for (String type : new String[] {"ST6C", "ST6CU1"}) for (int profile = 0; profile < 8; profile++)
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var expected = run(type, false, base, fault, profile); var actual = run(type, true, base, fault, profile);
                String at = type + "/profile=" + profile + "/base=" + base + "/fault=" + fault;
                assertEquals(expected.size(), actual.size(), at);
                for (int row = 0; row < expected.size(); row++) {
                    assertEquals(expected.get(row).keySet(), actual.get(row).keySet(), at + " channels");
                    for (String key : expected.get(row).keySet()) {
                        assertTrue(Double.isFinite(expected.get(row).get(key)), at + "/row=" + row + "/finite " + key);
                        assertEquals(expected.get(row).get(key), actual.get(row).get(key), at + "/row=" + row + "/" + key);
                    }
                }
                double first = expected.get(0).get("Efd"), movement = expected.stream().mapToDouble(row -> Math.abs(row.get("Efd") - first)).max().orElseThrow();
                if (fault) assertTrue(movement > 1e-4, "fault or limiter operation moves EFD");

            }
    }
    @Test void importedReferencePulseMatchesNativeOnBothRecordFormsAndSolvers() throws Exception {
        for (String type : new String[] {"ST6C", "ST6CU1"}) for (boolean base : new boolean[] {false, true}) {
            var expected = run(type, false, base, false, 8); var actual = run(type, true, base, false, 8);
            assertEquals(4001, expected.size()); assertEquals(expected.size(), actual.size());
            for (int row = 0; row < expected.size(); row++) for (String key : expected.get(row).keySet()) {
                assertTrue(Double.isFinite(expected.get(row).get(key)), key);
                assertEquals(expected.get(row).get(key), actual.get(row).get(key), type + "/base=" + base + "/row=" + row + "/" + key);
            }
        }
    }
    @Test void catalogKeepsFlatAndAllocatedWrapperRecords() {
        var flat = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ST6C").orElseThrow();
        var wrapper = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ST6CU1").orElseThrow();
        assertEquals("ST6C", wrapper.canonicalName()); assertEquals(29, flat.parameterCount()); assertEquals(29, wrapper.parameterCount());
        assertTrue(flat.recordSchema().accepts(29)); assertFalse(flat.recordSchema().accepts(28)); assertFalse(flat.recordSchema().accepts(30));
    }
}
