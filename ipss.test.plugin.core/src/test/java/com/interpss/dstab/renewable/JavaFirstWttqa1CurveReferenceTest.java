package com.interpss.dstab.renewable;

import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.renewable.family.Wttqa1Equations;
import org.interpss.test.WithModelFamilies;

/** Runs the unchanged curve/state/source gates on selected imports and family row owners. */
@WithModelFamilies("WTTQA1")
class JavaFirstWttqa1CurveReferenceTest extends WttqaCurveInputConformanceTest {
    private Wttqa1Model create(Wttqa1Data data,boolean nativeRecord) {
        return new FamilyWttqa1(new ModelFamily<>("WTTQA1",Wttqa1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),new Wttqa1Equations.Data(data,nativeRecord));
    }
    @Override protected Wttqa1Model createNativeModel(Wttqa1Data data) {return create(data,true);}
    @Override protected Wttqa1Model createTypedModel(Wttqa1Data data) {return create(data,false);}
}
