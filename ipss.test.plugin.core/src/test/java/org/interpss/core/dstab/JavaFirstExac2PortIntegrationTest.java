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
import com.interpss.dstab.controller.exc.exac2.Exac2Exciter;
import com.interpss.dstab.controller.exc.exac2.Exac2Data;
import com.interpss.dstab.controller.exc.exac2.Exac2Models;
import com.interpss.dstab.mach.Machine;

/** Imported EXAC2 public-API observations and retained solver trajectories. */
class JavaFirstExac2PortIntegrationTest {
    private static Path record(String type, Path dir) {
        return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_exac2.dyr");
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile, Path dir) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type, dir).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = machine.getExciter(); assertEquals(type, imported.getName());
        Exac2Data data = assertInstanceOf(Exac2Exciter.class, imported).getData();
        if (profile > 0 && profile != 8) {
            data.setTr(.1);data.setTb(.1);data.setTc(.02);data.setKa(2);data.setTa(.15);
            data.setVrmax(20);data.setVrmin(-20);data.setTe(.2);data.setKf(.5);data.setTf(.3);
            data.setKc(.1);data.setKd(.2);data.setKe(1);data.setE1(0);data.setSe1(0);data.setE2(0);data.setSe2(0);
            data.setVamax(20);data.setVamin(-20);data.setKb(2);data.setKl(4);data.setKh(.5);data.setVlr(0);
        }
        if (profile == 1) data.setTr(0);
        if (profile == 2) data.setTb(0);
        if (profile == 3) data.setTa(0);
        if (profile == 4) { data.setTr(0);data.setTb(0);data.setTa(0); }
        if (profile == 5) { data.setTc(data.getTb());data.setKf(0);data.setSpdmlt(1); }
        if (profile == 6) { data.setTr(.0003);data.setTb(.0003);data.setTa(.0003);data.setTe(.0003);data.setTf(.0003);data.setTc(.0001); }
        if (profile == 7) data.setVlr(0);
        // Both paths use identical final typed data and the original native schema.
        machine.getControllerList().remove(imported);
        Exac2Models.install(family ? DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY) : DynModelSelector.legacy(), imported.getId(), data, machine);
        if (family) {
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        } else assertInstanceOf(Exac2Exciter.class, machine.getExciter());
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(profile == 8 ? 1 : .5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, profile == 8 ? .05 : .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 6) {
            double expected = base ? .0005 : .0003;
            int[] coordinates = {com.interpss.dstab.controller.exc.exac2.Exac2Equations.TR,com.interpss.dstab.controller.exc.exac2.Exac2Equations.TB,com.interpss.dstab.controller.exc.exac2.Exac2Equations.TA,com.interpss.dstab.controller.exc.exac2.Exac2Equations.TE,com.interpss.dstab.controller.exc.exac2.Exac2Equations.TF};
            String[] fields = {"tr","tb","ta","te","tf"};
            for (int k = 0; k < fields.length; k++) {
                if (machine.getExciter() instanceof Exac2Models.Controller c) assertEquals(expected,c.getFamily().store().p[coordinates[k]][c.getRow()]);
                else if (fields[k].equals("te")) assertEquals(1/expected,((Exac2Exciter)machine.getExciter()).integratorGain);
                else assertEquals(expected,machine.getExciter().getClass().getField(fields[k]).getDouble(machine.getExciter()));
            }
            if (machine.getExciter() instanceof Exac2Models.Controller c) assertEquals(.0001,c.getFamily().store().p[com.interpss.dstab.controller.exc.exac2.Exac2Equations.TC][c.getRow()]);
            else assertEquals(.0001,((Exac2Exciter)machine.getExciter()).tc);
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < (profile == 8 ? 2000 : 1000); k++) {
            if (profile == 7 && (k == 200 || k == 400 || k == 600)) {
                double ref = (double) machine.getExciter().getClass().getMethod("getRefPoint").invoke(machine.getExciter());
                machine.getExciter().setRefPoint(ref + (k == 400 ? -.4 : .2));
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
        double[] normalized = (double[]) c.getClass().getMethod("getStateSnapshot").invoke(c);
        double[] held = (double[]) c.getClass().getMethod("getStateInputSnapshot").invoke(c);
        for (int k = 0; k < normalized.length; k++) values.put("normalized."+k,normalized[k]);
        for (int k = 0; k < held.length; k++) values.put("held."+k,held[k]);
        String[] methods = {"getSensedVoltage","getLeadLagOutput","getRegulatorOutput","getGatedRegulatorOutput","getInternalFieldVoltage","getRateFeedback","getRefPoint"};
        for (String method : methods) values.put("view." + method, (double) c.getClass().getMethod(method).invoke(c)); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        for (String type : new String[] {"EXAC2"}) for (int profile = 0; profile < 8; profile++)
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
        for (String type : new String[] {"EXAC2"}) for (boolean base : new boolean[] {false, true}) {
            var expected = run(type, false, base, true, 8, dir); var actual = run(type, true, base, true, 8, dir);
            assertEquals(2001, expected.size()); assertEquals(expected.size(), actual.size());
            for (int row = 0; row < expected.size(); row++) for (String key : expected.get(row).keySet()) {
                assertTrue(Double.isFinite(expected.get(row).get(key)), key);
                assertEquals(expected.get(row).get(key), actual.get(row).get(key), type + "/base=" + base + "/row=" + row + "/" + key);
            }
        }
    }
    @Test void catalogKeepsTwentyThreeNativeFieldsAndNoSpeedExtension() {
        var canonical=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("EXAC2").orElseThrow();
        assertEquals(23,canonical.parameterCount());assertTrue(canonical.recordSchema().accepts(23));
        assertFalse(canonical.recordSchema().accepts(22));assertFalse(canonical.recordSchema().accepts(24));
        assertTrue(org.interpss.fadapter.psse.dyr.WeccApprovedDynamicModelCatalog.findExciter("EXAC2").orElseThrow().isImplementedExactly());
    }
}
