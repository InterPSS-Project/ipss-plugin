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
import com.interpss.dstab.controller.exc.st2c.St2cExciter;
import com.interpss.dstab.controller.exc.st2c.St2cData;
import com.interpss.dstab.controller.exc.st2c.St2cModels;
import com.interpss.dstab.mach.Machine;

/** Imported ST2C public-API observations and retained solver trajectories. */
class JavaFirstSt2cPortIntegrationTest {
    private static Path record(String type, Path dir) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_st2c.dyr");
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile, Path dir) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type, dir).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals(type, imported.getName());
        St2cData data = assertInstanceOf(St2cExciter.class, imported).getData();
        if (profile > 0 && profile != 8) {
            String[] fields = {"tr","kpr","kir","kdr","tdr","vpidmax","vpidmin","ka","ta","vrmax","vrmin","te","efdmax","ke","kf","tf","kp","ki","xl","thetap","kc","vbmax"};
            double[] values = {.02,3,4,.05,.1,10,-10,2,.1,10,-10,.4,9,1,.1,.2,1,.1,.2,10,.1,9};
            for (int k = 0; k < fields.length; k++) data.setValue(fields[k], values[k]); data.setOel(1); data.setUel(1);
        }
        if (profile == 1) data.setTr(0);
        if (profile == 2) data.setTdr(0);
        if (profile == 3) data.setTa(0);
        if (profile == 4) data.setTe(0);
        if (profile == 5) { data.setTf(0); }
        if (profile == 6) { data.setTr(.0003); data.setTdr(.0003); data.setTa(.0003); data.setTe(.0003); data.setTf(.0003); }
        if (profile == 7) { data.setOel(2); data.setUel(2); }
        // Both paths use identical final typed data and the original native schema.
        machine.getControllerList().remove(imported);
        St2cModels.install(family ? DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY) : DynModelSelector.legacy(), imported.getId(), data, machine);
        if (family) {
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        } else assertInstanceOf(St2cExciter.class, machine.getExciter());
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(profile == 8 ? 1 : .5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, profile == 8 ? .05 : .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003;
            int[] coordinates = {com.interpss.dstab.controller.exc.st2c.St2cEquations.TR, com.interpss.dstab.controller.exc.st2c.St2cEquations.TA, com.interpss.dstab.controller.exc.st2c.St2cEquations.TE, com.interpss.dstab.controller.exc.st2c.St2cEquations.TF};
            String[] fields = {"tr", "ta", "te", "tf"};
            for (int k = 0; k < fields.length; k++) {
                if (machine.getExciter() instanceof St2cModels.Controller c) assertEquals(expected, c.getFamily().store().p[coordinates[k]][c.getRow()]);
                else assertEquals(expected, machine.getExciter().getClass().getField(fields[k]).getDouble(machine.getExciter()));
            }
        }
        if (profile == 6) {
            if (machine.getExciter() instanceof St2cModels.Controller c) assertEquals(.0003, c.getFamily().store().p[com.interpss.dstab.controller.exc.st2c.St2cEquations.TDR][c.getRow()]);
            else assertEquals(.0003, ((St2cExciter) machine.getExciter()).tdr);
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < (profile == 8 ? 2000 : 1000); k++) {
            if (profile == 7 && k == 200) { machine.getExciter().getClass().getMethod("setVuel", double.class).invoke(machine.getExciter(), .8); machine.getExciter().getClass().getMethod("setVoel", double.class).invoke(machine.getExciter(), .7); }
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
        double[] raw = (double[]) c.getClass().getMethod("getStateSnapshot").invoke(c);
        for (int k = 0; k < raw.length; k++) values.put("raw." + k, raw[k]);
        String[] methods = {"getSensedVoltage", "getPidError", "getPidRawOutput", "getPidOutput", "getGatedPidOutput", "getRegulatorOutput", "getFeedbackOutput", "getCompoundSource", "getAvailableBridge", "getRefPoint"};
        for (String method : methods) values.put("view." + method, (double) c.getClass().getMethod(method).invoke(c)); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        for (String type : new String[] {"ST2C"}) for (int profile = 0; profile < 8; profile++)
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
    @Test void importedReferenceFaultPreservesBothRetainedSolvers(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        for (String type : new String[] {"ST2C"}) for (boolean base : new boolean[] {false, true}) {
            var expected = run(type, false, base, true, 8, dir); var actual = run(type, true, base, true, 8, dir);
            assertEquals(2001, expected.size()); assertEquals(expected.size(), actual.size());
            for (int row = 0; row < expected.size(); row++) for (String key : expected.get(row).keySet()) {
                assertTrue(Double.isFinite(expected.get(row).get(key)), key);
                assertEquals(expected.get(row).get(key), actual.get(row).get(key), type + "/base=" + base + "/row=" + row + "/" + key);
            }
        }
    }
    @Test void catalogKeepsTwentyFiveNativeFieldsAndSeparateWeccMetadata() {
        var canonical = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ST2C").orElseThrow();
        assertEquals(25, canonical.parameterCount());assertTrue(canonical.recordSchema().accepts(25));
        assertFalse(canonical.recordSchema().accepts(24));assertFalse(canonical.recordSchema().accepts(26));
        assertTrue(org.interpss.fadapter.psse.dyr.WeccApprovedDynamicModelCatalog.findExciter("ESST2C").orElseThrow().isImplementedExactly());
    }
}
