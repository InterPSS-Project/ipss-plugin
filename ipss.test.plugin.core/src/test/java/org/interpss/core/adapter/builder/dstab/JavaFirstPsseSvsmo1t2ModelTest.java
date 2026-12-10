package org.interpss.core.adapter.builder.dstab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Retained schema, physical and recorded-reference assertions with selected ownership. */
public class JavaFirstPsseSvsmo1t2ModelTest extends PsseSvsmo1t2ModelTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"SVSMO1T2");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
