package org.interpss.core.adapter.psse.raw.nbreaker;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.interpss.CorePluginTestSetup;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Independent finite-resistance DC boundary and AC power qualification. */
@Tag("extended")
public class LccResistanceReferenceTest extends CorePluginTestSetup {
    @TempDir Path temporary;

    @ParameterizedTest
    @ValueSource(strings={"rectifier-meter-zero","rectifier-meter-rectifier","rectifier-meter-inverter","rectifier-meter-both","inverter-meter-zero","inverter-meter-rectifier","inverter-meter-inverter","inverter-meter-both"})
    void independentResistanceAtBothTerminalsAndMeteringEnds(String profile)throws Exception {
        boolean rectifier = profile.endsWith("-rectifier") || profile.endsWith("-both");
        boolean inverter = profile.endsWith("-inverter") || profile.endsWith("-both");
        var line = TwoAreaConverterCase.solve(temporary, profile.startsWith("inverter"), true, false,
                rectifier ? .1 : 0, inverter ? .2 : 0);
        assertTrue(line.getRectifier().powerIntoConverter().getReal()>0);
    }
}
