package org.interpss.core.dstab;

import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.WtgwgoaEquations;
import com.interpss.dstab.controller.equation.*;
import org.interpss.core.dstab.reference.WtgwgoaNativeReference.Profile;

/** Preserve every original partial native envelope and published-dialect discriminator. */
public class JavaFirstWtgwgoaNativeReferenceTest extends WtgwgoaNativePartialConformanceTest {
    @Override protected WtgwgoaModel createModel(Profile p,boolean nativeConvention) {
        return new FamilyWtgwgoa(new ModelFamily<>("WTGWGOA",WtgwgoaEquations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),new WtgwgoaEquations.Data(p.parameters(),
                nativeConvention?WtgwgoaModel.EquationConvention.PSSE_36_7:WtgwgoaModel.EquationConvention.PUBLISHED_RESTART));
    }
}
