package org.interpss.core.dstab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Original schema/native/staggered assertions with canonical selected DERA1 ownership. */
public class JavaFirstDera1NativeSmibConformanceTest extends Dera1NativeSmibConformanceTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"DERA1");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
