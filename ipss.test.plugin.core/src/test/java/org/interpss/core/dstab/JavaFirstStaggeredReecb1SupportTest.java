package org.interpss.core.dstab;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.renewable.family.Reecb1Equations;
public class JavaFirstStaggeredReecb1SupportTest extends StaggeredReecb1SupportTest {
    @Override protected Reecb1Model create(Reecb1Data data){return new FamilyReecb1(new ModelFamily<>("REECB1",Reecb1Equations.INSTANCE),data,null);}
    @Override protected Object history(Reecb1Model m)throws Exception{var f=FamilyReecb1.class.getDeclaredField("history");f.setAccessible(true);return f.get(m);}
}
