package org.interpss.core.dstab;

import com.interpss.dstab.controller.equation.DynModelSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

/** Selected pitch import under the identical retained SMIB convergence/lifecycle gates. */
class JavaFirstWtptb1SmibReferenceTest extends Wtptb1SmibIntegrationTest {
    private String previous;
    @BeforeEach void select() {previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"WTPTB1");}
    @AfterEach void restore() {if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
