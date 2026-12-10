package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.Regfma1NativeReferenceCheckpoints;
import org.interpss.core.dstab.reference.RepcaNativeReference;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Exact selected physical owner parity, with the original ordinary-only plant coupling. */
class JavaFirstRegfma1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static Regfma1Model converter(com.interpss.simu.SimuContext c){return (Regfma1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    com.interpss.simu.SimuContext load(boolean selected,boolean plant)throws Exception{
        var reference=Regfma1NativeReferenceCheckpoints.get("flat11");
        String records="1 'REGFMA1' 1 1 1 "+String.join(" ",reference.constants().stream().map(Object::toString).toList())+" /\n3 'GENCLS' 1 9999999 0 /\n";
        if(plant)records+=RepcaNativeReference.profiles().getFirst().input().lines().filter(line->line.contains("'REPCA1'")).findFirst().orElseThrow()+"\n";
        Path file=Files.createTempFile(temporary,"regfma-",".dyr");Files.writeString(file,records);String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{
            System.setProperty(DynModelSelector.PROPERTY,selected?"REGFMA1,REPCA1":"");
            var c=new PSSEMultiFileLoader().loadDStab("testData/adpter/psse/v33/renewable/regfma1_native.raw",file.toString());
            c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);return c;
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static void bits(double a,double b){JavaFirstWtara1PortIntegrationTest.bits(a,b);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        var n=converter(a);var f=converter(b);assertEquals(n.getNamedStates().keySet(),f.getNamedStates().keySet());
        for(String key:n.getNamedStates().keySet())bits(n.getNamedStates().get(key),f.getNamedStates().get(key));
        assertEquals(n.getPsseStateSnapshot(),f.getPsseStateSnapshot());assertEquals(n.getPsseVariableSnapshot(),f.getPsseVariableSnapshot());
        Complex ni=(Complex)n.getOutputObject(),fi=(Complex)f.getOutputObject();bits(ni.getReal(),fi.getReal());bits(ni.getImaginary(),fi.getImaginary());assertEquals(n.isCurrentLimited(),f.isCurrentLimited());
        if(n.getPlantController()!=null)JavaFirstRepca1PortIntegrationTest.same(n.getPlantController(),f.getPlantController());
        for(String id:new String[]{"Bus1","Bus2","Bus3"}){var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();bits(av.getReal(),bv.getReal());bits(av.getImaginary(),bv.getImaginary());}
    }
    @Test void bothRuntimeFaultTripAndOrdinaryPlantTrajectoriesRetainAllViews()throws Exception{
        for(boolean plant:new boolean[]{false,true})for(int runtime=0;runtime<(plant?1:2);runtime++)for(boolean trip:new boolean[]{false,true}){
            var a=load(false,plant);var b=load(true,plant);assertEquals(Regfma1Model.class,converter(a).getClass());var f=assertInstanceOf(FamilyRegfma1.class,converter(b));
            assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REGFMA1"));if(plant)assertInstanceOf(FamilyRepca1.class,f.getPlantController());
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,1),null,.05,.05),"RegfmaFault");
                if(trip)net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",net,.2),"RegfmaTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,false);
            }
            same(a,b);java.util.Map<String,Double> frozen=null;
            for(int tick=0;tick<800;tick++){
                if(tick==60&&!plant){converter(a).setReferenceOffsets(.01,.005);converter(b).setReferenceOffsets(.01,.005);}
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(trip&&tick==450)frozen=f.getIntegrationStates();if(trip&&tick>450)assertEquals(frozen,f.getIntegrationStates());
            }
        }
    }
    @Test void originalReplacementAndMissingTargetAdmissionRemain()throws Exception{
        var c=load(true,false);var f=assertInstanceOf(FamilyRegfma1.class,converter(c));int count=f.getFamily().size();String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{
            System.setProperty(DynModelSelector.PROPERTY,"REGFMA1");var builder=new DStabNetworkBuilder(c.getDStabilityNet());
            assertNull(builder.addRegfma1("Bus999","1",null));assertThrows(IllegalArgumentException.class,()->builder.addRegfma1("Bus1","1",null));assertEquals(count,f.getFamily().size());assertSame(f,converter(c));
            var replacement=assertInstanceOf(FamilyRegfma1.class,builder.addRegfma1("Bus1","1",f.getData()));assertSame(replacement,converter(c));assertEquals(count+1,f.getFamily().size());
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
}
