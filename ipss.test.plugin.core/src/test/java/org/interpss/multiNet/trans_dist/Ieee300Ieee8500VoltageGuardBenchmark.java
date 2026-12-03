package org.interpss.multiNet.trans_dist;

import org.interpss.test.TestConfig;
import org.junit.jupiter.api.Test;

/** Explicit voltage-primary interface study with a half-transmission tolerance. */
class Ieee300Ieee8500VoltageGuardBenchmark {
    @Test void simulateVoltagePrimaryInterfaces() throws Exception {
        Ieee300Ieee8500CoSimulationBenchmark.simulateConfiguredLoadReplacements(TestConfig.load(
                "/test-config/ipss.plugin.3phase.json", "Ieee300Ieee8500VoltageGuardBenchmark"));
    }
}
