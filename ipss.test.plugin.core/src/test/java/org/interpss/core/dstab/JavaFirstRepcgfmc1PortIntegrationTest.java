package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.renewable.*;
import org.interpss.core.dstab.reference.Repcgfmc1NativeContractReference;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.builder.DStabNetworkBuilder;

/** Paired dedicated-plant physical flows, mixed converter selections and independent handle lifecycle. */
class JavaFirstRepcgfmc1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static Regfmc1Model converter(com.interpss.simu.SimuContext c){return (Regfmc1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    com.interpss.simu.SimuContext load(boolean selected,boolean converterSelected,String profile,boolean bare)throws Exception{
        String input=Repcgfmc1NativeContractReference.profiles().stream().filter(p->p.name().equals(profile)).findFirst().orElseThrow().input();
        if(bare)input=input.lines().filter(line->!line.contains("'REPCGFMC1U'")).reduce("",(a,b)->a+b+"\n");
        Path file=Files.createTempFile(temporary,"repcgfmc-",".dyr");Files.writeString(file,input);String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,(converterSelected?"REGFMC1U,":"")+(selected?"REPCGFMC1U":""));
            var c=new PSSEMultiFileLoader().loadDStab("testData/adpter/psse/v33/renewable/regfma1_native.raw",file.toString());c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);return c;
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        JavaFirstRegfmc1PortIntegrationTest.same(a,b);var n=converter(a);var f=converter(b);var np=n.getPlantController();var fp=f.getPlantController();
        assertEquals(np.measurement(),fp.measurement());assertEquals(np.getNamedStates(),fp.getNamedStates());assertEquals(np.getKernel().references(),fp.getKernel().references());assertEquals(np.getKernel().output(np.measurement()),fp.getKernel().output(fp.measurement()));assertEquals(np.commands(),fp.commands());assertEquals(n.physicalPowerSystem(),f.physicalPowerSystem());
        assertEquals(np.isBranchFallback(),fp.isBranchFallback());assertEquals(np.getRemoteBusId(),fp.getRemoteBusId());assertEquals(np.getFrequencyBusId(),fp.getFrequencyBusId());
    }
    @Test void bothStepsMixedConvertersBasesFallbackFaultReferenceAndTripRetainExactNetworks()throws Exception{
        int endpoints=0;
        for(String profile:new String[]{"branch-flat","base-flat","fallback-flat"})for(boolean converterSelected:new boolean[]{false,true})for(double h:new double[]{.0005,.00025})for(boolean trip:new boolean[]{false,true}){
            var a=load(false,converterSelected,profile,false);var b=load(true,converterSelected,profile,false);var plant=assertInstanceOf(FamilyRepcgfmc1.class,converter(b).getPlantController());assertEquals(Repcgfmc1Model.class,converter(a).getPlantController().getClass());assertEquals(0,plant.getFamily().size());
            assertSame(plant.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REPCGFMC1U"));assertEquals(converterSelected,converter(b) instanceof FamilyRegfmc1);
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,1),null,.05,.05),"plant-fault");if(trip)net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",net,.2),"plant-trip");JavaFirstWtara1PortIntegrationTest.initialize(c,h,0,false);}
            assertInstanceOf(FamilyRepcgfmc1Kernel.class,plant.getKernel());assertEquals(1,plant.getFamily().size());same(a,b);endpoints++;java.util.Map<String,Double> frozen=null;
            for(int tick=0;tick<(int)Math.round(.3/h);tick++){
                if(tick==60)for(var c:new com.interpss.simu.SimuContext[]{a,b}){var owner=converter(c);owner.setReferenceOffsets(.01,.005,.001,.0001,.002,.001);var k=owner.getPlantController().getKernel();var ref=k.references();k.setReferences(new Repcgfmc1Kernel.References(.999,ref.activeBranch(),ref.reactiveBranch(),ref.voltage(),.01,.005));k.setFastFrequencyThresholds(.9999,1.0001);}
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);endpoints++;
                if(trip&&tick*h>=.225&&frozen==null)frozen=plant.getNamedStates();if(frozen!=null)assertEquals(frozen,plant.getNamedStates());
            }
        }assertEquals(21624,endpoints);
    }
    @Test void builderAdmissionAndExactSelectorKeepRowsAndAttachmentDeferred()throws Exception{
        var c=load(true,false,"branch-flat",true);var owner=converter(c);var builder=new DStabNetworkBuilder(c.getDStabilityNet());var d=Repcgfmc1NativeContractReference.profiles().getFirst().parameters();String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"REPCGFMC1U");assertNull(builder.addRepcgfmc1("Bus999","1",d));owner.getParentGen().setStatus(false);assertNull(builder.addRepcgfmc1("Bus1","1",d));owner.getParentGen().setStatus(true);assertThrows(NullPointerException.class,()->builder.addRepcgfmc1("Bus1","1",null));assertNull(owner.getPlantController());
            var f=assertInstanceOf(FamilyRepcgfmc1.class,builder.addRepcgfmc1("Bus1","1",d));assertEquals(0,f.getFamily().size());assertSame(f,owner.getPlantController());assertNull(builder.addRepcgfmc1("Bus1","1",d));assertEquals(0,f.getFamily().size());
            var fresh=load(true,false,"branch-flat",true);System.setProperty(DynModelSelector.PROPERTY,"REPCGFMC1");assertEquals(Repcgfmc1Model.class,new DStabNetworkBuilder(fresh.getDStabilityNet()).addRepcgfmc1("Bus1","1",d).getClass());
        }finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    @Test void physicalReinitializationKeepsIndependentlyHeldOldPlantKernels()throws Exception{
        var a=load(false,false,"branch-flat",false);var b=load(true,true,"branch-flat",false);for(var c:new com.interpss.simu.SimuContext[]{a,b})JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,0,false);
        var np=converter(a).getPlantController();var fp=(FamilyRepcgfmc1)converter(b).getPlantController();var oldN=np.getKernel();var oldF=fp.getKernel();var input=np.measurement();np.initialize();fp.initialize();same(a,b);assertNotSame(oldF,fp.getKernel());assertEquals(2,fp.getFamily().size());var current=fp.getNamedStates();
        oldN.step(.0005,input);oldF.step(.0005,input);assertArrayEquals(oldN.states(),oldF.states());assertEquals(oldN.output(input),oldF.output(input));assertEquals(current,fp.getNamedStates());
    }
}
