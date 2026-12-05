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
import com.interpss.dstab.controller.exc.st3c.St3cExciter;
import com.interpss.dstab.controller.exc.st3c.St3cData;
import com.interpss.dstab.controller.exc.st3c.St3cModels;
import com.interpss.dstab.mach.Machine;

/** Imported ST3C typed profiles, public observations and retained solver trajectories. */
class JavaFirstSt3cPortIntegrationTest {
    private static Path record(String type) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + type.toLowerCase(java.util.Locale.ROOT) + ".dyr");
    }
    private static void limits(Machine machine, boolean active) throws Exception {
        var c = machine.getExciter(); c.getClass().getMethod("setVuel", double.class).invoke(c, active ? 1.2 : 0);
        c.getClass().getMethod("setVoel", double.class).invoke(c, active ? -.1 : 0);
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals(type, imported.getName());
        St3cData data = assertInstanceOf(St3cExciter.class, imported).getData();
        if (profile > 0) {
            String[] fields = {"tr", "vimax", "vimin", "kpr", "kir", "kdr", "tdr", "vpidmax", "vpidmin", "tc", "tb", "ka", "ta", "vrmax", "vrmin", "km", "tm", "vmmax", "vmmin", "kg", "vgmax", "kp", "ki", "xl", "thetap", "kc", "vbmax"};
            double[] values = {.02, 5, -5, 3, 4, .5, .2, 5, -5, .05, .15, 2, .4, 5, -5, 1.5, .3, 5, -5, .2, 5, 1, 0, 0, 0, .1, 5};
            for (int k = 0; k < fields.length; k++) data.setValue(fields[k], values[k]);
            data.setOel(1); data.setUel(1); data.setSw1(2);
        }
        if (profile == 1 || profile == 4) data.setTr(0);
        if (profile == 2 || profile == 4) { data.setTb(0); data.setTdr(0); }
        if (profile == 3 || profile == 4) data.setTm(0);
        if (profile == 5) { data.setOel(2); data.setUel(2); }
        if (profile == 6) { data.setTr(.0003); data.setTb(.0003); data.setTa(.0003); data.setTm(.0003); }
        if (profile == 7) { data.setSw1(1); data.setKi(.2); data.setXl(.1); data.setThetaP(23); data.setKc(.4); }
        if (family) {
            machine.getControllerList().remove(imported);
            St3cModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003; int[] coordinates = {com.interpss.dstab.controller.exc.st3c.St3cEquations.TR, com.interpss.dstab.controller.exc.st3c.St3cEquations.TB, com.interpss.dstab.controller.exc.st3c.St3cEquations.TA, com.interpss.dstab.controller.exc.st3c.St3cEquations.TM};
            String[] fields = {"tr", "tb", "ta", "tm"};
            for (int k = 0; k < fields.length; k++) {
                if (machine.getExciter() instanceof St3cModels.Controller c) assertEquals(expected, c.getFamily().store().p[coordinates[k]][c.getRow()]);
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
        Object c = machine.getExciter(); String[] methods = {"getSensedVoltage", "getRawError", "getGatedError", "getPidOutput", "getLeadLagOutput", "getRegulatorOutput", "getFeedback", "getVmOutput", "getCompoundSource", "getAvailableBridge", "getRefPoint"};
        for (String method : methods) values.put("view." + method, (double) c.getClass().getMethod(method).invoke(c));
        double[] snapshot = (double[]) c.getClass().getMethod("getStateSnapshot").invoke(c); assertEquals(6, snapshot.length);
        for (int k = 0; k < snapshot.length; k++) values.put("snapshot." + k, snapshot[k]); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations() throws Exception {
        for (String type : new String[] {"ST3C"}) for (int profile = 0; profile < 8; profile++)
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
    @Test void catalogKeepsExactThirtyOneFieldRecord() {
        for (String type : new String[] {"ST3C"}) {
            var entry = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(type).orElseThrow();
            assertEquals(31, entry.parameterCount()); assertTrue(entry.recordSchema().accepts(31));
            assertFalse(entry.recordSchema().accepts(30)); assertFalse(entry.recordSchema().accepts(32));
        }
    }
}
