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
import com.interpss.dstab.controller.exc.st5b.St5bExciter;
import com.interpss.dstab.controller.exc.st5b.St5Models;
import com.interpss.dstab.controller.exc.st5c.St5cExciter;
import com.interpss.dstab.mach.Machine;

/** Imported ST5 typed data, runtime-name timing and accepted-endpoint limiter transitions. */
class JavaFirstSt5FamilyPortIntegrationTest {
    @org.junit.jupiter.api.io.TempDir Path temporary;
    private Path record(String type) throws Exception {
        Path path = Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_" + (type.equals("ST5C") ? "st5c" : "st5b") + ".dyr");
        if (!type.equals("ESST5B")) return path;
        String text = Files.readString(path), source = text.lines().filter(line -> line.contains("'ST5B'")).findFirst().orElseThrow();
        String[] fields = source.replace("/", "").trim().split("\\s+");
        int[] order = {0, 5, 8, 9, 6, 7, 1, 2, 3, 4, 14, 15, 16, 17, 10, 11, 12, 13};
        var alias = new StringBuilder("1 'ESST5B' 1"); for (int index : order) alias.append(' ').append(fields[3 + index]); alias.append(" /");
        Path copy = Files.createTempFile(temporary, "alias-", ".dyr"); Files.writeString(copy, text.replace(source, alias.toString())); return copy;
    }
    private static void limits(Machine m, Double uel, Double oel) {
        if (m.getExciter() instanceof St5bExciter c) {
            if (uel == null) c.clearVuel(); else c.setVuel(uel); if (oel == null) c.clearVoel(); else c.setVoel(oel);
        } else {
            var c = (St5Models.Controller) m.getExciter();
            if (uel == null) c.clearVuel(); else c.setVuel(uel); if (oel == null) c.clearVoel(); else c.setVoel(oel);
        }
    }
    private List<Map<String, Double>> run(String type, boolean family, boolean base, boolean fault, int profile) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw", record(type).toString());
        var net = context.getDStabilityNet(); Machine machine = net.getMachine("Bus1-mach1");
        var imported = assertInstanceOf(St5bExciter.class, machine.getExciter()); assertEquals(type, imported.getModelName());
        var data = imported.getData();
        if (profile == 1) { data.setTr(0); data.setTb1(0); data.setTb2(0); data.setTub1(0); data.setTub2(0); data.setTob1(0); data.setTob2(0); data.setT1(0); }
        if (profile == 2) data.setT1(.004);
        if (profile == 3) { data.setTc1(.4); data.setTc2(data.getTb2()); data.setTuc1(.5); data.setToc2(.8); }
        if (family) {
            machine.getControllerList().remove(imported);
            St5Models.install(type, DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY), imported.getId(), data, machine);
            var c = assertInstanceOf(FamilyController.class, machine.getExciter()); assertEquals(type, c.getFamily().name()); assertEquals(1, c.getFamily().size());
        }
        double step = profile == 2 ? .0025 : .0005; int count = (int) Math.round(.5 / step);
        var algo = context.getDynSimuAlgorithm(); assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(step); algo.setTotalSimuTimeSec(.5); algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1", net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P, new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        if (profile == 2) {
            double expected = type.equals("ST5B") && base ? 0 : .004; assertEquals(.004, data.getT1());
            if (machine.getExciter() instanceof St5bExciter c) assertEquals(expected, c.t1);
            else { var c = (St5Models.Controller) machine.getExciter(); assertEquals(expected, c.getFamily().store().p[com.interpss.dstab.controller.exc.st5b.St5Equations.T1][c.getRow()]); }
        }
        var samples = new ArrayList<Map<String, Double>>(); samples.add(sample(machine));
        for (int k = 0; k < count; k++) {
            if (profile == 4) {
                if (k == count / 3) limits(machine, .3, null);
                if (k == count / 2) limits(machine, .3, -.1);
                if (k == 2 * count / 3) {
                    limits(machine, null, null);
                    if (machine.getExciter() instanceof St5cExciter c) { c.getData().setOel(2); c.getData().setUel(1); }
                    else if (type.equals("ST5C")) ((St5Models.Controller) machine.getExciter()).setInputModes(2, 1);
                }
            }
            assertTrue(algo.solveDEqnStep(true)); samples.add(sample(machine));
        }
        return samples;
    }
    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed()); values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) -> values.put("recorded." + key, ((Number) value).doubleValue()));
        ((ICMLStateProvider) machine.getExciter()).getNamedStates().forEach((key, value) -> values.put("named." + key, value));
        double[] raw, diagram;
        if (machine.getExciter() instanceof St5bExciter c) {
            raw = c.getStateSnapshot(); diagram = new double[] {c.getSensedVoltage(), c.getVoltageError(), c.getSummedError(), c.getHighGateOutput(),
                    c.getGatedError(), c.getSelectedPath(), c.getSelectedPathOutput(), c.getRegulatorOutput(), c.getFinalLagInput(), c.getRefPoint()};
        } else {
            var c = (St5Models.Controller) machine.getExciter(); raw = c.getStateSnapshot();
            diagram = new double[] {c.getSensedVoltage(), c.getVoltageError(), c.getSummedError(), c.getHighGateOutput(),
                    c.getGatedError(), c.getSelectedPath(), c.getSelectedPathOutput(), c.getRegulatorOutput(), c.getFinalLagInput(), c.getRefPoint()};
        }
        for (int k = 0; k < raw.length; k++) values.put("raw." + k, raw[k]);
        for (int k = 0; k < diagram.length; k++) values.put("diagram." + k, diagram[k]); return Map.copyOf(values);
    }
    @Test void importedPortsMatchBothReferenceSolversAndLimiterTransitions() throws Exception {
        for (String type : new String[] {"ST5B", "ESST5B", "ST5C"}) for (int profile = 0; profile < 5; profile++)
            for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
                var expected = run(type, false, base, fault, profile); var actual = run(type, true, base, fault, profile);
                String at = type + "/profile=" + profile + "/base=" + base + "/fault=" + fault;
                assertEquals(expected.size(), actual.size(), at);
                for (int row = 0; row < expected.size(); row++) {
                    assertEquals(expected.get(row).keySet(), actual.get(row).keySet(), at + " channels");
                    for (String key : expected.get(row).keySet()) assertEquals(expected.get(row).get(key), actual.get(row).get(key), at + "/row=" + row + "/" + key);
                }
                double first = expected.get(0).get("Efd"), movement = expected.stream().mapToDouble(row -> Math.abs(row.get("Efd") - first)).max().orElseThrow();
                if (profile == 4 || fault) assertTrue(movement > 1e-4, "events or explicit limiter transitions move EFD");
                else assertTrue(movement < 1e-7, "flat operating point holds");
            }
    }
    @Test void catalogKeepsSourceSpecificRecordSizesAndNoExtraSt5cAlias() {
        for (String type : new String[] {"ST5B", "ESST5B", "ST5C"}) {
            var d = org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(type).orElseThrow(); int count = type.equals("ST5C") ? 20 : 18;
            assertEquals(count, d.parameterCount()); assertTrue(d.recordSchema().accepts(count)); assertFalse(d.recordSchema().accepts(count - 1)); assertFalse(d.recordSchema().accepts(count + 1));
        }
        assertTrue(org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ESST5C").isEmpty());
    }
}
