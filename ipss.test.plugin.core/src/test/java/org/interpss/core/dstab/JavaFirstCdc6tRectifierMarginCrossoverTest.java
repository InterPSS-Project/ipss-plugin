package org.interpss.core.dstab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.parallel.ResourceLock;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Retained CDC6T assertions and reference bounds with canonical prepared-family selection. */
@ResourceLock(DynModelSelector.PROPERTY)
public class JavaFirstCdc6tRectifierMarginCrossoverTest extends Cdc6tRectifierMarginCrossoverTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"CDC6T");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
