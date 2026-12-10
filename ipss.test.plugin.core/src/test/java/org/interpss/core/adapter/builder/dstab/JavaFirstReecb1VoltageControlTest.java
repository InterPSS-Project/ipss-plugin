package org.interpss.core.adapter.builder.dstab;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.renewable.family.Reecb1Equations;
public class JavaFirstReecb1VoltageControlTest extends Reecb1VoltageControlTest {
    @Override protected Reecb1Model create(Reecb1Data data){return new FamilyReecb1(new ModelFamily<>("REECB1",Reecb1Equations.INSTANCE),data,null);}
}
