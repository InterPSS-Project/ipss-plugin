package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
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

/** Paired physical source/bank owners through both retained solvers and electrical compositions. */
class JavaFirstRegcb1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final Path BASE=Path.of("testData/adpter/psse/v33/renewable");
    com.interpss.simu.SimuContext load(boolean selected,String raw,String records)throws Exception{
        var rf=Files.createTempFile(temporary,"regcb-",".raw");var df=Files.createTempFile(temporary,"regcb-",".dyr");Files.writeString(rf,raw);Files.writeString(df,records);String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{
            System.setProperty(DynModelSelector.PROPERTY,selected?"REGCB1,REECD1,REPCA1,WTGIBFFRA":"");
            var c=new PSSEMultiFileLoader().loadDStab(rf.toString());c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(df.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());return c;
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static Regcb1Model converter(com.interpss.simu.SimuContext c){return (Regcb1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static void bits(double a,double b){JavaFirstWtara1PortIntegrationTest.bits(a,b);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        var n=converter(a);var f=converter(b);var x=n.getStateSnapshot();var y=f.getStateSnapshot();for(int i=0;i<5;i++)bits(x[i],y[i]);bits(n.getP(),f.getP());bits(n.getQ(),f.getQ());bits(n.getEffectiveTg(),f.getEffectiveTg());
        var an=n.getNamedStates();var bn=f.getNamedStates();assertEquals(an.keySet(),bn.keySet());for(String key:an.keySet())bits(an.get(key),bn.get(key));
        Complex ni=(Complex)n.getOutputObject(),fi=(Complex)f.getOutputObject();bits(ni.getReal(),fi.getReal());bits(ni.getImaginary(),fi.getImaginary());
        if(n.getActiveElectricalController()!=null){var ec=(Reecd1Model)n.getActiveElectricalController();var fc=(Reecd1Model)f.getActiveElectricalController();
            var ns=ec.getNamedStates();var fs=fc.getNamedStates();for(String key:ns.keySet())bits(ns.get(key),fs.get(key));bits(ec.getIpcmd(),fc.getIpcmd());bits(ec.getIqcmd(),fc.getIqcmd());bits(ec.getTwoStepIpcmd(),fc.getTwoStepIpcmd());bits(ec.getTwoStepIqcmd(),fc.getTwoStepIqcmd());bits(ec.getAuxiliaryPower(),fc.getAuxiliaryPower());assertEquals(ec.isBlocked(),fc.isBlocked());
            if(ec.getPlantController()!=null)JavaFirstRepca1PortIntegrationTest.same(ec.getPlantController(),fc.getPlantController());
            if(ec.getInertialResponseController()!=null){assertArrayEquals(ec.getInertialResponseController().getNativeStates(),fc.getInertialResponseController().getNativeStates(),0);assertArrayEquals(ec.getInertialResponseController().getVariableSnapshot(),fc.getInertialResponseController().getVariableSnapshot(),0);}
            if(ec.getWeakGridController()!=null){assertArrayEquals(ec.getWeakGridController().getNativeStates(),fc.getWeakGridController().getNativeStates(),0);assertArrayEquals(ec.getWeakGridController().getNativeVars(),fc.getWeakGridController().getNativeVars(),0);}
        }
        for(String id:new String[]{"Bus1","Bus2","Bus3"}){var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();bits(av.getReal(),bv.getReal());bits(av.getImaginary(),bv.getImaginary());}
    }
    @Test void selectedSourceBanksRetainBothRuntimeFaultTripPlantWeakGridAndInertiaTrajectories()throws Exception{
        for(int owners=0;owners<3;owners++)for(boolean trip:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++){
            var p=RepcaNativeReference.profiles().stream().filter(x->x.data().refFlag()==0&&x.step()==.0005).findFirst().orElseThrow();
            String electrical=Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr")).lines().filter(line->line.contains("'REECD'")).findFirst().orElseThrow();final int mode=owners;
            String records=p.input().lines().map(line->line.contains("'REGCA1'")?"1 'REGCB1' 1 0 1 .02 .01 10 -10 10 .01 1.2 /":line.contains("'REECA1'")?electrical:line)
                    .filter(line->mode==1||!line.contains("'REPCA1'")).filter(line->mode!=0||!line.contains("'REECD'")).reduce("",(a,b)->a+b+"\n");
            if(owners==2){var constants=WtgibffraNativeReference.profiles().getFirst().constants();records+="1 'WTGWGOA' 1 .99 .08 .4 .16 .2 .1 .005 .02 /\n1 'WTGIBFFRA' 1 3 "+String.join(" ",Arrays.stream(constants).mapToObj(Double::toString).toList())+" /\n";}
            var a=load(false,p.network(),records);var b=load(true,p.network(),records);assertEquals(Regcb1Model.class,converter(a).getClass());var f=assertInstanceOf(FamilyRegcb1.class,converter(b));assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REGCB1"));
            if(owners==0)assertNull(f.getActiveElectricalController());else{var ec=assertInstanceOf(FamilyReecd1.class,f.getActiveElectricalController());if(owners==1)assertInstanceOf(FamilyRepca1.class,ec.getPlantController());else assertInstanceOf(FamilyWtgibffra.class,ec.getInertialResponseController());}
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.01),null,.1,.05),"RegcbFault");
                if(trip)net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",net,.2),"RegcbTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,false);
            }
            same(a,b);double[] frozen=null;boolean inertialActive=false;
            for(int tick=0;tick<800;tick++){
                if(tick==100&&owners!=0)for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                    ((Reecd1Model)converter(c).getActiveElectricalController()).setAuxiliaryPower(.04);
                    if(owners==2)((com.interpss.dstab.mach.Machine)((DStabGen)c.getDStabilityNet().getBus("Bus3").getContributeGen("1")).getDynamicGenDevice()).setSpeed(.98);
                }
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(owners==2&&f.getActiveElectricalController().getInertialResponseController().getAuxiliaryPower()!=0)inertialActive=true;
                if(trip&&tick==450)frozen=f.getStateSnapshot();if(trip&&tick>450)assertArrayEquals(frozen,f.getStateSnapshot(),0);
            }
            if(owners==2&&!trip)assertTrue(inertialActive,"Remote speed event must exercise inertial Paux");
        }
    }
    @Test void sourceFactoryMissingDataAndOriginalReplacementPolicyPreserveRowAdmission()throws Exception{
        var p=RepcaNativeReference.profiles().getFirst();String records=Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr")).lines().map(line->line.contains("'REGCA1'")?"1 'REGCB1' 1 0 1 .02 .01 10 -10 10 .01 1.2 /":line).reduce("",(a,b)->a+b+"\n");
        var c=load(true,p.network(),records);var f=assertInstanceOf(FamilyRegcb1.class,converter(c));int count=f.getFamily().size();String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"REGCB1");var builder=new DStabNetworkBuilder(c.getDStabilityNet());assertNull(builder.addRegcb1("Bus999","1",null));assertThrows(IllegalArgumentException.class,()->builder.addRegcb1("Bus1","1",null));assertEquals(count,f.getFamily().size());assertSame(f,converter(c));
            var replacement=assertInstanceOf(FamilyRegcb1.class,builder.addRegcb1("Bus1","1",f.getData()));assertSame(replacement,converter(c));assertEquals(count+1,f.getFamily().size());assertFalse(f.isStaggeredAttachmentIntact());
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
}
