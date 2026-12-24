package com.interpss.dstab.engine;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Actual Core-JAR public API checks. RAW is genuinely imported; unchanged CHV
 * constants/marker are attached after LF, not decoded from a CHV DYR record.
 * Conducting-only consistent policy is explicit and is not native equivalence.
 */
@org.junit.jupiter.api.Tag("hvdc-two-processors")
public class Chvdc2ConsistentPhysicalEngineTest {
    @TempDir Path folder;
    @Test void actualImportedTerminalsColdPowerAndTwentyNominalSteps()throws Exception{
        RunChvNominal.main(new String[]{folder.resolve("nominal").toString()});
    }
    @Test void conductingFaultEnergyRollbackNoopsAndSourcePoisonReplay()throws Exception{
        RunChvEvents.main(new String[]{folder.resolve("events").toString()});
    }
}
