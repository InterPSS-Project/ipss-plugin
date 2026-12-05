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
import com.interpss.dstab.controller.exc.dc3a.Dc3aExciter;
import com.interpss.dstab.controller.exc.dc3a.Dc3aData;
import com.interpss.dstab.controller.exc.dc3a.Dc3aModels;
import com.interpss.dstab.mach.Machine;

/** Imported DC3A/ESDC3A public-API observations and retained solver trajectories. */
class JavaFirstDc3aPortIntegrationTest {
    private static Path record(String type, Path dir) throws Exception {
        Path original = Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_dc3a.dyr");
        if (type.equals("DC3A")) return original;
        var lines = java.nio.file.Files.readAllLines(original);
        for (int k = 0; k < lines.size(); k++) if (lines.get(k).contains("'DC3A'")) lines.set(k, "1 'ESDC3A' 1 .1 1 .2 3 -2 .4 1 3 .1 4 .2 1 1 /");
        Path alias = dir.resolve("esdc3a.dyr"); java.nio.file.Files.write(alias, lines); return alias;
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile, Path dir) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type, dir).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals(type, imported.getName());
        Dc3aData data = assertInstanceOf(Dc3aExciter.class, imported).getData();
        if (profile > 0) {
            String[] fields = {"tr", "kv", "vrmax", "vrmin", "trh", "te", "ke", "vemin", "e1", "se1", "e2", "se2", "spdmlt"};
            double[] values = {.02, .1, 5, -5, 2, .4, 1, 0, 0, 0, 0, 0, 1};
            for (int k = 0; k < fields.length; k++) data.setValue(fields[k], values[k]); data.setExclim(1);
        }
        if (profile == 1 || profile == 4) data.setTr(0);
        if (profile == 2 || profile == 4) data.setKv(0);
        if (profile == 3) data.setTrh(0);
        if (profile == 5) { data.setSpdmlt(2); data.setExclim(0); data.setVemin(-.2); }
        if (profile == 6) { data.setTr(.0003); data.setTe(.0003); data.setTrh(.0003); }
        if (profile == 7) { data.setE1(1); data.setSe1(.1); data.setE2(2); data.setSe2(.1); data.setVemin(-.2); }
        if (family) {
            machine.getControllerList().remove(imported);
            Dc3aModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), type, data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003; int[] coordinates = {com.interpss.dstab.controller.exc.dc3a.Dc3aEquations.TR, com.interpss.dstab.controller.exc.dc3a.Dc3aEquations.TE, com.interpss.dstab.controller.exc.dc3a.Dc3aEquations.TRH};
            String[] fields = {"tr", "te", "trh"};
            for (int k = 0; k < fields.length; k++) {
                double required = k == 2 ? .0003 : expected;
                if (machine.getExciter() instanceof Dc3aModels.Controller c) assertEquals(required, c.getFamily().store().p[coordinates[k]][c.getRow()]);
                else assertEquals(required, machine.getExciter().getClass().getField(fields[k]).getDouble(machine.getExciter()));
            }
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < 1000; k++) {
            assertTrue(algo.solveDEqnStep(true)); samples.add(sample(machine));
        }
        return samples;
    }
    private static Map<String, Double> sample(Machine machine) throws Exception {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed()); values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) -> values.put("recorded." + key, ((Number) value).doubleValue()));
        assertTrue(((ICMLStateProvider) machine.getExciter()).getNamedStates().isEmpty());
        Object c = machine.getExciter(); assertEquals(machine.getExciter().getName(), c.getClass().getMethod("getModelName").invoke(c));
        String[] methods = {"getSensedVoltage", "getVoltageError", "getRheostatPosition", "getRegulatorOutput", "getInternalFieldVoltage", "getSaturation", "getRefPoint"};
        for (String method : methods) values.put("view." + method, (double) c.getClass().getMethod(method).invoke(c)); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        for (String type : new String[] {"DC3A", "ESDC3A"}) for (int profile = 0; profile < 8; profile++)
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var expected = run(type, false, base, fault, profile, dir); var actual = run(type, true, base, fault, profile, dir);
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
    @Test void catalogKeepsDistinctCanonicalAndAliasRecordSizes() {
        var dc = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("DC3A").orElseThrow();
        var es = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ESDC3A").orElseThrow();
        assertEquals(12, dc.parameterCount()); assertTrue(dc.recordSchema().accepts(12)); assertFalse(dc.recordSchema().accepts(11));
        assertEquals("DC3A", es.canonicalName()); assertEquals(12, es.parameterCount()); assertTrue(es.recordSchema().accepts(13)); assertFalse(es.recordSchema().accepts(14));
    }
}
