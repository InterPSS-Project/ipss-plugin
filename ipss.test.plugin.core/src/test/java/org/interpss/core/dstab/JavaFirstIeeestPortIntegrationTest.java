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
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.ieeest.*;
import com.interpss.dstab.controller.runtime.AcceptedVoltageMeasurement;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine;

/** Native import and physical consumer checks; equations and measurement histories remain in Core. */
class JavaFirstIeeestPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static com.interpss.simu.SimuContext load()throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_esst1a_ieeest.dyr");
    }
    private static List<Object> fields(IeeestData data)throws Exception{
        var result=new ArrayList<Object>();for(var component:IeeestData.class.getRecordComponents())result.add(component.getAccessor().invoke(data));assertEquals(19,result.size());return result;
    }
    private static IeeestData data(IeeestData entered,int mode,int remote,int profile){
        return new IeeestData(mode,remote,entered.a1(),profile==2?0:entered.a2(),entered.a3(),profile==2?0:entered.a4(),entered.a5(),entered.a6(),
                entered.t1(),profile==2?0:entered.t2(),entered.t3(),profile==2?0:entered.t4(),profile==1?0:entered.t5(),entered.t6(),entered.ks(),entered.lsmax(),entered.lsmin(),entered.vcu(),entered.vcl());
    }
    private static String record(IeeestData data)throws Exception{
        var row=new StringBuilder("1 'IEEEST' '1'");for(var value:fields(data))row.append(' ').append(value);return row.append(" /\n").toString();
    }
    private static IeeestData source(Machine machine){return machine.getStabilizer() instanceof IeeestStabilizer c?c.getData():((IeeestPhysicalController)machine.getStabilizer()).getData();}
    private static Pinned attach(com.interpss.simu.SimuContext context,int mode,int remote,int profile,Path file)throws Exception{
        var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var entered=data(source(m),mode,remote,profile);Files.writeString(file,record(entered));
        // The retained valid importer appends; this fixture deliberately prepares a fresh target.
        m.getControllerList().remove(m.getStabilizer());
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());assertEquals(entered,source(m));return new Pinned(m,entered);
    }
    record Pinned(Machine machine,IeeestData data){ }
    /** Preserve the existing importer/default; selection is explicit and keeps the immutable record. */
    private static IeeestPhysicalController replace(Machine m){
        var old=(IeeestStabilizer)m.getStabilizer();var data=old.getData();String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();double reference=old.getRefPoint();
        m.getControllerList().remove(old);var c=assertInstanceOf(IeeestPhysicalController.class,IeeestModels.install(DynModelSelector.legacy().use("IEEEST",DynModelSelector.Implementation.FAMILY),id,data,m));
        c.one=old.one;c.setName(name);c.setCategory(category);c.setStatus(active);c.setRefPoint(reference);assertSame(c,m.getStabilizer());assertSame(data,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());return c;
    }
    private static Map<String,Double> sample(Machine m)throws Exception{
        var values=new LinkedHashMap<String,Double>();values.put("Pe",m.getPe());values.put("Pm",m.getPm());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());
        for(var value:m.getDStabBus().getNetwork().getBusList()){var bus=(BaseDStabBus<?,?>)value;values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());}
        var c=m.getStabilizer();values.put("Vs",c.getOutput(m));((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        if(c instanceof IeeestStabilizer n){values.put("lagRate",((SecondOrderLagBlock)n.getNamedStateBlocks().get("secondOrderLag")).getRate());values.put("notchOutput",((SecondOrderLeadLagBlock)n.getNamedStateBlocks().get("secondOrderLeadLag")).getSecondState());values.put("unclipped",n.getUnclippedOutput());values.put("derivative",n.getVoltageDerivative());values.put("acceptedVoltage",n.getVoltageDerivativeMemory());values.put("selectedInput",n.getNamedStateBlocks().get("secondOrderLag").getU());}
        else{var f=(IeeestPhysicalController)c;values.put("lagRate",f.getState(1));values.put("notchOutput",f.getState(3));values.put("unclipped",f.getUnclippedOutput());values.put("derivative",f.getVoltageDerivative());values.put("acceptedVoltage",f.getVoltageDerivativeMemory());values.put("selectedInput",f.getFamily().inputValue(f.getRow(),IeeestEquations.HELD_LAG));assertEquals(values.get("Vs"),f.getFamily().output(f.getRow(),IeeestEquations.VS));assertEquals(f.getNamedStates(),f.getRecordedStates());}
        c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));
        m.getExciter().getStates(m,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));
        values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int mode,int remote,int profile,int solver,boolean fault,boolean lifecycle,boolean reference)throws Exception{
        var context=load();var net=context.getDStabilityNet();var pin=attach(context,mode,remote,profile,temporary.resolve("model-"+family+"-"+mode+"-"+remote+"-"+profile+"-"+solver+".dyr"));var m=pin.machine;
        if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double h=reference?.0005:.00025;int count=reference?2000:320;algo.setSimuStepSec(h);algo.setTotalSimuTimeSec(count*h);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,reference?.05:.017,reference?.05:.009),"Fault");
        assertTrue(algo.initialization());if(lifecycle)assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
        if(remote!=0&&family)assertEquals(Set.of("Bus2"),((IeeestPhysicalController)m.getStabilizer()).requiredBusFrequencyIds());
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0,signal=0;
        for(int k=0;k<count;k++){
            if(lifecycle){if(k==50||k==120)m.getStabilizer().setStatus(k!=50);if(k==160||k==240){double gain=k==160?-.5*pin.data.ks():pin.data.ks();if(m.getStabilizer() instanceof IeeestStabilizer c)c.ks=gain;else ((IeeestPhysicalController)m.getStabilizer()).ks=gain;}}
            assertTrue(algo.solveDEqnStep(true));var row=sample(m);rows.add(row);movement=Math.max(movement,Math.abs(row.get("Pe")-rows.get(0).get("Pe")));signal=Math.max(signal,Math.abs(row.get("Vs")));
        }
        if(fault){assertTrue(movement>1e-5);if(mode!=6||solver==0)assertTrue(signal>1e-15,"Source must move: mode="+mode+" solver="+solver);else{assertEquals(0,signal);assertEquals(0,rows.get(rows.size()-1).get("derivative"));}}
        assertEquals(pin.data,source(m));return rows;
    }
    @Test void importedRecordAndExplicitSelectionPreserveIdentityAndMetadata()throws Exception{
        var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");var old=assertInstanceOf(IeeestStabilizer.class,m.getStabilizer());var d=old.getData();assertEquals(19,fields(d).size());old.setName("Custom IEEEST");old.setCategory("Custom category");old.setStatus(false);old.setRefPoint(.125);old.one=-.75;var c=replace(m);assertSame(d,c.getData());assertEquals("Custom IEEEST",c.getName());assertEquals(-.75,c.one);assertFalse(c.isActive());
    }
    @Test void sixSourcesKeepBothOrdinarySolverFlatAndFaultTraces()throws Exception{
        for(int solver=0;solver<2;solver++)for(int mode=1;mode<=6;mode++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,mode,0,0,solver,fault,false,false),run(true,mode,0,0,solver,fault,false,false));
    }
    @Test void zeroNumeratorAndAlgebraicProfilesKeepBothSolverTraces()throws Exception{
        for(int solver=0;solver<2;solver++)for(int profile:new int[]{1,2})assertEquals(run(false,1,0,profile,solver,true,false,false),run(true,1,0,profile,solver,true,false,false));
    }
    @Test void unchangedReferenceInputKeepsBothOrdinarySolverFullTraces()throws Exception{
        for(int solver=0;solver<2;solver++)assertEquals(run(false,1,0,0,solver,true,false,true),run(true,1,0,0,solver,true,false,true));
    }
    @Test void remoteMeasurementsKeepTheirResolvedSourcesAndLocalGate()throws Exception{
        for(int solver=0;solver<2;solver++)for(int mode:new int[]{2,5,6})assertEquals(run(false,mode,2,0,solver,true,false,false),run(true,mode,2,0,solver,true,false,false));
    }
    @Test void freshReceivingStatusAndLiveKsKeepAcceptedHistoryPublication()throws Exception{
        for(int solver=0;solver<2;solver++)assertEquals(run(false,6,0,0,solver,true,true,false),run(true,6,0,0,solver,true,true,false));
    }
    private Map<String,Double> rotor(boolean family,int mode)throws Exception{
        var context=load();var net=context.getDStabilityNet();var pin=attach(context,mode,0,0,temporary.resolve("rotor-"+family+"-"+mode+".dyr"));var m=assertInstanceOf(IeeeVcRoundRotorMachine.class,pin.machine);if(family)replace(m);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());m.setRa(.025);context.getDynSimuAlgorithm().setSimuOutputHandler(new StateMonitor());assertTrue(context.getDynSimuAlgorithm().initialization());m.getIgen();assertTrue(m.getPe()-m.getTerminalActivePower()>.001);assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
        double reference=mode==3?m.getTerminalActivePower():m.getPe(),mechanical=m.getPm();var values=new LinkedHashMap<String,Double>();
        for(int stage=0;stage<2;stage++){m.getDStabBus().setVoltage(m.getDStabBus().getVoltageMag(),m.getDStabBus().getVoltageAng()+.015);m.setPm(mechanical+.025);
            m.getIgen();double terminal=m.getTerminalActivePower(),swing=m.getPe();assertTrue(Math.abs(terminal-reference)>.01);assertTrue(m.getStabilizer().nextStep(.0005,DynamicSimuMethod.MODIFIED_EULER,m,stage));
            var row=sample(m);double expected=mode==3?terminal-reference:(m.getPm()-mechanical)-(swing-reference);assertEquals(expected,row.get("selectedInput"),1e-12);int currentStage=stage;row.forEach((k,v)->values.put(currentStage+"."+k,v));assertEquals(swing,m.getPe());
        }return values;
    }
    @Test void importedRotorUsesTerminalPowerForModeThreeAndAirGapPowerForModeFour()throws Exception{
        for(int mode:new int[]{3,4})assertEquals(rotor(false,mode),rotor(true,mode));
    }
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validate(boolean family,int variant)throws Exception{
        var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(variant!=1);if(family)replace(m);var data=source(m);var named=((ICMLStateProvider)m.getStabilizer()).getNamedStates();
        var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.0005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("IeeestStabilizer"));assertFalse(report.uncoveredModels().containsKey("IeeestPhysicalController"));assertEquals(data,source(m));assertEquals(named,((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;
    }
    @Test void validatorKeepsCanonicalUncoveredIdentityWithoutReceiving()throws Exception{
        for(int variant=0;variant<2;variant++)assertEquals(validate(false,variant),validate(true,variant));
    }
    @Test void invalidDeferredRecordDoesNotReplaceAnAttachedFamily()throws Exception{
        for(int variant=0;variant<3;variant++){var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var c=replace(m);String text=record(data(c.getData(),variant==0?0:2,variant==1?999:0,0));if(variant==2)text=text.substring(0,text.lastIndexOf(' ',text.lastIndexOf(' ')-1))+" /\n";var file=temporary.resolve("invalid-"+variant+".dyr");Files.writeString(file,text);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(c,m.getStabilizer());}
    }
    @Test void catalogFieldCountRejectsExtraValuesWithoutReplacingTheFamily()throws Exception{
        var context=load();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=source(m);var selected=replace(m);var file=temporary.resolve("extra-field.dyr");Files.writeString(file,record(d).replace(" /"," 999 /"));var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(selected,m.getStabilizer());assertEquals(d,source(m));
    }
    @Test void namedStateShapeAndStaggeredRejectionRemainExplicit()throws Exception{
        var context=load();var m=context.getDStabilityNet().getMachine("Bus1-mach1");var c=replace(m);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.initStates(m.getDStabBus()));assertTrue(c.initStates(m.getDStabBus(),m));assertEquals(Set.of("secondOrderLag","secondOrderLeadLag","leadLag1","leadLag2","washout"),c.getNamedStates().keySet());assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);
    }
}
