package org.interpss.multiNet.trans_dist;

import org.interpss.test.TestConfig;
import org.junit.jupiter.api.Test;

/** Explicit tolerance experiment against the retained strict transient. */
class Ieee300Ieee8500ToleranceComparisonBenchmark {
    @Test void simulateLooserOuterCoupling() throws Exception {
        Ieee300Ieee8500CoSimulationBenchmark.simulateConfiguredLoadReplacements(TestConfig.load(
                "/test-config/ipss.plugin.3phase.json", "Ieee300Ieee8500ToleranceComparisonBenchmark"));
    }
}
