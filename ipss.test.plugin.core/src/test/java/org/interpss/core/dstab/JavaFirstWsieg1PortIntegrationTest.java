package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PsseGovernorBsgProcessor;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor;
import com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Models;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.controller.runtime.StaggeredEulerParticipant;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.MachineController;

/** Exact imported records, one shared state owner, and the affected adapter consumers. */
class JavaFirstWsieg1PortIntegrationTest {
    private static final Path ROOT=Path.of("testData/adpter/psse/v33/HspModels");
    @TempDir Path temporary;

    private com.interpss.simu.SimuContext load(String profile,boolean lower)throws Exception {
        IpssCorePlugin.init();
        Path raw=ROOT.resolve(profile.equals("dual")?"dual-network.raw":"network.raw");
        Path dyr=ROOT.resolve(profile.equals("standard")?"wsieg1.dyr":"wsieg1-"+profile+".dyr");
        if(lower){Path copy=Files.createTempFile(temporary,"wsieg1-",".dyr");Files.writeString(copy,Files.readString(dyr).replace("'WSIEG1'","'wsieg1'"));dyr=copy;}
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(raw.toString(),dyr.toString());
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertInstanceOf(Wsieg1Governor.class,context.getDStabilityNet().getMachine("Bus1-mach1").getGovernor());
        return context;
    }

    /** Receiving metadata stays on physical devices; the optional LP device owns no row. */
    private static void replace(Machine m,boolean family,int profile) {
        var source=(Wsieg1Governor)m.getGovernor();
        var secondary=source.getSecondaryMachine();
        var oldChild=secondary==null?null:secondary.getGovernor();
        double[] constants=source.getConstants();
        if(profile==1)for(int i:new int[]{1,2,8,11,14,17})constants[i]=0;
        if(profile==2)for(int i:new int[]{1,8,11,14,17})constants[i]=.0001;
        if(profile==3){constants[20]=.001;constants[21]=.0005;constants[22]=.001;constants[23]=3;}
        if(profile==4){constants[6]=0;constants[7]=.4;constants[33]=3;}
        if(oldChild!=null)secondary.getControllerList().remove(oldChild);
        m.getControllerList().remove(source);
        var selector=DynModelSelector.legacy();
        if(family)selector.use("WSIEG1",DynModelSelector.Implementation.FAMILY);
        var c=(MachineController)Wsieg1Models.install(selector,source.getId(),constants,m);
        c.setName(source.getName());c.setCategory(source.getCategory());c.setStatus(source.isActive());
        assertSame(c,m.getGovernor());
        if(secondary!=null){
            if(c instanceof Wsieg1Governor g)g.attachSecondaryShaft(secondary);else ((Wsieg1Models.Controller)c).attachSecondaryShaft(secondary);
            var child=secondary.getGovernor();child.setId(oldChild.getId());child.setName(oldChild.getName());child.setCategory(oldChild.getCategory());child.setStatus(oldChild.isActive());
            assertEquals(0,((StaggeredEulerParticipant)child).staggeredStateCount());
            assertSame(c,family?Wsieg1Models.sharedOwner(child):Wsieg1Governor.sharedOwner(child));
        }
        if(family){var g=(Wsieg1Models.Controller)c;assertEquals(1,g.getFamily().size());assertEquals(6,g.staggeredStateCount());}
    }

    private static double ref(MachineController c){return c instanceof Wsieg1Governor g?g.getRefPoint():((Wsieg1Models.Controller)c).getRefPoint();}
    private static void event(MachineController c,double value){if(c instanceof Wsieg1Governor g)g.applyReferenceEvent(value);else ((Wsieg1Models.Controller)c).applyReferenceEvent(value);}
    private static void cap(MachineController c,double value){if(c instanceof Wsieg1Governor g)g.applyInitialUpperTravelLimit(value);else ((Wsieg1Models.Controller)c).applyInitialUpperTravelLimit(value);}

    private List<Map<String,Double>> run(boolean family,String profile,int solver,boolean fault,int variant,boolean companion)throws Exception {
        var context=load(profile,false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");replace(m,family,variant);
        if(companion)new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());
        if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(solver==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");
        assertTrue(algo.initialization());double initial=ref(m.getGovernor());var rows=new ArrayList<Map<String,Double>>();rows.add(sample(net));
        for(int n=0;n<200;n++){
            if(n==30||n==110){event(m.getGovernor(),initial+(n==30?.02:-.01));event(m.getGovernor(),initial+(n==30?.021:-.011));}
            assertTrue(algo.solveDEqnStep(true));rows.add(sample(net));
        }
        assertNotEquals(rows.getFirst().get("Bus1-mach1.raw.54"),rows.getLast().get("Bus1-mach1.raw.54"));
        return rows;
    }

    private static Map<String,Double> sample(com.interpss.dstab.BaseDStabNetwork<?,?> net)throws Exception {
        var values=new LinkedHashMap<String,Double>();
        for(var bus:net.getBusList()){
            values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".freq",bus.getFreq());
            for(var generator:bus.getContributeGenList())if(generator.getDynamicGenDevice() instanceof Machine m){
                String key=m.getId()+".";values.put(key+"Pm",m.getPm());values.put(key+"Pe",m.getPe());values.put(key+"speed",m.getSpeed());values.put(key+"angle",m.getAngle());values.put(key+"Efd",m.getEfd());
                var c=m.getGovernor();if(c==null)continue;
                ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put(key+"named."+k,v));
                c.getStates(m,null).forEach((k,v)->values.put(key+"recorded."+k,((Number)v).doubleValue()));
                if(c instanceof IntegrationStateAccess access){
                    access.getIntegrationStates().forEach((k,v)->values.put(key+"integrated."+k,v));access.getIntegrationHistories().forEach((k,v)->values.put(key+"history."+k,v));
                    var monitor=access.getStateDerivativeSnapshot();values.put(key+"stage",(double)monitor.stage().ordinal());
                    double[] raw=raw(c);for(int i=0;i<raw.length;i++)values.put(key+"raw."+i,raw[i]);
                }
            }
            for(var device:bus.getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController c)c.getNamedStates().forEach((k,v)->values.put(bus.getId()+".LCFB1."+k,v));
        }
        return Map.copyOf(values);
    }

    private static double[] raw(MachineController c)throws Exception{
        if(c instanceof Wsieg1Models.Controller g)return g.getRawStateSnapshot();var type=Wsieg1Governor.class;double[] v=new double[92];String[] arrays={"x","old","d0","d1","trial","referenceLeftRates"};for(int k=0;k<6;k++){var field=type.getDeclaredField(arrays[k]);field.setAccessible(true);System.arraycopy((double[])field.get(c),0,v,6*k,6);}for(int k=0;k<2;k++){var field=type.getDeclaredField(k==0?"curveX":"curveY");field.setAccessible(true);System.arraycopy((double[])field.get(c),0,v,36+5*k,5);}var field=type.getDeclaredField("turbineTimes");field.setAccessible(true);System.arraycopy((double[])field.get(c),0,v,46,4);
        String[] names={"speedTime","integrationStep","points","mode","reference","lower","upper","gateMemory","initialized","predicted","predictorStep","staggeredEvaluationCount","referenceRevision","referenceJumpPending","initialReference","backlashInputMemory","initialValveLimitMismatch","secondaryScale","initialTurbinePower","secondaryInitialPower","primaryInitializationPending","secondaryInitializationPending","secondaryScaleReady","disconnectedPublication","heldPrimaryOutput","heldSecondaryOutput","heldSpeedInput","heldValveOutput","heldPublishedSpeedState"};for(int i=0;i<names.length;i++){field=type.getDeclaredField(names[i]);field.setAccessible(true);Object value=field.get(c);v[50+i]=value instanceof Boolean b?(b?1:0):((Number)value).doubleValue();}
        field=type.getDeclaredField("monitor");field.setAccessible(true);Object monitor=field.get(c);for(int i=0;i<3;i++){var member=monitor.getClass().getDeclaredField(new String[]{"stage","states","rates"}[i]);member.setAccessible(true);if(i==0)v[79]=((Enum<?>)member.get(monitor)).ordinal();else System.arraycopy((double[])member.get(monitor),0,v,i==1?80:86,6);}return v;
    }

    @Test void exactRecordCardinalityAndCaseHandlingKeepNativeDefault()throws Exception {
        assertEquals(36,DynamicModelCatalog.find("WSIEG1").orElseThrow().parameterCount());
        for(boolean lower:new boolean[]{false,true})for(String profile:new String[]{"standard","dual","curve","unused-lp"}){
            var m=load(profile,lower).getDStabilityNet().getMachine("Bus1-mach1");var nativeGovernor=(Wsieg1Governor)m.getGovernor();
            assertEquals(34,nativeGovernor.getConstants().length);assertEquals("WSIEG1",nativeGovernor.getName());
        }
    }

    @Test void importedSingleAndSplitShaftCasesMatchAllThreeSolvers()throws Exception {
        for(String profile:new String[]{"standard","dual","curve","unused-lp"})for(int solver=0;solver<3;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,profile,solver,fault,0,false),run(true,profile,solver,fault,0,false));
    }

    @Test void bypassDeadbandAndLimitProfilesKeepCompleteHistories()throws Exception {
        for(int variant=1;variant<=4;variant++)for(int solver=0;solver<3;solver++)assertEquals(run(false,"dual",solver,true,variant,false),run(true,"dual",solver,true,variant,false));
    }

    @Test void lcfb1CompanionRetainsPrimaryReferenceAndBothShaftOutputs()throws Exception {
        for(String profile:new String[]{"standard","dual"})for(int solver=0;solver<3;solver++)assertEquals(run(false,profile,solver,true,0,true),run(true,profile,solver,true,0,true));
    }

    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,boolean pair,int variant,boolean inactive)throws Exception {
        var context=load(pair?"dual":"standard",false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");replace(m,family,variant);if(inactive)m.getGovernor().setStatus(false);
        return org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);
    }
    @Test void validatorKeepsPrimaryAndPassiveIdentityAndInactivePolicy()throws Exception {
        for(boolean pair:new boolean[]{false,true})for(int variant=0;variant<=4;variant++)for(boolean inactive:new boolean[]{false,true})assertEquals(validation(false,pair,variant,inactive),validation(true,pair,variant,inactive));
    }

    private List<PsseGovernorBsgProcessor.Entry> policy(boolean family,boolean pair,int code,boolean unchanged,boolean reverse)throws Exception {
        var context=load(pair?"dual":"standard",false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");replace(m,family,0);
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());
        if(unchanged)cap(m.getGovernor(),raw(m.getGovernor())[1]);
        var before=raw(m.getGovernor());Path file=temporary.resolve("policy.bsg");
        String first="1, 'RENEWABLE PLANT', 230, '1', "+code+"\n";
        String second=pair?"2, 'PLANT POI', 230, '1', "+code+"\n":first;
        Files.writeString(file,reverse?second+first:first+second);
        var report=PsseGovernorBsgProcessor.apply(net,PsseGovernorBsgProcessor.read(file));var after=raw(m.getGovernor());after[56]=before[56];assertArrayEquals(before,after);
        assertEquals(code==0?PsseGovernorBsgProcessor.Status.NORMAL:unchanged?PsseGovernorBsgProcessor.Status.UNCHANGED:PsseGovernorBsgProcessor.Status.APPLIED,report.getFirst().status());
        assertEquals(code==0?PsseGovernorBsgProcessor.Status.NORMAL:PsseGovernorBsgProcessor.Status.DUPLICATE_OWNER,report.get(1).status());
        return report;
    }
    @Test void bsgUsesOneOwnerThroughEitherShaftAndPreservesEveryOtherHistory()throws Exception {
        for(boolean pair:new boolean[]{false,true})for(int code=0;code<=2;code++)for(boolean unchanged:new boolean[]{false,true})for(boolean reverse:new boolean[]{false,true})assertEquals(policy(false,pair,code,unchanged,reverse),policy(true,pair,code,unchanged,reverse));
    }

    @Test void explicitReplacementPreservesMetadataAndDetachedConstantOwnership()throws Exception {
        for(String profile:new String[]{"standard","dual"}){
            var m=load(profile,false).getDStabilityNet().getMachine("Bus1-mach1");var source=(Wsieg1Governor)m.getGovernor();var constants=source.getConstants();String id=source.getId(),name=source.getName(),category=source.getCategory();replace(m,true,0);
            var c=(Wsieg1Models.Controller)m.getGovernor();assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertArrayEquals(constants,c.getConstants());constants[0]=123;assertNotEquals(123,c.getConstants()[0]);
        }
    }

    @Test void measurementReportsAndObserverFallbackMatchImportedNativeHosts()throws Exception {
        for(boolean observer:new boolean[]{false,true}){
            Object prior=null;
            for(boolean family:new boolean[]{false,true}){
                var context=load("dual",false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");replace(m,family,0);
                if(observer)m.getGovernor().eAdapters().add(new org.eclipse.emf.common.notify.impl.AdapterImpl());
                var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());
                var report=((DynamicSimulationSolverBase)algo.getSolver()).getBusFrequencyReport();if(prior!=null)assertEquals(prior,report);prior=report;
                if(observer)assertEquals(report.activeBuses(),report.measuredBuses());
            }
        }
    }
}
