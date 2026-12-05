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
import com.interpss.dstab.controller.exc.exac4.Exac4Exciter;
import com.interpss.dstab.controller.exc.exac4.Exac4Data;
import com.interpss.dstab.controller.exc.exac4.Ac4Models;
import com.interpss.dstab.controller.exc.esac4a.Esac4aExciter;
import com.interpss.dstab.controller.exc.esac4a.Esac4aData;
import com.interpss.dstab.controller.runtime.BaseControllerData;
import com.interpss.dstab.mach.Machine;

/** Imported AC4 typed variants, public diagram observations and retained solver trajectories. */
class JavaFirstAc4FamilyPortIntegrationTest {
    private static Path record(String type) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + type.toLowerCase(java.util.Locale.ROOT) + ".dyr");
    }
    private static void limits(Machine machine, boolean active) throws Exception {
        var c = machine.getExciter(); c.getClass().getMethod("setVuel", double.class).invoke(c, active ? 1.2 : 0);
        c.getClass().getMethod("setVoel", double.class).invoke(c, active ? -.1 : 0);
    }
    private static Object install(DynModelSelector selector, String id, BaseControllerData data, Machine machine) {
        return data instanceof Exac4Data d ? Ac4Models.install(selector, id, d, machine) : Ac4Models.install(selector, id, (Esac4aData) data, machine);
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals(type, imported.getName());
        BaseControllerData data = type.equals("EXAC4") ? assertInstanceOf(Exac4Exciter.class, imported).getData() : assertInstanceOf(Esac4aExciter.class, imported).getData();
        if (profile > 0) {
            String[] fields = {"tr", "vimax", "vimin", "tc", "tb", "ka", "ta", "vrmax", "vrmin", "kc"};
            double[] values = {.02, 5, -5, .05, .1, 2, .1, 5, -5, .1};
            for (int k = 0; k < fields.length; k++) data.setValue(fields[k], values[k]);
        }
        if (profile == 1 || profile == 4) data.setValue("tr", 0.0);
        if (profile == 2 || profile == 4) data.setValue("tb", 0.0);
        if (profile == 3 || profile == 4) data.setValue("ta", 0.0);
        if (profile == 5 || profile == 7) data.setValue("kc", .4);
        if (profile == 6) { data.setValue("tr", .0003); data.setValue("tb", .0003); data.setValue("ta", .0003); data.setValue("tc", .00015); }
        if (profile == 7) data.setValue("tc", 0.0);
        if (family) {
            machine.getControllerList().remove(imported);
            install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003; int[] coordinates = {com.interpss.dstab.controller.exc.exac4.Ac4Equations.TR, com.interpss.dstab.controller.exc.exac4.Ac4Equations.TB, com.interpss.dstab.controller.exc.exac4.Ac4Equations.TA};
            String[] fields = {"tr", "tb", "ta"};
            for (int k = 0; k < fields.length; k++) {
                if (machine.getExciter() instanceof Ac4Models.Controller c) assertEquals(expected, c.getFamily().store().p[coordinates[k]][c.getRow()]);
                else assertEquals(expected, machine.getExciter().getClass().getField(fields[k]).getDouble(machine.getExciter()));
                assertEquals(.0003, data.getClass().getMethod("get" + Character.toUpperCase(fields[k].charAt(0)) + fields[k].substring(1)).invoke(data));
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
    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed()); values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) -> values.put("recorded." + key, ((Number) value).doubleValue()));
        assertTrue(((ICMLStateProvider) machine.getExciter()).getNamedStates().isEmpty()); double[] diagram;
        if (machine.getExciter() instanceof Exac4Exciter c) diagram = new double[] {c.getSensedVoltage(), c.getVoltageError(), c.getLimitedError(), c.getLeadLagOutput(), c.getDynamicUpperLimit(), c.getInternalFieldVoltage(), c.getRefPoint(), c.getDynamicLowerLimit()};
        else if (machine.getExciter() instanceof Esac4aExciter c) diagram = new double[] {c.getSensedVoltage(), c.getVoltageError(), c.getLimitedError(), c.getLeadLagOutput(), c.getDynamicUpperLimit(), c.getInternalFieldVoltage(), c.getRefPoint(), c.getGateOutput()};
        else { var c = (Ac4Models.Controller) machine.getExciter(); diagram = new double[] {c.getSensedVoltage(), c.getVoltageError(), c.getLimitedError(), c.getLeadLagOutput(), c.getDynamicUpperLimit(), c.getInternalFieldVoltage(), c.getRefPoint(), machine.getExciter().getName().equals("ESAC4A") ? c.getGateOutput() : c.getDynamicLowerLimit()}; }
        for (int k = 0; k < diagram.length; k++) values.put("diagram." + k, diagram[k]); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations() throws Exception {
        for (String type : new String[] {"EXAC4", "ESAC4A"}) for (int profile = 0; profile < 8; profile++)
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
    @Test void catalogsKeepSeparateExactTenFieldRecords() {
        for (String type : new String[] {"EXAC4", "ESAC4A"}) {
            var entry = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(type).orElseThrow();
            assertEquals(10, entry.parameterCount()); assertTrue(entry.recordSchema().accepts(10));
            assertFalse(entry.recordSchema().accepts(9)); assertFalse(entry.recordSchema().accepts(11));
        }
    }
}
