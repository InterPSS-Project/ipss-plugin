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
import com.interpss.dstab.controller.exc.exeli.ExeliExciter;
import com.interpss.dstab.controller.exc.exeli.ExeliModels;
import com.interpss.dstab.mach.Machine;

/** Imported EXELI typed data, internal power stabilizer and raw/diagram observations. */
class JavaFirstExeliPortIntegrationTest {
    private static Path record(String type) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_exeli.dyr");
    }
    private static void pulse(Machine machine, double delta) {
        if (machine.getExciter() instanceof ExeliExciter c) c.setRefPoint(c.getRefPoint() + delta);
        else { var c = (ExeliModels.Controller) machine.getExciter(); c.setRefPoint(c.getRefPoint() + delta); }
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = assertInstanceOf(ExeliExciter.class, machine.getExciter()); assertEquals(type, imported.getName());
        var data = imported.getData();
        if (profile == 1) { data.setTfv(0); data.setTfi(0); data.setTw(0); data.setTs1(0); data.setTs2(0); }
        if (profile == 2) data.setVpnf(0);
        if (profile == 3) { data.setDpnf(100); data.setVpu(0); }
        if (profile == 4) { data.setTfv(.0003); data.setTfi(.0003); data.setTnu(.0003); data.setTw(.0003); data.setTs1(0); data.setTs2(.0003); }
        if (profile == 5) data.setTs2(0);
        if (profile == 6) { data.setEfdmin(-.5); data.setEfdmax(.5); }
        if (profile == 7) data.setSmax(.01);
        if (family) {
            machine.getControllerList().remove(imported);
            ExeliModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 4) {
            double expected = base ? .0005 : .0003;
            if (machine.getExciter() instanceof ExeliExciter c) assertEquals(expected, c.tfv);
            else { var c = (ExeliModels.Controller) machine.getExciter(); assertEquals(expected, c.getFamily().store().p[com.interpss.dstab.controller.exc.exeli.ExeliEquations.TFV][c.getRow()]); }
            assertEquals(.0003, data.getTfv());
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < 1000; k++) {
            if (profile == 6) {
                if (k == 300) pulse(machine, .1);
                if (k == 500) pulse(machine, -.2);
                if (k == 700) pulse(machine, .1);
            }
            assertTrue(algo.solveDEqnStep(true)); samples.add(sample(machine));
        }
        return samples;
    }
    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed()); values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) -> values.put("recorded." + key, ((Number) value).doubleValue()));
        var named = ((ICMLStateProvider) machine.getExciter()).getNamedStates(); assertEquals(8, named.size()); named.forEach((key, value) -> values.put("named." + key, value));
        double[] raw, diagram;
        if (machine.getExciter() instanceof ExeliExciter c) {
            raw = c.getStateSnapshot(); diagram = new double[] {c.getSensedVoltage(), c.getSensedFieldCurrent(), c.getStabilizerSignal(), c.getVoltageError(),
                    c.getVoltageControllerOutput(), c.getControlledVoltage(), c.getCurrentControllerError(), c.getUnlimitedOutput(), c.getRefPoint()};
        } else {
            var c = (ExeliModels.Controller) machine.getExciter(); raw = c.getStateSnapshot();
            diagram = new double[] {c.getSensedVoltage(), c.getSensedFieldCurrent(), c.getStabilizerSignal(), c.getVoltageError(),
                    c.getVoltageControllerOutput(), c.getControlledVoltage(), c.getCurrentControllerError(), c.getUnlimitedOutput(), c.getRefPoint()};
        }
        assertEquals(8, raw.length);
        for (int k = 0; k < raw.length; k++) values.put("raw." + k, raw[k]);
        for (int k = 0; k < diagram.length; k++) values.put("diagram." + k, diagram[k]); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations() throws Exception {
        for (String type : new String[] {"EXELI"}) for (int profile = 0; profile < 8; profile++)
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
                if (profile == 6 || fault) assertTrue(movement > 1e-4, "fault or reference pulse moves EFD");
                else if (profile == 0) {
                    // This supplied no-event fixture has native startup motion; Core PortCheck owns strict equilibrium checks.
                    System.out.println("EXELI unforced native base=" + base + " initial=" + first + " final=" + expected.get(expected.size() - 1).get("Efd") + " movement=" + movement);
                }
            }
    }
    @Test void catalogKeepsExactSixteenFieldRecord() {
        var entry = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("EXELI").orElseThrow();
        assertEquals(16, entry.parameterCount()); assertTrue(entry.recordSchema().accepts(16));
        assertFalse(entry.recordSchema().accepts(15)); assertFalse(entry.recordSchema().accepts(17));
    }
}
