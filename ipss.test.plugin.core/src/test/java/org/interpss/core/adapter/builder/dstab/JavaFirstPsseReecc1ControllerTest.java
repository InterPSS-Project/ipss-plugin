package org.interpss.core.adapter.builder.dstab;
import com.interpss.dstab.controller.equation.DynModelSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
/** Original schema, equation and trajectory assertions with selected REECC1 ownership. */
public class JavaFirstPsseReecc1ControllerTest extends PsseReecc1ControllerTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"REECC1");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
