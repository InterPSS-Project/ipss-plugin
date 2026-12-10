package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.renewable.family.*;
/** Actual physical and typed owner assertions for original schema/native/accepted-switching consumers. */
public final class JavaFirstRepccOwnership {
    private JavaFirstRepccOwnership() { }
    public static void check(RepccModel plant){
        if(DynModelSelector.fromSystemProperty().family("REPCC")){
            var f=assertInstanceOf(FamilyRepcc.class,plant);
            if(!f.getNamedStates().isEmpty())assertSame(f.getFamily(),assertInstanceOf(FamilyRepccKernel.class,f.getKernel()).getFamily());
        }else assertEquals(RepccModel.class,plant.getClass());
    }
    public static RepccModel create(RepccData data,Regca1Model host){return create(data,host,Map.of());}
    public static RepccModel create(RepccData data,Regca1Model host,Map<RepccData.Shunt,Complex> nominal){var result=RenewableModels.createRepcc(DynModelSelector.fromSystemProperty(),data,host,nominal);check(result);return result;}
    public static RepccKernel kernel(RepccData data,boolean q){
        return DynModelSelector.fromSystemProperty().family("REPCC")?new FamilyRepccKernel(data,q,new ModelFamily<>("REPCC",RepccEquations.INSTANCE)):new RepccKernel(data,q);
    }
}
