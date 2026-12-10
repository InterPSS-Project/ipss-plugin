package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.renewable.family.Repcgfmc1Equations;
/** Assert actual physical plant or recorded-input typed ownership, independently of converter selection. */
public final class JavaFirstRepcgfmc1Ownership {
    private JavaFirstRepcgfmc1Ownership() { }
    public static void check(Repcgfmc1Model plant){
        if(DynModelSelector.fromSystemProperty().family("REPCGFMC1U")){
            var f=assertInstanceOf(FamilyRepcgfmc1.class,plant);
            if(f.getKernel()!=null){var k=assertInstanceOf(FamilyRepcgfmc1Kernel.class,f.getKernel());assertSame(f.getFamily(),k.getFamily());}
        }else assertEquals(Repcgfmc1Model.class,plant.getClass());
    }
    public static Repcgfmc1Kernel kernel(Repcgfmc1Data data){
        if(!DynModelSelector.fromSystemProperty().family("REPCGFMC1U"))return new Repcgfmc1Kernel(data);
        return new FamilyRepcgfmc1Kernel(data,new ModelFamily<>("REPCGFMC1U",Repcgfmc1Equations.INSTANCE));
    }
}
