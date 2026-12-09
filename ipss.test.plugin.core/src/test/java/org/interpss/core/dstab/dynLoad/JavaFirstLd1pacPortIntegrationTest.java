package org.interpss.core.dstab.dynLoad;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.psse.*;
import org.interpss.fadapter.psse.dyr.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import com.interpss.simu.SimuContext;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.dynLoad.CompressorLoad;
import com.interpss.dstab.dynLoad.family.FamilyLd1pac;
import com.interpss.dstab.dynLoad.impl.LD1PACImpl;

/** Imported compressor policy/ownership and complete retained-runtime network comparisons. */
class JavaFirstLd1pacPortIntegrationTest extends CorePluginTestSetup {
    static final Path CASE=Path.of("testData/adpter/psse/v33/HspModels");
    static final Path DYR=Path.of("testData/reference-fixtures/compressor-current/acmtblu1.dyr");
    @TempDir Path temp;
    record Fixture(SimuContext context,DynamicModelImportReport report){
        CompressorLoad motor(){return (CompressorLoad)context.getDStabilityNet().getDStabBus("Bus2").getDynLoadModelList().getFirst();}
    }
    Fixture load(String selected,String dyr,String raw)throws Exception {
        return JavaFirstCompositeAlgebraicPortIntegrationTest.choice(selected,()->{
            Path r=Files.createTempFile(temp,"compressor-",".raw"),d=Files.createTempFile(temp,"compressor-",".dyr");Files.writeString(r,raw);Files.writeString(d,dyr);
            var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setIgnoreMissingHosts(false);var context=reader.loadDStab(r.toString(),d.toString());return new Fixture(context,reader.getLastDynamicImportReport());
        });
    }
    @Test void canonicalAndRecordSelectionsPreserveEveryConstantAllocationAndPolicy()throws Exception {
        String dyr=Files.readString(DYR),raw=Files.readString(CASE.resolve("load-network.raw"));var baseline=load(null,dyr,raw);assertTrue(baseline.report.isStrictlyComplete());assertInstanceOf(LD1PACImpl.class,baseline.motor());
        for(String selected:new String[]{"ACMTBLU1","LD1PAC"}){
            var f=load(selected,dyr,raw);var model=assertInstanceOf(FamilyLd1pac.class,f.motor());assertEquals(baseline.report.countsByStatus(),f.report.countsByStatus());assertEquals(baseline.report.sourceCountsByModel(),f.report.sourceCountsByModel());
            for(var method:com.interpss.dstab.dynLoad.LD1PAC.class.getDeclaredMethods())if(method.getName().startsWith("get")&&method.getParameterCount()==0)assertEquals(method.invoke(baseline.motor()),method.invoke(model),method.getName());
            assertSame(f.context.getDStabilityNet().getDStabBus("Bus2").getContributeLoad("1"),model.getParentLoad());assertEquals(CompressorLoad.Characteristic.LEGACY_COMPOSITE,model.getCharacteristic());assertEquals(FamilyLd1pac.FrequencyInputMode.TERMINAL_PHASE_BINARY32,model.getFrequencyInputMode());assertEquals(FamilyLd1pac.ElectricalInputMode.ACCEPTED_ENDPOINT,model.getElectricalInputMode());assertEquals(FamilyLd1pac.AcceptedTimerPrecision.BINARY32,model.getAcceptedTimerPrecision());assertTrue(FamilyRegistry.of(f.context.getDStabilityNet()).families().isEmpty());
        }
    }
    @Test void malformedSelectedRecordsCannotAttachPartialModelsOrRegisterRows()throws Exception {
        String dyr=Files.readString(DYR),raw=Files.readString(CASE.resolve("load-network.raw"));
        for(String kind:new String[]{"short","long","allocation","missing","nonfinite"}){
            String changed=switch(kind){case "short"->dyr.replace("0.035 0 0.12 /","0.035 0 /");case "long"->dyr.replace("0.035 0 0.12 /","0.035 0 0.12 7 /");case "allocation"->dyr.replace("35 9 29 16","35 9 29 17");case "missing"->dyr.replace("'USRLOD' '1'","'USRLOD' '9'");default->dyr.replace("0.82 0.95","NaN 0.95");};assertNotEquals(dyr,changed);
            var f=load("LD1PAC",changed,raw);assertFalse(f.report.isStrictlyComplete(),kind);assertTrue(f.context.getDStabilityNet().getDStabBus("Bus2").getDynLoadModelList().isEmpty());assertTrue(FamilyRegistry.of(f.context.getDStabilityNet()).families().isEmpty());
        }
    }
    static void initialize(Fixture f,int runtime,boolean fault)throws Exception {
        var a=f.context.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.001);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(runtime==0)a.setSolver(new com.interpss.dstab.algo.defaultImpl.DStabSolverImpl(a));
        if(runtime==1)a.setSolver(new org.interpss.dstab.algo.DefaultDynamicSimulationSolver(a));
        if(runtime==2)a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));
        if(runtime==3)a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));
        if(fault)f.context.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",f.context.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.03,.02),"compressor-port-fault");assertTrue(a.initialization());
    }
    static void same(Fixture a,Fixture b){
        assertEquals(a.context.getDynSimuAlgorithm().getSimuTime(),b.context.getDynSimuAlgorithm().getSimuTime());var an=a.context.getDStabilityNet();var bn=b.context.getDStabilityNet();assertEquals(an.getBusList().size(),bn.getBusList().size());assertEquals(an.getBranchList().size(),bn.getBranchList().size());
        for(var bus:an.getBusList()){
            var other=bn.getDStabBus(bus.getId());assertEquals(bus.getVoltage(),other.getVoltage(),bus.getId());assertEquals(bus.getFreq(),other.getFreq());assertEquals(bus.isActive(),other.isActive());assertEquals(bus.getLoadP(),other.getLoadP());assertEquals(bus.getLoadQ(),other.getLoadQ());assertEquals(bus.getShuntY(),other.getShuntY());
            if(bus.getDynLoadModelList()!=null){assertEquals(bus.getDynLoadModelList().size(),other.getDynLoadModelList().size());for(int k=0;k<bus.getDynLoadModelList().size();k++){
                var x=bus.getDynLoadModelList().get(k);var y=other.getDynLoadModelList().get(k);assertEquals(x.getId(),y.getId());assertEquals(x.isActive(),y.isActive());assertEquals(x.getLoadPercent(),y.getLoadPercent());assertEquals(x.getMvaBase(),y.getMvaBase());assertEquals(x.getAccumulatedLoadChangeFactor(),y.getAccumulatedLoadChangeFactor());assertEquals(x.getInitLoadPQ(),y.getInitLoadPQ());assertEquals(x.getLoadPQ(),y.getLoadPQ());assertEquals(x.getEquivY(),y.getEquivY());assertEquals(x.getStates(null),y.getStates(null));
                if(x instanceof ICMLStateProvider s)assertEquals(s.getNamedStates(),((ICMLStateProvider)y).getNamedStates());if(x instanceof IntegrationStateAccess s){assertEquals(s.getIntegrationStates(),((IntegrationStateAccess)y).getIntegrationStates());assertEquals(s.getIntegrationHistories(),((IntegrationStateAccess)y).getIntegrationHistories());assertEquals(s.getStateDerivativeSnapshot(),((IntegrationStateAccess)y).getStateDerivativeSnapshot());}assertEquals(x.getNortonCurInj(),y.getNortonCurInj());
            }}
            for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof com.interpss.dstab.mach.Machine m){var n=(com.interpss.dstab.mach.Machine)((com.interpss.dstab.DStabGen)other.getContributeGen(gen.getId())).getDynamicGenDevice();assertEquals(m.getAngle(),n.getAngle());assertEquals(m.getSpeed(),n.getSpeed());assertEquals(m.getPe(),n.getPe());assertEquals(m.getPm(),n.getPm());assertEquals(m.getEfd(),n.getEfd());assertEquals(m.getIgen(),n.getIgen());}
        }
        for(int k=0;k<an.getBranchList().size();k++){var x=an.getBranchList().get(k);var y=bn.getBranchList().get(k);assertEquals(x.isActive(),y.isActive());assertEquals(x.getZ(),y.getZ());assertEquals(x.getFromTurnRatio(),y.getFromTurnRatio());assertEquals(x.getToTurnRatio(),y.getToTurnRatio());}
    }
    @ParameterizedTest @ValueSource(ints={0,1,2,3})
    void importedCompressorMatchesEveryPhysicalEndpointThroughFaultAndLoadChanges(int runtime)throws Exception {
        String dyr=Files.readString(DYR),raw=Files.readString(CASE.resolve("load-network.raw"));
        for(boolean fault:new boolean[]{false,true}){
            var n=load(null,dyr,raw);var f=load("LD1PAC",dyr,raw);assertTrue(n.report.isStrictlyComplete());assertTrue(f.report.isStrictlyComplete());initialize(n,runtime,fault);initialize(f,runtime,fault);var family=assertInstanceOf(FamilyLd1pac.class,f.motor());assertEquals(-1,family.getFamily().store().bus[0][family.getRow()]);same(n,f);double initial=n.motor().getDStabBus().getVoltageMag(),movement=0,eventMinimum=Double.POSITIVE_INFINITY;
            for(int k=0;k<100;k++){
                if(k==20||k==70){double factor=k==20?-.25:-.75;assertTrue(n.motor().changeLoad(factor));assertTrue(f.motor().changeLoad(factor));}
                double before=n.context.getDynSimuAlgorithm().getSimuTime();assertTrue(n.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context.getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);double time=n.context.getDynSimuAlgorithm().getSimuTime();assertTrue(time>before);movement=Math.max(movement,Math.abs(n.motor().getDStabBus().getVoltageMag()-initial));if(time>=.03&&time<=.05)eventMinimum=Math.min(eventMinimum,n.motor().getDStabBus().getVoltageMag());
            }
            if(fault){assertTrue(movement>1e-5);assertTrue(eventMinimum<initial-.01,"Fault window must contain a voltage dip");assertEquals(runtime==0?0.:1.,((IntegrationStateAccess)f.motor()).getIntegrationHistories().get("FrequencyEventSeen"));}
        }
    }
    @Test void importedCoreCompositesKeepCompleteRetainedNetworkAndParentHistories()throws Exception {
        var helper=new JavaFirstCompositeAlgebraicPortIntegrationTest();helper.temp=temp;
        for(boolean legacy:new boolean[]{false,true})for(int runtime:new int[]{0,2}){
            var n=helper.network(null,legacy,0);var f=helper.network("LD1PAC",legacy,0);assertEquals(n.report().countsByStatus(),f.report().countsByStatus());JavaFirstCompositeAlgebraicPortIntegrationTest.initialize(n,runtime,true);JavaFirstCompositeAlgebraicPortIntegrationTest.initialize(f,runtime,true);assertInstanceOf(FamilyLd1pac.class,f.model().get1PhaseACMotor());JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);
            for(int k=0;k<100;k++){
                if(k==20||k==70){double factor=k==20?-.25:-.75;assertTrue(n.model().changeLoad(factor));assertTrue(f.model().changeLoad(factor));}
                assertTrue(n.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context().getDynSimuAlgorithm().solveDEqnStep(true));JavaFirstCompositeAlgebraicPortIntegrationTest.same(n,f);
            }
        }
    }
}
