package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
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
import com.interpss.dstab.controller.exc.ac8b.Ac8bExciter;
import com.interpss.dstab.controller.exc.ac8b.Ac8Models;
import com.interpss.dstab.mach.Machine;

/** Imported AC8 typed profiles, raw/diagram coordinates and retained solver trajectories. */
class JavaFirstAc8FamilyPortIntegrationTest {
    @org.junit.jupiter.api.io.TempDir Path temporary;
    private Path record(String type) throws Exception {
        Path source = Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + type.toLowerCase(java.util.Locale.ROOT) + "_independent.dyr");
        return type.equals("AC8B") ? Ac8bIndependentSmibConformanceTest.stageNativeAc8b(source, Files.createTempFile(temporary, "native-", ".dyr")) : source;
    }
    private static void limits(Machine machine, double uel, double oel) {
        if (machine.getExciter() instanceof Ac8bExciter c) { c.setVuel(uel); c.setVoel(oel); }
        else { var c = (Ac8Models.Controller) machine.getExciter(); c.setVuel(uel); c.setVoel(oel); }
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = assertInstanceOf(Ac8bExciter.class, machine.getExciter()); assertEquals(type, imported.getName());
        var data = imported.getData();
        if (profile == 1) { data.setTr(0); data.setTdr(0); data.setTa(0); }
        if (profile == 2) {
            if (type.equals("AC8B")) { data.setTe(0); data.setTa(0); }
            else { data.setKpr(0); data.setKir(0); data.setKdr(0); }
        }
        if (profile == 3) { data.setE1(1); data.setSe1(.1); data.setE2(2); data.setSe2(.1); }
        if (profile == 4) { data.setKa(5); data.setVpidmax(1); data.setVpidmin(-1); }
        if (profile == 5) { data.setE1(1); data.setSe1(.1); data.setE2(2); data.setSe2(.3); data.setVfemax(5); }
        if (family) {
            machine.getControllerList().remove(imported);
            Ac8Models.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), type, imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < 1000; k++) {
            if (profile == 4) {
                if (k == 300) limits(machine, .3, 0);
                if (k == 500) limits(machine, .3, -.1);
                if (k == 700) limits(machine, 0, 0);
            }
            assertTrue(algo.solveDEqnStep(true)); samples.add(sample(machine));
        }
        return samples;
    }
    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed()); values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) -> values.put("recorded." + key, ((Number) value).doubleValue()));
        var named = ((ICMLStateProvider) machine.getExciter()).getNamedStates(); assertTrue(named.isEmpty());
        double[] raw, diagram;
        if (machine.getExciter() instanceof Ac8bExciter c) {
            raw = c.getStateSnapshot(); diagram = new double[] {c.getInternalFieldVoltage(), c.getSensedVoltage(), c.getDerivativeControllerOutput(),
                    c.getIntegralControllerOutput(), c.getRegulatorOutput(), c.getPidUnlimitedOutput(), c.getPidOutput(), c.getRefPoint()};
        } else {
            var c = (Ac8Models.Controller) machine.getExciter(); raw = c.getStateSnapshot();
            diagram = new double[] {c.getInternalFieldVoltage(), c.getSensedVoltage(), c.getDerivativeControllerOutput(),
                    c.getIntegralControllerOutput(), c.getRegulatorOutput(), c.getPidUnlimitedOutput(), c.getPidOutput(), c.getRefPoint()};
        }
        assertEquals(5, raw.length);
        for (int k = 0; k < raw.length; k++) values.put("raw." + k, raw[k]);
        for (int k = 0; k < diagram.length; k++) values.put("diagram." + k, diagram[k]); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothRetainedSolversAndDiagramObservations() throws Exception {
        for (String type : new String[] {"AC8B", "ESAC8B"}) for (int profile = 0; profile < 6; profile++)
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var expected = run(type, false, base, fault, profile); var actual = run(type, true, base, fault, profile);
                String at = type + "/profile=" + profile + "/base=" + base + "/fault=" + fault;
                assertEquals(expected.size(), actual.size(), at);
                for (int row = 0; row < expected.size(); row++) {
                    assertEquals(expected.get(row).keySet(), actual.get(row).keySet(), at + " channels");
                    for (String key : expected.get(row).keySet()) assertEquals(expected.get(row).get(key), actual.get(row).get(key), at + "/row=" + row + "/" + key);
                }
                double first = expected.get(0).get("Efd"), movement = expected.stream().mapToDouble(row -> Math.abs(row.get("Efd") - first)).max().orElseThrow();
                if (profile == 4 || fault) assertTrue(movement > 1e-4, "fault or explicit limiter transitions move EFD");
                else if (profile == 0) assertTrue(movement < 1e-7, "imported flat operating point holds");
            }
    }
    @Test void sourceProfilesKeepDistinctRecordSizesAndFiniteOmittedPidBounds() {
        for (String type : new String[] {"AC8B", "ESAC8B"}) {
            var entry = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(type).orElseThrow(); int count = type.equals("AC8B") ? 21 : 15;
            assertEquals(count, entry.parameterCount()); assertTrue(entry.recordSchema().accepts(count)); assertFalse(entry.recordSchema().accepts(count - 1)); assertFalse(entry.recordSchema().accepts(count + 1));
        }
        var defaults = new com.interpss.dstab.controller.exc.esac8b.Esac8bData();
        assertEquals(Double.MAX_VALUE, defaults.getVpidmax()); assertEquals(-Double.MAX_VALUE, defaults.getVpidmin()); assertEquals(Double.POSITIVE_INFINITY, defaults.getVfemax());
        assertEquals(0, defaults.getKc()); assertEquals(0, defaults.getKd()); assertEquals(0, defaults.getVemin());
    }
}
