package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.BaseDStabBus;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.cml.field.ICMLControlBlock;
import com.interpss.dstab.controller.cml.field.adapt.CMLControlBlock1stOrderAdapter;
import com.interpss.dstab.controller.cml.field.block.FilterNthOrderBlock;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.ieee1992pss2a.Pss2aLeadLagBlock;
import com.interpss.dstab.controller.pss.ieee1992pss2b.*;
import com.interpss.dstab.mach.Machine;

/** Native record decoding and explicit private-Core family consumers; no equation copies. */
class JavaFirstPss2bPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/",BASE=ROOT+"HspModels/pss2b.dyr";
    private static final String[] LEGACY={"Ics1","Ics2","M","N","Tw1","Tw2","T6","Tw3","Tw4","T7","Ks2","Ks3","T8","T9","Ks1","T1","T2","T3","T4","T10","T11","Vsi1max","Vsi1min","Vsi2max","Vsi2min","Vstmax","Vstmin"};
    private static final String[] EXTENDED={"A","Ta","Tb","Ks4"};
    @TempDir Path temporary;
    private static com.interpss.simu.SimuContext load()throws Exception{IpssCorePlugin.init();return new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}").loadDStab(ROOT+"SMIB/SMIB_v33.raw",BASE);}
    private static Ieee1992PSS2BStabilizerData source(Machine m){return m.getStabilizer() instanceof Ieee1992PSS2BStabilizer n?n.getData():((Pss2bPhysicalController)m.getStabilizer()).getData();}
    private static Object get(Ieee1992PSS2BStabilizerData d,String property)throws Exception{return d.getClass().getMethod("get"+property).invoke(d);}
    private static List<Object> fields(Ieee1992PSS2BStabilizerData d)throws Exception{var result=new ArrayList<Object>();for(String p:LEGACY)result.add(get(d,p));for(String p:EXTENDED)result.add(get(d,p));result.add(d.getRemoteBus1());result.add(d.getRemoteBus2());result.add(d.isStandardInputLagPreparation());result.add(d.isSampledInputPathOutputs());return result;}
    private static Ieee1992PSS2BStabilizerData data(Ieee1992PSS2BStabilizerData old,int first,int second,int profile){
        var d=new Ieee1992PSS2BStabilizerData();Pss2bModels.copy(old,d);d.setIcs1(first);d.setIcs2(second);d.setM(2);d.setN(2);
        if(profile==1){d.setTw2(0);d.setTw4(0);d.setT6(0);d.setT7(0);}
        if(profile==2){d.setT2(0);d.setT4(0);d.setT11(0);d.setT8(0);d.setT9(0);}
        if(profile==3){d.setA(1.25);d.setTa(.01);d.setTb(.25);d.setKs4(.5);}
        if(profile==4){d.setM(3);d.setN(4);}
        return d;
    }
    private static String record(Ieee1992PSS2BStabilizerData d,int kind,int remote1,int remote2)throws Exception{
        var values=new ArrayList<Object>();if(kind==1){values.add(d.getIcs1());values.add(remote1);values.add(d.getIcs2());values.add(remote2);for(int i=2;i<LEGACY.length;i++)values.add(get(d,LEGACY[i]));}
        else{for(String p:LEGACY)values.add(get(d,p));if(kind==2)for(String p:EXTENDED)values.add(get(d,p));}
        assertEquals(kind==0?27:kind==1?29:31,values.size());return "1 'PSS2B' '1' "+String.join(" ",values.stream().map(Object::toString).toList())+" /\n";
    }
    private static Object field(Object object,String name)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
    private static Pss2bPhysicalController replace(Machine machine)throws Exception{
        var old=(Ieee1992PSS2BStabilizer)machine.getStabilizer();var d=old.getData();var first=(BaseDStabBus<?,?>)field(old,"input1Bus");var second=(BaseDStabBus<?,?>)field(old,"input2Bus");boolean terminal=(Boolean)field(old,"terminalElectricalPowerInput");
        machine.getControllerList().remove(old);var c=(Pss2bPhysicalController)Pss2bModels.install(DynModelSelector.legacy().use("PSS2B",DynModelSelector.Implementation.FAMILY),old.getId(),d,machine);
        if(first!=null||second!=null)c.setInputSignalBuses(first,second);c.setUseTerminalElectricalPowerInput(terminal);c.one=old.one;c.setName(old.getName());c.setCategory(old.getCategory());c.setStatus(old.isActive());c.setRefPoint(old.getRefPoint());assertSame(c,machine.getStabilizer());assertSame(d,c.getData());return c;
    }
    private void attach(com.interpss.simu.SimuContext context,int kind,int first,int second,int profile,int remote1,int remote2)throws Exception{
        var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=data(source(m),first,second,profile);var file=temporary.resolve("record-"+kind+"-"+first+"-"+second+"-"+profile+"-"+remote1+"-"+remote2+".dyr");Files.writeString(file,record(d,kind,remote1,remote2));m.getControllerList().remove(m.getStabilizer());var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());assertEquals(kind==1,source(m).isSampledInputPathOutputs());assertEquals(kind==1,source(m).isStandardInputLagPreparation());
    }
    private static Map<String,Double> sample(Machine m){
        var values=new LinkedHashMap<String,Double>();values.put("Pe",m.getPe());values.put("Pm",m.getPm());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());for(var entry:m.getDStabBus().getNetwork().getBusList()){var bus=(BaseDStabBus<?,?>)entry;values.put(bus.getId()+".Vre",bus.getVoltage().getReal());values.put(bus.getId()+".Vim",bus.getVoltage().getImaginary());values.put(bus.getId()+".freq",bus.getFreq());}
        var c=m.getStabilizer();values.put("Vs",c.getOutput(m));((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        if(c instanceof Ieee1992PSS2BStabilizer n){
            var b=new ArrayList<ICMLControlBlock>();for(var child:List.of(n.inputPath1,n.inputPath2))for(String key:new String[]{"firstWashout","secondWashout","delayBlock"})b.add(child.getNamedStateBlocks().get(key));var parent=n.getNamedStateBlocks();var ramp=((FilterNthOrderBlock)parent.get("rampFilter")).getIntegrationBlocks();b.addAll(ramp);while(b.size()<14)b.add(null);for(String key:new String[]{"leadLag1","leadLag2","leadLag3","outputBlock"})b.add(parent.get(key));
            for(int i=0;i<b.size();i++){var block=b.get(i);values.put("x."+i,block==null?0.0:block.getStateX());values.put("f0."+i,block==null?0.0:block instanceof Pss2aLeadLagBlock out?out.getStateDerivative():((CMLControlBlock1stOrderAdapter)block).getDX_dt());}
            values.put("input1",n.input1Signal);values.put("input2",n.input2Signal);values.put("runtime1.in",n.inputPath1.getRuntimeInputValue());values.put("runtime1.out",n.inputPath1.getRuntimeOutputValue());values.put("runtime2.in",n.inputPath2.getRuntimeInputValue());values.put("runtime2.out",n.inputPath2.getRuntimeOutputValue());
        }else{
            var f=(Pss2bPhysicalController)c;for(int i=0;i<f.getFamily().layout().stateCount();i++){values.put("x."+i,f.getState(i));values.put("f0."+i,f.getFamily().store().f0[i][f.getRow()]);}values.put("input1",f.input1Signal);values.put("input2",f.input2Signal);values.put("runtime1.in",f.inputPath1.getRuntimeInputValue());values.put("runtime1.out",f.inputPath1.getRuntimeOutputValue());values.put("runtime2.in",f.inputPath2.getRuntimeInputValue());values.put("runtime2.out",f.inputPath2.getRuntimeOutputValue());
        }
        c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));m.getExciter().getStates(m,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int kind,int first,int second,int profile,int remote1,int remote2,int solver,boolean fault,boolean lifecycle)throws Exception{
        var context=load();attach(context,kind,first,second,profile,remote1,remote2);var m=context.getDStabilityNet().getMachine("Bus1-mach1");var entered=fields(source(m));if(family){var selected=replace(m);if(kind==1){var expected=new HashSet<String>();expected.add("Bus"+(remote1==0?1:remote1));expected.add("Bus"+(remote2==0?1:remote2));assertEquals(expected,selected.requiredBusFrequencyIds());}}var a=context.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.00025);a.setTotalSimuTimeSec(.08);a.setSimuOutputHandler(new StateMonitor());if(solver==1)a.setSolver(new DStabSolverImpl(a));if(fault)context.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",context.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.017,.009),"Fault");assertTrue(a.initialization());if(lifecycle)assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0,signal=0;for(int k=0;k<320;k++){if(lifecycle&&(k==50||k==120))m.getStabilizer().setStatus(k!=50);assertTrue(a.solveDEqnStep(true));var row=sample(m);rows.add(row);movement=Math.max(movement,Math.abs(row.get("Pe")-rows.get(0).get("Pe")));signal=Math.max(signal,Math.abs(row.get("Vs")));if(kind==1&&solver==1)assertEquals(0.,row.get("named.inputPathAcceptedTime"));}if(fault){assertTrue(movement>1e-5);if(solver==1&&kind==1&&profile==2)assertEquals(0,signal,"Held speed path and algebraic equal-gain power cancellation on legacy solver");else if(first==6&&second==6&&solver==1)assertEquals(0,signal,"Legacy solver holds both voltage derivatives at zero");else assertTrue(signal>1e-15,"moving control path");}assertEquals(entered,fields(source(m)));return rows;
    }
    @Test void allThreeNativeLayoutsKeepExplicitFamilyDataAndMetadata()throws Exception{
        for(int kind=0;kind<3;kind++){var context=load();attach(context,kind,1,3,0,0,0);var m=context.getDStabilityNet().getMachine("Bus1-mach1");var old=(Ieee1992PSS2BStabilizer)m.getStabilizer();var data=old.getData();var before=fields(data);old.setName("Custom PSS2B");old.setCategory("Custom category");old.one=-.75;old.setStatus(false);old.setRefPoint(.125);var c=replace(m);assertEquals(before,fields(c.getData()));assertEquals("Custom PSS2B",c.getName());assertEquals("Custom category",c.getCategory());assertEquals(-.75,c.one);assertFalse(c.isActive());assertEquals(.125,c.getRefPoint());}
    }
    @Test void sixSourceSelectorsKeepBothOrdinarySolverFlatAndFaultTraces()throws Exception{for(int solver=0;solver<2;solver++)for(int mode=1;mode<=6;mode++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,1,mode,mode==6?6:5,0,0,0,solver,fault,false),run(true,1,mode,mode==6?6:5,0,0,0,solver,fault,false));}
    @Test void bypassAndNondefaultOutputProfilesKeepBothSolverTraces()throws Exception{for(int solver=0;solver<2;solver++)for(int profile=1;profile<=3;profile++){int kind=profile==3?2:1;assertEquals(run(false,kind,1,3,profile,0,0,solver,true,false),run(true,kind,1,3,profile,0,0,solver,true,false));}}
    @Test void bothRemoteInputsKeepResolvedBusBindingsAndFaultTraces()throws Exception{for(int solver=0;solver<2;solver++)for(int[] codes:new int[][]{{2,5},{5,2},{6,5}})assertEquals(run(false,1,codes[0],codes[1],0,2,2,solver,true,false),run(true,1,codes[0],codes[1],0,2,2,solver,true,false));}
    @Test void receivingAndStatusReactivationKeepAcceptedHistories()throws Exception{for(int solver=0;solver<2;solver++)assertEquals(run(false,1,6,3,1,0,0,solver,true,true),run(true,1,6,3,1,0,0,solver,true,true));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validate(boolean family,boolean active)throws Exception{var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");m.getStabilizer().setStatus(active);if(family)replace(m);var before=fields(source(m));var names=((ICMLStateProvider)m.getStabilizer()).getNamedStates();var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(context.getDStabilityNet(),.0005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("Ieee1992PSS2BStabilizer"));assertFalse(report.uncoveredModels().containsKey("Pss2bPhysicalController"));assertEquals(before,fields(source(m)));assertEquals(names,((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;}
    @Test void validatorPreservesCanonicalUncoveredIdentityWithoutReceiving()throws Exception{for(boolean active:new boolean[]{false,true})assertEquals(validate(false,active),validate(true,active));}
    @Test void invalidRecordsPreserveAnAlreadyAttachedFamily()throws Exception{
        for(String variant:List.of("missing","extra","selector","remote","remote-second","order","remote-machine")){var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");var d=source(m);var chosen=replace(m);String record=record(d,1,0,0);var values=new ArrayList<>(List.of(record.substring(0,record.lastIndexOf('/')).trim().split("\\s+")));switch(variant){case "missing"->values.removeLast();case "extra"->values.add("999");case "selector"->values.set(3,"7");case "remote"->values.set(4,"999");case "remote-second"->{values.set(5,"5");values.set(6,"999");}case "order"->{values.set(7,"5");values.set(8,"2");}case "remote-machine"->values.set(4,"2");default->fail(variant);}var file=temporary.resolve("bad-"+variant+".dyr");Files.writeString(file,String.join(" ",values)+" /\n");var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(context.getDStabilityNet())).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(chosen,m.getStabilizer());}
    }
    @Test void selectedLocalOptionRejectsTheFamilyBeforeSimulation()throws Exception{var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");replace(m);var a=context.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuOutputHandler(new StateMonitor());((DynamicSimulationSolverBase)a.getSolver()).setGenrouPss2bLocalStaggeredEnabled(true);assertThrows(UnsupportedOperationException.class,a::initialization);}
    @Test void namedCoordinatesAndStaggeredRejectionStayExplicit()throws Exception{var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");var c=replace(m);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());context.getDynSimuAlgorithm().setSimuOutputHandler(new StateMonitor());assertTrue(context.getDynSimuAlgorithm().initialization());assertEquals(18,c.getFamily().layout().stateCount());assertEquals(Set.of("rampFilter","leadLag1","leadLag2","leadLag3","outputBlock","input1VoltageMemory","input1VoltageDerivative","input2VoltageMemory","input2VoltageDerivative","input1AcceptedPath","input2AcceptedPath","input1PreviousPath","input2PreviousPath","inputPathAcceptedTime"),c.getNamedStates().keySet());assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);}
    @Test void extendedTypedHigherOrderKeepsEveryImportedRampCoordinate()throws Exception{for(int solver=0;solver<2;solver++)assertEquals(run(false,2,1,3,4,0,0,solver,true,false),run(true,2,1,3,4,0,0,solver,true,false));}
    private Map<String,Double> rotor(boolean family,int kind,int code)throws Exception{
        var context=load();attach(context,kind,code,5,0,0,0);var m=assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine.class,context.getDStabilityNet().getMachine("Bus1-mach1"));assertEquals(kind<2,(Boolean)field(m.getStabilizer(),"terminalElectricalPowerInput"));if(family)replace(m);
        var a=context.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());m.setRa(.025);a.setSimuOutputHandler(new StateMonitor());assertTrue(a.initialization());m.getIgen();assertTrue(m.getPe()-m.getTerminalActivePower()>.001,"Loss must distinguish electrical sources");assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));var values=new LinkedHashMap<String,Double>();
        for(int stage=0;stage<2;stage++){m.getDStabBus().setVoltage(m.getDStabBus().getVoltageMag(),m.getDStabBus().getVoltageAng()+.015);m.setPm(m.getPm()+.025);m.getIgen();double swing=m.getPe(),terminal=m.getTerminalActivePower();double selected=code==3?(kind<2?terminal:swing):m.getPm()-swing;double maximum=m.getStabilizer() instanceof Ieee1992PSS2BStabilizer c?c.vsi1max:((Pss2bPhysicalController)m.getStabilizer()).vsi1max,minimum=m.getStabilizer() instanceof Ieee1992PSS2BStabilizer c?c.vsi1min:((Pss2bPhysicalController)m.getStabilizer()).vsi1min;double expected=Math.max(minimum,Math.min(maximum,selected));
            assertTrue(m.getStabilizer().nextStep(.0005,com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER,m,stage));var row=sample(m);assertEquals(expected,row.get("input1"));int current=stage;row.forEach((k,v)->values.put(current+"."+k,v));assertEquals(swing,m.getPe());
        }return values;
    }
    @Test void importedLossyRotorPreservesEachDialectElectricalAndAcceleratingSource()throws Exception{for(int kind=0;kind<3;kind++)for(int code:new int[]{3,4})assertEquals(rotor(false,kind,code),rotor(true,kind,code));}
}
