package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.gov.wpidhy.PsseWpidhydGovernor;
import com.interpss.dstab.controller.gov.wpidhy.PsseWpidhydGovernorData;
import com.interpss.dstab.controller.gov.wpidhy.WpidhydEquations;
import com.interpss.dstab.controller.gov.wpidhy.WpidhydModels;
import com.interpss.dstab.mach.Machine;

/** Unchanged native/alias import and explicit family attachment with auxiliary commands and complete stage histories. */
class JavaFirstWpidhydPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static void profile(PsseWpidhydGovernorData d,int p){if(p==1){d.setTreg(0);d.setTa(0);d.setTb(0);d.setTw(0);}if(p==2){d.setTreg(.0001);d.setTa(.00001);d.setTb(.0001);d.setTw(.0001);d.setVelmax(-.37);d.setVelmin(.41);d.setGmax(.4);d.setGmin(.8);d.setPmax(.4);d.setPmin(.8);}if(p==3){d.setDbH(.0001);d.setDbL(-.0002);d.setTrate(200);}if(p==4){d.setG0(.07);d.setP1(.4);d.setP2(.9);d.setP3(1.4);d.setReg(-.07);d.setD(.17);}}
    private static double[] signature(PsseWpidhydGovernorData d){double[] values=new double[37];WpidhydEquations.INSTANCE.applyData(new WpidhydEquations.Data(d),values);return Arrays.copyOf(values,24);}
    private com.interpss.simu.SimuContext load(boolean alias)throws Exception{
        IpssCorePlugin.init();Path input=Path.of(ROOT+"SMIB_v33_genrou_wpidhyd.dyr");if(alias){Path target=Files.createTempFile(temporary,"wpidhydu-",".dyr");String text=Files.readString(input);assertTrue(text.contains("'WPIDHYD'"));Files.writeString(target,text.replace("'WPIDHYD'","'WPIDHYDU'"));input=target;}
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT+"SMIB_v33.raw",input.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return context;
    }
    private static PsseWpidhydGovernorData data(Machine m){return m.getGovernor() instanceof PsseWpidhydGovernor c?c.getData():((WpidhydModels.Controller)m.getGovernor()).getData();}
    private static void replace(Machine m,PsseWpidhydGovernor source){m.getControllerList().remove(source);var c=assertInstanceOf(WpidhydModels.Controller.class,WpidhydModels.install(DynModelSelector.legacy().use("WPIDHYD",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m));c.setCategory(source.getCategory());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(1,c.getFamily().size());assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);}
    private List<Map<String,Double>> run(boolean family,boolean other,boolean alias,boolean fault,int p,boolean companion)throws Exception{
        var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=assertInstanceOf(PsseWpidhydGovernor.class,m.getGovernor());assertEquals("WPIDHYD",source.getName());profile(source.getData(),p);var before=signature(source.getData());if(family)replace(m,source);assertArrayEquals(before,signature(data(m)));
        if(companion){var d=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05);new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",d);}
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(other)algo.setSolver(new DStabSolverImpl(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());double pm=m.getPm();var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<200;n++){var c=m.getGovernor();if(n==20||n==140)c.getClass().getMethod("setAuxiliaryInput",double.class).invoke(c,n==20?.01:-.005);if(n==30||n==110)c.setRefPoint(pm+(n==30?.02:-.01));boolean solved=algo.solveDEqnStep(true);if(!solved){assertEquals(2,p,"Only the declared minimum-time profile may retain a native numerical failure");var terminal=new LinkedHashMap<String,Double>(sample(m));terminal.put("terminal.failure",1.);rows.add(Map.copyOf(terminal));return rows;}rows.add(sample(m));}return rows;
    }
    private static double[] raw(Machine m)throws Exception{if(m.getGovernor() instanceof WpidhydModels.Controller c)return c.getRawStateSnapshot();var c=(PsseWpidhydGovernor)m.getGovernor();double[] values=new double[26];String[] names={"powerMeasurement","piIntegrator","firstLagState","secondLagState","servoRate","gate","waterState"},records={"state","oldState","oldDerivatives"};for(int k=0;k<3;k++){var field=PsseWpidhydGovernor.class.getDeclaredField(records[k]);field.setAccessible(true);Object value=field.get(c);for(int i=0;i<7;i++){var getter=value.getClass().getDeclaredMethod(names[i]);getter.setAccessible(true);values[7*k+i]=(double)getter.invoke(value);}}String[] fields={"reference","auxiliaryInput","governorToMachineBase","currentOutput","committedControlError"};for(int i=0;i<5;i++){var field=PsseWpidhydGovernor.class.getDeclaredField(fields[i]);field.setAccessible(true);values[21+i]=field.getDouble(c);}return values;}
    private static Map<String,Double> sample(Machine m)throws Exception{var values=new LinkedHashMap<String,Double>();var c=m.getGovernor();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("Efd",m.getEfd());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());((ICMLStateProvider)c).getNamedStates().forEach((key,value)->values.put("named."+key,value));c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));for(String name:new String[]{"getMeasuredPowerDeviation","getControlError","getPidOutput","getFirstLagOutput","getSecondLagOutput","getServoRate","getGatePosition","getWaterColumnOutput"})values.put(name,(double)c.getClass().getMethod(name).invoke(c));double[] raw=raw(m);for(int i=0;i<raw.length;i++)values.put("raw."+i,raw[i]);for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((key,value)->values.put("LCFB1."+key,value));return Map.copyOf(values);}
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b){assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i),b.get(i),"sample="+i);}
    @Test void nativeRecordAndAliasKeepTwentyFourValues(){assertEquals(24,DynamicModelCatalog.find("WPIDHYD").orElseThrow().parameterCount());assertEquals(DynamicModelCatalog.find("WPIDHYD"),DynamicModelCatalog.find("WPIDHYDU"));}
    @Test void aliasesAndBothSolversMatchUnfaultedAndFaultedCommandTrajectories()throws Exception{for(boolean alias:new boolean[]{false,true})for(boolean other:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})same(run(false,other,alias,fault,0,false),run(true,other,alias,fault,0,false));}
    @Test void bypassRatingDeadbandLimitAndNonlinearCurveProfilesKeepEveryHistory()throws Exception{for(int p:new int[]{1,3,4})for(boolean other:new boolean[]{false,true})same(run(false,other,false,true,p,false),run(true,other,false,true,p,false));}
    @Test void preparedMinimumTimesPreserveNativeFailurePointAndPartialHistories()throws Exception{boolean observedFailure=false;for(boolean other:new boolean[]{false,true}){var nativeRows=run(false,other,false,true,2,false);same(nativeRows,run(true,other,false,true,2,false));observedFailure|=nativeRows.getLast().containsKey("terminal.failure");}assertTrue(observedFailure,"Retain the diagnosed native failure instead of silently changing its profile");}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int p)throws Exception{var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PsseWpidhydGovernor)m.getGovernor();profile(source.getData(),p%5);if(family)replace(m,source);if(p==5)m.getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("PsseWpidhydGovernor"));assertFalse(report.checkedModels().containsKey("PsseWpidhydGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;}
    @Test void validationPreservesExistingUncoveredStatusIdentityAndInactivePolicy()throws Exception{for(int p=0;p<6;p++)assertEquals(validation(false,p),validation(true,p));}
    private static final class ObservedWpidhyd extends PsseWpidhydGovernor{int reads;ObservedWpidhyd(){super("Observed","WPIDHYD","test");}@Override public PsseWpidhydGovernorData getData(){reads++;return super.getData();}}
    @Test void nativeSubtypeRemainsUncoveredWithoutNewBeanInspections()throws Exception{var context=load(false);var m=context.getDStabilityNet().getMachine("Bus1-mach1");m.getControllerList().remove(m.getGovernor());var source=new ObservedWpidhyd();source.setMachine(m);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(context.getDStabilityNet(),.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("ObservedWpidhyd"));assertEquals(0,source.reads);}
    @Test void lcfb1CompanionKeepsDefaultMeasurementAndReferenceBehavior()throws Exception{for(boolean other:new boolean[]{false,true})same(run(false,other,false,true,3,true),run(true,other,false,true,3,true));}
    private List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> policy(boolean family,boolean alias,Path file)throws Exception{var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m,(PsseWpidhydGovernor)m.getGovernor());var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());var before=raw(m);var report=org.interpss.fadapter.psse.PsseGovernorBsgProcessor.apply(net,org.interpss.fadapter.psse.PsseGovernorBsgProcessor.read(file));assertArrayEquals(before,raw(m));return report;}
    @Test void bsgKeepsUnsupportedPolicyAndDuplicateReportsWithoutChangingHistories()throws Exception{for(boolean alias:new boolean[]{false,true})for(int code:new int[]{0,1,2}){Path file=temporary.resolve("policy-"+code+".bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var a=policy(false,alias,file);assertEquals(a,policy(true,alias,file));assertEquals(code==0?org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.NORMAL:org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,a.getFirst().status());}}
}
