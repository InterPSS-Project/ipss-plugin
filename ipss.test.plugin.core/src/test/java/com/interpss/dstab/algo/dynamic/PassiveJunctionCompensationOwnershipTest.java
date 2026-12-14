package com.interpss.dstab.algo.dynamic;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Hashtable;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.interpss.fadapter.psse.PsseDStabSolver;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.NativeInitialNetworkBalance;

/** Initialization checks physical power; explicit caller currents retain their
 * identity and values. Obsolete automatic-current metadata cannot hide a source. */
class PassiveJunctionCompensationOwnershipTest {
    @Test void roundingResidualIsCheckedInPowerWithoutAutomaticCompensation() throws Exception {
        var net=com.interpss.simu.util.sample.SampleDStabTestingCases.sample3BusDStab_StaticLoads();
        var lf=com.interpss.core.LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net);
        double tolerance=lf.getTolerance();assertTrue(lf.loadflow());
        net.getDStabBus("Bus-2").setVoltageMag(net.getDStabBus("Bus-2").getVoltageMag()+1e-7);
        var algorithm=DStabObjectFactory.createDynamicSimuAlgorithm(net);algorithm.setSimuStepSec(.001);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.prepareMonitoring();algorithm.setSimuOutputHandler(monitor);
        var solver=new PsseDStabSolver(algorithm);algorithm.setSolver(solver);
        assertTrue(algorithm.initialization());assertEquals(0,algorithm.getSimuTime(),0);
        var diagnostics=solver.getInitialNetworkBalanceDiagnostics();assertNotNull(diagnostics);
        assertTrue(diagnostics.checked().powerChecked());assertEquals(tolerance,diagnostics.checked().powerTolerancePu(),0);
        assertTrue(diagnostics.checked().maxPowerMismatchPu()>0);
        assertTrue(diagnostics.checked().maxPowerMismatchPu()<=tolerance);
        assertNull(net.getCustomBusCurrInjHashtable());
        assertFalse(net.getExtraInfo().containsKey(NativeInitialNetworkBalance.LEGACY_AUTOMATIC_CURRENT_KEY));
    }

    @Test void callerSourceStaysExplicitAndAmbiguousObsoleteMarkerRejectsWithoutDeletingIt() throws Exception {
        var net=com.interpss.simu.util.sample.SampleDStabTestingCases.sample3BusDStab_StaticLoads();
        assertTrue(com.interpss.core.LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net).loadflow());
        var caller=new Hashtable<String,Complex>();caller.put("Bus-2",new Complex(1e-15,0));
        var before=Map.copyOf(caller);net.setCustomBusCurrInjHashtable(caller);
        var algorithm=DStabObjectFactory.createDynamicSimuAlgorithm(net);algorithm.setSimuStepSec(.001);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.prepareMonitoring();algorithm.setSimuOutputHandler(monitor);
        var solver=new PsseDStabSolver(algorithm);algorithm.setSolver(solver);
        assertTrue(algorithm.initialization());assertSame(caller,net.getCustomBusCurrInjHashtable());assertEquals(before,caller);
        var row=solver.getInitialNetworkBalanceDiagnostics().rawNodes().rows().stream()
                .filter(bus->bus.busId().equals("Bus-2")).findFirst().orElseThrow();
        assertEquals(caller.get("Bus-2").getReal(),row.explicitReal(),0);
        assertFalse(net.getExtraInfo().containsKey(NativeInitialNetworkBalance.LEGACY_AUTOMATIC_CURRENT_KEY));
        // A stale marker has no immutable solver provenance. Reject it rather
        // than silently deleting caller data or treating it as balancing current.
        net.getExtraInfo().put(NativeInitialNetworkBalance.LEGACY_AUTOMATIC_CURRENT_KEY,caller);
        assertFalse(algorithm.initialization());assertEquals(0,algorithm.getSimuTime(),0);
        assertSame(caller,net.getCustomBusCurrInjHashtable());assertEquals(before,caller);
        assertFalse(algorithm.solveDEqnStep(true));assertEquals(0,algorithm.getSimuTime(),0);
    }
}
