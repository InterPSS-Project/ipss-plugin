package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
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
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.cml.field.adapt.CMLControlBlock1stOrderAdapter;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.st2cut.*;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine;

/** Typed import, source ownership and ordinary consumer parity; equations remain in private Core. */
class JavaFirstSt2cutPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/",DYNAMIC="SMIB_v33_genrou_esst1a_st2cut.dyr";
    private static final String[] BLOCKS={"input1Transducer","input2Transducer","washout","leadLag1","leadLag2","leadLag3"};
    private static final Set<String> NAMES=Set.of("First signal transducer","Second signal transducer","Washout","First lead-lag","Second lead-lag","Third lead-lag");
    @TempDir Path temporary;
    private static com.interpss.simu.SimuContext load()throws Exception{
        IpssCorePlugin.init();return new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}").loadDStab(ROOT+"SMIB_v33.raw",ROOT+DYNAMIC);
    }
    private static List<Object> fields(St2cutData data)throws Exception{var result=new ArrayList<Object>();for(var component:St2cutData.class.getRecordComponents())result.add(component.getAccessor().invoke(data));assertEquals(20,result.size());return result;}
    private static St2cutData data(St2cutData d,int first,int remote1,int second,int remote2,int profile){
        boolean algebraic=profile>=2;
        return new St2cutData(first,remote1,second,remote2,d.k1(),d.k2(),algebraic?0:d.t1(),algebraic?0:d.t2(),profile==1||profile==3?0:d.t3(),d.t4(),algebraic?0:d.t5(),algebraic?0:d.t6(),algebraic?0:d.t7(),algebraic?0:d.t8(),algebraic?0:d.t9(),algebraic?0:d.t10(),d.vsmax(),d.vsmin(),d.vcu(),d.vcl());
    }
    private static String record(St2cutData data)throws Exception{var row=new StringBuilder("1 'ST2CUT' '1'");for(var value:fields(data))row.append(' ').append(value);return row.append(" /\n").toString();}
    private static St2cutData source(Machine m){return m.getStabilizer() instanceof St2cutStabilizer n?n.getData():((St2cutPhysicalController)m.getStabilizer()).getData();}
    private static Object field(Object object,String name)throws Exception{var field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(object);}
    private static St2cutPhysicalController replace(Machine m)throws Exception{
        var old=(St2cutStabilizer)m.getStabilizer();var data=old.getData();String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();double reference=old.getRefPoint();
        var first=(BaseDStabBus<?,?>)field(old,"input1Bus");var second=(BaseDStabBus<?,?>)field(old,"input2Bus");m.getControllerList().remove(old);
        var c=assertInstanceOf(St2cutPhysicalController.class,St2cutModels.install(DynModelSelector.legacy().use("ST2CUT",DynModelSelector.Implementation.FAMILY),id,data,m));c.setInputSignalBuses(first,second);c.one=old.one;c.setName(name);c.setCategory(category);c.setStatus(active);c.setRefPoint(reference);
        assertSame(c,m.getStabilizer());assertSame(data,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());return c;
    }
    private St2cutData attach(com.interpss.simu.SimuContext context,int first,int remote1,int second,int remote2,int profile,Path file)throws Exception{
        var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=data(source(m),first,remote1,second,remote2,profile);Files.writeString(file,record(d));
        // Valid import appends; a fresh alternate-profile target is intentional.
        m.getControllerList().remove(m.getStabilizer());var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());assertEquals(d,source(m));return d;
    }
    private static Map<String,Double> sample(Machine m)throws Exception{
        var values=new LinkedHashMap<String,Double>();values.put("Pe",m.getPe());values.put("Pm",m.getPm());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());
        for(var value:m.getDStabBus().getNetwork().getBusList()){var bus=(BaseDStabBus<?,?>)value;values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());}
        var c=m.getStabilizer();values.put("Vs",c.getOutput(m));((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        if(c instanceof St2cutStabilizer n){n.getPsseStateCoordinates().forEach((k,v)->values.put("native."+k,v));for(int i=0;i<6;i++)values.put("first."+i,((CMLControlBlock1stOrderAdapter)n.getNamedStateBlocks().get(BLOCKS[i])).getDX_dt());values.put("input1",n.input1Signal);values.put("input2",n.input2Signal);}
        else{var f=(St2cutPhysicalController)c;f.getPsseStateCoordinates().forEach((k,v)->values.put("native."+k,v));for(int i=0;i<6;i++)values.put("first."+i,f.getFamily().store().f0[i][f.getRow()]);values.put("input1",f.input1Signal);values.put("input2",f.input2Signal);assertEquals(values.get("Vs"),f.getFamily().output(f.getRow(),St2cutEquations.VS));assertEquals(f.getNamedStates(),f.getRecordedStates());}
        c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));m.getExciter().getStates(m,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));
        values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int first,int remote1,int second,int remote2,int profile,int solver,boolean fault,boolean lifecycle,boolean reference)throws Exception{
        var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var entered=attach(context,first,remote1,second,remote2,profile,temporary.resolve("model-"+family+"-"+first+"-"+second+"-"+profile+"-"+solver+".dyr"));if(family)replace(m);
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double h=reference?.0005:.00025;int count=reference?2000:320;algo.setSimuStepSec(h);algo.setTotalSimuTimeSec(count*h);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,reference?.05:.017,reference?.05:.009),"Fault");
        assertTrue(algo.initialization());if(lifecycle)assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));if(family&&first==2&&remote1!=0)assertEquals(Set.of("Bus2"),((St2cutPhysicalController)m.getStabilizer()).requiredBusFrequencyIds());
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0,signal=0;
        for(int k=0;k<count;k++){if(lifecycle){if(k==50||k==120)m.getStabilizer().setStatus(k!=50);if(k==160||k==240){double gain=k==160?-2*entered.k1():entered.k1();if(m.getStabilizer() instanceof St2cutStabilizer c)c.k1=gain;else ((St2cutPhysicalController)m.getStabilizer()).k1=gain;}}
            assertTrue(algo.solveDEqnStep(true));var row=sample(m);rows.add(row);movement=Math.max(movement,Math.abs(row.get("Pe")-rows.get(0).get("Pe")));signal=Math.max(signal,Math.abs(row.get("Vs")));
        }
        if(fault){assertTrue(movement>1e-5);if(first!=0||second!=0)assertTrue(signal>1e-15,"Input must move: "+first+"/"+second+" solver="+solver);}assertEquals(entered,source(m));return rows;
    }
    @Test void importedTwentyValueRecordAndExplicitFamilyKeepIdentityAndMetadata()throws Exception{
        var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");var old=assertInstanceOf(St2cutStabilizer.class,m.getStabilizer());var d=old.getData();assertEquals(20,fields(d).size());old.setName("Custom ST2CUT");old.setCategory("Custom category");old.setStatus(false);old.setRefPoint(.125);old.one=-.75;var c=replace(m);assertSame(d,c.getData());assertEquals("Custom ST2CUT",c.getName());assertEquals(-.75,c.one);assertFalse(c.isActive());
    }
    @Test void nativeAliasKeepsDeferredMachineAndExciterPrerequisites()throws Exception{
        for(String name:new String[]{"ST2CUT","WSCCST"}){String original=Files.readString(Path.of(ROOT+DYNAMIC));var lines=new ArrayList<>(original.lines().toList());String controller=lines.stream().filter(line->line.contains("'ST2CUT'")).findFirst().orElseThrow();lines.remove(controller);lines.add(0,controller.replace("'ST2CUT'","'"+name+"'"));var file=temporary.resolve("deferred-"+name+".dyr");Files.writeString(file,String.join("\n",lines)+"\n");var context=new PSSEMultiFileLoader().loadDStab(ROOT+"SMIB_v33.raw",file.toString());var m=context.getDStabilityNet().getMachine("Bus1-mach1");assertInstanceOf(St2cutStabilizer.class,m.getStabilizer());assertNotNull(m.getExciter());assertEquals(20,fields(source(m)).size());}
    }
    @Test void sevenSelectorsKeepBothOrdinarySolverFlatAndFaultTraces()throws Exception{
        for(int solver=0;solver<2;solver++)for(int mode=0;mode<=6;mode++)for(boolean fault:new boolean[]{false,true}){int second=mode==0?0:5;assertEquals(run(false,mode,0,second,0,0,solver,fault,false,false),run(true,mode,0,second,0,0,solver,fault,false,false));}
    }
    @Test void substitutedLagAndAlgebraicProfilesKeepBothSolverTraces()throws Exception{
        for(int solver=0;solver<2;solver++)for(int profile=1;profile<=3;profile++)assertEquals(run(false,1,0,3,0,profile,solver,true,false,false),run(true,1,0,3,0,profile,solver,true,false,false));
    }
    @Test void unchangedReferenceInputKeepsBothOrdinarySolverFullTraces()throws Exception{
        for(int solver=0;solver<2;solver++)assertEquals(run(false,1,0,3,0,0,solver,true,false,true),run(true,1,0,3,0,0,solver,true,false,true));
    }
    @Test void twoResolvedRemoteInputsKeepTheirSourcesAndLocalGate()throws Exception{
        for(int solver=0;solver<2;solver++)for(int[] choice:new int[][]{{2,5},{5,2},{6,5}})assertEquals(run(false,choice[0],2,choice[1],2,0,solver,true,false,false),run(true,choice[0],2,choice[1],2,0,solver,true,false,false));
    }
    @Test void freshReceivingStatusAndLivePublicGainKeepHistoryPublication()throws Exception{
        for(int solver=0;solver<2;solver++)assertEquals(run(false,6,0,3,0,0,solver,true,true,false),run(true,6,0,3,0,0,solver,true,true,false));
    }
    private Map<String,Double> rotor(boolean family,int mode)throws Exception{
        var context=load();var m=assertInstanceOf(IeeeVcRoundRotorMachine.class,context.getDStabilityNet().getMachine("Bus1-mach1"));attach(context,mode,0,0,0,0,temporary.resolve("rotor-"+family+"-"+mode+".dyr"));if(family)replace(m);
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());m.setRa(.025);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());m.getIgen();assertTrue(m.getPe()-m.getTerminalActivePower()>.001);assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
        double reference=m.getPe(),mechanical=m.getPm();var values=new LinkedHashMap<String,Double>();
        for(int stage=0;stage<2;stage++){m.getDStabBus().setVoltage(m.getDStabBus().getVoltageMag(),m.getDStabBus().getVoltageAng()+.015);m.setPm(mechanical+.025);m.getIgen();double swing=m.getPe(),terminal=m.getTerminalActivePower();assertTrue(Math.abs(swing-reference)>.01);
            assertTrue(m.getStabilizer().nextStep(.0005,DynamicSimuMethod.MODIFIED_EULER,m,stage));var row=sample(m);double expected=mode==3?swing-reference:(m.getPm()-mechanical)-(swing-reference);assertEquals(expected,row.get("input1"),1e-12);if(mode==3)assertTrue(Math.abs(expected-(terminal-reference))>.001);int current=stage;row.forEach((k,v)->values.put(current+"."+k,v));assertEquals(swing,m.getPe());
        }return values;
    }
    @Test void importedRotorUsesMachinePowerForBothElectricalAndAcceleratingInputs()throws Exception{for(int mode:new int[]{3,4})assertEquals(rotor(false,mode),rotor(true,mode));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validate(boolean family,boolean active)throws Exception{
        var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(active);if(family)replace(m);var d=source(m);var named=((ICMLStateProvider)m.getStabilizer()).getNamedStates();var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.0005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("St2cutStabilizer"));assertFalse(report.uncoveredModels().containsKey("St2cutPhysicalController"));assertEquals(d,source(m));assertEquals(named,((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;
    }
    @Test void validatorKeepsCanonicalUncoveredIdentityWithoutReceiving()throws Exception{for(boolean active:new boolean[]{false,true})assertEquals(validate(false,active),validate(true,active));}
    @Test void invalidDeferredRecordsPreserveAnAttachedFamily()throws Exception{
        for(int variant=0;variant<4;variant++){var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var c=replace(m);var d=data(c.getData(),variant==0?7:2,variant==1?999:0,5,variant==2?999:0,0);String text=record(d);if(variant==3){var values=fields(d);values.remove(values.size()-1);text="1 'ST2CUT' '1' "+String.join(" ",values.stream().map(Object::toString).toList())+" /\n";}var file=temporary.resolve("invalid-"+variant+".dyr");Files.writeString(file,text);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(c,m.getStabilizer());}
    }
    @Test void exactCatalogFieldCountRejectsExtraValuesWithoutReplacingTheFamily()throws Exception{
        var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=source(m);var selected=replace(m);var file=temporary.resolve("extra.dyr");Files.writeString(file,record(d).replace(" /"," 999 /"));var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(selected,m.getStabilizer());assertEquals(d,source(m));
    }
    @Test void sixNamedCoordinatesAndStaggeredRejectionRemainExplicit()throws Exception{
        var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");var c=replace(m);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.initStates(m.getDStabBus()));assertTrue(c.initStates(m.getDStabBus(),m));assertEquals(NAMES,c.getNamedStates().keySet());assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);
    }
}
