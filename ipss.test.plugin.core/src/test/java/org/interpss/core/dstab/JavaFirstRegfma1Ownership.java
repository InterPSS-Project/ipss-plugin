package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Assert the physical numerical owner selected by each retained consumer fixture. */
public final class JavaFirstRegfma1Ownership {
    private JavaFirstRegfma1Ownership() { }
    public static void check(Regfma1Model model){
        if(DynModelSelector.fromSystemProperty().family("REGFMA1"))assertInstanceOf(FamilyRegfma1.class,model);
        else assertEquals(Regfma1Model.class,model.getClass());
    }
}
