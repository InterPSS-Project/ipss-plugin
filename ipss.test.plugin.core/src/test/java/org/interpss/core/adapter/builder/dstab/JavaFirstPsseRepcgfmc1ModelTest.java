package org.interpss.core.adapter.builder.dstab;
import com.interpss.dstab.controller.equation.DynModelSelector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
/** Retained converter/dedicated-plant schema and reference gates with selected REGFMC1U. */
public class JavaFirstPsseRepcgfmc1ModelTest extends PsseRepcgfmc1ModelTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"REGFMC1U");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
