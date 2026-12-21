package org.interpss.core.adapter.builder.dstab;

import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.Repca1Equations;
import com.interpss.dstab.controller.equation.*;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.test.WithModelFamilies;

/** Run unchanged typed/native measurement, reference, import and plant-law assertions. */
@WithModelFamilies("REPCA1")
public class JavaFirstRepca1PlantControllerTest extends PsseRepca1PlantControllerTest {
    private static ModelFamily<Repca1Equations.Data> group() {return new ModelFamily<>("REPCA1",Repca1Equations.INSTANCE);}
    @Override protected Repca1Model createTyped(Repca1Data data) {return new FamilyRepca1(group(),data,false);}
    @Override protected Repca1Model createTyped(Repca1Data data,Regca1Model host) {return new FamilyRepca1(group(),data,host,false);}
    @Override protected Repca1Model createNative(Repca1Data data) {return new FamilyRepca1(group(),data,true);}
    @Override protected Repca1Model attach(DStabNetworkBuilder builder,String bus,String id,Repca1Data data) {return builder.addRepca1Source(bus,id,data);}
}
