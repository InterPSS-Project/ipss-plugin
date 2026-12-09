package org.interpss.core.dstab.dynLoad;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.*;
import org.interpss.CorePluginTestSetup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.dynLoad.family.CompositeCapacityCircuit;

/** Import-time capacity choice and coupled physical actions; block equations remain documented/tested in Core. */
class JavaFirstCompositeCapacityPortIntegrationTest extends CorePluginTestSetup {
    @TempDir Path temp;
    JavaFirstCompositeDistributionPortIntegrationTest helper(){var h=new JavaFirstCompositeDistributionPortIntegrationTest();h.temp=temp;return h;}
    static void row(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f){
        var family=FamilyRegistry.of(f.context().getDStabilityNet()).families().get("COMPOSITE_CAPACITY");assertNotNull(family);assertEquals(1,family.size());assertEquals(f.model().getRemainingCapacity(),family.discrete(0,CompositeCapacityCircuit.REMAINING));
    }
    @Test void capturedCapacityChoiceIsIndependentAndFrozenBeforeReceiving()throws Exception{
        var d=helper();var h=d.helper();for(boolean legacy:new boolean[]{false,true})for(String selected:Arrays.asList(null,"SEXS","COMPOSITE_TAP","COMPOSITE_ALGEBRAIC","COMPOSITE_DISTRIBUTION","COMPOSITE_CAPACITY","ALL")){
            var f=d.network(h,selected,legacy,2);boolean active=Set.of("COMPOSITE_CAPACITY","ALL").contains(selected==null?"":selected);var expected=active?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY;
            assertEquals(expected,f.model().getCapacityImplementation());assertFalse(FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_CAPACITY"));
            assertTrue(JavaFirstCompositeAlgebraicPortIntegrationTest.choice("SEXS",()->JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,1,false,true)));assertEquals(expected,f.model().getCapacityImplementation());assertEquals(active,FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_CAPACITY"));if(active)row(f);
            assertEquals(Set.of("COMPOSITE_DISTRIBUTION","ALL").contains(selected==null?"":selected)?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY,f.model().getDistributionImplementation());assertThrows(IllegalStateException.class,()->f.model().setCapacitySelector(DynModelSelector.legacy()));
        }
    }
    @ParameterizedTest @CsvSource({"false,0","false,1","false,2","false,3","true,0","true,1","true,2","true,3"})
    void selectedCapacityPreservesFaultedActionsAndFullTripOnEveryPhysicalTopology(boolean legacy,int runtime)throws Exception{
        var d=helper();var h=d.helper();for(int profile=0;profile<5;profile++)compare(d,h,legacy,runtime,profile,"COMPOSITE_CAPACITY");
    }
    static void compare(JavaFirstCompositeDistributionPortIntegrationTest d,JavaFirstCompositeAlgebraicPortIntegrationTest h,boolean legacy,int runtime,int profile,String choice)throws Exception{
        var n=d.network(h,null,legacy,profile);var f=d.network(h,choice,legacy,profile);assertEquals(n.report().countsByStatus(),f.report().countsByStatus());assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getCapacityImplementation());
        assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(n,runtime,true,true));assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,runtime,true,true));row(f);JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);
        if(choice.equals("ALL")){assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getDistributionImplementation());assertInstanceOf(com.interpss.dstab.dynLoad.family.FamilyCompositeAlgebraicLoad.class,JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"E"));if(profile==0)assertInstanceOf(com.interpss.dstab.dynLoad.family.FamilyLd1pac.class,f.model().get1PhaseACMotor());if(profile==2)assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_TAP"));}
        double initial=n.model().getDStabBus().getVoltageMag(),minimum=Double.POSITIVE_INFINITY,stopped=-1;
        for(int k=0;k<100;k++){
            if(k==20||k==70){double factor=k==20?-.25:-.75;assertEquals(n.model().canPrepareLoadChange("*",factor),f.model().canPrepareLoadChange("*",factor));assertTrue(n.model().changeLoad(factor));assertTrue(f.model().changeLoad(factor));row(f);if(k==70&&(profile==2||profile==4))stopped=f.model().getNamedState("LTC.Time");}
            double before=n.context().getDynSimuAlgorithm().getSimuTime();assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(n.context().getDynSimuAlgorithm().getSimuTime()>before);JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);row(f);
            double time=n.context().getDynSimuAlgorithm().getSimuTime();if(time>=.03&&time<=.05)minimum=Math.min(minimum,n.model().getDStabBus().getVoltageMag());if(k>=70&&(profile==2||profile==4))assertEquals(stopped,f.model().getNamedState("LTC.Time"));
        }
        assertTrue(minimum<initial-.01,"Fault must cause a real voltage dip");assertEquals(0,f.model().getRemainingCapacity());assertTrue(f.model().getDStabBus().isActive());assertFalse(f.model().changeLoad(-.01));for(var leaf:f.model().getLoadBus().getDynLoadModelList())if(f.model().ownsCapacityLoad(leaf))assertFalse(leaf.isActive());if(f.model().getDistributionTransformer()!=null)assertFalse(f.model().getDistributionTransformer().isActive());
    }
    @Test void allSelectionComposesCapacityWithSelectedReceivingAndChildren()throws Exception{
        var d=helper();var h=d.helper();for(boolean legacy:new boolean[]{false,true})for(int runtime=0;runtime<4;runtime++)for(int profile:new int[]{0,2})compare(d,h,legacy,runtime,profile,"ALL");
    }
    @Test void rejectedWholeNetworkReceivingCannotBindCapacityAndRetainsItsChoice()throws Exception{
        var d=helper();var h=d.helper();for(boolean legacy:new boolean[]{false,true}){
            var n=d.network(h,null,legacy,2);var f=d.network(h,"COMPOSITE_CAPACITY",legacy,2);assertFalse(JavaFirstCompositeDistributionPortIntegrationTest.initialize(n,0,false,false));assertFalse(JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,0,false,false));assertFalse(f.context().getDStabilityNet().isDStabNetInitialized());assertEquals(n.model().getNamedStates(),f.model().getNamedStates());assertEquals(DynModelSelector.Implementation.FAMILY,f.model().getCapacityImplementation());assertFalse(FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_CAPACITY"));
        }
    }
}
