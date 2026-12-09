package org.interpss.core.dstab;

import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.Wtdtb1Equations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

/** Identical source/reference assertions with selected imports and the family mechanical owner. */
class JavaFirstWtdta1ReferenceTest extends WtdtaNativeConformanceTest {
    private String previous;
    @BeforeEach void select() { previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"WTDTA1"); }
    @AfterEach void restore() { if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous); }
    @Override protected Wtdta1Model createMechanicalModel(Wtdta1Data data,double hz) {
        return new FamilyNativeWtdta1(new ModelFamily<>("WTDTA1",Wtdtb1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data,hz);
    }
}
