package com.interpss.dstab.svc;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.svc.family.Svsmo3t2OwnerEquations.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.controller.runtime.IntegrationStateMonitor;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.builder.DStabNetworkBuilder;

/** Exact paired imported physical/MSS trajectories and complete active row-history replay. */
class JavaFirstSvsmo3t2PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    static final Path BASE=Path.of("testData/psse/v33/SVSMO3T2");
    @TempDir Path temp;
        static final Map<String,Integer> SCALARS=Map.ofEntries(Map.entry("scheduledVoltage",0),Map.entry("auxiliarySignal",1),Map.entry("preparedVrefMin",2),Map.entry("preparedVrefMax",3),Map.entry("overvoltageRecoveryStart",4),Map.entry("acceptedCurrent",5),Map.entry("publishedCurrent",6),Map.entry("trialPhysicalCurrent",7),Map.entry("shortTimer",8),Map.entry("unblockTimer",9),Map.entry("overvoltageTimer",10),Map.entry("deadbandTimer",11),Map.entry("integrationTime",19),Map.entry("initialB",22),Map.entry("baseRatio",23),Map.entry("predictorStep",24),Map.entry("localNominalInterval",25),Map.entry("configuredOuterStep",26),Map.entry("localSteps",27),Map.entry("leftSensed",28),Map.entry("leftTerminal",29),Map.entry("sensedInput",30),Map.entry("terminalInput",31),Map.entry("physicalTrialFlags",32),Map.entry("blocked",12),Map.entry("tripped",13),Map.entry("thermalLimited",14),Map.entry("deadbandLocked",15),Map.entry("shortRatingExhausted",16),Map.entry("networkDetached",17),Map.entry("overvoltageRecovery",18),Map.entry("sampledAlgebraicFiring",20),Map.entry("physicalTrialPublished",21),Map.entry("physicalTrialOpen",33),Map.entry("automaticPhysicalTrial",34),Map.entry("localSampledFiring",35),Map.entry("localSampledAdvanced",36),Map.entry("localEventRatesPending",37),Map.entry("localRateHistoryValid",38),Map.entry("configuredStaggered",39),Map.entry("configuredLocalSampling",40),Map.entry("localInputs",41),Map.entry("predictorPending",42),Map.entry("initialized",43));
    static final Map<String,Integer> BANKS=Map.ofEntries(Map.entry("x",-1),Map.entry("start",45),Map.entry("trialBackup",51),Map.entry("rate",57),Map.entry("firstRate",63),Map.entry("physicalTrialCoordinates",69),Map.entry("physicalTrialHistory",99),Map.entry("localPreviousRates",108),Map.entry("localEventLeftRates",114),Map.entry("localStart",120),Map.entry("localFirstRate",126));
    static double cell(FamilySvsmo3t2 f,int i){return f.getFamily().store().d[i][f.getRow()];}
    static void monitor(Object monitor,FamilySvsmo3t2 f,int offset){
        var state=((IntegrationStateMonitor)monitor).valueState();bits(IntegrationStateMonitor.Stage.valueOf(state.stage).ordinal(),cell(f,offset));
        for(int i=0;i<6;i++){assertEquals(state.states[i],Double.doubleToRawLongBits(cell(f,offset+1+i)));assertEquals(state.rates[i],Double.doubleToRawLongBits(cell(f,offset+7+i)));}
    }
    static void storage(Svsmo3t2Model n,FamilySvsmo3t2 f)throws Exception{
        for(var entry:SCALARS.entrySet()){Object v=field(n,entry.getKey());bits(v instanceof Boolean b?b?1:0:((Number)v).doubleValue(),cell(f,entry.getValue()));}
        for(var entry:BANKS.entrySet()){
            var values=(double[])field(n,entry.getKey());if(values==null){assertEquals(0,cell(f,O_LOCAL_HISTORY_ALLOCATED));continue;}
            for(int i=0;i<values.length;i++)bits(values[i],entry.getValue()<0?f.getFamily().store().x[i][f.getRow()]:cell(f,entry.getValue()+i));
        }
        assertEquals(field(n,"localPreviousRates")!=null,cell(f,O_LOCAL_HISTORY_ALLOCATED)!=0);monitor(field(n,"monitor"),f,MONITOR);monitor(field(n,"physicalTrialMonitor"),f,PHYSICAL_MONITOR);
    }
    static void same(Svsmo3t2Model n,FamilySvsmo3t2 f)throws Exception{
        assertEquals(n.getIntegrationStates(),f.getIntegrationStates());assertEquals(n.getNamedStates(),f.getNamedStates());assertEquals(n.getStates(null),f.getStates(null));assertEquals(n.getIntegrationHistories(),f.getIntegrationHistories());assertEquals(n.getStateDerivativeSnapshot(),f.getStateDerivativeSnapshot());
        bits(n.getCurrent(),f.getCurrent());bits(n.getMvarOutput(),f.getMvarOutput());bits(n.getVoltageReference(),f.getVoltageReference());bits(n.getScheduledVoltage(),f.getScheduledVoltage());bits(n.getAvailableCurrentRating(),f.getAvailableCurrentRating());bits(n.getIntegrationTime(),f.getIntegrationTime());assertEquals(n.getOutputObject(),f.getOutputObject());assertEquals(n.getSwitchingNamedStates(),f.getSwitchingNamedStates());assertEquals(n.requiresPhysicalStepTrial(),f.requiresPhysicalStepTrial());assertEquals(n.staggeredLocalStepCount(),f.staggeredLocalStepCount());assertEquals(n.isNonlinearDroopActive(),f.isNonlinearDroopActive());assertEquals(n.isThermalRatingActive(),f.isThermalRatingActive());assertEquals(n.hasAcceptedDerivativeHistoryInvalidation(),f.hasAcceptedDerivativeHistoryInvalidation());for(int i=-1;i<=6;i++)assertEquals(n.isAcceptedDerivativeHistoryInvalidated(i),f.isAcceptedDerivativeHistoryInvalidated(i));storage(n,f);
    }
    static Object field(Object o,String key)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}
    static void bits(double a,double b){assertEquals(Double.doubleToRawLongBits(a),Double.doubleToRawLongBits(b));}
    static Svsmo3t2Model model(com.interpss.simu.SimuContext c){return c.getDStabilityNet().getDStabBus("Bus3").getDynamicBusDeviceList().stream().filter(Svsmo3t2Model.class::isInstance).map(Svsmo3t2Model.class::cast).findFirst().orElseThrow();}
    com.interpss.simu.SimuContext load(boolean selected,Path raw,Path dyr)throws Exception{
        String before=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,selected?"SVSMO3T2":"");return new PSSEMultiFileLoader().loadDStab(raw.toString(),dyr.toString());}
        finally{if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
    }
    static void init(com.interpss.simu.SimuContext c,boolean staggered,int local,double h)throws Exception{
        var net=c.getDStabilityNet();var a=c.getDynSimuAlgorithm();net.setStaticLoadIncludedInYMatrix(true);net.setStaticLoadModel(com.interpss.dstab.StaticLoadModel.CONST_Z);net.setReactiveStaticLoadModel(com.interpss.dstab.StaticLoadModel.CONST_Z);
        a.getAclfAlgorithm().setTolerance(1e-10);a.getAclfAlgorithm().getLfAdjAlgo().setLocalContinuousSvcAsPv(true);a.getAclfAlgorithm().getLfAdjAlgo().getVoltAdjConfig().setAdjTolerance(1e-9);assertTrue(a.getAclfAlgorithm().loadflow());
        model(c).setLocalStepCount(local);a.setSimuStepSec(h);a.setTotalSimuTimeSec(.3);a.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(staggered){var solver=new org.interpss.dstab.algo.StaggeredEulerSolver(a);solver.setNetworkSolutionTolerance(1e-9);a.setSolver(solver);}else a.setSolver(new org.interpss.dstab.algo.DefaultDynamicSimulationSolver(a));assertTrue(a.initialization());
    }
    static void sameNetwork(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b)throws Exception{
        var n=model(a);var f=assertInstanceOf(FamilySvsmo3t2.class,model(b));same(n,f);bits(a.getDynSimuAlgorithm().getSimuTime(),b.getDynSimuAlgorithm().getSimuTime());
        var nc=n.getMssController();var fc=f.getMssController();for(String key:new String[]{"susceptance","openedAt"})assertArrayEquals((double[])field(nc,key),(double[])field(fc,key));assertArrayEquals((boolean[])field(nc,"active"),(boolean[])field(fc,"active"));for(String key:new String[]{"initialized","enabled","sampled","clock","upperStart","lowerStart","breakerStart","pendingDirection","attempts","completed"})assertEquals(field(nc,key),field(fc,key));
        for(int i=1;i<=3;i++){var na=a.getDStabilityNet().getDStabBus("Bus"+i);var fa=b.getDStabilityNet().getDStabBus("Bus"+i);assertEquals(na.getVoltage(),fa.getVoltage());assertEquals(a.getDStabilityNet().getYMatrix().getA(na.getSortNumber(),na.getSortNumber()),b.getDStabilityNet().getYMatrix().getA(fa.getSortNumber(),fa.getSortNumber()));}
    }
    @Test void importedBothRuntimesResolutionsStepsFaultAndMssRetainExactPhysicalAndStoredHistories()throws Exception{
        Path bankRaw=Files.writeString(temp.resolve("bank.raw"),Files.readString(BASE.resolve("smib.raw")).replace("0 / END OF FIXED SHUNT DATA","3,'S0',0,0,1\n0 / END OF FIXED SHUNT DATA"));var records=new StringBuilder();
        for(var record:org.interpss.fadapter.psse.dyr.PsseDyrRecordReader.read(BASE.resolve("smib.dyr"))){var fields=new ArrayList<>(record.fields());if(record.canonicalModelName().equals("SVSMO3T2")){fields.set(0,"'"+fields.get(0)+"'");fields.set(1,"'SVSMO3T2'");fields.set(3,"1");fields.set(6,"3");fields.set(7,"'S0'");fields.set(59,"0");fields.set(60,"0.01");fields.set(61,"0.002");fields.set(62,"-0.1");fields.set(63,"-0.5");}records.append(String.join(" ",fields)).append(" /\n");}Path bankDyr=Files.writeString(temp.resolve("bank.dyr"),records);
        int endpoints=0;boolean operated=false;
        for(boolean mss:new boolean[]{false,true})for(boolean staggered:new boolean[]{false,true})for(int local:new int[]{1,10})for(double h:new double[]{.0005,1./240}){
            var a=load(false,mss?bankRaw:BASE.resolve("smib.raw"),mss?bankDyr:BASE.resolve("smib.dyr"));var b=load(true,mss?bankRaw:BASE.resolve("smib.raw"),mss?bankDyr:BASE.resolve("smib.dyr"));assertEquals(Svsmo3t2Model.class,model(a).getClass());var f=assertInstanceOf(FamilySvsmo3t2.class,model(b));assertEquals(1,f.getFamily().size());assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("SVSMO3T2"));
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){var net=c.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus3",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.8),null,.05,.02),"svc-fault");init(c,staggered,local,h);}sameNetwork(a,b);endpoints++;
            for(int tick=0;tick<(int)Math.round(.3/h);tick++){
                if(tick==(int)Math.round(.1/h)||tick==(int)Math.round(.2/h)){for(var c:new com.interpss.simu.SimuContext[]{a,b}){var m=model(c);m.setScheduledVoltage(m.getScheduledVoltage()+.01);m.setAuxiliarySignal(.005);assertTrue(m.nextStep(0,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,0));if(c.getDynSimuAlgorithm().getSolver() instanceof org.interpss.dstab.algo.StaggeredEulerSolver solver)solver.notifyDiscontinuity();}sameNetwork(a,b);endpoints++;}
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));sameNetwork(a,b);endpoints++;
            }if(mss)operated|=f.getMssController().completionCount()>0;
        }assertEquals(5424,endpoints);assertTrue(operated,"Paired qualification must exercise real bank switching");
    }
    @Test void importedPhysicalTrialAndPendingEventHistoryRestoreBeforeTheSameCorrection()throws Exception{
        for(int local:new int[]{1,10}){
            var a=load(false,BASE.resolve("smib.raw"),BASE.resolve("smib.dyr"));var b=load(true,BASE.resolve("smib.raw"),BASE.resolve("smib.dyr"));init(a,false,local,.0005);init(b,false,local,.0005);var n=model(a);var f=(FamilySvsmo3t2)model(b);
            n.setScheduledVoltage(1.02);f.setScheduledVoltage(1.02);for(var m:new Svsmo3t2Model[]{n,f})assertTrue(m.nextStep(.0005,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,0));sameNetwork(a,b);f.getFamily().checkpoint();
            assertTrue(f.nextStep(.0005,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,1));f.configureFiringIntegration(.001,true,false);assertTrue(f.initStates(f.getDStabBus()));f.setAuxiliarySignal(-.02);f.getFamily().restore();sameNetwork(a,b);
            for(var m:new Svsmo3t2Model[]{n,f})assertTrue(m.nextStep(.0005,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,1));sameNetwork(a,b);
        }
    }
    @Test void builderRetainsMissingInactiveAndDuplicateNamedOwnerPolicies()throws Exception{
        var c=load(true,BASE.resolve("smib.raw"),BASE.resolve("smib.dyr"));var f=(FamilySvsmo3t2)model(c);var builder=new DStabNetworkBuilder(c.getDStabilityNet());String before=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"SVSMO3T2");assertNull(builder.addSvsmo3t2("missing",f.getData()));assertThrows(NullPointerException.class,()->builder.addSvsmo3t2(f.getId(),null));assertThrows(IllegalArgumentException.class,()->builder.addSvsmo3t2(f.getId(),f.getData()));assertEquals(1,f.getFamily().size());assertSame(f,model(c));
            f.getStaticDevice().setStatus(false);assertNull(builder.addSvsmo3t2(f.getId(),f.getData()));f.getStaticDevice().setStatus(true);assertEquals(1,f.getFamily().size());
        }finally{if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
    }
}
