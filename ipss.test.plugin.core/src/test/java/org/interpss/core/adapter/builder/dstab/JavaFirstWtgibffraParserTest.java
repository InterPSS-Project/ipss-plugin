package org.interpss.core.adapter.builder.dstab;

import com.interpss.dstab.controller.equation.DynModelSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

/** Run original native import/network assertions with family selection enabled. */
public class JavaFirstWtgibffraParserTest extends PsseWtgibffraModelTest {
    private String prior;
    @BeforeEach void select() {prior=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"WTGIBFFRA");}
    @AfterEach void restore() {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
}
