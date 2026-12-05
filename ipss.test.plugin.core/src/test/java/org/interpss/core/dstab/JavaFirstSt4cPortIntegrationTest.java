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
import com.interpss.dstab.controller.exc.st4c.St4cExciter;
import com.interpss.dstab.controller.exc.st4c.St4cData;
import com.interpss.dstab.controller.exc.st4c.St4cModels;
import com.interpss.dstab.mach.Machine;

/** Imported ST4C typed profiles, public observations and retained solver trajectories. */
class JavaFirstSt4cPortIntegrationTest {
    private static Path record(String type) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + type.toLowerCase(java.util.Locale.ROOT) + ".dyr");
    }
    private static void limits(Machine machine, boolean active) throws Exception {
        Object c = machine.getExciter();
        if (active) {
            c.getClass().getMethod("setVuel", double.class).invoke(c, 1.2); c.getClass().getMethod("setVoel", double.class).invoke(c, -.1);
            c.getClass().getMethod("setVsclUel", double.class).invoke(c, .8); c.getClass().getMethod("setVsclOel", double.class).invoke(c, .1);
        } else for (String method : new String[] {"clearVuel", "clearVoel", "clearVsclUel", "clearVsclOel"}) c.getClass().getMethod(method).invoke(c);
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals(type, imported.getName());
        St4cData data = assertInstanceOf(St4cExciter.class, imported).getData();
        if (profile > 0) {
            String[] fields = {"tr", "kpr", "kir", "vrmax", "vrmin", "kpm", "kim", "vmmax", "vmmin", "ta", "vamax", "vamin", "kg", "tg", "vgmax", "kp", "ki", "xl", "thetap", "kc", "vbmax"};
            double[] values = {.02, 3, 4, 5, -5, 2, 3, 5, -5, .3, 5, -5, .2, .2, 5, 1, 0, 0, 0, .1, 5};
            for (int k = 0; k < fields.length; k++) data.setValue(fields[k], values[k]);
            data.setVos(1); data.setOel(1); data.setUel(1); data.setScl(1); data.setSw1(2);
        }
        if (profile == 1 || profile == 4) data.setTr(0);
        if (profile == 2 || profile == 4) data.setTa(0);
        if (profile == 3 || profile == 4) data.setTg(0);
        if (profile == 5) { data.setVos(2); data.setOel(2); data.setUel(2); data.setScl(2); }
        if (profile == 6) { data.setTr(.0003); data.setTa(.0003); data.setTg(.0003); }
        if (profile == 7) { data.setVos(2); data.setOel(3); data.setUel(3); data.setScl(3); data.setSw1(1); data.setKi(.2); data.setXl(.1); data.setThetaP(23); data.setKc(.4); }
        if (family) {
            machine.getControllerList().remove(imported);
            St4cModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003; int[] coordinates = {com.interpss.dstab.controller.exc.st4c.St4cEquations.TR, com.interpss.dstab.controller.exc.st4c.St4cEquations.TA, com.interpss.dstab.controller.exc.st4c.St4cEquations.TG};
            String[] fields = {"tr", "ta", "tg"};
            for (int k = 0; k < fields.length; k++) {
                if (machine.getExciter() instanceof St4cModels.Controller c) assertEquals(expected, c.getFamily().store().p[coordinates[k]][c.getRow()]);
                else assertEquals(expected, machine.getExciter().getClass().getField(fields[k]).getDouble(machine.getExciter()));
            }
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < 1000; k++) {
            if (profile == 5) {
                if (k == 300) limits(machine, true);
                if (k == 700) limits(machine, false);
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
        Object c = machine.getExciter(); String[] methods = {"getSensedVoltage", "getOuterInput", "getVrOutput", "getVgOutput", "getInnerInput", "getVmOutput", "getVmIntegratorState", "getVaInput", "getVaOutput", "getPotentialSource", "getAvailableBridge", "getRefPoint"};
        for (String method : methods) values.put("view." + method, (double) c.getClass().getMethod(method).invoke(c));
        for (String method : new String[] {"getStateSnapshot", "getNativeStateSnapshot"}) {
            double[] snapshot = (double[]) c.getClass().getMethod(method).invoke(c); assertEquals(5, snapshot.length);
            for (int k = 0; k < snapshot.length; k++) values.put(method + "." + k, snapshot[k]);
        }
        return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations() throws Exception {
        for (String type : new String[] {"ST4C"}) for (int profile = 0; profile < 8; profile++)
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
                if (profile == 5 || fault) assertTrue(movement > 1e-4, "fault or limiter operation moves EFD");

            }
    }
    @Test void catalogKeepsExactTwentySixFieldRecord() {
        for (String type : new String[] {"ST4C"}) {
            var entry = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(type).orElseThrow();
            assertEquals(26, entry.parameterCount()); assertTrue(entry.recordSchema().accepts(26));
            assertFalse(entry.recordSchema().accepts(25)); assertFalse(entry.recordSchema().accepts(27));
        }
    }
}
