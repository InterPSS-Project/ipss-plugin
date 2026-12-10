package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.RepcaNativeReference;
import org.interpss.core.dstab.reference.WtgibffraNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Actual selected electrical/plant/inertia owners through both event runtimes. */
class JavaFirstReecd1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final Path BASE=Path.of("testData/adpter/psse/v33/renewable");
    com.interpss.simu.SimuContext load(boolean selected,String raw,String records)throws Exception{
        var rf=Files.createTempFile(temporary,"reecd-",".raw");var df=Files.createTempFile(temporary,"reecd-",".dyr");Files.writeString(rf,raw);Files.writeString(df,records);
        String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{
            System.setProperty(DynModelSelector.PROPERTY,selected?"REECD1,REPCA1,WTGIBFFRA":"");
            var c=new PSSEMultiFileLoader().loadDStab(rf.toString());c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(df.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());return c;
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static RenewableConverterHost host(com.interpss.simu.SimuContext c){return (RenewableConverterHost)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static Reecd1Model electrical(com.interpss.simu.SimuContext c){var h=host(c);return (Reecd1Model)(h instanceof Regca1Model a?a.getActiveElectricalController():h instanceof Regcb1Model b?b.getActiveElectricalController():((RegccModel)h).getActiveElectricalController());}
    static double[] values(Reecd1Model m){var s=new ArrayList<Double>(m.getNamedStates().values());Collections.addAll(s,m.getIpcmd(),m.getIqcmd(),m.getTwoStepIpcmd(),m.getTwoStepIqcmd(),m.getAuxiliaryPower(),m.getExternalAuxiliaryPower(),m.getActiveCurrentMaximum(),m.getActiveCurrentMinimum(),m.getReactiveCurrentMaximum(),m.getReactiveCurrentMinimum(),m.getReactiveCurrentInjection(),m.getUnblockTimer(),m.getActiveLimitHoldTimer(),m.getReactiveHoldTimer());return s.stream().mapToDouble(Double::doubleValue).toArray();}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        var n=electrical(a);var f=electrical(b);var x=values(n);var y=values(f);for(int i=0;i<x.length;i++)JavaFirstWtara1PortIntegrationTest.bits(x[i],y[i]);
        assertEquals(n.isBlocked(),f.isBlocked());assertEquals(n.isVoltageDip(),f.isVoltageDip());
        if(n.getPlantController()!=null)JavaFirstRepca1PortIntegrationTest.same(n.getPlantController(),f.getPlantController());
        if(n.getInertialResponseController()!=null){assertArrayEquals(n.getInertialResponseController().getNativeStates(),f.getInertialResponseController().getNativeStates(),0);assertArrayEquals(n.getInertialResponseController().getVariableSnapshot(),f.getInertialResponseController().getVariableSnapshot(),0);}
        if(n.getWeakGridController()!=null){assertArrayEquals(n.getWeakGridController().getNativeStates(),f.getWeakGridController().getNativeStates(),0);assertArrayEquals(n.getWeakGridController().getNativeVars(),f.getWeakGridController().getNativeVars(),0);}
        var an=((Regca1Model)host(a)).getNamedStates();var bn=((Regca1Model)host(b)).getNamedStates();for(String key:an.keySet())JavaFirstWtara1PortIntegrationTest.bits(an.get(key),bn.get(key));
        for(String id:new String[]{"Bus1","Bus2","Bus3"}){var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();JavaFirstWtara1PortIntegrationTest.bits(av.getReal(),bv.getReal());JavaFirstWtara1PortIntegrationTest.bits(av.getImaginary(),bv.getImaginary());}
    }
    static String record()throws Exception{return Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr")).lines().filter(line->line.contains("'REECD'")).findFirst().orElseThrow();}
    @Test void selectedElectricalPlantAndInertiaRetainBothRuntimePauxFaultAndTripTrajectories()throws Exception{
        for(boolean inertia:new boolean[]{false,true})for(boolean trip:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++){
            var p=RepcaNativeReference.profiles().stream().filter(x->x.data().refFlag()==0&&x.step()==.0005).findFirst().orElseThrow();
            String records=p.input().lines().map(line->line.contains("'REECA1'")?uncheckedRecord():line).filter(line->!inertia||!line.contains("'REPCA1'")).reduce("",(a,b)->a+b+"\n");
            if(inertia){var constants=WtgibffraNativeReference.profiles().getFirst().constants();records+="1 'WTGWGOA' 1 .99 .08 .4 .16 .2 .1 .005 .02 /\n1 'WTGIBFFRA' 1 3 "+String.join(" ",Arrays.stream(constants).mapToObj(Double::toString).toList())+" /\n";}
            var a=load(false,p.network(),records);var b=load(true,p.network(),records);assertEquals(Reecd1Model.class,electrical(a).getClass());
            var f=assertInstanceOf(FamilyReecd1.class,electrical(b));assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REECD1"));
            if(inertia)assertInstanceOf(FamilyWtgibffra.class,f.getInertialResponseController());else assertInstanceOf(FamilyRepca1.class,f.getPlantController());
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                if(trip)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",c.getDStabilityNet(),.15),"ElectricalTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,true);
            }
            same(a,b);double[] frozen=null;boolean inertialActive=false;
            for(int tick=0;tick<800;tick++){
                if(tick==100)for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                    electrical(c).setAuxiliaryPower(.04);
                    if(inertia)((com.interpss.dstab.mach.Machine)((DStabGen)c.getDStabilityNet().getBus("Bus3").getContributeGen("1")).getDynamicGenDevice()).setSpeed(.98);
                }
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(inertia&&f.getInertialResponseController().getAuxiliaryPower()!=0)inertialActive=true;
                if(trip&&tick==320)frozen=values(f);if(trip&&tick>320)assertArrayEquals(frozen,values(f),0);
            }
            if(inertia&&!trip)assertTrue(inertialActive,"Physical remote-speed change must exercise inertial Paux");
        }
    }
    static String uncheckedRecord(){try{return record();}catch(Exception e){throw new IllegalStateException(e);}}
    @Test void allThreeHostRolesAndMissingDuplicateTargetsKeepOriginalAdmission()throws Exception{
        var p=RepcaNativeReference.profiles().getFirst();String source=Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr"));
        for(int role=0;role<3;role++){
            final int hostRole=role;
            String records=source.lines().map(line->!line.contains("'REGCA1'")||hostRole==0?line:hostRole==1?"1 'REGCB1' 1 0 1 .02 .02 70 -70 .4 .012 1.25 /":"1 'REGCC' '1' 0 0 9999 -9999 .01 100 1.2 .01 .5 5 20 100 100 -100 .09 /").reduce("",(a,b)->a+b+"\n");
            var a=load(false,p.network(),records);var b=load(true,p.network(),records);assertEquals(Reecd1Model.class,electrical(a).getClass());var f=assertInstanceOf(FamilyReecd1.class,electrical(b));
            assertEquals(role==0?Regca1Model.class:role==1?Regcb1Model.class:RegccModel.class,host(b).getClass());
            electrical(a).initialize(.24,.047,1);f.initialize(.24,.047,1);
            for(int tick=0;tick<80;tick++){electrical(a).stepTwoStep(.0005,.25,.04,.99,1);f.stepTwoStep(.0005,.25,.04,.99,1);assertArrayEquals(values(electrical(a)),values(f),0);}
            String prior=System.getProperty(DynModelSelector.PROPERTY);try{
                System.setProperty(DynModelSelector.PROPERTY,"REECD1");var builder=new DStabNetworkBuilder(b.getDStabilityNet());int count=f.getFamily().size();
                assertNull(builder.addReecd1("Bus999","1",f.getData()));assertEquals(count,f.getFamily().size());
                if(role==2){assertNull(builder.addReecd1("Bus1","1",null));assertEquals(count,f.getFamily().size());}
                else{var replacement=assertInstanceOf(FamilyReecd1.class,builder.addReecd1("Bus1","1",f.getData()));assertEquals(count+1,f.getFamily().size());assertSame(replacement,electrical(b));}
            }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
        }
    }
}
