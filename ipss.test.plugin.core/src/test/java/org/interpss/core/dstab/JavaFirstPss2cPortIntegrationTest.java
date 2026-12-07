package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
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
import com.interpss.dstab.controller.pss.ieee2016pss2c.*;
import com.interpss.dstab.mach.Machine;

/** Import, physical binding and consumer publication checks; equations stay in Core. */
class JavaFirstPss2cPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static com.interpss.simu.SimuContext load(boolean wrapper)throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(wrapper?"SMIB_v33_genrou_esst1a_pss2cu1.dyr":"SMIB_v33_genrou_esst1a_pss2c.dyr"));
    }
    private static Object field(Object object,String name)throws Exception{
        for(Class<?> type=object.getClass();type!=null;type=type.getSuperclass())try{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(NoSuchFieldException ignored){ }
        throw new NoSuchFieldException(name);
    }
    private static Map<String,Object> signature(Ieee2016PSS2CStabilizerData data)throws Exception{
        var values=new TreeMap<String,Object>();
        for(var getter:data.getClass().getMethods())if(getter.getName().startsWith("get")&&getter.getParameterCount()==0&&(getter.getReturnType()==double.class||getter.getReturnType()==int.class||getter.getReturnType()==boolean.class))values.put(getter.getName(),getter.invoke(data));
        return Map.copyOf(values);
    }
    private static Ieee2016PSS2CStabilizerData source(Machine m){return m.getStabilizer() instanceof Ieee2016PSS2CStabilizer c?c.getData():((Pss2cPhysicalController)m.getStabilizer()).getData();}
    /** Explicit replacement preserves existing builder return type, defaults and resolved sources. */
    private static Pss2cPhysicalController replace(Machine machine)throws Exception{
        var old=(Ieee2016PSS2CStabilizer)machine.getStabilizer();var data=old.getData();
        String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();double reference=old.getRefPoint();
        var first=(BaseDStabBus<?,?>)field(old,"input1Bus");var second=(BaseDStabBus<?,?>)field(old,"input2Bus");boolean terminal=(boolean)field(old,"terminalElectricalPowerInput");
        machine.getControllerList().remove(old);
        var c=assertInstanceOf(Pss2cPhysicalController.class,Pss2cModels.install(DynModelSelector.legacy().use("PSS2C",DynModelSelector.Implementation.FAMILY),id,data,machine));
        c.one=old.one;c.setInputSignalBuses(first,second);c.setUseTerminalElectricalPowerInput(terminal);c.setName(name);c.setCategory(category);c.setStatus(active);c.setRefPoint(reference);
        assertSame(c,machine.getStabilizer());assertSame(data,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());return c;
    }
    private static Map<String,Double> sample(Machine m)throws Exception{
        var values=new LinkedHashMap<String,Double>();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());
        for(var value:m.getDStabBus().getNetwork().getBusList()){var bus=(BaseDStabBus<?,?>)value;values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());}
        var c=m.getStabilizer();values.put("Vs",c.getOutput(m));((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        for(String name:new String[]{"getInput1Washout1Output","getInput1Washout2Output","getInput1TransducerOutput","getInput2Washout1Output","getInput2Washout2Output","getInput2TransducerOutput","getRampFilterOutput","getLeadLag1Output","getLeadLag2Output","getLeadLag3Output","getFilteredPgen"})values.put(name,(Double)c.getClass().getMethod(name).invoke(c));
        values.put("active",(boolean)c.getClass().getMethod("isPssActive").invoke(c)?1.0:0.0);
        values.put("input1",(double)c.getClass().getField("input1Signal").get(c));values.put("input2",(double)c.getClass().getField("input2Signal").get(c));
        if(c instanceof Pss2cPhysicalController f)assertEquals(f.getNamedStates(),f.getRecordedStates());
        c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));
        m.getExciter().getStates(m,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));
        ((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private static List<Map<String,Double>> run(boolean family,boolean wrapper,int profile,int solver,boolean fault,boolean lifecycle,boolean reference,boolean remote)throws Exception{
        var context=load(wrapper);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=source(m);
        if(profile==1){d.setIcs1(7);d.setXcomp(.125);d.setTcomp(.02);d.setTpgfilt(.025);}
        if(profile==2){d.setTw2(0);d.setTw4(0);d.setT6(0);d.setT7(0);d.setT13(0);}
        if(remote){d.setIcs1(6);d.setRemoteBus1(2);d.setIcs2(2);d.setRemoteBus2(2);((Ieee2016PSS2CStabilizer)m.getStabilizer()).setInputSignalBuses(net.getBus("Bus2"),net.getBus("Bus2"));}
        var entered=signature(d);if(family)replace(m);assertEquals(entered,signature(source(m)));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double h=reference?.0005:.00025;int count=reference?2000:320;
        algo.setSimuStepSec(h);algo.setTotalSimuTimeSec(count*h);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,reference?.05:.017,reference?.05:.009),"Fault");
        assertTrue(algo.initialization());if(remote){if(m.getStabilizer() instanceof Pss2cPhysicalController c)assertEquals(Set.of("Bus2"),c.requiredBusFrequencyIds());else{assertSame(net.getBus("Bus2"),field(m.getStabilizer(),"input1Bus"));assertSame(net.getBus("Bus2"),field(m.getStabilizer(),"input2Bus"));}}
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0,on=d.getPssActivation(),off=d.getPssDeactivation();
        for(int k=0;k<count;k++){
            if(lifecycle){if(k==40||k==60)m.getStabilizer().setStatus(k!=40);if(k==100){d.setPssActivation(100);d.setPssDeactivation(99);}if(k==140){d.setPssActivation(on);d.setPssDeactivation(off);}if(k==200)assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));}
            assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));movement=Math.max(movement,Math.abs(rows.get(rows.size()-1).get("Pe")-rows.get(0).get("Pe")));
        }
        if(fault)assertTrue(movement>1e-5);assertEquals(entered,signature(source(m)));return rows;
    }
    @Test void bothNativeSpellingsKeepExplicitSelectionMetadataAndTerminalPower()throws Exception{
        for(boolean wrapper:new boolean[]{false,true}){var context=load(wrapper);var m=context.getDStabilityNet().getMachine("Bus1-mach1");var old=assertInstanceOf(Ieee2016PSS2CStabilizer.class,m.getStabilizer());assertTrue((boolean)field(old,"terminalElectricalPowerInput"));var entered=signature(old.getData());old.setName("Custom PSS2C");old.setCategory("Custom category");old.setStatus(false);old.setRefPoint(.125);var c=replace(m);assertEquals(entered,signature(c.getData()));assertEquals("Custom PSS2C",c.getName());assertFalse(c.isActive());assertEquals(.125,c.getRefPoint());}
    }
    @Test void threePhysicalProfilesKeepBothSolversFlatAndFaultTraces()throws Exception{
        for(int solver=0;solver<2;solver++)for(int profile=0;profile<3;profile++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,false,profile,solver,fault,false,false,false),run(true,false,profile,solver,fault,false,false,false));
    }
    @Test void bothNativeSpellingsKeepUnchangedReferenceInputTraces()throws Exception{
        for(boolean wrapper:new boolean[]{false,true})for(int solver=0;solver<2;solver++)assertEquals(run(false,wrapper,0,solver,true,false,true,false),run(true,wrapper,0,solver,true,false,true,false));
    }
    @Test void statusLiveActivationAndReceivingKeepConsumerPublication()throws Exception{
        for(int solver=0;solver<2;solver++)assertEquals(run(false,false,1,solver,true,true,false,false),run(true,false,1,solver,true,true,false,false));
    }
    @Test void remoteDerivativeAndFrequencyBindingsKeepFlatTraces()throws Exception{
        for(int solver=0;solver<2;solver++)assertEquals(run(false,false,0,solver,false,false,false,true),run(true,false,0,solver,false,false,false,true));
    }
    private static org.interpss.dstab.validation.DynamicParameterValidator.Report validate(boolean family,int variant)throws Exception{
        var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=source(m);m.getStabilizer().setStatus(variant!=1);if(variant==2)d.setTcomp(Double.NaN);if(family)replace(m);
        var entered=signature(d);var states=((ICMLStateProvider)m.getStabilizer()).getNamedStates();var result=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.0005,2,ignored->1);
        assertEquals(1,result.uncoveredModels().get("Ieee2016PSS2CStabilizer"));assertFalse(result.uncoveredModels().containsKey("Pss2cPhysicalController"));assertEquals(entered,signature(d));assertEquals(states,((ICMLStateProvider)m.getStabilizer()).getNamedStates());return result;
    }
    @Test void validatorKeepsCanonicalIdentityWithoutReceivingOrChangingData()throws Exception{
        for(int variant=0;variant<3;variant++)assertEquals(validate(false,variant),validate(true,variant));
    }
    @Test void namedStateMapAndStaggeredRejectionStayExplicit()throws Exception{
        for(boolean family:new boolean[]{false,true}){var context=load(false);var m=context.getDStabilityNet().getMachine("Bus1-mach1");if(family)replace(m);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));var named=((ICMLStateProvider)m.getStabilizer()).getNamedStates();assertEquals(Set.of("rampFilter","leadLag1","leadLag2","leadLag3","outputBlock"),named.keySet());assertThrows(UnsupportedOperationException.class,()->named.put("bad",1.0));if(family)assertThrows(UnsupportedOperationException.class,((Pss2cPhysicalController)m.getStabilizer())::staggeredStateCount);}
    }
    @Test void malformedWrapperDoesNotReplaceAnAttachedFamily()throws Exception{
        var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var c=replace(m);var file=temporary.resolve("bad-wrapper.dyr");
        Files.writeString(file,"1 'USRMDL' '1' 'PSS2CU1' 3 0 6 29 18 14 1 0 3 0 5 1 2 2 0 2 0 2 .28885 1 1 .2 4 .13 .03 .13 .03 .14 .03 2 -2 2 -2 .05 -.05 1 1 .15 .10 0 0 /\n");
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(c,m.getStabilizer());
    }
}
