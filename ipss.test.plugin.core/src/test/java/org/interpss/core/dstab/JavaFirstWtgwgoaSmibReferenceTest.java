package org.interpss.core.dstab;

import com.interpss.dstab.controller.equation.DynModelSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

/** Run unchanged native import/coupling gates with the selected weak-grid owner. */
public class JavaFirstWtgwgoaSmibReferenceTest extends WtgwgoaSmibIntegrationTest {
    private String prior;
    @BeforeEach void select() {prior=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"WTGWGOA");}
    @AfterEach void restore() {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
}
