package org.interpss.core.adapter.builder.dstab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Original assertions and reference bounds with canonical row-owned SVSMO3T2 selection. */
public class JavaFirstPsseSvsmo3t2ModelTest extends PsseSvsmo3t2ModelTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"SVSMO3T2");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
