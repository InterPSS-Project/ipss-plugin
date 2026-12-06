package org.interpss.multiNet.trans_dist;

import org.interpss.test.TestConfig;
import org.junit.jupiter.api.Test;

/** Full dynamic case with certified reuse of the previous corrected endpoint. */
class Ieee300Ieee8500EndpointReuseBenchmark {
    @Test void simulateReusedCorrectedEndpoints() throws Exception {
        Ieee300Ieee8500CoSimulationBenchmark.simulateConfiguredLoadReplacements(TestConfig.load(
                "/test-config/ipss.plugin.3phase.json", "Ieee300Ieee8500EndpointReuseBenchmark"));
    }
}
