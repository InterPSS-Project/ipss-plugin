package org.interpss.core.dstab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.parallel.ResourceLock;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Retained consumer assertions with canonical row-owned CHVDC2 selection.
 * Original reference bounds, integration settings and failure expectations are inherited. */
@ResourceLock(DynModelSelector.PROPERTY)
public class JavaFirstChvdc2NetworkPreparationReferenceTest extends Chvdc2NetworkPreparationReferenceTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"CHVDC2");}
    @AfterEach void restore(){if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
}
