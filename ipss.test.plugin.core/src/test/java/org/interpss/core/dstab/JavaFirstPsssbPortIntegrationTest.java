package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.core.dstab.reference.PsssbTypedTestData;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.BaseDStabBus;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.psssb.*;
import com.interpss.dstab.mach.Machine;

/** Typed consumer port checks; all model equations and advancement remain in private Core. */
class JavaFirstPsssbPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static com.interpss.simu.SimuContext load()throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_esst1a.dyr");
    }
    private static PsssbStabilizerData data(int profile){return switch(profile){case 1->PsssbTypedTestData.switchedBoost();case 2->PsssbTypedTestData.voltageCutout();default->PsssbTypedTestData.benchmark();};}
    private static Object field(Object object,String name)throws Exception{for(Class<?> type=object.getClass();type!=null;type=type.getSuperclass())try{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(NoSuchFieldException ignored){ }throw new NoSuchFieldException(name);}
    private static Map<String,Number> signature(PsssbStabilizerData data)throws Exception{
        var values=new TreeMap<String,Number>();for(var getter:data.getClass().getMethods())if(getter.getName().startsWith("get")&&getter.getParameterCount()==0&&(getter.getReturnType()==double.class||getter.getReturnType()==int.class))values.put(getter.getName(),(Number)getter.invoke(data));return Map.copyOf(values);
    }
    private static PsssbStabilizerData source(Machine machine){return machine.getStabilizer() instanceof PsssbStabilizer c?c.getData():((PsssbPhysicalController)machine.getStabilizer()).getData();}
    private static PsssbPhysicalController replace(Machine machine)throws Exception{
        var old=(PsssbStabilizer)machine.getStabilizer();var data=old.getData();String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();double reference=old.getRefPoint();
        var first=(BaseDStabBus<?,?>)field(old,"input1Bus");var second=(BaseDStabBus<?,?>)field(old,"input2Bus");machine.getControllerList().remove(old);
        var c=assertInstanceOf(PsssbPhysicalController.class,PsssbModels.install(DynModelSelector.legacy().use("PSSSB",DynModelSelector.Implementation.FAMILY),id,data,machine));c.setInputSignalBuses(first,second);c.setName(name);c.setCategory(category);c.setStatus(active);c.setRefPoint(reference);
        assertSame(c,machine.getStabilizer());assertSame(data,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());return c;
    }
    private static Map<String,Double> sample(Machine machine)throws Exception{
        var values=new LinkedHashMap<String,Double>();values.put("Pm",machine.getPm());values.put("Pe",machine.getPe());values.put("speed",machine.getSpeed());values.put("angle",machine.getAngle());values.put("Efd",machine.getEfd());
        for(var value:machine.getDStabBus().getNetwork().getBusList()){var bus=(BaseDStabBus<?,?>)value;values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());}
        var pss=machine.getStabilizer();values.put("Vs",pss.getOutput(machine));((ICMLStateProvider)pss).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        if(pss instanceof PsssbStabilizer c){values.put("input1",c.input1Signal);values.put("input2",c.input2Signal);values.put("switch",(double)c.getBoostSwitch());values.put("boost",c.getTransientBoostOutput());values.put("boostRaw",c.getTransientBoostWashoutOutput());values.put("lag",c.getTransientBoostLagState());values.put("washout",c.getTransientBoostWashoutLagState());values.put("ramp",c.getRampTrackingOutput());}
        else{var c=(PsssbPhysicalController)pss;values.put("input1",c.input1Signal);values.put("input2",c.input2Signal);values.put("switch",(double)c.getBoostSwitch());values.put("boost",c.getTransientBoostOutput());values.put("boostRaw",c.getTransientBoostWashoutOutput());values.put("lag",c.getTransientBoostLagState());values.put("washout",c.getTransientBoostWashoutLagState());values.put("ramp",c.getRampTrackingOutput());assertEquals(c.getNamedStates(),c.getRecordedStates());}
        pss.getStates(machine,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));machine.getExciter().getStates(machine,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));((ICMLStateProvider)machine.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private static List<Map<String,Double>> run(boolean family,int profile,int solver,boolean fault,boolean lifecycle,boolean reference,boolean remote)throws Exception{
        var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var data=data(profile);if(remote){data.setIcs1(6);data.setRemoteBus1(2);data.setIcs2(2);data.setRemoteBus2(2);}
        assertNotNull(new DStabNetworkBuilder(net).addPsssb("Bus1","1",data));var entered=signature(data);if(family)replace(m);assertEquals(entered,signature(source(m)));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double h=reference?.0005:.00025;int count=reference?2000:320;algo.setSimuStepSec(h);algo.setTotalSimuTimeSec(count*h);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,reference?.05:.017,reference?.05:.009),"Fault");
        assertTrue(algo.initialization());if(remote)assertEquals(java.util.Set.of("Bus2"),m.getStabilizer() instanceof PsssbStabilizer c?c.requiredBusFrequencyIds():((PsssbPhysicalController)m.getStabilizer()).requiredBusFrequencyIds());
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0;
        for(int k=0;k<count;k++){
            if(lifecycle){if(k==60||k==120)m.getStabilizer().setStatus(k!=60);if(k==160||k==240){int sw=k==160?0:1;if(m.getStabilizer() instanceof PsssbStabilizer c)c.setBoostSwitch(sw);else ((PsssbPhysicalController)m.getStabilizer()).setBoostSwitch(sw);}if(k==200)assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));}
            assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));movement=Math.max(movement,Math.abs(rows.get(rows.size()-1).get("Pe")-rows.get(0).get("Pe")));
        }
        if(fault)assertTrue(movement>1e-5);assertEquals(entered,signature(source(m)));return rows;
    }
    @Test void typedBuilderPreservesNamedDataAndExplicitSelectionMetadata()throws Exception{
        var context=load();var data=data(0);var net=context.getDStabilityNet();var c=new DStabNetworkBuilder(net).addPsssb("Bus1","1",data);assertSame(data,c.getData());var entered=signature(data);c.setName("Custom PSSSB");c.setCategory("Custom category");c.setStatus(false);c.setRefPoint(.125);var selected=replace(net.getMachine("Bus1-mach1"));assertEquals(entered,signature(selected.getData()));assertEquals("Custom PSSSB",selected.getName());assertFalse(selected.isActive());
    }
    @Test void invalidTypedAdmissionDoesNotReplaceAnAttachedFamily()throws Exception{
        var context=load();var net=context.getDStabilityNet();var builder=new DStabNetworkBuilder(net);builder.addPsssb("Bus1","1",data(0));var selected=replace(net.getMachine("Bus1-mach1"));
        for(int variant=0;variant<7;variant++){var bad=data(0);switch(variant){case 0->bad.setIcs1(0);case 1->bad.setIcs2(7);case 2->{bad.setIcs1(2);bad.setRemoteBus1(999);}case 3->bad.setSw1(2);case 4->bad.setTd1(-1);case 5->bad.setT8(-1);default->{bad.setT9(0);bad.setT8(1);}}assertNull(builder.addPsssb("Bus1","1",bad));assertSame(selected,net.getMachine("Bus1-mach1").getStabilizer());}
        assertNull(builder.addPsssb("missing","1",data(0)));assertThrows(NullPointerException.class,()->builder.addPsssb("Bus1","1",null));assertSame(selected,net.getMachine("Bus1-mach1").getStabilizer());
    }
    @Test void threeTypedProfilesKeepBothSolversFlatAndFaultTraces()throws Exception{for(int solver=0;solver<2;solver++)for(int profile=0;profile<3;profile++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,profile,solver,fault,false,false,false),run(true,profile,solver,fault,false,false,false));}
    @Test void unchangedTypedReferenceInputsKeepBothSolverFullPortTraces()throws Exception{for(int solver=0;solver<2;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,true,false),run(true,0,solver,fault,false,true,false));}
    @Test void statusManualSwitchAndMidRunReceivingKeepConsumerPublication()throws Exception{for(int solver=0;solver<2;solver++)assertEquals(run(false,0,solver,true,true,false,false),run(true,0,solver,true,true,false,false));}
    @Test void remoteDerivativeAndFrequencyBindingsKeepFlatSolverTraces()throws Exception{for(int solver=0;solver<2;solver++)assertEquals(run(false,0,solver,false,false,false,true),run(true,0,solver,false,false,false,true));}
    private static org.interpss.dstab.validation.DynamicParameterValidator.Report validate(boolean family,int variant)throws Exception{
        var context=load();var net=context.getDStabilityNet();var data=data(variant%3);new DStabNetworkBuilder(net).addPsssb("Bus1","1",data);if(variant==4)data.setTw1(Double.NaN);if(variant==5)data.setVk(Double.NaN);var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(variant!=3);if(family)replace(m);var entered=signature(data);var states=((ICMLStateProvider)m.getStabilizer()).getNamedStates();var result=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.0005,2,ignored->1);assertEquals(1,result.checkedModels().get("PsssbStabilizer"));assertFalse(result.uncoveredModels().containsKey("PsssbStabilizer"));assertFalse(result.uncoveredModels().containsKey("PsssbPhysicalController"));assertEquals(entered,signature(data));assertEquals(states,((ICMLStateProvider)m.getStabilizer()).getNamedStates());return result;
    }
    @Test void validatorPreservesTypedIdentityWithoutReceivingOrChangingData()throws Exception{for(int variant=0;variant<6;variant++)assertEquals(validate(false,variant),validate(true,variant));}
    @Test void namedStateMapKeepsAggregateKeysAndSeparateBoostMemories()throws Exception{
        for(boolean family:new boolean[]{false,true}){var context=load();var net=context.getDStabilityNet();new DStabNetworkBuilder(net).addPsssb("Bus1","1",data(0));var m=net.getMachine("Bus1-mach1");if(family)replace(m);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));var states=((ICMLStateProvider)m.getStabilizer()).getNamedStates();assertEquals(java.util.Set.of("filterNthBlock","filterBlock1","filterBlock2","outputBlock","Transient boost lag","Transient boost washout memory"),states.keySet());assertThrows(UnsupportedOperationException.class,()->states.put("bad",1.0));}
    }
    @Test void nativeReaderStillRejectsTypedPsssbWithoutReplacingTheFamily()throws Exception{
        for(boolean strict:new boolean[]{false,true}){var context=load();var net=context.getDStabilityNet();new DStabNetworkBuilder(net).addPsssb("Bus1","1",data(0));var c=replace(net.getMachine("Bus1-mach1"));var file=temporary.resolve("typed-"+strict+".dyr");Files.writeString(file,"1 'PSSSB' '1' 1 0 3 0 5 1 10 10 10 0 0 10 1.47 1 .5 .1 2.4 .16 .02 .16 .02 .1 -.1 1 .05 .2 .01 .005 .2 /\n");var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(strict);if(strict)assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));else parser.parseDynFile(file.toString());assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(c,net.getMachine("Bus1-mach1").getStabilizer());}
    }
    private static Map<String,Double> manuallyObserveOptionalWashout(boolean family,int mask)throws Exception{
        var context=load();var net=context.getDStabilityNet();var d=data(0);if((mask&1)!=0)d.setTw2(0);if((mask&2)!=0)d.setTw4(0);
        new DStabNetworkBuilder(net).addPsssb("Bus1","1",d);var m=net.getMachine("Bus1-mach1");if(family)replace(m);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
        var c=m.getStabilizer();c.getClass().getField("input1Signal").setDouble(c,.75);c.getClass().getField("input2Signal").setDouble(c,.25);
        c.getOutput(m);var values=new LinkedHashMap<>(sample(m));for(String name:new String[]{"getInput1Washout1Output","getInput1Washout2Output","getInput2Washout1Output","getInput2Washout2Output"})values.put(name,(Double)c.getClass().getMethod(name).invoke(c));return values;
    }
    @Test void optionalSecondWashoutsRefreshManualConsumerObservations()throws Exception{
        for(int mask=0;mask<4;mask++)assertEquals(manuallyObserveOptionalWashout(false,mask),manuallyObserveOptionalWashout(true,mask));
    }
    @Test void staggeredConsumerAccessRemainsExplicitlyRejected()throws Exception{var context=load();var net=context.getDStabilityNet();new DStabNetworkBuilder(net).addPsssb("Bus1","1",data(0));var c=replace(net.getMachine("Bus1-mach1"));assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);}
}
