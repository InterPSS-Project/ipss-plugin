package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;

/** Explicit audit of earlier bounded mixing with unchanged convergence tolerances. */
class Ieee300CouplingIterationAuditBenchmark {
    @ParameterizedTest @ValueSource(ints = {24, 32})
    void criticalPairWithStricterIterationCap(int maximumIterations) throws Exception {
        IpssCorePlugin.configureSparseSolver("java-klu");
        try (var fixture = new Ieee300Ieee8500DynamicFixture(2, .005, .14, 2, true, true,
                java.util.Set.of("Bus63", "Bus526"), true)) {
            fixture.solver.setMaxIterationTimes(maximumIterations);
            fixture.enableFaultContinuation(8);
            fixture.algorithm.setSimuOutputHandler(new StateMonitor());
            fixture.transmission.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",
                    fixture.transmission, SimpleFaultCode.GROUND_3P, new Complex(0, .5), null,
                    .1, .02), "stricter-cap-fault");
            assertTrue(fixture.algorithm.initialization());
            var initial = fixture.transmission.getBusList().stream().map(bus -> bus.getVoltage()).toList();
            assertTrue(fixture.algorithm.performSimulation());
            assertEquals(.14, fixture.algorithm.getSimuTime(), 1e-12);
            assertEquals(2, fixture.faultContinuation.switches);
            assertEquals(16, fixture.faultContinuation.solves);
            if (maximumIterations == 24)
                assertTrue(fixture.solver.getNetworkAccelerationApplications() > 0);
            for (int i = 0; i < initial.size(); i++) assertTrue(Math.abs(initial.get(i).abs()
                    - fixture.transmission.getBusList().get(i).getVoltageMag()) < .02);
            assertTrue(Ieee300FaultContinuation.kclResidual(fixture.transmission) < 1e-6);
            System.out.println("TD_STRICTER_CAP_MIXES " + fixture.solver.getNetworkAccelerationApplications());
        }
    }
}
