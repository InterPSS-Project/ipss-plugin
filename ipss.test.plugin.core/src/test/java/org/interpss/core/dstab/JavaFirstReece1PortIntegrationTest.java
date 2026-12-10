package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Paired retained/family physical owners on current and behind-impedance hosts. */
class JavaFirstReece1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final Path BASE=Path.of("testData/adpter/psse/v33/renewable");
    com.interpss.simu.SimuContext load(boolean selected,String records)throws Exception{
        var file=Files.createTempFile(temporary,"reece-",".dyr");Files.writeString(file,records);String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{
            System.setProperty(DynModelSelector.PROPERTY,selected?"REECE,REPCA1":"");
            var c=new PSSEMultiFileLoader().loadDStab(BASE.resolve("regca_reeca_repca_bus1062.raw").toString());c.getDStabilityNet().setAllowGenWithoutMach(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());return c;
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static RenewableConverterHost host(com.interpss.simu.SimuContext c){return (RenewableConverterHost)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static Reece1Model electrical(com.interpss.simu.SimuContext c){var h=host(c);return (Reece1Model)(h instanceof Regca1Model a?a.getActiveElectricalController():h instanceof Regcb1Model b?b.getActiveElectricalController():((RegccModel)h).getActiveElectricalController());}
    static void bits(double a,double b){JavaFirstWtara1PortIntegrationTest.bits(a,b);}
    static double[] values(Reece1Model m){var s=new ArrayList<Double>(m.getNamedStates().values());Collections.addAll(s,m.getIpcmd(),m.getIqcmd(),m.getPreparedPowerReference());return s.stream().mapToDouble(Double::doubleValue).toArray();}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        var n=electrical(a);var f=electrical(b);var x=values(n);var y=values(f);for(int i=0;i<x.length;i++)bits(x[i],y[i]);assertEquals(n.isBlocked(),f.isBlocked());assertEquals(n.isVoltageDip(),f.isVoltageDip());
        if(n.getPlantController()!=null)JavaFirstRepca1PortIntegrationTest.same(n.getPlantController(),f.getPlantController());
        if(host(a) instanceof Regca1Model ah){var an=ah.getNamedStates();var bn=((Regca1Model)host(b)).getNamedStates();assertEquals(an.keySet(),bn.keySet());for(String key:an.keySet())bits(an.get(key),bn.get(key));}
        else{var ah=(Regcb1Model)host(a);var bh=(Regcb1Model)host(b);x=ah.getStateSnapshot();y=bh.getStateSnapshot();for(int i=0;i<x.length;i++)bits(x[i],y[i]);bits(ah.getP(),bh.getP());bits(ah.getQ(),bh.getQ());}
        for(String id:new String[]{"Bus1","Bus2","Bus3"}){var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();bits(av.getReal(),bv.getReal());bits(av.getImaginary(),bv.getImaginary());}
    }
    static String records(int role)throws Exception{
        String source=Files.readString(BASE.resolve("regca_reece_bus1062.dyr"));
        if(role==0)return source;
        String replacement=role==1?"1 'REGCB1' 1 0 1 .02 .01 10 -10 10 .01 1.2 /":"1 'REGCC' '1' 0 0 9999 -9999 .01 100 1.2 .01 .5 5 20 100 100 -100 .09 /";
        return replacement+"\n"+source.substring(source.indexOf('\n')+1);
    }
    @Test void selectedCurrentAndVoltageHostsRetainReferenceEventsFaultTripRestartAndPlantTrajectories()throws Exception{
        for(int role=0;role<2;role++)for(String event:new String[]{"reference","fault","trip"})for(double h:new double[]{.0005,.00025}){
            String source=records(role);boolean plant=event.equals("reference");
            if(plant)source=Files.readString(BASE.resolve("regca_reeca_repca_bus1062.dyr")).lines().filter(line->line.contains("'REPCA1'")).findFirst().orElseThrow()+"\n"+source;
            var a=load(false,source);var b=load(true,source);assertEquals(Reece1Model.class,electrical(a).getClass());var f=assertInstanceOf(FamilyReece1.class,electrical(b));assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REECE"));
            if(plant)assertInstanceOf(FamilyRepca1.class,f.getPlantController());
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                var net=c.getDStabilityNet();var algo=c.getDynSimuAlgorithm();algo.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(algo.getAclfAlgorithm().loadflow());
                algo.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);algo.setSimuStepSec(h);algo.setTotalSimuTimeSec(.4);algo.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
                if(event.equals("fault"))net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent(role==1?"Bus1":"Bus2",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,role==1?.01:.001),null,.1,.05),"ReeceFault");
                if(event.equals("trip"))net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",net,.2),"ReeceTrip");
                assertTrue(algo.initialization());
            }
            same(a,b);double[] frozen=null;
            for(int tick=0;tick<(int)Math.round(.4/h);tick++){
                if(tick==(int)Math.round(.05/h))for(var c:new com.interpss.simu.SimuContext[]{a,b}){electrical(c).setReferenceSteps(.04,.02);electrical(c).setAuxiliaryPower(.03);}
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(event.equals("trip")&&tick*h>.21){if(frozen==null)frozen=values(f);else assertArrayEquals(frozen,values(f),0);}
            }
            if(event.equals("trip")){electrical(a).initialize(.3,.1,1);f.initialize(.3,.1,1);same(a,b);}
        }
    }
    @Test void actualThreeHostImportsAndDuplicateInactiveMissingAdmissionAllocateNoExtraRows()throws Exception{
        for(int role=0;role<3;role++){
            var c=load(true,records(role));var f=assertInstanceOf(FamilyReece1.class,electrical(c));assertEquals(role==0?Regca1Model.class:role==1?Regcb1Model.class:RegccModel.class,host(c).getClass());
            int count=f.getFamily().size();String previous=System.getProperty(DynModelSelector.PROPERTY);
            try{System.setProperty(DynModelSelector.PROPERTY,"REECE");var builder=new DStabNetworkBuilder(c.getDStabilityNet());
                assertNull(builder.addReece("Bus1","1",f.getData()));assertNull(builder.addReece("Bus999","1",f.getData()));
                ((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).setStatus(false);assertNull(builder.addReece("Bus1","1",f.getData()));
                assertThrows(NullPointerException.class,()->builder.addReece("Bus999","1",null));assertEquals(count,f.getFamily().size());
            }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
        }
    }
}
