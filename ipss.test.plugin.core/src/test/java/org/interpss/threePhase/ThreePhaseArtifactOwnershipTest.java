package org.interpss.threePhase;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.interpss.threePhase.dataParser.opendss.OpenDSSDataParser;
import org.interpss.threePhase.util.ThreePhaseObjectFactory;
import com.interpss.core.threephase.line.OverheadLineConstants;
import com.interpss.core.threephase.line.PhaseLineMatrixReduction;
import com.interpss.core.threephase.qsts.PvPowerCalculator;
import com.interpss.core.threephase.util.ThreeWindingTransformerAdmittance;

class ThreePhaseArtifactOwnershipTest {
    @Test
    void adaptersShareThePluginArtifactAndNumericalKernelsComeFromCore() throws Exception {
        var plugin = OpenDSSDataParser.class.getProtectionDomain().getCodeSource().getLocation();
        assertEquals(plugin, ThreePhaseObjectFactory.class.getProtectionDomain().getCodeSource().getLocation());
        var core = OverheadLineConstants.class.getProtectionDomain().getCodeSource().getLocation();
        assertNotEquals(plugin, core);
        for (Class<?> type : new Class<?>[]{OverheadLineConstants.class, PhaseLineMatrixReduction.class,
                PvPowerCalculator.class, ThreeWindingTransformerAdmittance.class}) {
            assertEquals(core, type.getProtectionDomain().getCodeSource().getLocation());
            assertEquals(1, Collections.list(type.getClassLoader().getResources(type.getName().replace('.', '/') + ".class")).size());
        }
        assertEquals(1, Collections.list(OpenDSSDataParser.class.getClassLoader().getResources(
                "org/interpss/threePhase/dataParser/opendss/OpenDSSDataParser.class")).size());
    }

    @Test
    void pluginDoesNotAcquireAnOptimizationDependency() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("org.interpss.threePhase.opf.dist.DistOpfOptions"));
    }
}
