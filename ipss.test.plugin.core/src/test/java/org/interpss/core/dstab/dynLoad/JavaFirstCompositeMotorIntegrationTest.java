package org.interpss.core.dstab.dynLoad;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.psse.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.dynLoad.InductionMotor;
import com.interpss.dstab.dynLoad.family.*;
import com.interpss.dstab.dynLoad.impl.InductionMotorImpl;

/** Import/card ownership and complete physical network traces; numerical motor blocks remain private Core. */
class JavaFirstCompositeMotorIntegrationTest extends CorePluginTestSetup {
    @TempDir Path temp;
    JavaFirstCompositeAlgebraicPortIntegrationTest helper(){var h=new JavaFirstCompositeAlgebraicPortIntegrationTest();h.temp=temp;return h;}
    JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture network(String selected,boolean legacy,boolean collapsed)throws Exception{
        return network(selected,legacy,collapsed,false);
    }
    JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture network(String selected,boolean legacy,boolean collapsed,boolean singleCage)throws Exception{
        var h=helper();String[] parts=h.records(legacy,0).split("/",3);String[] tokens=parts[2].replace('/',' ').strip().split("\\s+");int start=legacy?11:13;
        // Exercise all three configured motors on both dialects; coefficients remain the existing fixture's.
        tokens[start+19]=tokens[start+20]="0.1";
        if(singleCage)for(int type:new int[]{37,57,77}){tokens[start+type+5]=tokens[start+type+4];tokens[start+type+7]="0";}
        if(collapsed)for(int k:new int[]{1,2,3,5})tokens[start+k]="0";
        String record=parts[0]+"/"+parts[1]+"/\n"+String.join(" ",tokens)+" /\n";
        return JavaFirstCompositeAlgebraicPortIntegrationTest.choice(selected,()->{var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var c=reader.loadDStab(JavaFirstCompositeAlgebraicPortIntegrationTest.CASE.resolve("load-network.raw").toString(),h.file(record).toString());assertTrue(reader.getLastDynamicImportReport().isStrictlyComplete());return new JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture(c,reader.getLastDynamicImportReport());});
    }
    static List<InductionMotor> motors(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f){return Arrays.asList(f.model().getInductionMotorA(),f.model().getInductionMotorB(),f.model().getInductionMotorC());}
    static void same(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture n,JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f){
        JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);
        for(int k=0;k<3;k++){var retained=(InductionMotorImpl)motors(n).get(k);var selected=(FamilyInductionMotor)motors(f).get(k);assertEquals(retained.getStateDerivativeSnapshot(),selected.getStateDerivativeSnapshot());assertEquals(retained.getLastLocalIntegrationSteps(),selected.getLastLocalIntegrationSteps());}
    }
    static void rows(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f,boolean legacy,boolean local){
        ModelFamily<?> owner=null;int row=0;for(var m:motors(f)){var selected=assertInstanceOf(FamilyInductionMotor.class,m);assertSame(MotorEquations.policy(local,legacy,legacy),selected.getFamily().equations());assertEquals(row++,selected.getRow());assertTrue(f.model().getLoadBus().getDynLoadModelList().contains(selected));if(owner==null)owner=selected.getFamily();else assertSame(owner,selected.getFamily());}assertEquals(3,owner.size());assertTrue(FamilyRegistry.of(f.context().getDStabilityNet()).families().containsValue(owner));
    }
    @Test void capturedMotorChoiceSurvivesPropertyChangesAndDoesNotSelectOtherComponents()throws Exception{
        for(boolean legacy:new boolean[]{false,true})for(String selected:Arrays.asList(null,"SEXS","CMPLDW","COMPOSITE_ALGEBRAIC","COMPOSITE_STATIC_PORT","COMPOSITE_MOTOR","ALL")){
            var f=network(selected,legacy,false);boolean enabled=Set.of("COMPOSITE_MOTOR","ALL").contains(selected==null?"":selected);assertEquals(enabled?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY,f.model().getMotorImplementation());for(var m:motors(f)){assertEquals(enabled,m instanceof FamilyInductionMotor);if(enabled)assertNull(((FamilyInductionMotor)m).getFamily());}
            assertTrue(JavaFirstCompositeAlgebraicPortIntegrationTest.choice("SEXS",()->JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,0,false,true)));if(enabled)rows(f,legacy,false);
            assertEquals("ALL".equals(selected),f.model().get1PhaseACMotor() instanceof FamilyLd1pac);assertEquals(Set.of("COMPOSITE_STATIC_PORT","ALL").contains(selected==null?"":selected)?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY,f.model().getStaticPortImplementation());
        }
    }
    @ParameterizedTest @CsvSource({"false,0","true,0","false,1","true,1"})
    void selectedMotorsPreserveFlatFaultAndCapacityTraces(boolean legacy,int runtime)throws Exception{
        for(boolean collapsed:new boolean[]{false,true})for(boolean local:new boolean[]{false,true})for(int scenario=0;scenario<3;scenario++)compare(legacy,runtime,collapsed,local,scenario,"COMPOSITE_MOTOR");
    }
    void compare(boolean legacy,int runtime,boolean collapsed,boolean local,int scenario,String choice)throws Exception{
        var n=network(null,legacy,collapsed);var f=network(choice,legacy,collapsed);assertEquals(n.report().countsByStatus(),f.report().countsByStatus());assertEquals(n.report().sourceCountsByModel(),f.report().sourceCountsByModel());
        if(local){for(var m:motors(n))((InductionMotorImpl)m).setLocalIntegrationMaximumStepSec(.00025);for(var m:motors(f))((InductionMotorImpl)m).setLocalIntegrationMaximumStepSec(.00025);}
        assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(n,runtime,scenario!=0,true));assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,runtime,scenario!=0,true));rows(f,legacy,local&&runtime==0);same(n,f);JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);
        double start=n.model().getDStabBus().getVoltageMag(),minimum=start;
        for(int k=0;k<100;k++){
            if(scenario==2&&(k==20||k==70)){double factor=k==20?-.25:-.75;assertEquals(n.model().changeLoad(factor),f.model().changeLoad(factor));}
            double before=n.context().getDynSimuAlgorithm().getSimuTime();assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(n.context().getDynSimuAlgorithm().getSimuTime()>before);try{same(n,f);}catch(AssertionError failure){throw new AssertionError("legacy="+legacy+",runtime="+runtime+",collapsed="+collapsed+",local="+local+",scenario="+scenario+",step="+k,failure);}JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);rows(f,legacy,local&&runtime==0);minimum=Math.min(minimum,n.model().getDStabBus().getVoltageMag());
        }
        if(scenario!=0)assertTrue(minimum<start-.01,"Fault must produce a real voltage dip");if(scenario==2){assertEquals(0,f.model().getRemainingCapacity());assertTrue(f.model().getDStabBus().isActive());for(var m:motors(f))assertFalse(m.isActive());}
    }
    @Test void allChoiceComposesMotorRowsWithOtherSelectedComponents()throws Exception{for(boolean legacy:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++)compare(legacy,runtime,false,false,1,"ALL");}
    static void preparedInitialization(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f,boolean enabled)throws Exception{
        var a=f.context().getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.005);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());var solver=new org.interpss.dstab.algo.DefaultDynamicSimulationSolver(a);solver.setStepSensitiveModelSubstepsEnabled(enabled);a.setSolver(solver);boolean accepted=assertDoesNotThrow(()->{return a.initialization();});assertTrue(accepted);
    }
    @Test void preparedLongerStepsAndDisabledPolicyPreserveMaximumCountsAndReports()throws Exception{
        for(boolean legacy:new boolean[]{false,true})for(boolean enabled:new boolean[]{false,true}){
            var n=network(null,legacy,false);var f=network("COMPOSITE_MOTOR",legacy,false);for(var m:motors(n))((InductionMotorImpl)m).setLocalIntegrationMaximumStepSec(.00025);for(var m:motors(f))((InductionMotorImpl)m).setLocalIntegrationMaximumStepSec(.00025);preparedInitialization(n,enabled);preparedInitialization(f,enabled);rows(f,legacy,true);
            var nr=((org.interpss.dstab.algo.DefaultDynamicSimulationSolver)n.context().getDynSimuAlgorithm().getSolver()).getLocalSubstepPreparationReport();var fr=((org.interpss.dstab.algo.DefaultDynamicSimulationSolver)f.context().getDynSimuAlgorithm().getSolver()).getLocalSubstepPreparationReport();assertEquals(enabled?3:0,nr.size());assertEquals(nr.size(),fr.size());for(int k=0;k<nr.size();k++){assertEquals(nr.get(k).modelId(),fr.get(k).modelId());assertEquals(nr.get(k).localSteps(),fr.get(k).localSteps());assertEquals(nr.get(k).localStepSec(),fr.get(k).localStepSec());}
            for(int k=0;k<3;k++){assertEquals(((InductionMotorImpl)motors(n).get(k)).getLocalIntegrationMaximumStepSec(),((FamilyInductionMotor)motors(f).get(k)).getLocalIntegrationMaximumStepSec());assertEquals(enabled,((FamilyInductionMotor)motors(f).get(k)).isPhysicalIntegrationStepPrepared());}
            same(n,f);for(int step=0;step<20;step++){assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);assertEquals(enabled?5:20,((FamilyInductionMotor)motors(f).get(0)).getFamily().substeps(0));}
        }
    }
    @Test void singleCageCardsRetainExplicitLocalPolicyWhenAutomaticPreparationDoesNotApply()throws Exception{
        for(boolean legacy:new boolean[]{false,true}){
            var n=network(null,legacy,false,true);var f=network("COMPOSITE_MOTOR",legacy,false,true);for(var m:motors(n))((InductionMotorImpl)m).setLocalIntegrationMaximumStepSec(.00025);for(var m:motors(f))((InductionMotorImpl)m).setLocalIntegrationMaximumStepSec(.00025);preparedInitialization(n,true);preparedInitialization(f,true);rows(f,legacy,true);for(var m:motors(f)){assertFalse(m.isTwoAxisModel());assertFalse(((FamilyInductionMotor)m).isPhysicalIntegrationStepPrepared());}same(n,f);for(int step=0;step<20;step++){assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);JavaFirstCompositeDistributionPortIntegrationTest.sameMatrix(n,f);}
        }
    }
    @Test void selectedStaggeredMotorsRejectExplicitlyWithoutFallback()throws Exception{
        for(boolean legacy:new boolean[]{false,true})for(int runtime:new int[]{2,3}){
            var f=network("COMPOSITE_MOTOR",legacy,false);var failure=assertThrows(IllegalArgumentException.class,()->JavaFirstCompositeDistributionPortIntegrationTest.initialize(f,runtime,false,true));assertTrue(failure.getMessage().contains("Unsupported dynamic bus device"));assertEquals(0,f.context().getDynSimuAlgorithm().getSimuTime());for(var m:motors(f))assertInstanceOf(FamilyInductionMotor.class,m);
        }
    }
    static java.util.List<Long> rowValues(FamilyInductionMotor m){
        var f=m.getFamily();var store=f.store();int r=m.getRow();var result=new java.util.ArrayList<Long>();for(var group:new double[][][]{store.p,store.u,store.x,store.x0,store.f0,store.f,store.y,store.lo,store.hi,store.start,store.d,store.u0,store.uPred})if(group!=null)for(var column:group)if(column!=null)result.add(Double.doubleToRawLongBits(column[r]));result.add(Double.doubleToRawLongBits(store.t[r]));result.add((long)store.substeps[r]);result.add(f.stepPending(r)?1L:0L);if(store.u0Valid!=null)result.add(store.u0Valid[r]?1L:0L);return result;
    }
    static Map<String,Object> owned(FamilyInductionMotor m){
        var values=new LinkedHashMap<String,Object>();values.put("row",rowValues(m));values.put("state",m.getIntegrationStates());values.put("history",m.getIntegrationHistories());values.put("observation",m.getStateDerivativeSnapshot());values.put("localSteps",m.getLastLocalIntegrationSteps());values.put("ep",m.getEp());values.put("epp",m.getEpp());values.put("current",m.getIMotor());values.put("norton",m.getNortonCurInj());values.put("power",m.getMotorPower());values.put("load",m.getLoadPQ());values.put("te",m.getTe());values.put("tm",m.getTm());values.put("slip",m.getSlip());values.put("speed",m.getW());return values;
    }
    static class RejectingMotorSolver extends org.interpss.dstab.algo.DefaultDynamicSimulationSolver {
        final String rejectedStage;boolean armed=true,injected,changed;List<FamilyInductionMotor> attached;List<List<Long>> before;
        RejectingMotorSolver(com.interpss.dstab.algo.DynamicSimuAlgorithm algorithm,String stage){super(algorithm);rejectedStage=stage;}
        @Override protected void requireNetworkSolution(double start,double end,String stage)throws com.interpss.dstab.common.DStabSimuException{
            super.requireNetworkSolution(start,end,stage);if(armed&&rejectedStage.equals(stage)){for(int k=0;k<attached.size();k++)changed|=!before.get(k).equals(rowValues(attached.get(k)));armed=false;injected=true;throw new com.interpss.dstab.common.DStabSimuException("deliberate motor trial rejection "+stage);}
        }
    }
    @Test void registeredMotorTrialsRestoreOwnedStateAfterPredictorAndCorrectorNetworkFailures()throws Exception{
        for(boolean legacy:new boolean[]{false,true})for(boolean local:new boolean[]{false,true})for(String stage:List.of("PREDICTOR","CORRECTOR")){
            var f=network("COMPOSITE_MOTOR",legacy,false);if(local)for(var m:motors(f))((FamilyInductionMotor)m).setLocalIntegrationMaximumStepSec(.00025);var a=f.context().getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.001);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());var solver=new RejectingMotorSolver(a,stage);solver.setStepSensitiveModelSubstepsEnabled(!local);a.setSolver(solver);assertTrue(a.initialization());solver.attached=motors(f).stream().map(m->(FamilyInductionMotor)m).toList();solver.before=solver.attached.stream().map(JavaFirstCompositeMotorIntegrationTest::rowValues).toList();var baseline=solver.attached.stream().map(JavaFirstCompositeMotorIntegrationTest::owned).toList();var caches=solver.attached.stream().map(m->m.getStates(null)).toList();var savedCaches=caches.stream().map(HashMap::new).toList();
            var failure=assertThrows(com.interpss.dstab.common.DStabSimuException.class,()->solver.nextStep(0,.001,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER));assertTrue(failure.getMessage().contains("deliberate motor trial rejection"));assertTrue(solver.injected);assertTrue(solver.changed,"A real candidate row must precede the rejection");for(int k=0;k<solver.attached.size();k++){var m=solver.attached.get(k);assertEquals(baseline.get(k),owned(m));assertEquals(savedCaches.get(k),caches.get(k));assertThrows(IllegalStateException.class,m::validatePhysicalStepAcceptance);}
            assertDoesNotThrow(()->solver.nextStep(0,.001,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER));for(var m:solver.attached){assertThrows(IllegalStateException.class,m::validatePhysicalStepAcceptance);assertFalse(m.getFamily().stepPending(m.getRow()));}
        }
    }

    @Test void importedSystemPowerRecordsUseTheReceivedBaseOnBothRuntimes()throws Exception{
        for(double base:new double[]{50,200})for(boolean legacy:new boolean[]{false,true})for(boolean local:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++){
            var n=network(null,legacy,false);var f=network("COMPOSITE_MOTOR",legacy,false);
            for(var fixture:List.of(n,f)){
                fixture.context().getDStabilityNet().setBaseKva(base*1000);
                for(var motor:motors(fixture)){motor.setOutputPowerMVABase(true);if(local)((InductionMotorImpl)motor).setLocalIntegrationMaximumStepSec(.00025);}
                assertTrue(JavaFirstCompositeDistributionPortIntegrationTest.initialize(fixture,runtime,false,true));
            }
            same(n,f);powerRecords(n,f);
            for(int step=0;step<20;step++){
                if(step==5||step==10)for(var fixture:List.of(n,f))for(var motor:motors(fixture))motor.setOutputPowerMVABase(step==10);
                assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);powerRecords(n,f);
            }
        }
    }
    static void powerRecords(JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture n,JavaFirstCompositeAlgebraicPortIntegrationTest.Fixture f){
        for(int k=0;k<3;k++){
            var expected=motors(n).get(k).getStates(null);var actual=motors(f).get(k).getStates(null);
            for(String key:List.of("IndMotorP","IndMotorQ"))assertEquals(Double.doubleToRawLongBits((Double)expected.get(key)),Double.doubleToRawLongBits((Double)actual.get(key)),key);
            assertEquals(new HashMap<>(expected),new HashMap<>(actual));
        }
    }

}
