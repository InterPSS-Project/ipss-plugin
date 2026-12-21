package org.interpss.core.dstab;

import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.Wtptb1Equations;
import com.interpss.dstab.controller.equation.*;
import org.interpss.test.WithModelFamilies;

/** Run unchanged native pitch assertions on the selected family and import path. */
@WithModelFamilies("WTPTA1")
public class JavaFirstWtptaNativeObservationConformanceTest extends WtptaNativeObservationConformanceTest {
    @Override protected Wtpta1Model createModel(Wtpta1Data data) {
        return new FamilyNativeWtpta1(new ModelFamily<>("WTPTA1",Wtptb1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);
    }
}
