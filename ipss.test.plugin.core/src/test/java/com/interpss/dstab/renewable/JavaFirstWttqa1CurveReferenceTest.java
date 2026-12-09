package com.interpss.dstab.renewable;

import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.renewable.family.Wttqa1Equations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

/** Runs the unchanged curve/state/source gates on selected imports and family row owners. */
class JavaFirstWttqa1CurveReferenceTest extends WttqaCurveInputConformanceTest {
    private String previous;
    @BeforeEach void select() {previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"WTTQA1");}
    @AfterEach void restore() {if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    private Wttqa1Model create(Wttqa1Data data,boolean nativeRecord) {
        return new FamilyWttqa1(new ModelFamily<>("WTTQA1",Wttqa1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),new Wttqa1Equations.Data(data,nativeRecord));
    }
    @Override protected Wttqa1Model createNativeModel(Wttqa1Data data) {return create(data,true);}
    @Override protected Wttqa1Model createTypedModel(Wttqa1Data data) {return create(data,false);}
}
