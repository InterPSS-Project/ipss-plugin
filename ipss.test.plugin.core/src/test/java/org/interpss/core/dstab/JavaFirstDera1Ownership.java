package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Field;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.renewable.family.Dera1Equations;
/** Observe the same semantic ordinary/protection fields on the actual selected row owner. */
public final class JavaFirstDera1Ownership {
    private JavaFirstDera1Ownership() { }
    public static Dera1Model checked(Dera1Model model){check(model);return model;}
    public static void check(Dera1Model model){
        if(DynModelSelector.fromSystemProperty().family("DERA1"))assertInstanceOf(FamilyDera1.class,model);else assertEquals(Dera1Model.class,model.getClass());
    }
    public static Object array(Field field,Dera1Model model)throws IllegalAccessException{
        if(!(model instanceof FamilyDera1 f))return field.get(model);
        assertEquals("oldDerivative",field.getName());double[] values=new double[10];for(int i=0;i<10;i++)values[i]=f.getFamily().store().d[Dera1Equations.FIRST_RATE+i][f.getRow()];return values;
    }
    public static double number(Field field,Dera1Model model)throws IllegalAccessException{
        if(!(model instanceof FamilyDera1 f))return field.getDouble(model);assertEquals("lowTimer",field.getName());return f.getFamily().store().d[Dera1Equations.LOW_TIMER][f.getRow()];
    }
    public static boolean flag(Field field,Dera1Model model)throws IllegalAccessException{
        if(!(model instanceof FamilyDera1 f))return field.getBoolean(model);assertEquals("lowTripLatched",field.getName());return f.getFamily().store().d[Dera1Equations.LOW_TRIP_LATCHED][f.getRow()]!=0;
    }
}
