package org.interpss.core.dstab;

import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.WtgibffraEquations;
import com.interpss.dstab.controller.equation.*;

/** Run the unchanged seven-profile partial native envelopes on the selected family. */
public class JavaFirstWtgibffraNativeReferenceTest extends WtgibffraNativePartialConformanceTest {
    @Override protected WtgibffraModel createModel(WtgibffraData data) {
        return new FamilyWtgibffra(new ModelFamily<>("WTGIBFFRA",WtgibffraEquations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);
    }
}
