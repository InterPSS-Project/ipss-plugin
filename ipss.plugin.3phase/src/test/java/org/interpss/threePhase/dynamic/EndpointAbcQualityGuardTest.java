package org.interpss.threePhase.dynamic;

import static org.junit.jupiter.api.Assertions.*;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.numeric.datatype.Complex3x1;
import org.interpss.threePhase.dynamic.impl.DStabNetwork3phaseImpl;
import org.interpss.threePhase.model.TestSinglePhaseACMotorModel;
import org.interpss.threePhase.util.ThreePhaseObjectFactory;
import org.junit.jupiter.api.Test;

import com.interpss.core.net.NetworkType;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;

class EndpointAbcQualityGuardTest {
    @Test void certificateRequiresFullPhaseQualityAndExplicitPreparation() throws Exception {
        IpssCorePlugin.init(); IpssCorePlugin.configureSparseSolver("java-klu");
        var factory = TestSinglePhaseACMotorModel.class.getDeclaredMethod("create2BusSys");
        factory.setAccessible(true);
        var net = (DStabNetwork3phaseImpl)factory.invoke(new TestSinglePhaseACMotorModel());
        net.setNetworkType(NetworkType.DISTRIBUTION);
        assertTrue(ThreePhaseObjectFactory.createDistPowerFlowAlgorithm(net).powerflow());
        var algorithm = DStabObjectFactory.createDynamicSimuAlgorithm(net);
        algorithm.setSimuOutputHandler(new StateMonitor());
        assertTrue(algorithm.initialization());
        assertNull(net.captureNetworkEndpointState(), "Older or unprepared backends cannot certify an endpoint");
        net.prepareNetworkEndpointState(1e-9);
        Object certificate = null;
        for (int n=0; n<200 && certificate==null; n++) {
            assertTrue(net.solveNetEqn()); certificate = net.captureNetworkEndpointState();
        }
        assertNotNull(certificate);
        var bus = net.getBus("Bus1"); var before = bus.get3PhaseVotlages();
        Complex positive = bus.getThreeSeqVoltage().b_1;
        Complex zeroSequence = new Complex(.001,0);
        bus.set3PhaseVotlages(new Complex3x1(before.a_0.add(zeroSequence), before.b_1.add(zeroSequence),
                before.c_2.add(zeroSequence)));
        assertEquals(0, positive.subtract(bus.getThreeSeqVoltage().b_1).abs(), 1e-12,
                "A common-mode phase perturbation must leave the positive-sequence voltage unchanged");
        assertTrue(net.solveNetEqn());
        assertNull(net.captureNetworkEndpointState(), "A large ABC correction cannot be hidden by positive-sequence convergence");
        net.prepareNetworkEndpointState(0);
        assertTrue(net.solveNetEqn());
        assertNull(net.captureNetworkEndpointState(), "Disabling tracking must reject the certificate");
    }
}
