package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.engine.FamilyDStab;
import com.interpss.dstab.engine.NetworkIteration;
import com.interpss.dstab.engine.NetworkSolver;
import com.interpss.dstab.renewable.Regca1Model;
import com.interpss.dstab.renewable.Reeca1Model;

/** Imported plant-free current-source pair on the matching qualified Core engine. */
class JavaFirstRenewableEngineIntegrationTest {
    private static final double H = .005;
    private static com.interpss.simu.SimuContext load() throws Exception {
        IpssCorePlugin.init();
        var context = new PSSEMultiFileLoader().loadDStab(
                "testData/adpter/psse/v33/renewable/regca_reeca_repca_bus1062.raw",
                "testData/java-first/regca1-reeca1.dyr");
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
        return context;
    }
    private static FamilyDStab engine(com.interpss.dstab.BaseDStabNetwork<?, ?> net) {
        return new FamilyDStab(net, NetworkSolver.Backend.SPARSE, H,
                NetworkIteration.converged(80, 1e-11).withStepRollback());
    }
    private static Regca1Model converter(com.interpss.dstab.BaseDStabNetwork<?, ?> net) {
        var gen = (com.interpss.dstab.DStabGen) net.getDStabBus("Bus1").getContributeGen("1");
        return assertInstanceOf(Regca1Model.class, gen.getDynamicGenDevice());
    }

    @Test void importedNativePairInitializesWithoutAdvancingRetainedControllers() throws Exception {
        var net = load().getDStabilityNet(); var source = converter(net);
        var control = assertInstanceOf(Reeca1Model.class, source.getActiveElectricalController());
        assertTrue(control.isNativeRecordConvention()); assertNull(control.getPlantController());
        var oldConverter = source.getIntegrationStates(); var oldControl = control.getIntegrationStates();
        var simulation = engine(net); var initial = simulation.sample();
        assertEquals(1, simulation.family("REGCA1").size()); assertEquals(1, simulation.family("REECA1").size());
        String id = source.getExtendedDeviceId();
        assertEquals(source.getParentGen().getGen().getReal() * net.getBaseMva() / source.getParentGen().getMvaBase(),
                initial.get(id + ".p"), 1e-10);
        simulation.run(H, .1, point -> point.forEach((name, value) -> assertEquals(initial.get(name), value, 1e-7, name)));
        assertEquals(oldConverter, source.getIntegrationStates()); assertEquals(oldControl, control.getIntegrationStates());
    }

    @Test void importedFaultReplaysTheMapAndNetworkWhileSourceObjectsStayUnchanged() throws Exception {
        var net = load().getDStabilityNet(); var source = converter(net);
        var control = assertInstanceOf(Reeca1Model.class, source.getActiveElectricalController());
        var oldConverter = source.getIntegrationStates(); var oldControl = control.getIntegrationStates();
        var oldVoltage = net.getDStabBus("Bus1").getVoltage();
        var simulation = engine(net).busFault("Bus1", new Complex(0, .2), .05, .05);
        for (int k = 0; k < 5; k++) simulation.step(H);
        simulation.checkpoint(); var saved = simulation.sample(); var trace = new ArrayList<Map<String, Double>>();
        simulation.run(H, .2, trace::add);
        assertTrue(trace.stream().anyMatch(point -> Math.abs(point.get("Bus1.vmag") - saved.get("Bus1.vmag")) > .01));
        simulation.restore(); var replay = new ArrayList<Map<String, Double>>(); simulation.run(H, .2, replay::add);
        assertEquals(trace, replay);
        assertEquals(oldConverter, source.getIntegrationStates()); assertEquals(oldControl, control.getIntegrationStates());
        assertEquals(oldVoltage, net.getDStabBus("Bus1").getVoltage());
    }
}
