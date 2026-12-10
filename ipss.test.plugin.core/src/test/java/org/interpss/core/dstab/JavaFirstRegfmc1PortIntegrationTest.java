package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.RepcaNativeReference;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Paired supported physical trajectories; unsupported staggered use remains rejected. */
class JavaFirstRegfmc1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final Path BASE=Path.of("testData/adpter/psse/v33/renewable");
    static Regfmc1Model converter(com.interpss.simu.SimuContext c){return (Regfmc1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    com.interpss.simu.SimuContext load(boolean selected,boolean plant)throws Exception{
        String records=Files.readString(BASE.resolve("regfmc1u_native.dyr"));
        if(plant)records="\n"+org.interpss.core.dstab.reference.Repcgfmc1ImportNativeReference.profiles().getFirst().input()+"\n";
        Path file=Files.createTempFile(temporary,"regfmb-",".dyr");Files.writeString(file,records);String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{
            System.setProperty(DynModelSelector.PROPERTY,selected?"REGFMC1U":"");
            var c=new PSSEMultiFileLoader().loadDStab(BASE.resolve("regfma1_native.raw").toString(),file.toString());
            c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);return c;
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static void bits(double a,double b){JavaFirstWtara1PortIntegrationTest.bits(a,b);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        var n=converter(a);var f=converter(b);assertEquals(n.getNamedStates().keySet(),f.getNamedStates().keySet());
        for(String key:n.getNamedStates().keySet())bits(n.getNamedStates().get(key),f.getNamedStates().get(key));
        bits(n.getActivePower(),f.getActivePower());bits(n.getReactivePower(),f.getReactivePower());
        Complex ni=(Complex)n.getOutputObject(),fi=(Complex)f.getOutputObject();bits(ni.getReal(),fi.getReal());bits(ni.getImaginary(),fi.getImaginary());bits(n.getKernel().speedDeviation(),f.getKernel().speedDeviation());
        if(n.getPlantController()!=null){assertEquals(n.getPlantController().commands(),f.getPlantController().commands());assertArrayEquals(n.getPlantController().getKernel().states(),f.getPlantController().getKernel().states());bits(n.getPlantController().getKernel().time(),f.getPlantController().getKernel().time());}
        for(String id:new String[]{"Bus1","Bus2","Bus3"}){var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();bits(av.getReal(),bv.getReal());bits(av.getImaginary(),bv.getImaginary());}
    }
    @Test void bothStepSizesFaultTripAndPlantRetainPhysicalAndTypedViews()throws Exception{
        for(boolean plant:new boolean[]{false,true})for(double h:new double[]{.0005,.00025})for(boolean trip:new boolean[]{false,true}){
            var a=load(false,plant);var b=load(true,plant);assertEquals(Regfmc1Model.class,converter(a).getClass());var f=assertInstanceOf(FamilyRegfmc1.class,converter(b));
            assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REGFMC1U"));assertEquals(0,f.getFamily().size());if(plant)assertInstanceOf(Repcgfmc1Model.class,f.getPlantController());
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,1),null,.05,.05),"RegfmbFault");
                if(trip)net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",net,.2),"RegfmbTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,h,0,false);
            }
            assertInstanceOf(FamilyRegfmc1Kernel.class,f.getKernel());assertEquals(1,f.getFamily().size());same(a,b);java.util.Map<String,Double> frozen=null;int steps=(int)Math.round(.4/h);
            for(int tick=0;tick<steps;tick++){
                if(tick==60){converter(a).setReferenceOffsets(.01,.005,.001,.0001,.002,.001);converter(b).setReferenceOffsets(.01,.005,.001,.0001,.002,.001);}
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(trip&&tick*h>=.225&&frozen==null)frozen=f.getNamedStates();if(frozen!=null)assertEquals(frozen,f.getNamedStates());
            }
        }
    }
    @Test void hostAndTransformerGuardsRetainDeferredRowAdmission()throws Exception{
        var c=load(true,false);var f=assertInstanceOf(FamilyRegfmc1.class,converter(c));assertEquals(0,f.getFamily().size());String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{
            System.setProperty(DynModelSelector.PROPERTY,"REGFMC1U");var builder=new DStabNetworkBuilder(c.getDStabilityNet());
            assertNull(builder.addRegfmc1("Bus999","1",null));assertNull(builder.addRegfmc1("Bus1","1",f.getData()));assertSame(f,converter(c));assertEquals(0,f.getFamily().size());
            var gen=f.getParentGen();gen.setDynamicGenDevice(null);gen.setXfrZ(new Complex(0,.01));
            assertThrows(IllegalArgumentException.class,()->builder.addRegfmc1("Bus1","1",f.getData()));assertNull(gen.getDynamicGenDevice());assertEquals(0,f.getFamily().size());
            gen.setXfrZ(Complex.ZERO);assertThrows(IllegalArgumentException.class,()->builder.addRegfmc1("Bus1","1",null));assertNull(gen.getDynamicGenDevice());assertEquals(0,f.getFamily().size());
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    @Test void bothOwnersKeepTheExistingStaggeredRejection()throws Exception{
        for(boolean selected:new boolean[]{false,true}){
            var c=load(selected,false);var algorithm=c.getDynSimuAlgorithm();algorithm.setSimuStepSec(.0005);
            var solver=new org.interpss.dstab.algo.PsseStaggeredEulerSolver(algorithm);
            var failure=assertThrows(IllegalArgumentException.class,solver::initialization);assertTrue(failure.getMessage().contains("Unsupported staggered-Euler generator"));
        }
    }
}
