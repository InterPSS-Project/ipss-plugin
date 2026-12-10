package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Field;
import com.interpss.dstab.svc.*;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Actual selected ownership and semantic accepted-clock observation for retained tests. */
public final class JavaFirstSvsmo3t2Ownership {
    private JavaFirstSvsmo3t2Ownership(){ }
    public static <T> T checked(T value){check((Svsmo3t2Model)value);return value;}
    public static void check(Svsmo3t2Model model){if(DynModelSelector.fromSystemProperty().family("SVSMO3T2"))assertInstanceOf(FamilySvsmo3t2.class,model);else assertEquals(Svsmo3t2Model.class,model.getClass());}
    public static Svsmo3t2Model create(com.interpss.dstab.BaseDStabBus<?,?> bus,com.interpss.dstab.BaseDStabBus<?,?> remote,com.interpss.core.aclf.facts.StaticVarCompensator svc,Svsmo3t2Data data){return checked(com.interpss.dstab.svc.family.SvcModels.createSvsmo3t2(DynModelSelector.fromSystemProperty(),bus,remote,svc,data));}
    public static void setNumber(Field field,Svsmo3t2Model model,double value)throws IllegalAccessException{
        if(!(model instanceof FamilySvsmo3t2 f)){field.setDouble(model,value);return;}
        assertEquals("integrationTime",field.getName());f.getFamily().store().d[com.interpss.dstab.svc.family.Svsmo3t2OwnerEquations.CLOCK][f.getRow()]=value;
    }
}
