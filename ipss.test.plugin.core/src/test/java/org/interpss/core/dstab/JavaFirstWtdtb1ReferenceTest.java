package org.interpss.core.dstab;

import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.renewable.FamilyWtdtb1;
import com.interpss.dstab.renewable.Wtdtb1Model;
import com.interpss.dstab.renewable.family.Wtdtb1Equations;
import org.interpss.core.dstab.reference.Wtdtb1NativeReference.Profile;

/** Runs the retained partial-reference checks unchanged against the equation owner. */
class JavaFirstWtdtb1ReferenceTest extends Wtdtb1NativePartialConformanceTest {
    @Override protected Wtdtb1Model createModel(Profile profile) {
        return new FamilyWtdtb1(new ModelFamily<>("WTDTB1",Wtdtb1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),
                new Wtdtb1Equations.Data(profile.parameters(),60,Wtdtb1Model.EquationConvention.PSSE_36_7));
    }
}
