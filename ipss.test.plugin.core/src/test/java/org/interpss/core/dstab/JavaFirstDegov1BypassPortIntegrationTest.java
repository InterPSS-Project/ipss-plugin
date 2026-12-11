package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyController;
import com.interpss.dstab.controller.gov.degov1.Degov1Equations;
import com.interpss.dstab.controller.gov.degov1.Degov1Models;
import com.interpss.dstab.controller.gov.degov1.PsseDegov1dGovernor;
import com.interpss.dstab.mach.Machine;

/** Exact legacy-port qualification of declared T1-bypass variants after
 * unchanged native record receiving. No new-engine envelope or generic
 * reference-setter claim is inferred from these coupled trajectories. */
class JavaFirstDegov1BypassPortIntegrationTest {
    private static final String ROOT = "testData/adpter/psse/v33/SMIB/";
    private static final double STEP = .0005;

    private List<Map<String, Double>> run(boolean family, boolean base, boolean fault, int profile)
            throws Exception {
        IpssCorePlugin.init();
        var loader = new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context = loader.loadDStab(ROOT + "SMIB_v33.raw", ROOT + "SMIB_v33_genrou_degov1d.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var net = context.getDStabilityNet();
        var m = net.getMachine("Bus1-mach1");
        var source = assertInstanceOf(PsseDegov1dGovernor.class, m.getGovernor());
        var data = source.getData();
        // Declared test variants of the received bean; reference fixtures stay unchanged.
        data.setT1(profile == 1 ? .00001 : 0);
        data.setDroopControl(profile == 2 ? 0 : 1);
        if (profile == 2) { data.setT4(0); data.setT5(0); data.setT6(0); data.setTe(0); }
        if (profile == 3) { data.setT3(0); data.setTd(0); data.setTrate(200); }
        source.configureIntegrationStep(STEP);
        if (family) {
            m.getControllerList().remove(source);
            var replacement = assertInstanceOf(FamilyController.class, Degov1Models.install(
                    DynModelSelector.legacy().use("DEGOV1", DynModelSelector.Implementation.FAMILY),
                    source.getId(), data, m));
            replacement.configureIntegrationStep(STEP);
            assertSame(replacement, m.getGovernor());
        }
        var algo = context.getDynSimuAlgorithm();
        algo.getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(STEP);
        algo.setTotalSimuTimeSec(.1);
        algo.setSimuOutputHandler(new StateMonitor());
        algo.setSolver(base ? new DynamicSimulationSolverBase(algo) : new DStabSolverImpl(algo));
        if (fault) net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent(
                "Bus1", net, com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,
                new Complex(0, .2), null, .025, .02), "Fault");
        assertTrue(algo.initialization());
        if (family) {
            var c = (FamilyController<?>) m.getGovernor();
            assertEquals(0, c.getFamily().store().p[Degov1Equations.E_T1][c.getRow()]);
        } else assertEquals(0, source.getEffectiveT1());
        var rows = new ArrayList<Map<String, Double>>();
        rows.add(sample(m));
        for (int k = 0; k < 200; k++) {
            assertTrue(algo.solveDEqnStep(true));
            rows.add(sample(m));
        }
        if (fault) assertTrue(rows.stream().anyMatch(row -> Math.abs(row.get("speed") - 1) > 1e-7));
        return rows;
    }

    private Map<String, Double> sample(Machine m) {
        var values = new LinkedHashMap<String, Double>();
        values.put("angle", m.getAngle()); values.put("speed", m.getSpeed());
        values.put("Pm", m.getPm()); values.put("Pe", m.getPe()); values.put("Efd", m.getEfd());
        values.put("V.re", m.getDStabBus().getVoltage().getReal());
        values.put("V.im", m.getDStabBus().getVoltage().getImaginary());
        var governor = m.getGovernor();
        var recorded = governor.getStates(m, null);
        values.put("recorded.Governor Pm", ((Number) recorded.get(
                com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_GOV_PM)).doubleValue());
        var states = ((ICMLStateProvider) governor).getNamedStates();
        assertEquals(6, states.size());
        states.forEach((key, value) -> values.put("named." + key, value));
        // Additional generic getStates integration coordinates are a separate
        // existing surface; the six native semantic values are compared above.
        if (governor instanceof FamilyController<?> c)
            values.put("committedError", c.getFamily().discrete(c.getRow(), Degov1Equations.COMMITTED_ERROR));
        else values.put("committedError", ((PsseDegov1dGovernor) governor).getControlBoxOutput());
        return Map.copyOf(values);
    }

    @Test void bypassVariantsKeepEverySampleOnBothRetainedSolvers() throws Exception {
        for (int profile = 0; profile < 4; profile++)
            for (boolean base : new boolean[] {false, true})
                for (boolean fault : new boolean[] {false, true}) {
                    var nativeRows = run(false, base, fault, profile);
                    var familyRows = run(true, base, fault, profile);
                    assertEquals(nativeRows.size(), familyRows.size());
                    for (int k = 0; k < nativeRows.size(); k++)
                        assertEquals(nativeRows.get(k), familyRows.get(k),
                                "profile=" + profile + ",base=" + base + ",fault=" + fault + ",sample=" + k);
                }
    }

    @Test void nativeSchemaAndAliasKeepSixteenFields() {
        assertEquals(16, DynamicModelCatalog.find("DEGOV1D").orElseThrow().parameterCount());
        assertEquals(DynamicModelCatalog.find("DEGOV1D"), DynamicModelCatalog.find("DEGOV1DU"));
    }
}
