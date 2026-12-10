package org.interpss.core.dstab;
import com.interpss.dstab.controller.equation.DynModelSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
/** Retained physical/schema/partial-native gates with selected REGFMB1U handles. */
public class JavaFirstRegfmb1NativeRuntimePartialConformanceTest extends Regfmb1NativeRuntimePartialConformanceTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"REGFMB1U");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
