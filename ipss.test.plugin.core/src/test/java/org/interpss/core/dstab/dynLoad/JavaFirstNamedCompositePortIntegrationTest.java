package org.interpss.core.dstab.dynLoad;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.psse.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.dynLoad.family.FamilyCompositeAlgebraicLoad;

/** Selected receiving on the actual import/solver path; implementation and block tests stay in Core. */
class JavaFirstNamedCompositePortIntegrationTest extends CorePluginTestSetup {
    static String whole(boolean legacy){return legacy?"CMLDBLU1_CONTAINER":"CMLDZNU2_CONTAINER";}
    @TempDir Path temp;
    JavaFirstCompositeAlgebraicPortIntegrationTest helper(){var h=new JavaFirstCompositeAlgebraicPortIntegrationTest();h.temp=temp;return h;}
    JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture network(JavaFirstCompositeAlgebraicPortIntegrationTest h,String selected,boolean legacy,int profile)throws Exception{
        if(profile!=4)return h.network(selected,legacy,profile);
        // Existing tap-enabled fixture, with the explicit feeder omitted; no new model coefficients.
        String[] parts=h.records(legacy,2).split("/",3);String[] tokens=parts[2].replace('/',' ').strip().split("\\s+");int start=legacy?11:13;tokens[start+2]=tokens[start+3]="0";String record=parts[0]+"/"+parts[1]+"/\n"+String.join(" ",tokens)+" /\n";
        return JavaFirstCompositeAlgebraicPortIntegrationTest.choice(selected,()->{var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var context=reader.loadDStab(JavaFirstCompositeAlgebraicPortIntegrationTest.CASE.resolve("load-network.raw").toString(),h.file(record).toString());assertTrue(reader.getLastDynamicImportReport().isStrictlyComplete());return new JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture(context,reader.getLastDynamicImportReport());});
    }
    static boolean initialize(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f,int runtime,boolean fault,boolean prepare)throws Exception{
        var a=f.context().getDynSimuAlgorithm();if(runtime==1)a.setSolver(new org.interpss.dstab.algo.DefaultDynamicSimulationSolver(a));if(runtime==3)a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));return JavaFirstCompositeAlgebraicPortIntegrationTest.initializeReport(f,runtime,fault,prepare);
    }
    static void sameMatrix(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture n,JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f){
        var nn=n.context().getDStabilityNet();var fn=f.context().getDStabilityNet();assertEquals(nn.isYMatrixDirty(),fn.isYMatrixDirty());assertEquals(nn.getNoBus(),fn.getNoBus());for(int i=0;i<nn.getNoBus();i++)for(int j=0;j<nn.getNoBus();j++)assertEquals(nn.getYMatrix().getA(i,j),fn.getYMatrix().getA(i,j));
    }
    @Test void capturedReceiverChoiceIsIndependentFromOtherFamiliesAndFrozenBeforeReceiving()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true})for(String selected:Arrays.asList(null,"SEXS","COMPOSITE_TAP","COMPOSITE_ALGEBRAIC","COMPOSITE_PARENT","ALL")){
            var f=network(h,selected,legacy,2);var implementation=Set.of("COMPOSITE_PARENT","ALL").contains(selected==null?"":selected)?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY;assertEquals(implementation,f.model().getParentReceivingImplementation());assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().isEmpty());
            assertTrue(JavaFirstCompositeAlgebraicPortIntegrationTest.choice("SEXS",()->initialize(f,1,false,true)));assertEquals(implementation,f.model().getParentReceivingImplementation());assertEquals(Set.of("COMPOSITE_TAP","ALL").contains(selected==null?"":selected),FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_TAP"));assertEquals(Set.of("COMPOSITE_ALGEBRAIC","ALL").contains(selected==null?"":selected),JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"E") instanceof FamilyCompositeAlgebraicLoad);assertThrows(IllegalStateException.class,()->f.model().setParentReceivingSelector(DynModelSelector.legacy()));
        }
    }
    @ParameterizedTest @CsvSource({"false,0","false,1","false,2","false,3","true,0","true,1","true,2","true,3"})
    void selectedReceivingRetainsEveryNetworkTopologyThroughFlatAndFaultedTraces(boolean legacy,int runtime)throws Exception{
        var h=helper();for(int profile=0;profile<5;profile++)for(boolean fault:new boolean[]{false,true}){
            var n=network(h,null,legacy,profile);var f=network(h,"COMPOSITE_PARENT",legacy,profile);assertEquals(n.report().countsByStatus(),f.report().countsByStatus());assertTrue(initialize(n,runtime,fault,true));assertTrue(initialize(f,runtime,fault,true));assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getParentReceivingImplementation());JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);sameMatrix(n,f);
            double initial=n.model().getDStabBus().getVoltageMag(),eventMinimum=Double.POSITIVE_INFINITY,initialTap=f.model().getDistributionTransformer()==null?0:f.model().getDistributionTransformer().getToTurnRatio(),tapMovement=0;
            for(int k=0;k<100;k++){
                double before=n.context().getDynSimuAlgorithm().getSimuTime();assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);sameMatrix(n,f);double time=n.context().getDynSimuAlgorithm().getSimuTime();assertTrue(time>before);if(time>=.03&&time<=.05)eventMinimum=Math.min(eventMinimum,n.model().getDStabBus().getVoltageMag());if(profile==2||profile==4)tapMovement=Math.max(tapMovement,Math.abs(f.model().getDistributionTransformer().getToTurnRatio()-initialTap));
            }
            if(fault)assertTrue(eventMinimum<initial-.01,"Fault must produce a real voltage dip");if(fault&&(profile==2||profile==4))assertTrue(tapMovement>0,"Faulted tap must move");
        }
    }
    @ParameterizedTest @CsvSource({"false,0","false,1","false,2","false,3","true,0","true,1","true,2","true,3"})
    void selectedReceivingRetainsCapacityScalingFullTripAndOwnedShuntRemoval(boolean legacy,int runtime)throws Exception{
        var h=helper();for(int profile=0;profile<5;profile++){
            var n=network(h,null,legacy,profile);var f=network(h,"COMPOSITE_PARENT",legacy,profile);assertTrue(initialize(n,runtime,true,true));assertTrue(initialize(f,runtime,true,true));double stopped=-1;
            for(int k=0;k<100;k++){
                if(k==20||k==70){double factor=k==20?-.25:-.75;assertTrue(n.model().changeLoad(factor));assertTrue(f.model().changeLoad(factor));if(k==70&&(profile==2||profile==4))stopped=f.model().getNamedState("LTC.Time");}
                assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);sameMatrix(n,f);if(k>=70&&(profile==2||profile==4))assertEquals(stopped,f.model().getNamedState("LTC.Time"));
            }
            assertEquals(0,f.model().getRemainingCapacity());assertTrue(f.model().getDStabBus().isActive());for(var leaf:f.model().getLoadBus().getDynLoadModelList())if(f.model().ownsCapacityLoad(leaf))assertFalse(leaf.isActive());if(f.model().getDistributionTransformer()!=null)assertFalse(f.model().getDistributionTransformer().isActive());
        }
    }
    @Test void malformedRecordsKeepTheNativeRejectionAndCannotInstallASelectedRoot()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true}){
            String[] parts=h.records(legacy,0).split("/",3);String[] good=parts[2].replace('/',' ').strip().split("\\s+");int start=legacy?11:13;
            for(String kind:new String[]{"short","allocation","nonfinite"}){
                String[] tokens=good.clone();if(kind.equals("short"))tokens=Arrays.copyOf(tokens,tokens.length-1);if(kind.equals("allocation"))tokens[4]="99";if(kind.equals("nonfinite"))tokens[start]="NaN";String record=parts[0]+"/"+parts[1]+"/\n"+String.join(" ",tokens)+" /\n";
                var f=JavaFirstCompositeAlgebraicPortIntegrationTest.choice("COMPOSITE_PARENT",()->{var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var context=reader.loadDStab(JavaFirstCompositeAlgebraicPortIntegrationTest.CASE.resolve("load-network.raw").toString(),h.file(record).toString());return new JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture(context,reader.getLastDynamicImportReport());});assertFalse(f.report().isStrictlyComplete());assertNull(f.model());assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().isEmpty());
            }
        }
    }
    @Test void unpreparedNetworkRejectionKeepsTheSelectedChoiceAndEquivalentPartialState()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true}){
            var n=network(h,null,legacy,2);var f=network(h,"COMPOSITE_PARENT",legacy,2);assertFalse(initialize(n,0,false,false));assertFalse(initialize(f,0,false,false));assertFalse(n.context().getDStabilityNet().isDStabNetInitialized());assertFalse(f.context().getDStabilityNet().isDStabNetInitialized());assertEquals(n.model().getNamedStates(),f.model().getNamedStates());assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getParentReceivingImplementation());assertThrows(IllegalStateException.class,()->f.model().setParentReceivingSelector(DynModelSelector.legacy()));
        }
    }
    @Test void wholeContainerSelectionComposesAllOwnedBlocksThroughFaultAndFullTrip()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true})for(int runtime=0;runtime<4;runtime++)for(int profile=0;profile<5;profile++){
            var n=network(h,null,legacy,profile);var f=network(h,whole(legacy),legacy,profile);assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getParentReceivingImplementation());assertTrue(initialize(n,runtime,true,true));
            // Existing family-motor contract is modified-Euler-only. The retained
            // staggered adapters must reject it rather than integrate inherited fields.
            if(runtime>=2&&(f.model().getFmA()>0||f.model().getFmB()>0||f.model().getFmC()>0)){
                int selectedRuntime=runtime;
                var rejected=assertThrows(IllegalArgumentException.class,()->initialize(f,selectedRuntime,true,true));
                assertTrue(rejected.getMessage().startsWith("Unsupported dynamic bus device: "));
                assertInstanceOf(com.interpss.dstab.dynLoad.family.FamilyInductionMotor.class,f.model().getInductionMotorA());
                continue;
            }
            assertTrue(initialize(f,runtime,true,true));assertInstanceOf(FamilyCompositeAlgebraicLoad.class,JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"E"));if(profile==0)assertInstanceOf(com.interpss.dstab.dynLoad.family.FamilyLd1pac.class,f.model().get1PhaseACMotor());if(profile==2)assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_TAP"));
            JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);sameMatrix(n,f);
            for(int k=0;k<100;k++){
                if(k==20||k==70){double factor=k==20?-.25:-.75;assertTrue(n.model().changeLoad(factor));assertTrue(f.model().changeLoad(factor));}
                assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);sameMatrix(n,f);
            }
            assertEquals(0,f.model().getRemainingCapacity());assertTrue(f.model().getDStabBus().isActive());
        }
    }
    @Test void wholeKeysStayDialectScopedAndCapturedBeforeInitialization()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true})for(String key:Arrays.asList(null,"SEXS",whole(legacy),whole(!legacy),"ALL")){
            var f=network(h,key,legacy,0);boolean selected="ALL".equals(key)||whole(legacy).equals(key);
            assertEquals(selected,f.model().getParentReceivingImplementation()==DynModelSelector.Implementation.FAMILY);
            assertEquals(selected,f.model().getMotorImplementation()==DynModelSelector.Implementation.FAMILY);
            assertEquals(selected,f.model().get1PhaseACMotor() instanceof com.interpss.dstab.dynLoad.family.FamilyLd1pac);
            assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().isEmpty());
            assertTrue(JavaFirstCompositeAlgebraicPortIntegrationTest.choice("SEXS",()->initialize(f,1,true,true)));
            assertEquals(selected,f.model().getParentReceivingImplementation()==DynModelSelector.Implementation.FAMILY);
        }
    }
}
