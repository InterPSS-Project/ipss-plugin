package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.renewable.family.Regfmb1Equations;
/** Explicit owner/kernel selection in retained schema and recorded-input consumers. */
public final class JavaFirstRegfmb1Ownership {
    private JavaFirstRegfmb1Ownership() { }
    public static void check(Regfmb1Model model){
        if(DynModelSelector.fromSystemProperty().family("REGFMB1U"))assertInstanceOf(FamilyRegfmb1.class,model);
        else assertEquals(Regfmb1Model.class,model.getClass());
    }
    public static Regfmb1Kernel kernel(Regfmb1Data data,double hz){
        if(!DynModelSelector.fromSystemProperty().family("REGFMB1U"))return new Regfmb1Kernel(data,hz);
        return new FamilyRegfmb1Kernel(data,hz,new ModelFamily<>("REGFMB1U",Regfmb1Equations.INSTANCE));
    }
}
