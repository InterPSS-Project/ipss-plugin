package org.interpss.core.dstab;

import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.Wtptb1Equations;
import com.interpss.dstab.controller.equation.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

/** Run unchanged native pitch assertions on the selected family and import path. */
public class JavaFirstWtptaNativeObservationConformanceTest extends WtptaNativeObservationConformanceTest {
    private String prior;
    @BeforeEach void select() {prior=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"WTPTA1");}
    @AfterEach void restore() {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    @Override protected Wtpta1Model createModel(Wtpta1Data data) {
        return new FamilyNativeWtpta1(new ModelFamily<>("WTPTA1",Wtptb1Equations.INSTANCE)
                .withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);
    }
}
