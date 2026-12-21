package org.interpss.core.dstab;

import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.Wtdtb1Equations;
import org.interpss.test.WithModelFamilies;

/** Identical source/reference assertions with selected imports and the family mechanical owner. */
@WithModelFamilies("WTDTA1")
class JavaFirstWtdta1ReferenceTest extends WtdtaNativeConformanceTest {
    @Override protected Wtdta1Model createMechanicalModel(Wtdta1Data data,double hz) {
        return new FamilyNativeWtdta1(new ModelFamily<>("WTDTA1",Wtdtb1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data,hz);
    }
}
