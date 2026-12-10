package org.interpss.core.adapter.builder.dstab;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.renewable.family.Reecb1Equations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
/** The original assertions and bounds with an explicit family owner. */
public class JavaFirstReecb1ControllerTest extends PsseReecb1ControllerTest {
    private String previous;
    @BeforeEach void select(){previous=System.getProperty("ipss.dynmodel.family");System.setProperty("ipss.dynmodel.family","REECB1");}
    @AfterEach void restore(){if(previous==null)System.clearProperty("ipss.dynmodel.family");else System.setProperty("ipss.dynmodel.family",previous);}
    @Override protected Reecb1Model create(Reecb1Data data,Regca1Model host){return new FamilyReecb1(new ModelFamily<>("REECB1",Reecb1Equations.INSTANCE),data,host);}
    @Override protected Reecb1Model attach(org.interpss.fadapter.builder.DStabNetworkBuilder builder,String bus,String gen,Reecb1Data data){return builder.addReecb1Source(bus,gen,data);}
}
