package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.renewable.*;
import org.interpss.core.dstab.reference.RepccShuntNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;

/** Exact paired physical admittance/status/accepted-clock trajectories through selected REPCC. */
class JavaFirstRepccPortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static Regca1Model converter(com.interpss.simu.SimuContext c){return (Regca1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static RepccModel plant(com.interpss.simu.SimuContext c){return converter(c).getActiveElectricalController().getRepccController();}
    com.interpss.simu.SimuContext load(boolean selected,RepccShuntNativeReference.Profile profile,boolean bare)throws Exception{
        var lines=profile.status().lines().toList();var headers=lines.getFirst().split(",");var row=lines.get(1).split(",");var initial=new HashMap<String,Double>();for(int i=0;i<headers.length;i++)initial.put(headers[i],Double.parseDouble(row[i]));
        StringBuilder fixed=new StringBuilder();for(var key:profile.parameters().shunts())fixed.append(key.bus()).append(",'"+key.id()+"',").append(initial.get(key.id()+"_STATUS").intValue()).append(',').append(initial.get(key.id()+"_G_NOM")).append(',').append(initial.get(key.id()+"_B_NOM")).append('\n');
        String raw=Files.readString(Path.of("testData/adpter/psse/v33/renewable/regfma1_native.raw"));var rawFile=Files.createTempFile(temporary,"repcc-",".raw");Files.writeString(rawFile,raw.replace("0 / END OF FIXED SHUNT DATA",fixed+"0 / END OF FIXED SHUNT DATA"));
        String input=profile.input();if(bare)input=input.lines().filter(line->!line.contains("'REPCC'")).reduce("",(a,b)->a+b+"\n");var dyr=Files.createTempFile(temporary,"repcc-",".dyr");Files.writeString(dyr,input);String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,selected?"REPCC":"");var c=new PSSEMultiFileLoader().loadDStab(rawFile.toString(),dyr.toString());c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);return c;}
        finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static void bits(double a,double b){JavaFirstWtara1PortIntegrationTest.bits(a,b);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        var n=plant(a);var f=plant(b);assertEquals(n.getNamedStates(),f.getNamedStates());assertEquals(n.measurement(),f.measurement());assertArrayEquals(n.getKernel().states(),f.getKernel().states());assertEquals(n.getKernel().output(n.measurement()),f.getKernel().output(f.measurement()));assertEquals(n.getKernel().references(),f.getKernel().references());bits(n.getKernel().time(),f.getKernel().time());bits(n.activeIncrement(),f.activeIncrement());bits(n.reactiveIncrement(),f.reactiveIncrement());
        assertEquals(n.getBoundary().shuntController().slots(),f.getBoundary().shuntController().slots());bits(n.getBoundary().shuntController().time(),f.getBoundary().shuntController().time());
        assertEquals(converter(a).getNamedStates(),converter(b).getNamedStates());assertEquals(converter(a).getOutputObject(),converter(b).getOutputObject());
        for(String id:new String[]{"Bus1","Bus2","Bus3"}){var x=a.getDStabilityNet().getBus(id);var y=b.getDStabilityNet().getBus(id);assertEquals(x.getVoltage(),y.getVoltage());assertEquals(x.getShuntY(),y.getShuntY());for(var shunt:x.getCompensatorList())assertEquals(shunt.isActive(),y.getCompensator(shunt.getId()).isActive());int index=x.getSortNumber();assertEquals(a.getDStabilityNet().getYMatrix().getA(index,index),b.getDStabilityNet().getYMatrix().getA(y.getSortNumber(),y.getSortNumber()));}
    }
    @Test void bothStepsSignedFastBandsFaultReferencesTripsAndPersistentShuntsRetainExactNetworks()throws Exception{
        int profiles=0,endpoints=0;
        for(var profile:RepccShuntNativeReference.profiles()){
            if(!profile.name().contains("-fast-")||profile.lockoutDiscrepancy())continue;profiles++;
            for(boolean trip:new boolean[]{false,true}){
                var a=load(false,profile,false);var b=load(true,profile,false);assertEquals(RepccModel.class,plant(a).getClass());var f=assertInstanceOf(FamilyRepcc.class,plant(b));assertEquals(0,f.getFamily().size());assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REPCC"));
                for(var c:new com.interpss.simu.SimuContext[]{a,b}){var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,1),null,.05,.05),"repcc-fault");if(trip)net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",net,.2),"repcc-trip");JavaFirstWtara1PortIntegrationTest.initialize(c,profile.step(),0,false);}
                assertInstanceOf(FamilyRepccKernel.class,f.getKernel());assertEquals(1,f.getFamily().size());same(a,b);endpoints++;Map<String,Double> frozen=null;
                for(int tick=0;tick<(int)Math.round(.3/profile.step());tick++){
                    if(tick==60)for(var c:new com.interpss.simu.SimuContext[]{a,b}){var k=plant(c).getKernel();var ref=k.references();k.setReferences(new RepccKernel.References(ref.voltage()+.002,ref.reactive()+.005,.001,ref.active()+.01,ref.powerFactor(),0,.01));}
                    assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);endpoints++;
                    if(trip&&tick*profile.step()>=.225&&frozen==null)frozen=f.getNamedStates();if(frozen!=null)assertEquals(frozen,f.getNamedStates());
                }
                a.getDStabilityNet().formYMatrix4DStab();b.getDStabilityNet().formYMatrix4DStab();same(a,b);
            }
        }assertEquals(4,profiles);assertEquals(7208,endpoints);
    }
    @Test void duplicateTrialAndRejectedReceivingRetainPhysicalBoundaryAndOldHandles()throws Exception{
        var profile=RepccShuntNativeReference.profiles().stream().filter(p->p.name().contains("-fast-")).findFirst().orElseThrow();var a=load(false,profile,false);var b=load(true,profile,false);for(var c:new com.interpss.simu.SimuContext[]{a,b})JavaFirstWtara1PortIntegrationTest.initialize(c,profile.step(),0,false);
        var np=plant(a);var fp=(FamilyRepcc)plant(b);int index=b.getDStabilityNet().getBus("Bus2").getSortNumber();var y=b.getDStabilityNet().getYMatrix().getA(index,index);var slots=fp.getBoundary().shuntController().slots();
        for(var p:new RepccModel[]{np,fp}){p.step(profile.step(),0);assertThrows(IllegalStateException.class,p::acceptedEndpoint);assertThrows(IllegalStateException.class,()->p.step(profile.step(),0));}
        assertEquals(y,b.getDStabilityNet().getYMatrix().getA(index,index));assertEquals(slots,fp.getBoundary().shuntController().slots());for(var p:new RepccModel[]{np,fp})p.step(profile.step(),1);assertEquals(np.acceptedEndpoint(),fp.acceptedEndpoint());same(a,b);
        var oldN=np.getKernel();var oldF=fp.getKernel();var boundary=fp.getBoundary();for(var p:new RepccModel[]{np,fp})assertThrows(IllegalArgumentException.class,()->p.initialize(5,2,true));assertSame(oldF,fp.getKernel());assertSame(boundary,fp.getBoundary());assertEquals(2,fp.getFamily().size());same(a,b);
        var input=np.measurement();np.initialize(.4,.2,true);fp.initialize(.4,.2,true);assertEquals(3,fp.getFamily().size());assertNotSame(oldF,fp.getKernel());var current=fp.getNamedStates();oldN.step(profile.step(),input);oldF.step(profile.step(),input);assertArrayEquals(oldN.states(),oldF.states());assertEquals(oldN.output(input),oldF.output(input));assertEquals(current,fp.getNamedStates());
    }
    @Test void exactSelectorAndBuilderAdmissionDeferRowsAndNeverOverwritePlant()throws Exception{
        var profile=RepccShuntNativeReference.profiles().getFirst();var c=load(true,profile,true);var builder=new DStabNetworkBuilder(c.getDStabilityNet());String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"REPCC");assertNull(builder.addRepcc("Bus999","1",profile.parameters()));var f=assertInstanceOf(FamilyRepcc.class,builder.addRepcc("Bus1","1",profile.parameters()));assertEquals(0,f.getFamily().size());assertSame(f,plant(c));assertNull(builder.addRepcc("Bus1","1",profile.parameters()));assertEquals(0,f.getFamily().size());
            var fresh=load(true,profile,true);System.setProperty(DynModelSelector.PROPERTY,"REPCCU");assertEquals(RepccModel.class,new DStabNetworkBuilder(fresh.getDStabilityNet()).addRepcc("Bus1","1",profile.parameters()).getClass());
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
}
