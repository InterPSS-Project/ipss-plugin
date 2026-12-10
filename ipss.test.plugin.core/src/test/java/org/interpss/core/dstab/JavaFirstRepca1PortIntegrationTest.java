package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.RepcaNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Actual host-role binding and paired retained/family small-network plant trajectories. */
class JavaFirstRepca1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final Path BASE=Path.of("testData/adpter/psse/v33/renewable");
    com.interpss.simu.SimuContext load(boolean selected,String raw,String records) throws Exception {
        var rawFile=Files.createTempFile(temporary,"plant-",".raw");var dyrFile=Files.createTempFile(temporary,"plant-",".dyr");Files.writeString(rawFile,raw);Files.writeString(dyrFile,records);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,selected?"REPCA1":"");var c=new PSSEMultiFileLoader().loadDStab(rawFile.toString());
            c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(dyrFile.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());return c;
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static Object device(com.interpss.simu.SimuContext c,String bus) {return ((DStabGen)c.getDStabilityNet().getBus(bus).getContributeGen("1")).getDynamicGenDevice();}
    static Repca1Model plant(com.interpss.simu.SimuContext c,String bus) {
        var device=device(c,bus);
        if(device instanceof Regca1Model m)return m.getActiveElectricalController().getPlantController();
        if(device instanceof Regcb1Model m)return m.getActiveElectricalController().getPlantController();
        if(device instanceof RegccModel m)return m.getActiveElectricalController().getPlantController();
        if(device instanceof Regfma1Model m)return m.getPlantController();
        return ((Regfmb1Model)device).getPlantController();
    }
    static void same(Repca1Model a,Repca1Model b) {
        assertEquals(a.getNamedStates().keySet(),b.getNamedStates().keySet());for(String key:a.getNamedStates().keySet())JavaFirstWtara1PortIntegrationTest.bits(a.getNamedStates().get(key),b.getNamedStates().get(key));
        var x=a.getNativeStates();var y=b.getNativeStates();for(int i=0;i<7;i++)JavaFirstWtara1PortIntegrationTest.bits(x[i],y[i]);
        assertEquals(a.getMeasurementSource(),b.getMeasurementSource());JavaFirstWtara1PortIntegrationTest.bits(a.getDeviceBaseMva(),b.getDeviceBaseMva());
        var as=a.getStateDerivativeSnapshot();var bs=b.getStateDerivativeSnapshot();assertEquals(as.stage(),bs.stage());assertEquals(as.rates().keySet(),bs.rates().keySet());
        for(String key:as.rates().keySet()){JavaFirstWtara1PortIntegrationTest.bits(as.rates().get(key),bs.rates().get(key));JavaFirstWtara1PortIntegrationTest.bits(as.evaluationStates().get(key),bs.evaluationStates().get(key));}
    }
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b) {
        same(plant(a,"Bus1"),plant(b,"Bus1"));var an=((Regca1Model)device(a,"Bus1")).getNamedStates();var bn=((Regca1Model)device(b,"Bus1")).getNamedStates();assertEquals(an.keySet(),bn.keySet());
        for(String key:an.keySet())JavaFirstWtara1PortIntegrationTest.bits(an.get(key),bn.get(key));
        for(String bus:new String[]{"Bus1","Bus2","Bus3"}){var av=a.getDStabilityNet().getBus(bus).getVoltage();var bv=b.getDStabilityNet().getBus(bus).getVoltage();JavaFirstWtara1PortIntegrationTest.bits(av.getReal(),bv.getReal());JavaFirstWtara1PortIntegrationTest.bits(av.getImaginary(),bv.getImaginary());}
    }
    @Test void selectedPlantPreservesReactiveModesFaultTripAndBothRetainedRuntimeTrajectories() throws Exception {
        for(int ref:new int[]{0,1})for(boolean trip:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++) {
            var p=RepcaNativeReference.profiles().stream().filter(x->x.data().refFlag()==ref&&x.step()==.0005).findFirst().orElseThrow();
            var a=load(false,p.network(),p.input());var b=load(true,p.network(),p.input());assertEquals(Regca1Model.class,device(b,"Bus1").getClass());
            assertEquals(Reeca1Model.class,((Regca1Model)device(b,"Bus1")).getActiveElectricalController().getClass());
            var f=assertInstanceOf(FamilyRepca1.class,plant(b,"Bus1"));assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REPCA1"));
            for(var c:new com.interpss.simu.SimuContext[]{a,b}) {
                if(trip)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",c.getDStabilityNet(),.15),"PlantTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,true);
            }
            same(a,b);double[] frozen=null;
            for(int tick=0;tick<800;tick++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);if(trip&&tick==320)frozen=f.getNativeStates();if(trip&&tick>320)assertArrayEquals(frozen,f.getNativeStates(),0);}
        }
    }
    @Test void everyActualHostRoleReceivesNativeMetadataAndRetainsDirectPhysicalCallbackValues() throws Exception {
        String plant=Files.readString(BASE.resolve("regca_reeca_repca_bus1062.dyr")).lines().filter(line->line.contains("'REPCA1'")).findFirst().orElseThrow();
        String current=Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr"));String raw=Files.readString(BASE.resolve("regca_reeca_repca_bus1062.raw"));
        for(int kind=0;kind<5;kind++) {
            String records=current,network=raw,bus="Bus1",plantRecord=plant;Class<?> expected=Regca1Model.class;
            if(kind==1||kind==2) {
                String replacement=kind==1?"1 'REGCB1' 1 0 1 .02 .02 70 -70 .4 .012 1.25 /":"1 'REGCC' '1' 0 0 9999 -9999 .01 100 1.2 .01 .5 5 20 100 100 -100 .09 /";
                records=records.lines().map(line->line.contains("'REGCA1'")?replacement:line).reduce("",(a,b)->a+b+"\n");expected=kind==1?Regcb1Model.class:RegccModel.class;
            }
            if(kind>=3) {
                records=Files.readString(BASE.resolve(kind==3?"regfma1_bus1062.dyr":"regfmb1u_native.dyr"));network=Files.readString(BASE.resolve("regfma1_native.raw"));expected=kind==3?Regfma1Model.class:Regfmb1Model.class;
                if(kind==3){bus="Bus3";plantRecord=plantRecord.replace("1 'REPCA1'","3 'REPCA1'");}
            }
            var a=load(false,network,records+"\n"+plantRecord+"\n");var b=load(true,network,plantRecord+"\n"+records);
            assertEquals(expected,device(b,bus).getClass());var n=plant(a,bus);var f=assertInstanceOf(FamilyRepca1.class,plant(b,bus));
            n.initialize(.24,.047,1);f.initialize(.24,.047,1);same(n,f);
            for(int tick=0;tick<40;tick++){n.step(.0005,.25,.04,.98,.99,0);f.step(.0005,.25,.04,.98,.99,0);same(n,f);n.step(.0005,.25,.04,.98,.99,1);f.step(.0005,.25,.04,.98,.99,1);same(n,f);}
            int rows=f.getFamily().size();assertNull(new DStabNetworkBuilder(b.getDStabilityNet()).addRepca1Source("Bus999","1",f.getData()));assertEquals(rows,f.getFamily().size());
        }
    }
    @Test void selectedOccupiedAndInitializedHostRejectionPrecedesFamilyAllocation() throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,"REPCA1");
            var p=RepcaNativeReference.profiles().getFirst();String current=Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr"));
            var context=load(false,p.network(),current);var electrical=(Reecd1Model)((Regca1Model)device(context,"Bus1")).getActiveElectricalController();
            var aux=new com.interpss.dstab.mach.model.Reaxbu1Model("REAXBU1",new com.interpss.dstab.mach.model.Reaxbu1Data(0,.02,1,1,2,-2,2,-2));electrical.setAuxiliaryController(aux);
            var builder=new DStabNetworkBuilder(context.getDStabilityNet());
            assertThrows(NullPointerException.class,()->builder.addRepca1Source("Bus1","1",null));
            assertThrows(IllegalStateException.class,()->builder.addRepca1Source("Bus1","1",p.data()));assertNull(electrical.getPlantController());assertSame(aux,electrical.getAuxiliaryController());
            assertFalse(FamilyRegistry.of(context.getDStabilityNet()).families().containsKey("REPCA1"));
            var virtual=load(false,Files.readString(BASE.resolve("regfma1_native.raw")),Files.readString(BASE.resolve("regfmb1u_native.dyr")));
            var vsm=assertInstanceOf(Regfmb1Model.class,device(virtual,"Bus1"));assertTrue(vsm.initStates(vsm.getDStabBus()));
            assertThrows(IllegalStateException.class,()->new DStabNetworkBuilder(virtual.getDStabilityNet()).addRepca1Source("Bus1","1",p.data()));
            assertFalse(FamilyRegistry.of(virtual.getDStabilityNet()).families().containsKey("REPCA1"));assertNull(vsm.getPlantController());
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }

}
