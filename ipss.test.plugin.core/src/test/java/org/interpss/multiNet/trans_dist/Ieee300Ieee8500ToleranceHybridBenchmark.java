package org.interpss.multiNet.trans_dist;

import org.interpss.test.TestConfig;
import org.junit.jupiter.api.Test;

/** Explicit mixed-tolerance experiment with the original physical transient. */
class Ieee300Ieee8500ToleranceHybridBenchmark {
    @Test void simulateMixedOuterCoupling() throws Exception {
        Ieee300Ieee8500CoSimulationBenchmark.simulateConfiguredLoadReplacements(TestConfig.load(
                "/test-config/ipss.plugin.3phase.json", "Ieee300Ieee8500ToleranceHybridBenchmark"));
    }
}
