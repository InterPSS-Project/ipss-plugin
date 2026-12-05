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
import com.interpss.dstab.controller.exc.st6b.St6bExciter;
import com.interpss.dstab.controller.exc.st6b.St6bData;
import com.interpss.dstab.controller.exc.st6b.St6bModels;
import com.interpss.dstab.mach.Machine;

/** Imported ST6B/ESST6B public-API observations and retained solver trajectories. */
class JavaFirstSt6bPortIntegrationTest {
    private static Path record(String type, Path dir) throws Exception {
        Path original = Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_st6b.dyr");
        if (type.equals("ST6B")) return original;
        var lines = java.nio.file.Files.readAllLines(original);
        for (int k = 0; k < lines.size(); k++) if (lines.get(k).contains("'ST6B'")) lines.set(k, "1 'ESST6B' 1 .1 3 4 10 -10 .4 .6 .2 .3 5 -5 1 0 100 1 1 .1 /");
        Path alias = dir.resolve("esst6b.dyr"); java.nio.file.Files.write(alias, lines); return alias;
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile, Path dir) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type, dir).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals(type, imported.getName());
        St6bData data = assertInstanceOf(St6bExciter.class, imported).getData();
        if (profile == 0) {
            assertEquals(1, data.getVrmult()); assertEquals(0, data.getOel()); assertEquals(100, data.getIlr()); assertEquals(1, data.getKcl()); assertEquals(1, data.getKlr());
            assertEquals(type.equals("ST6B") ? .5 : 0, data.getKda()); assertEquals(type.equals("ST6B") ? .1 : 0, data.getTda()); assertEquals(type.equals("ST6B") ? 0 : .1, data.getTs());
        }
        if (profile > 0) {
            String[] fields = {"tr", "kpa", "kia", "kda", "tda", "vamax", "vamin", "kff", "km", "kcl", "klr", "ilr", "vrmax", "vrmin", "kg", "tg", "ts"};
            double[] values = {.02, 3, 4, .05, .1, 10, -10, 1, .5, 1, 1, 100, 10, -10, .1, .2, .1};
            for (int k = 0; k < fields.length; k++) data.setValue(fields[k], values[k]); data.setOel(1); data.setVrmult(1);
        }
        if (profile == 1) data.setTr(0);
        if (profile == 2) data.setTg(0);
        if (profile == 3) data.setTs(0);
        if (profile == 4) { data.setTr(0); data.setTg(0); data.setTs(0); data.setTda(0); data.setVrmult(0); }
        if (profile == 5) { data.setOel(2); data.setVrmult(2); }
        if (profile == 6) { data.setTr(.0003); data.setTg(.0003); data.setTs(.0003); data.setTda(.0003); }
        if (profile == 7) { data.setKda(0); data.setTda(0); data.setKpa(0); data.setKia(0); }
        if (family) {
            machine.getControllerList().remove(imported);
            St6bModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), type, data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003;
            int[] coordinates = {com.interpss.dstab.controller.exc.st6b.St6bEquations.TR, com.interpss.dstab.controller.exc.st6b.St6bEquations.TG, com.interpss.dstab.controller.exc.st6b.St6bEquations.TS, com.interpss.dstab.controller.exc.st6b.St6bEquations.TDA};
            String[] fields = {"tr", "tg", "ts", "tda"};
            for (int k = 0; k < fields.length; k++) {
                double required = k == 3 ? .0003 : expected;
                if (machine.getExciter() instanceof St6bModels.Controller c) assertEquals(required, c.getFamily().store().p[coordinates[k]][c.getRow()]);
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
        ((ICMLStateProvider) machine.getExciter()).getNamedStates().forEach((key, value) -> values.put("named." + key, value));
        Object c = machine.getExciter(); assertEquals(machine.getExciter().getName(), c.getClass().getMethod("getModelName").invoke(c));
        String[] methods = {"getSensedVoltage", "getError", "getVaOutput", "getVgOutput", "getInnerRegulatorOutput", "getCurrentLimitOutput", "getVrOutput", "getExciterInput", "getPidIntegralOutput", "getPidDerivativeLag", "getRefPoint"};
        for (String method : methods) values.put("view." + method, (double) c.getClass().getMethod(method).invoke(c)); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        for (String type : new String[] {"ST6B", "ESST6B"}) for (int profile = 0; profile < 8; profile++)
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
    @Test void catalogKeepsEqualRecordCardinalitiesWithDistinctOrders() {
        var canonical = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ST6B").orElseThrow();
        var alias = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ESST6B").orElseThrow();
        assertEquals("ST6B", alias.canonicalName());
        for (var entry : java.util.List.of(canonical, alias)) {
            assertEquals(17, entry.parameterCount()); assertTrue(entry.recordSchema().accepts(17)); assertFalse(entry.recordSchema().accepts(16)); assertFalse(entry.recordSchema().accepts(18));
        }
    }
}
