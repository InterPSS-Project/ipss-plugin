package org.interpss.core.dstab.dynLoad;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.*;
import org.interpss.CorePluginTestSetup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.dynLoad.family.*;

/** Actual import/physical-solver qualification; numeric blocks and failure-prefix tests remain private Core work. */
class JavaFirstCompositeStaticPortIntegrationTest extends CorePluginTestSetup {
    @TempDir Path temp;
    JavaFirstCompositeDistributionPortIntegrationTest helper(){var d=new JavaFirstCompositeDistributionPortIntegrationTest();d.temp=temp;return d;}
    static void row(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f){
        var port=assertInstanceOf(FamilyCompositeStaticLoadPort.class,JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"S"));var family=port.getPreparationFamily();assertSame(family,FamilyRegistry.of(f.context().getDStabilityNet()).families().get("COMPOSITE_STATIC_PORT"));assertEquals(1,family.size());assertEquals(0,family.discrete(port.getPreparationRow(),CompositeStaticPreparationCircuit.SOLVING));assertEquals(0,family.discrete(port.getPreparationRow(),CompositeStaticPortEquations.DISTRIBUTED_ACTIVE));
    }
    @Test void capturedStaticPortChoiceIsIndependentAndFrozenBeforeReceiving()throws Exception{
        var d=helper();var h=d.helper();for(boolean legacy:new boolean[]{false,true})for(String selected:Arrays.asList(null,"SEXS","COMPOSITE_TAP","COMPOSITE_ALGEBRAIC","COMPOSITE_DISTRIBUTION","COMPOSITE_CAPACITY","COMPOSITE_STATIC_PORT","ALL")){
            var f=d.network(h,selected,legacy,2);boolean selectedPort=Set.of("COMPOSITE_STATIC_PORT","ALL").contains(selected==null?"":selected);var expected=selectedPort?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY;assertEquals(expected,f.model().getStaticPortImplementation());assertFalse(FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_STATIC_PORT"));
            assertTrue(JavaFirstCompositeAlgebraicPortIntegrationTest.choice("SEXS",()->JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,1,false,true)));assertEquals(expected,f.model().getStaticPortImplementation());assertEquals(selectedPort&&legacy,FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_STATIC_PORT"));if(selectedPort&&legacy)row(f);assertThrows(IllegalStateException.class,()->f.model().setStaticPortSelector(DynModelSelector.legacy()));
            assertEquals(Set.of("COMPOSITE_CAPACITY","ALL").contains(selected==null?"":selected)?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY,f.model().getCapacityImplementation());
        }
        var mixed=d.network(h,"COMPOSITE_STATIC_PORT",true,0);assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(mixed,1,false,true));assertFalse(JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(mixed,"S") instanceof FamilyCompositeStaticLoadPort);assertFalse(FamilyRegistry.of(mixed.context().getDStabilityNet()).families().containsKey("COMPOSITE_STATIC_PORT"));
    }
    @ParameterizedTest @ValueSource(ints={0,1,2,3})
    void selectedStaticPortsPreserveFlatAndFaultedTracesAcrossEveryTopology(int runtime)throws Exception{
        var d=helper();var h=d.helper();for(int profile=1;profile<5;profile++)for(boolean fault:new boolean[]{false,true})compare(d,h,runtime,profile,"COMPOSITE_STATIC_PORT",fault,false);
    }
    @ParameterizedTest @ValueSource(ints={0,1,2,3})
    void selectedStaticPortsPreserveCapacityReductionAndFullTrip(int runtime)throws Exception{
        var d=helper();var h=d.helper();for(int profile=1;profile<5;profile++)compare(d,h,runtime,profile,"COMPOSITE_STATIC_PORT",true,true);
    }
    static void compare(JavaFirstCompositeDistributionPortIntegrationTest d,JavaFirstCompositeAlgebraicPortIntegrationTest h,int runtime,int profile,String selected,boolean fault,boolean changes)throws Exception{
        var n=d.network(h,null,true,profile);var f=d.network(h,selected,true,profile);assertEquals(n.report().countsByStatus(),f.report().countsByStatus());assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(n,runtime,fault,true));assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,runtime,fault,true));row(f);
        if(profile==1)assertEquals(FamilyCompositeStaticLoadPort.class,JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"S").getClass());else assertInstanceOf(FamilyCompositeDistributedStaticLoadPort.class,JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"S"));
        if(selected.equals("ALL")){assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getCapacityImplementation());assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getDistributionImplementation());assertInstanceOf(FamilyCompositeAlgebraicLoad.class,JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"E"));if(profile==2||profile==4)assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_TAP"));}
        JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);double start=n.model().getDStabBus().getVoltageMag(),minimum=Double.POSITIVE_INFINITY,stopped=-1;
        for(int k=0;k<100;k++){
            if(changes&&(k==20||k==70)){double factor=k==20?-.25:-.75;assertTrue(n.model().changeLoad(factor));assertTrue(f.model().changeLoad(factor));if(k==70&&(profile==2||profile==4))stopped=f.model().getNamedState("LTC.Time");}
            double before=n.context().getDynSimuAlgorithm().getSimuTime();assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(n.context().getDynSimuAlgorithm().getSimuTime()>before);JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);row(f);
            double time=n.context().getDynSimuAlgorithm().getSimuTime();if(time>=.03&&time<=.05)minimum=Math.min(minimum,n.model().getDStabBus().getVoltageMag());if(changes&&k>=70&&(profile==2||profile==4))assertEquals(stopped,f.model().getNamedState("LTC.Time"));
        }
        if(fault)assertTrue(minimum<start-.01,"Fault must produce a real dip");if(changes){assertEquals(0,f.model().getRemainingCapacity());assertTrue(f.model().getDStabBus().isActive());for(var leaf:f.model().getLoadBus().getDynLoadModelList())if(f.model().ownsCapacityLoad(leaf))assertFalse(leaf.isActive());}
    }
    @Test void allSelectionComposesPortReceivingLeavesTapAndCapacity()throws Exception{
        var d=helper();var h=d.helper();for(int runtime=0;runtime<4;runtime++)for(int profile=1;profile<5;profile++)compare(d,h,runtime,profile,"ALL",true,true);
    }
    @ParameterizedTest @CsvSource({"false,none","true,none","false,transformer","true,transformer","false,feeder","true,feeder"})
    void selectedDistributedStampRollbackRebuildAndRepeatedReceiving(boolean staggered,String omitted)throws Exception{
        var retained=new DistributedStaticPortLifecycleTest();JavaFirstCompositeAlgebraicPortIntegrationTest.choice(null,()->{retained.trialRollbackRebuildAndInitialization(staggered,omitted);return null;});JavaFirstCompositeAlgebraicPortIntegrationTest.choice("COMPOSITE_STATIC_PORT",()->{retained.trialRollbackRebuildAndInitialization(staggered,omitted);return null;});
    }
    @Test void unpreparedNetworkRejectionKeepsEquivalentPartialPortReceiving()throws Exception{
        var d=helper();var h=d.helper();var n=d.network(h,null,true,2);var f=d.network(h,"COMPOSITE_STATIC_PORT",true,2);assertFalse(JavaFirstCompositeDistributionPortIntegrationTest.initialize(n,0,false,false));assertFalse(JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,0,false,false));assertFalse(f.context().getDStabilityNet().isDStabNetInitialized());assertEquals(n.model().getNamedStates(),f.model().getNamedStates());assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getStaticPortImplementation());row(f);assertThrows(IllegalStateException.class,()->f.model().setStaticPortSelector(DynModelSelector.legacy()));
    }
    @Test void malformedRecordsCannotCreateSelectedRootsOrRows()throws Exception{
        var d=helper();var h=d.helper();for(boolean legacy:new boolean[]{false,true}){
            String[] parts=h.records(legacy,0).split("/",3);String[] good=parts[2].replace('/',' ').strip().split("\\s+");int start=legacy?11:13;
            for(String kind:new String[]{"short","allocation","nonfinite"}){String[] tokens=good.clone();if(kind.equals("short"))tokens=Arrays.copyOf(tokens,tokens.length-1);if(kind.equals("allocation"))tokens[4]="99";if(kind.equals("nonfinite"))tokens[start]="NaN";String record=parts[0]+"/"+parts[1]+"/\n"+String.join(" ",tokens)+" /\n";
                var f=JavaFirstCompositeAlgebraicPortIntegrationTest.choice("COMPOSITE_STATIC_PORT",()->{var reader=new org.interpss.fadapter.psse.PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var context=reader.loadDStab(JavaFirstCompositeAlgebraicPortIntegrationTest.CASE.resolve("load-network.raw").toString(),h.file(record).toString());return new JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture(context,reader.getLastDynamicImportReport());});assertFalse(f.report().isStrictlyComplete());assertNull(f.model());assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().isEmpty());
            }
        }
    }
}
