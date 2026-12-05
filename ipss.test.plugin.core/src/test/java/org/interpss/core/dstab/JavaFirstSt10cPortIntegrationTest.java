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
import com.interpss.dstab.controller.exc.st10c.St10cExciter;
import com.interpss.dstab.controller.exc.st10c.St10cModels;
import com.interpss.dstab.mach.Machine;

/** Imported ST10C typed profiles, separate compensation paths and retained solver observations. */
class JavaFirstSt10cPortIntegrationTest {
    private static Path record(String type) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_st10c.dyr");
    }
    private static void limits(Machine machine, boolean active) throws Exception {
        String[] setters = {"setVuel", "setVoel", "setVsclSum", "setVsclUel", "setVsclOel"};
        double[] values = active ? new double[] {.2, .15, .03, .25, .1} : new double[] {-1, 4, 0, -.8, 3};
        for (int k = 0; k < setters.length; k++) machine.getExciter().getClass().getMethod(setters[k], double.class).invoke(machine.getExciter(), values[k]);
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = assertInstanceOf(St10cExciter.class, machine.getExciter()); assertEquals(type, imported.getName());
        var data = imported.getData();
        // Structural variants use coherent operating points; profile zero preserves the supplied record.
        if (profile > 0) { data.setKr(2); data.setKp(4); data.setVrmin(-5); data.setVrmax(5); data.setVrsmin(-2); data.setVrsmax(2); data.setTr(.02); data.setT1(.1); data.setKc(.1); data.setKi(.1); data.setXl(.05); data.setThetaP(15); data.setVbmax(4); }
        if (profile == 1) data.setSw1(1);
        if (profile == 2) { data.setTr(0); data.setTc1(0); data.setTb1(0); data.setTb2(0); data.setTuc1(0); data.setTub1(0); data.setTub2(0); data.setToc1(0); data.setTob1(0); data.setTob2(0); data.setT1(0); }
        if (profile == 3) data.setTr(0);
        if (profile == 4) { data.setTc1(0); data.setTb1(0); }
        if (profile == 5) data.setT1(0);
        if (profile == 6 || profile == 8) { int location = profile == 6 ? 2 : 3; data.setPss(location); data.setOel(location); data.setUel(location); data.setScl(location); data.setVbmax(.8); }
        if (profile == 7) { data.setTr(.0003); data.setT1(.0003); }
        if (family) {
            machine.getControllerList().remove(imported);
            St10cModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 7) {
            double expected = base ? .0005 : .0003;
            if (machine.getExciter() instanceof St10cExciter c) { assertEquals(expected, c.t1); assertEquals(.0003, c.tr); }
            else { var c = (St10cModels.Controller) machine.getExciter(); assertEquals(expected, c.getFamily().store().p[com.interpss.dstab.controller.exc.st10c.St10cEquations.T1][c.getRow()]); assertEquals(.0003, c.getFamily().store().p[com.interpss.dstab.controller.exc.st10c.St10cEquations.TR][c.getRow()]); }
            assertEquals(.0003, data.getT1()); assertEquals(.0003, data.getTr());
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < 1000; k++) {
            if (profile == 6 || profile == 8) {
                if (k == 300) limits(machine, true);
                if (k == 700) limits(machine, false);
            }
            assertTrue(algo.solveDEqnStep(true)); samples.add(sample(machine));
        }
        return samples;
    }
    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed()); values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) -> values.put("recorded." + key, ((Number) value).doubleValue()));
        var named = ((ICMLStateProvider) machine.getExciter()).getNamedStates(); assertEquals(10, named.size()); named.forEach((key, value) -> values.put("named." + key, value));
        double[] raw, diagram;
        if (machine.getExciter() instanceof St10cExciter c) {
            raw = c.getStateSnapshot(); diagram = new double[] {c.getSensedVoltage(), c.getSummedError(), c.getFirstHighGate(), c.getFirstGatedSignal(), c.getVs1(), c.getVs2(), c.getNormalPathOutput(), c.getUelPathOutput(), c.getOelPathOutput(), c.getSelectedPathOutput(), c.getRegulatorOutput(), c.getSecondGatedSignal(), c.getPssRegulatorOutput(), c.getFinalLagInput(), c.getCompoundSource(), c.getAvailableExciterVoltage(), c.getRefPoint(), c.isUelTakeoverActive() ? 1 : 0, c.isOelTakeoverActive() ? 1 : 0};
        } else {
            var c = (St10cModels.Controller) machine.getExciter(); raw = c.getStateSnapshot();
            diagram = new double[] {c.getSensedVoltage(), c.getSummedError(), c.getFirstHighGate(), c.getFirstGatedSignal(), c.getVs1(), c.getVs2(), c.getNormalPathOutput(), c.getUelPathOutput(), c.getOelPathOutput(), c.getSelectedPathOutput(), c.getRegulatorOutput(), c.getSecondGatedSignal(), c.getPssRegulatorOutput(), c.getFinalLagInput(), c.getCompoundSource(), c.getAvailableExciterVoltage(), c.getRefPoint(), c.isUelTakeoverActive() ? 1 : 0, c.isOelTakeoverActive() ? 1 : 0};
        }
        assertEquals(10, raw.length);
        for (int k = 0; k < raw.length; k++) values.put("raw." + k, raw[k]);
        for (int k = 0; k < diagram.length; k++) values.put("diagram." + k, diagram[k]); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations() throws Exception {
        for (String type : new String[] {"ST10C"}) for (int profile = 0; profile < 9; profile++)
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
                if (profile == 6 || profile == 8 || fault) assertTrue(movement > 1e-4, "fault or limiter operation moves EFD");

            }
    }
    @Test void catalogKeepsExactThirtyFieldRecord() {
        var entry = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ST10C").orElseThrow();
        assertEquals(30, entry.parameterCount()); assertTrue(entry.recordSchema().accepts(30));
        assertFalse(entry.recordSchema().accepts(29)); assertFalse(entry.recordSchema().accepts(31));
        assertTrue(org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ESST10C").isEmpty());
    }
}
