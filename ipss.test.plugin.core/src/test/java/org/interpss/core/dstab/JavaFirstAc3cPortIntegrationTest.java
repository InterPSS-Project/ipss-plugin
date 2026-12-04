package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ac3c.Ac3cEquations.VREF;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.math3.complex.Complex;
import org.eclipse.emf.ecore.InternalEObject;
import org.interpss.core.dstab.reference.EmbeddedZeroTimeBoundaryValues;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;

import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyController;
import com.interpss.dstab.controller.exc.ac3c.Ac3cExciter;
import com.interpss.dstab.controller.exc.ac3c.Ac3cModels;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.RoundRotorMachine;
import com.interpss.dstab.controller.runtime.IntegrationStepAware;

/** Imported AC3C typed data can opt into the Core ports with unchanged trajectories and diagnostics. */
class JavaFirstAc3cPortIntegrationTest {
    private static final double STEP = .005;

    private static List<Map<String, Double>> run(String type, boolean family, boolean baseSolver, boolean fault) throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",
                        "testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_ac3c.dyr");
        var net = context.getDStabilityNet();
        Machine machine = net.getMachine("Bus1-mach1");
        assertInstanceOf(Ac3cExciter.class, machine.getExciter());
        if (family) {
            var imported = (Ac3cExciter) machine.getExciter();
            var data = imported.getData();
            String id = imported.getId();
            machine.getControllerList().remove(imported);
            Ac3cModels.install(DynModelSelector.legacy().use(type, DynModelSelector.Implementation.FAMILY),
                    id, data, machine);
            var controller = assertInstanceOf(FamilyController.class, machine.getExciter());
            assertEquals(type, controller.getFamily().name());
            assertEquals(1, controller.getFamily().size());
        }
        var algo = context.getDynSimuAlgorithm();
        assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(STEP);
        algo.setTotalSimuTimeSec(.5);
        algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(baseSolver ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent(machine.getDStabBus().getId(), net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,
                new Complex(0, .2), null, .2, .05), "Fault");
        assertTrue(algo.initialization());
        var samples = new ArrayList<Map<String, Double>>();
        samples.add(sample(machine));
        for (int step = 0; step < 100; step++) {
            assertTrue(algo.solveDEqnStep(true));
            samples.add(sample(machine));
        }
        return samples;
    }

    private static Map<String, Double> sample(Machine machine) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", machine.getAngle()); values.put("speed", machine.getSpeed());
        values.put("Efd", machine.getEfd()); values.put("VT", machine.getDStabBus().getVoltageMag());
        machine.getExciter().getStates(machine, null).forEach((key, value) ->
                values.put("recorded." + key, ((Number) value).doubleValue()));
        ((ICMLStateProvider) machine.getExciter()).getNamedStates().forEach((key, value) ->
                values.put("named." + key, value));
        return Map.copyOf(values);
    }

    private static void check() throws Exception {
        String type = "AC3C";
        for (boolean base : new boolean[] {false, true}) for (boolean fault : new boolean[] {false, true}) {
            var reference = run(type, false, base, fault);
            assertEquals(reference, run(type, true, base, fault),
                    type + ", base solver=" + base + ", fault=" + fault);
            double initial = reference.get(0).get("Efd");
            double movement = reference.stream().mapToDouble(row -> Math.abs(row.get("Efd") - initial)).max().orElseThrow();
            if (fault) assertTrue(movement > 1e-4, "the imported controller responds to the fault");
            else assertTrue(movement < 1e-7, "the imported unfaulted operating point holds");
        }
    }

    @Test void importedPortsMatchBothReferenceSolversAndRecorderChannels() throws Exception { check(); }
    private static List<Double> replayBypass(boolean family) throws Exception {
        IpssCorePlugin.init();
        Path fixture = Path.of("testData/adpter/psse/v33/zero-time/AC3C");
        var rows = EmbeddedZeroTimeBoundaryValues.lines("AC3C").stream().skip(1)
                .map(line -> Arrays.stream(line.split(",")).mapToDouble(Double::parseDouble).toArray()).toList();
        var context = new PSSEMultiFileLoader().loadDStab(fixture.resolve("smib.raw").toString(), fixture.resolve("smib.dyr").toString());
        var actual = context.getDStabilityNet().getMachine("Bus2-mach1");
        var imported = assertInstanceOf(Ac3cExciter.class, actual.getExciter());
        assertEquals(0, imported.getData().getTr()); assertEquals(0, imported.getData().getTa());
        double[][] boundary = {rows.get(0)};
        // This fixture has a zero-inertia reference machine and supplies recorded
        // boundaries directly; it is not a full-network load-flow fixture.
        Machine replay = (Machine) Proxy.newProxyInstance(Machine.class.getClassLoader(),
                new Class<?>[] {RoundRotorMachine.class, InternalEObject.class}, (proxy, method, args) -> {
                    double[] row = boundary[0];
                    return switch (method.getName()) {
                        case "calculateIfd" -> row[7];
                        case "getSpeed" -> 1 + row[4];
                        case "getPe" -> row[5];
                        case "getPm" -> row[3];
                        case "getEfd" -> row[2];
                        case "getIxy" -> new Complex(row[5], -row[6]).divide(row[1]);
                        default -> method.invoke(actual, args);
                    };
                });
        var controller = actual.getExciter();
        if (family) {
            actual.getControllerList().remove(imported);
            controller = (FamilyController<?>) Ac3cModels.install(DynModelSelector.legacy()
                    .use("AC3C", DynModelSelector.Implementation.FAMILY), imported.getId(), imported.getData(), replay);
        } else imported.setMachine(replay);
        ((IntegrationStepAware) controller).configureIntegrationStep(.0005);
        actual.getDStabBus().setVoltage(new Complex(rows.get(0)[1], 0));
        assertTrue(controller.initStates(actual.getDStabBus(), replay));
        double reference = family ? ((FamilyController<?>) controller).getFamily().store().p[
                VREF][((FamilyController<?>) controller).getRow()]
                : imported.getRefPoint();
        var samples = new ArrayList<Double>();
        for (int i = 0; i < rows.size(); i++) {
            boundary[0] = rows.get(i); actual.getDStabBus().setVoltage(new Complex(boundary[0][1], 0));
            samples.add(controller.getOutput(replay));
            if (i + 1 == rows.size()) break;
            // Preserve the recorded event side for both stages of the next step.
            double changed = reference + (i >= 100 ? .01 : 0);
            if (family) {
                var facade = (FamilyController<?>) controller;
                facade.getFamily().store().p[VREF][facade.getRow()] = changed;
            } else imported.setRefPoint(changed);
            assertTrue(controller.nextStep(.0005, DynamicSimuMethod.MODIFIED_EULER, replay, 0));
            boundary[0] = rows.get(i + 1); actual.getDStabBus().setVoltage(new Complex(boundary[0][1], 0));
            assertTrue(controller.nextStep(.0005, DynamicSimuMethod.MODIFIED_EULER, replay, 1));
        }
        return samples;
    }

    @Test void importedBypassedBlocksMatchEveryRecordedBoundarySample() throws Exception {
        var reference = replayBypass(false);
        assertTrue(reference.size() > 100);
        assertEquals(reference, replayBypass(true));
        assertTrue(reference.stream().mapToDouble(v -> Math.abs(v - reference.get(0))).max().orElseThrow() > 1e-4);
    }
}
