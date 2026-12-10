package org.interpss.core.dstab;
import com.interpss.dstab.controller.equation.DynModelSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
/** Retained schema, numerical/reference or lifecycle gates with selected physical REGCB1 ownership. */
public class JavaFirstRegcb1ReeceImportIntegrationTest extends ReeceNativeImportSmibIntegrationTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"REGCB1,REECE");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
