package org.interpss.core.adapter.psse.raw.nbreaker;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.interpss.CorePluginTestSetup;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Two-area voltage-control and minimum-angle regression.
 * Capacitor commutation and full-network reference equivalence remain separate. */
@Tag("extended")
public class NodebreakerConverterAuditTest extends CorePluginTestSetup {
    @TempDir Path temporary;

    @ParameterizedTest
    @ValueSource(strings={"","tap-off-","inverter-meter-","tap-off-inverter-meter-"})
    void voltageControlAtBothMeteringEnds(String profile)throws Exception {
        var line = TwoAreaConverterCase.solve(temporary, profile.contains("inverter-meter"),
                !profile.contains("tap-off"), true, .1, .2);
        var inverter = line.getInverter();
        boolean fixed = profile.contains("tap-off");
        assertEquals(.9375, line.getRectifier().getXformerTapSetting(), 1e-6);
        assertEquals(fixed ? 1.05 : 1.025, inverter.getXformerTapSetting(), 1e-6);
        if (fixed) {
            assertEquals(15, inverter.getFiringAng(), 1e-4);
            assertEquals(489119.29, inverter.getDcVoltage(), .2);
            assertEquals(1022.2455, inverter.getIdc(), .006);
        } else {
            assertEquals(500000, inverter.getDcVoltage(), .2);
            assertEquals(1000, inverter.getIdc(), .006);
            assertEquals(15.72810, inverter.getFiringAng(), 1e-4);
        }
    }
}
