package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.renewable.family.Regfmc1Equations;
/** Explicit selected physical/kernel ownership in retained converter and plant consumers. */
public final class JavaFirstRegfmc1Ownership {
    private JavaFirstRegfmc1Ownership() { }
    public static void check(Regfmc1Model owner){
        if(DynModelSelector.fromSystemProperty().family("REGFMC1U"))assertInstanceOf(FamilyRegfmc1.class,owner);
        else assertEquals(Regfmc1Model.class,owner.getClass());
        if(owner.getPlantController()!=null)JavaFirstRepcgfmc1Ownership.check(owner.getPlantController());
    }
    public static Regfmc1Kernel kernel(Regfmc1Data data,double hz){
        if(!DynModelSelector.fromSystemProperty().family("REGFMC1U"))return new Regfmc1Kernel(data,hz);
        return new FamilyRegfmc1Kernel(data,hz,new ModelFamily<>("REGFMC1U",Regfmc1Equations.INSTANCE));
    }
}
