package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Field;
import java.util.Map;
import com.interpss.dstab.svc.*;
import com.interpss.dstab.controller.equation.DynModelSelector;
/** Observe accepted timer storage on the actual selected owner. */
public final class JavaFirstSvsmo1t2Ownership {
    private JavaFirstSvsmo1t2Ownership(){ }
    public static void check(Svsmo1t2Model model){if(DynModelSelector.fromSystemProperty().family("SVSMO1T2"))assertInstanceOf(FamilySvsmo1t2.class,model);else assertEquals(Svsmo1t2Model.class,model.getClass());}
    public static double number(Field field,Svsmo1t2Model model)throws IllegalAccessException{
        if(!(model instanceof FamilySvsmo1t2 f))return field.getDouble(model);
        int index=Map.of("deadbandTimer",3,"uv1Timer",4,"uvTripTimer",5,"ov1Timer",6,"ov2Timer",7,"pllRecoveryRemaining",8,"shortTimer",9).get(field.getName());return f.getFamily().store().d[index][f.getRow()];
    }
}
