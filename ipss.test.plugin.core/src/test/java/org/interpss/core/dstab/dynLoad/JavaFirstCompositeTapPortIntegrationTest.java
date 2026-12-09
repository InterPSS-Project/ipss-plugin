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

/** Import-time selection and complete retained physical trajectories; numeric block tests remain in Core. */
class JavaFirstCompositeTapPortIntegrationTest extends CorePluginTestSetup {
    @TempDir Path temp;
    JavaFirstCompositeAlgebraicPortIntegrationTest helper(){var h=new JavaFirstCompositeAlgebraicPortIntegrationTest();h.temp=temp;return h;}
    static boolean initialize(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f,int runtime,boolean fault,boolean prepare)throws Exception{
        var a=f.context().getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.001);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        switch(runtime){case 0->a.setSolver(new com.interpss.dstab.algo.defaultImpl.DStabSolverImpl(a));case 1->a.setSolver(new org.interpss.dstab.algo.DefaultDynamicSimulationSolver(a));case 2->a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));case 3->a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));default->throw new IllegalArgumentException();}
        if(fault)f.context().getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",f.context().getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.03,.02),"composite-tap-port-fault");
        // Same declared retained receiving prerequisite on both sides, before normal bus-cache initialization.
        if(prepare){var bus=f.model().getDStabBus();bus.setInitLoad(new Complex(bus.getLoadP(),bus.getLoadQ()));}return a.initialization();
    }
    static ModelFamily<?> tapFamily(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f){
        var all=FamilyRegistry.of(f.context().getDStabilityNet()).families();assertTrue(all.containsKey("COMPOSITE_TAP"));return all.get("COMPOSITE_TAP");
    }
    @Test void importCapturesTheIndependentTapChoiceBeforeInitializationAndKeepsRootIdentity()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true})for(String selected:Arrays.asList(null,"SEXS","COMPOSITE_ALGEBRAIC","COMPOSITE_TAP","ALL")){
            var f=h.network(selected,legacy,2);assertTrue(f.report().isStrictlyComplete());assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().isEmpty());
            assertEquals(legacy?"com.interpss.dstab.dynLoad.impl.Cmldblu1Model":"com.interpss.dstab.dynLoad.impl.Cmldznu2Model",f.model().getClass().getName());
            assertTrue(JavaFirstCompositeAlgebraicPortIntegrationTest.choice("SEXS",()->initialize(f,1,false,true)));
            boolean tap=Set.of("COMPOSITE_TAP","ALL").contains(selected==null?"":selected);assertEquals(tap,FamilyRegistry.of(f.context().getDStabilityNet()).families().containsKey("COMPOSITE_TAP"));
            if(tap)assertEquals(1,tapFamily(f).size());boolean leaves=Set.of("COMPOSITE_ALGEBRAIC","ALL").contains(selected==null?"":selected);assertEquals(leaves,JavaFirstCompositeAlgebraicPortIntegrationTest.leaf(f,"E") instanceof FamilyCompositeAlgebraicLoad);
            assertThrows(IllegalStateException.class,()->f.model().setTapControlSelector(DynModelSelector.legacy()));
        }
    }
    @ParameterizedTest @CsvSource({"false,0","false,1","false,2","false,3","true,0","true,1","true,2","true,3"})
    void bothDialectsMatchTheCompleteRetainedNetworkThroughTapMovementAndFaults(boolean legacy,int runtime)throws Exception{
        var h=helper();for(boolean fault:new boolean[]{false,true}){
            var n=h.network(null,legacy,2);var f=h.network("COMPOSITE_TAP",legacy,2);assertEquals(n.report().countsByStatus(),f.report().countsByStatus());assertEquals(n.report().sourceCountsByModel(),f.report().sourceCountsByModel());
            assertTrue(initialize(n,runtime,fault,true));assertTrue(initialize(f,runtime,fault,true));assertEquals(1,tapFamily(f).size());assertFalse(FamilyRegistry.of(n.context().getDStabilityNet()).families().containsKey("COMPOSITE_TAP"));JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);
            double initial=n.model().getDStabBus().getVoltageMag(),initialTap=n.model().getDistributionTransformer().getToTurnRatio(),tapMovement=0,eventMinimum=Double.POSITIVE_INFINITY;
            for(int k=0;k<100;k++){
                double before=n.context().getDynSimuAlgorithm().getSimuTime();assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);double time=n.context().getDynSimuAlgorithm().getSimuTime();assertTrue(time>before);tapMovement=Math.max(tapMovement,Math.abs(f.model().getDistributionTransformer().getToTurnRatio()-initialTap));if(time>=.03&&time<=.05)eventMinimum=Math.min(eventMinimum,n.model().getDStabBus().getVoltageMag());
                var nn=n.context().getDStabilityNet();var fn=f.context().getDStabilityNet();assertEquals(nn.isYMatrixDirty(),fn.isYMatrixDirty());for(int i=0;i<nn.getNoBus();i++)for(int j=0;j<nn.getNoBus();j++)assertEquals(nn.getYMatrix().getA(i,j),fn.getYMatrix().getA(i,j));
            }
            if(fault)assertTrue(tapMovement>0,"Faulted tap must move");assertEquals(.1,f.model().getNamedState("LTC.Time"),1e-12);if(fault)assertTrue(eventMinimum<initial-.01,"Fault window must contain a real voltage dip");
        }
    }
    @Test void unpreparedNetworkRejectsWhileLaterSuccessfulTapReceivingRetainsEquivalentPartialState()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true}){
            var n=h.network(null,legacy,2);var f=h.network("COMPOSITE_TAP",legacy,2);assertFalse(initialize(n,0,false,false));assertFalse(initialize(f,0,false,false));assertFalse(n.context().getDStabilityNet().isDStabNetInitialized());assertFalse(f.context().getDStabilityNet().isDStabNetInitialized());assertEquals(n.model().getNamedStates(),f.model().getNamedStates());
            // The network continues to later leaf receiving after the root failed; that tap attempt succeeds.
            assertEquals(1,tapFamily(f).size());assertEquals(n.model().getIntegrationStateOwners().get("TapControl").getIntegrationHistories(),f.model().getIntegrationStateOwners().get("TapControl").getIntegrationHistories());
        }
    }
    @Test void malformedSelectedRecordsCannotCreateACompositeOwnerOrTapHistory()throws Exception{
        var h=helper();for(boolean legacy:new boolean[]{false,true}){
            String good=h.records(legacy,2);String[] parts=good.split("/",3);String[] tokens=parts[2].replace('/',' ').strip().split("\\s+");int constant=legacy?11:13;
            for(String kind:new String[]{"short","allocation","nonfinite"}){
                String[] changed=tokens.clone();if(kind.equals("allocation"))changed[4]="99";if(kind.equals("nonfinite"))changed[constant]="NaN";if(kind.equals("short"))changed=Arrays.copyOf(changed,changed.length-1);String record=parts[0]+"/"+parts[1]+"/\n"+String.join(" ",changed)+" /\n";
                var f=JavaFirstCompositeAlgebraicPortIntegrationTest.choice("COMPOSITE_TAP",()->{var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var context=reader.loadDStab(JavaFirstCompositeAlgebraicPortIntegrationTest.CASE.resolve("load-network.raw").toString(),h.file(record).toString());return new JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture(context,reader.getLastDynamicImportReport());});
                assertFalse(f.report().isStrictlyComplete());assertNull(f.context().getDStabilityNet().getDStabBus("Bus2").getInfoOnlyDynModel());assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().isEmpty());
            }
        }
    }
    @ParameterizedTest @CsvSource({"false,0","false,1","false,2","false,3","true,0","true,1","true,2","true,3"})
    void partialCapacityChangeAndFullTripStopTheSameOwnedTapWithoutDisconnectingParent(boolean legacy,int runtime)throws Exception{
        var h=helper();var n=h.network(null,legacy,2);var f=h.network("COMPOSITE_TAP",legacy,2);assertTrue(initialize(n,runtime,true,true));assertTrue(initialize(f,runtime,true,true));double stoppedTime=-1;boolean movement=false;double initialTap=f.model().getDistributionTransformer().getToTurnRatio();
        for(int k=0;k<100;k++){
            if(k==20||k==70){double factor=k==20?-.25:-.75;assertTrue(n.model().changeLoad(factor));assertTrue(f.model().changeLoad(factor));if(k==70)stoppedTime=f.model().getNamedState("LTC.Time");}
            assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);movement|=f.model().getDistributionTransformer().getToTurnRatio()!=initialTap;
            var nn=n.context().getDStabilityNet();var fn=f.context().getDStabilityNet();for(int i=0;i<nn.getNoBus();i++)for(int j=0;j<nn.getNoBus();j++)assertEquals(nn.getYMatrix().getA(i,j),fn.getYMatrix().getA(i,j));
            if(k>=70)assertEquals(stoppedTime,f.model().getNamedState("LTC.Time"));
        }
        assertTrue(movement);assertEquals(0,f.model().getRemainingCapacity());assertTrue(f.model().getDStabBus().isActive());assertFalse(f.model().getDistributionTransformer().isActive());assertEquals(1,tapFamily(f).size());for(var device:f.model().getLoadBus().getDynLoadModelList())assertFalse(device.isActive());
    }
}
