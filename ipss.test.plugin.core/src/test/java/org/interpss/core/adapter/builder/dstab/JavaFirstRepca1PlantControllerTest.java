package org.interpss.core.adapter.builder.dstab;

import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.Repca1Equations;
import com.interpss.dstab.controller.equation.*;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

/** Run unchanged typed/native measurement, reference, import and plant-law assertions. */
public class JavaFirstRepca1PlantControllerTest extends PsseRepca1PlantControllerTest {
    private String prior;
    private static ModelFamily<Repca1Equations.Data> group() {return new ModelFamily<>("REPCA1",Repca1Equations.INSTANCE);}
    @BeforeEach void select() {prior=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,"REPCA1");}
    @AfterEach void restore() {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    @Override protected Repca1Model createTyped(Repca1Data data) {return new FamilyRepca1(group(),data,false);}
    @Override protected Repca1Model createTyped(Repca1Data data,Regca1Model host) {return new FamilyRepca1(group(),data,host,false);}
    @Override protected Repca1Model createNative(Repca1Data data) {return new FamilyRepca1(group(),data,true);}
    @Override protected Repca1Model attach(DStabNetworkBuilder builder,String bus,String id,Repca1Data data) {return builder.addRepca1Source(bus,id,data);}
}
