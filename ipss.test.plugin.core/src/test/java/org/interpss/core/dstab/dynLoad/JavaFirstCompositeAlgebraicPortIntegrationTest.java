package org.interpss.core.dstab.dynLoad;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.commons.math3.complex.Complex;
import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.psse.*;
import org.interpss.fadapter.psse.dyr.*;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.dynLoad.CompositeAlgebraicLoad;
import com.interpss.dstab.dynLoad.family.FamilyCompositeAlgebraicLoad;
import com.interpss.dstab.dynLoad.impl.Cmldznu2Model;

/** Imported parent scope, concrete port ownership and complete retained-runtime comparisons. */
class JavaFirstCompositeAlgebraicPortIntegrationTest extends CorePluginTestSetup {
    static final Path CASE=Path.of("testData/adpter/psse/v33/HspModels");
    @TempDir Path temp;
    interface Work<T>{T run()throws Exception;}
    static <T>T choice(String value,Work<T> work)throws Exception {
        String old=System.getProperty(DynModelSelector.PROPERTY);
        try{if(value==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,value);return work.run();}
        finally{if(old==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,old);}
    }
    String records(boolean legacy,int profile)throws Exception {
        String[] parts=Files.readString(CASE.resolve(legacy?"cmldblu1-mixed.dyr":"cmldznu2.dyr")).split("/",3);
        String[] tokens=parts[2].replace('/',' ').strip().split("\\s+");int start=legacy?11:13;
        double[] c=new double[legacy?132:133];for(int k=0;k<c.length;k++)c[k]=Double.parseDouble(tokens[start+k]);
        if(profile!=0){Arrays.fill(c,18,22,0);c[22]=.3;}
        if(profile==1){c[1]=c[2]=c[3]=c[5]=0;}
        if(profile==2){c[8]=1;c[14]=.002;c[15]=.003;}
        if(profile==3)c[5]=0;
        return parts[0]+"/"+parts[1]+"/\n"+(legacy?"2 'USRLOD' '1' 'CMLDBLU1' 12 1 0 132 27 146 48 ":"1 'USRLOD' '*' 'CMLDZNU2' 12 3 2 133 27 146 48 0 0 ")
                +Arrays.stream(c).mapToObj(Double::toString).collect(Collectors.joining(" "))+" /\n";
    }
    Path file(String text)throws Exception{var p=Files.createTempFile(temp,"composite-",".dyr");Files.writeString(p,text);return p;}
    record Fixture(com.interpss.simu.SimuContext context,DynamicModelImportReport report){
        Cmldznu2Model model(){return (Cmldznu2Model)context.getDStabilityNet().getDStabBus("Bus2").getInfoOnlyDynModel();}
    }
    Fixture network(String selected,boolean legacy,int profile)throws Exception {
        String text=records(legacy,profile);return choice(selected,()->{
            var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);
            var c=reader.loadDStab(CASE.resolve("load-network.raw").toString(),file(text).toString());
            assertTrue(reader.getLastDynamicImportReport().isStrictlyComplete());return new Fixture(c,reader.getLastDynamicImportReport());
        });
    }
    static void initialize(Fixture f,int runtime,boolean fault)throws Exception {
        assertTrue(initializeReport(f,runtime,fault,true));
    }
    static boolean initializeReport(Fixture f,int runtime,boolean fault,boolean prepareTapParent)throws Exception {
        var a=f.context.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.001);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(runtime==0)a.setSolver(new com.interpss.dstab.algo.defaultImpl.DStabSolverImpl(a));
        if(runtime==2)a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));
        if(fault)f.context.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",f.context.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.03,.02),"composite-algebraic-port-fault");
        // The retained tap's receiving query precedes Core's ordinary parent-cache initialization.
        // Establish that explicit fixture prerequisite on both sides; test the unprepared rejection separately.
        if(prepareTapParent&&f.model().getData().value(8)==1){var bus=f.model().getDStabBus();bus.setInitLoad(new Complex(bus.getLoadP(),bus.getLoadQ()));}
        return a.initialization();
    }
    static CompositeAlgebraicLoad leaf(Fixture f,String suffix){return (CompositeAlgebraicLoad)f.model().getLoadBus().getDynLoadModelList().stream().filter(x->x.getId().endsWith("_"+suffix)).findFirst().orElseThrow();}
    static void same(Fixture a,Fixture b){
        assertEquals(a.context.getDynSimuAlgorithm().getSimuTime(),b.context.getDynSimuAlgorithm().getSimuTime());
        assertEquals(a.model().getNamedStates(),b.model().getNamedStates());assertEquals(a.model().getRemainingCapacity(),b.model().getRemainingCapacity());assertEquals(a.model().getTargetLoadIds(),b.model().getTargetLoadIds());
        var an=a.context.getDStabilityNet();var bn=b.context.getDStabilityNet();assertEquals(an.getBusList().size(),bn.getBusList().size());assertEquals(an.getBranchList().size(),bn.getBranchList().size());
        for(var bus:an.getBusList()) {
            var other=bn.getDStabBus(bus.getId());assertEquals(bus.isActive(),other.isActive());assertEquals(bus.getVoltage(),other.getVoltage(),bus.getId());assertEquals(bus.getFreq(),other.getFreq());assertEquals(bus.getLoadP(),other.getLoadP());assertEquals(bus.getLoadQ(),other.getLoadQ());assertEquals(bus.getShuntY(),other.getShuntY());
            if(bus.getDynLoadModelList()!=null){assertEquals(bus.getDynLoadModelList().size(),other.getDynLoadModelList().size());for(int k=0;k<bus.getDynLoadModelList().size();k++){
                var x=bus.getDynLoadModelList().get(k);var y=other.getDynLoadModelList().get(k);assertEquals(x.getId(),y.getId());assertEquals(x.isActive(),y.isActive());assertEquals(x.getLoadPercent(),y.getLoadPercent());assertEquals(x.getMvaBase(),y.getMvaBase());assertEquals(x.getAccumulatedLoadChangeFactor(),y.getAccumulatedLoadChangeFactor());assertEquals(x.getInitLoadPQ(),y.getInitLoadPQ());assertEquals(x.getLoadPQ(),y.getLoadPQ());assertEquals(x.getEquivY(),y.getEquivY());assertEquals(x.getStates(null),y.getStates(null));
                if(x instanceof ICMLStateProvider n)assertEquals(n.getNamedStates(),((ICMLStateProvider)y).getNamedStates());
                if(x instanceof IntegrationStateAccess n){var f=(IntegrationStateAccess)y;assertEquals(n.getIntegrationStates(),f.getIntegrationStates());assertEquals(n.getIntegrationHistories(),f.getIntegrationHistories());}
                assertEquals(x.getNortonCurInj(),y.getNortonCurInj());
            }}
            for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof com.interpss.dstab.mach.Machine m){var n=(com.interpss.dstab.mach.Machine)((com.interpss.dstab.DStabGen)other.getContributeGen(gen.getId())).getDynamicGenDevice();assertEquals(m.getAngle(),n.getAngle());assertEquals(m.getSpeed(),n.getSpeed());assertEquals(m.getPe(),n.getPe());assertEquals(m.getPm(),n.getPm());assertEquals(m.getEfd(),n.getEfd());assertEquals(m.getIgen(),n.getIgen());}
        }
        for(int k=0;k<an.getBranchList().size();k++){var x=an.getBranchList().get(k);var y=bn.getBranchList().get(k);assertEquals(x.isActive(),y.isActive());assertEquals(x.getZ(),y.getZ());assertEquals(x.getFromTurnRatio(),y.getFromTurnRatio());assertEquals(x.getToTurnRatio(),y.getToTurnRatio());}
    }
    void pair(boolean legacy,int profile,int runtime,boolean fault,boolean changes)throws Exception {
        var n=network(null,legacy,profile);var f=network("COMPOSITE_ALGEBRAIC",legacy,profile);assertEquals(n.report.countsByStatus(),f.report.countsByStatus());assertEquals(n.report.sourceCountsByModel(),f.report.sourceCountsByModel());
        initialize(n,runtime,fault);initialize(f,runtime,fault);assertInstanceOf(FamilyCompositeAlgebraicLoad.class,leaf(f,"E"));
        if(!legacy||profile==0)assertInstanceOf(FamilyCompositeAlgebraicLoad.class,leaf(f,"S"));else assertEquals(leaf(n,"S").getClass(),leaf(f,"S").getClass());
        same(n,f);double start=n.model().getDStabBus().getVoltageMag(),movement=0;
        double initialTap=profile==2?f.model().getDistributionTransformer().getToTurnRatio():0,tapMovement=0;
        for(int k=0;k<100;k++) {
            if(changes&&(k==20||k==70)){double factor=k==20?-.25:-.75;assertTrue(n.model().changeLoad(factor));assertTrue(f.model().changeLoad(factor));}
            assertTrue(n.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context.getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);
            movement=Math.max(movement,Math.abs(n.model().getDStabBus().getVoltageMag()-start));
            if(profile==2)tapMovement=Math.max(tapMovement,Math.abs(f.model().getDistributionTransformer().getToTurnRatio()-initialTap));
        }
        if(fault&&!changes)assertTrue(movement>1e-5,"Fault must move parent voltage");
        if(profile==2){assertTrue(tapMovement>0,"Enabled tap must move");assertEquals(.1,f.model().getNamedState("LTC.Time"),1e-12);}
        if(changes){assertEquals(0,f.model().getRemainingCapacity());assertTrue(f.model().getDStabBus().isActive());for(var x:f.model().getLoadBus().getDynLoadModelList())assertFalse(x.isActive());}
    }
    @Test void bothDialectsRetainCompleteMixedFlatFaultAndMotorTracesAcrossAllRuntimes()throws Exception {
        for(boolean legacy:new boolean[]{false,true})for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})pair(legacy,0,runtime,fault,false);
    }
    @Test void collapsedAndPartlyCollapsedStaticPortsKeepCompletePreparedElectronicTraces()throws Exception {
        for(int profile:new int[]{1,3})for(int runtime=0;runtime<3;runtime++)pair(true,profile,runtime,true,false);
    }
    @Test void distributionTapAndElectronicLeavesRetainTheirOwnAcceptedEpochs()throws Exception {
        for(boolean legacy:new boolean[]{false,true})for(int runtime=0;runtime<3;runtime++)pair(legacy,2,runtime,true,false);
    }
    @Test void unpreparedTapParentRetainsTheNativeReceivingRejection()throws Exception {
        var n=network(null,false,2);var f=network("COMPOSITE_ALGEBRAIC",false,2);
        assertFalse(initializeReport(n,0,false,false));assertFalse(initializeReport(f,0,false,false));
        assertFalse(n.context.getDStabilityNet().isDStabNetInitialized());assertFalse(f.context.getDStabilityNet().isDStabNetInitialized());
        assertEquals(n.model().getNamedStates(),f.model().getNamedStates());
    }
    @Test void parentCapacityScalingAndFullTripOwnTheSelectedLeavesWithoutDisconnectingParent()throws Exception {
        for(int profile:new int[]{0,1})for(int runtime=0;runtime<3;runtime++)pair(true,profile,runtime,true,true);
    }
    @Test void exactKeysAndAllAreCapturedAtImportWithoutSelectingUnrelatedRoots()throws Exception {
        for(String selected:Arrays.asList(null,"SEXS","CMLDZNU2_ALGEBRAIC","LEGACY_STATIC","COMPOSITE_ALGEBRAIC","ALL")) {
            var f=network(selected,true,0);initialize(f,1,false);
            assertEquals(Set.of("LEGACY_STATIC","COMPOSITE_ALGEBRAIC","ALL").contains(selected==null?"":selected),leaf(f,"S") instanceof FamilyCompositeAlgebraicLoad);
            assertEquals(Set.of("CMLDZNU2_ALGEBRAIC","COMPOSITE_ALGEBRAIC","ALL").contains(selected==null?"":selected),leaf(f,"E") instanceof FamilyCompositeAlgebraicLoad);
            assertEquals("com.interpss.dstab.dynLoad.impl.Cmldblu1Model",f.model().getClass().getName());
        }
    }
    @Test void selectedSchemaAndAllocationFailuresKeepNativeRejectionAndNoFamilyRows()throws Exception {
        for(boolean legacy:new boolean[]{false,true}) {
            String good=records(legacy,0);String[] parts=good.split("/",3);String body=parts[2].strip();String[] tokens=body.replace('/',' ').strip().split("\\s+");int constant=legacy?11:13;
            var variants=new ArrayList<String>();variants.add(String.join(" ",Arrays.copyOf(tokens,tokens.length-1))+" /\n");
            var wrong=tokens.clone();wrong[constant]="NaN";variants.add(String.join(" ",wrong)+" /\n");wrong=tokens.clone();wrong[4]="99";variants.add(String.join(" ",wrong)+" /\n");
            for(String bad:variants){Map<?,?> baseline=null;for(String selected:Arrays.asList(null,"COMPOSITE_ALGEBRAIC")){
                var f=choice(selected,()->{var reader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);var c=reader.loadDStab(CASE.resolve("load-network.raw").toString(),file(parts[0]+"/"+parts[1]+"/\n"+bad).toString());return new Fixture(c,reader.getLastDynamicImportReport());});
                if(baseline==null)baseline=f.report.countsByStatus();else assertEquals(baseline,f.report.countsByStatus());assertFalse(f.report.isStrictlyComplete());assertNull(f.context.getDStabilityNet().getDStabBus("Bus2").getInfoOnlyDynModel());assertTrue(FamilyRegistry.of(f.context.getDStabilityNet()).families().isEmpty());
            }}
        }
    }
}
