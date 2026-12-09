package org.interpss.core.dstab;

import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.Wtptb1Equations;

/** Selected family construction with every retained reference assertion unchanged. */
class JavaFirstWtptb1ExtendedReferenceTest extends Wtptb1NativeExtendedConformanceTest {
    @Override protected Wtptb1Model createModel(Wtptb1Data data) {
        return new FamilyWtptb1(new ModelFamily<>("WTPTB1",Wtptb1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),Wtptb1Equations.Data.revisionB(data));
    }
}
