package org.interpss.core.adapter.builder.dstab;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.renewable.family.Reecb1Equations;
import org.interpss.test.WithModelFamilies;
/** The original assertions and bounds with an explicit family owner. */
@WithModelFamilies("REECB1")
public class JavaFirstReecb1ControllerTest extends PsseReecb1ControllerTest {
    @Override protected Reecb1Model create(Reecb1Data data,Regca1Model host){return new FamilyReecb1(new ModelFamily<>("REECB1",Reecb1Equations.INSTANCE),data,host);}
    @Override protected Reecb1Model attach(org.interpss.fadapter.builder.DStabNetworkBuilder builder,String bus,String gen,Reecb1Data data){return builder.addReecb1Source(bus,gen,data);}
}
