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
import com.interpss.dstab.controller.gov.hygovr.PsseHygovrGovernor;
import com.interpss.dstab.controller.gov.hygovr.PsseHygovrGovernorData;
import com.interpss.dstab.controller.gov.hygovr.HygovrEquations;
import com.interpss.dstab.controller.gov.hygovr.HygovrModels;
import com.interpss.dstab.mach.Machine;

/** Unchanged native record/case import and explicit family attachment with reference commands and complete stage histories. */
class JavaFirstHygovrPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static final double[] DATA={0,0,.02,.6,.02,.8,.15,6.5,2,0,0,.2,.05,0,4,.1,.077,.077,1,0,0,1.2,1,1,0,10.35};
    private static void profile(PsseHygovrGovernorData d,int p){if(p==1){d.setTd(0);d.setT2(0);d.setT4(0);d.setT6(0);d.setT8(0);d.setTt(0);d.setTp(0);}if(p==2){d.setTd(.0001);d.setT2(.0001);d.setT4(.0001);d.setT6(.0001);d.setT8(.0001);d.setTt(.0001);d.setTp(.0001);}if(p==3){d.setTrate(200);d.setDb1(.0001);d.setErr(.00005);}if(p==4){d.setPmax(.2);d.setPmin(.8);d.setVelopen(-.077);d.setVelclose(.077);d.setDb2(.01);d.setDb1(.001);d.setErr(.0005);}}
    private static double[] signature(PsseHygovrGovernorData d){double[] values=new double[44];HygovrEquations.INSTANCE.applyData(new HygovrEquations.Data(d),values);return Arrays.copyOf(values,26);}
    private com.interpss.simu.SimuContext load(boolean alias)throws Exception{return load(alias?"hygovru":"HYGOVR1");}
    private com.interpss.simu.SimuContext load(String name)throws Exception{
        IpssCorePlugin.init();String original=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_gastwdd.dyr"));StringBuilder record=new StringBuilder("1 '"+name+"' 1");for(double value:DATA)record.append(' ').append(value);record.append(" /");String text=original.lines().map(line->line.contains("'GASTWDD'")?record.toString():line).collect(java.util.stream.Collectors.joining("\n"))+"\n";Path input=Files.createTempFile(temporary,"hygovr-",".dyr");Files.writeString(input,text);
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT+"SMIB_v33.raw",input.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return context;
    }
    private static PsseHygovrGovernorData data(Machine m){return m.getGovernor() instanceof PsseHygovrGovernor c?c.getData():((HygovrModels.Controller)m.getGovernor()).getData();}
    private static void replace(Machine m,PsseHygovrGovernor source){m.getControllerList().remove(source);var c=assertInstanceOf(HygovrModels.Controller.class,HygovrModels.install(DynModelSelector.legacy().use("HYGOVR",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m));c.setCategory(source.getCategory());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(1,c.getFamily().size());assertEquals(10,c.staggeredStateCount());assertInstanceOf(com.interpss.dstab.controller.runtime.PreparedStaggeredController.class,c);}
    private List<Map<String,Double>> run(boolean family,int other,boolean alias,boolean fault,int p,boolean companion)throws Exception{
        var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=assertInstanceOf(PsseHygovrGovernor.class,m.getGovernor());assertEquals("HYGOVR1",source.getName());profile(source.getData(),p);var before=signature(source.getData());if(family)replace(m,source);assertArrayEquals(before,signature(data(m)));
        if(companion){var d=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05);new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",d);}
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(other==1)algo.setSolver(new DStabSolverImpl(algo));if(other==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());double pm=(double)m.getGovernor().getClass().getMethod("getRefPoint").invoke(m.getGovernor());var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<200;n++){var c=m.getGovernor();if(n==30||n==110)c.setRefPoint(pm+(n==30?.02:-.01));assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}return rows;
    }
    private static double[] raw(Machine m)throws Exception{
        var c=m.getGovernor();if(c instanceof HygovrModels.Controller f)return f.getRawStateSnapshot();double[] v=new double[62];var type=PsseHygovrGovernor.class;
        for(int k=0;k<3;k++){var field=type.getDeclaredField(new String[]{"state","oldState","oldDerivatives"}[k]);field.setAccessible(true);Object record=field.get(c);var members=record.getClass().getRecordComponents();for(int i=0;i<10;i++){var method=members[i].getAccessor();method.setAccessible(true);v[10*k+i]=(double)method.invoke(record);}}
        var field=type.getDeclaredField("effective");field.setAccessible(true);Object effective=field.get(c);for(int i=0;i<14;i++){if(effective==null)v[30+i]=Double.NaN;else{var method=effective.getClass().getRecordComponents()[i].getAccessor();method.setAccessible(true);v[30+i]=(double)method.invoke(effective);}}
        String[] names={"integrationStep","minimumTimeConstantMultiplier","governorToMachineBase","governorBaseMva","reference","currentGate","committedGate","currentHead","currentOutput","currentProcessedSpeed"};for(int i=0;i<10;i++){field=type.getDeclaredField(names[i]);field.setAccessible(true);v[44+i]=field.getDouble(c);}field=type.getDeclaredField("speedDeadbandMode");field.setAccessible(true);v[54]=((Enum<?>)field.get(c)).ordinal()-1;
        String[] held={"staggeredInputsHeld","staggeredHeldSpeed","staggeredHeldPower","staggeredHeldFrequency","staggeredOuterStep","staggeredSubsteps","initialized"};for(int i=0;i<7;i++){field=type.getDeclaredField(held[i]);field.setAccessible(true);v[55+i]=i==0||i==6?(field.getBoolean(c)?1:0):((Number)field.get(c)).doubleValue();}return v;
    }
    private static Map<String,Double> sample(Machine m)throws Exception{var values=new LinkedHashMap<String,Double>();var c=m.getGovernor();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("Efd",m.getEfd());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));for(String name:new String[]{"getGatePosition","getGateOutput","getWaterFlow","getHead","getProcessedSpeedDeviation","getInputSpeedState","getLeadLag12State","getLeadLag34State","getLeadLag56State","getLeadLag78State","getGovernorState","getVelocityState","getElectricalPowerState","getGovernorBaseMva","getEffectiveTd","getEffectiveTp","getEffectiveTt","getEffectiveTw","getEffectivePmax","getEffectivePmin","getRefPoint"})values.put(name,(double)c.getClass().getMethod(name).invoke(c));double[] raw=raw(m);for(int i=0;i<raw.length;i++)values.put("raw."+i,raw[i]);for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((key,value)->values.put("LCFB1."+key,value));return Map.copyOf(values);}
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b){assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i),b.get(i),"sample="+i);}
    @Test void nativeRecordKeepsTwentySixValuesAndAllEstablishedAliases()throws Exception{for(String name:new String[]{"HYGOVR","HYGOVR1","HYGOVRU"}){assertEquals(26,DynamicModelCatalog.find(name).orElseThrow().parameterCount());assertEquals("HYGOVR",DynamicModelCatalog.canonicalName(name));assertInstanceOf(PsseHygovrGovernor.class,load(name).getDStabilityNet().getMachine("Bus1-mach1").getGovernor());}}
    @Test void recordCaseAndThreeSolversMatchUnfaultedAndFaultedCommands()throws Exception{for(boolean alias:new boolean[]{false,true})for(int other=0;other<3;other++)for(boolean fault:new boolean[]{false,true})same(run(false,other,alias,fault,0,false),run(true,other,alias,fault,0,false));}
    @Test void bypassRatingDeadbandAndCurveProfilesKeepEveryHistory()throws Exception{for(int p:new int[]{1,2,3,4})for(int other=0;other<3;other++)same(run(false,other,false,true,p,false),run(true,other,false,true,p,false));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int p)throws Exception{var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PsseHygovrGovernor)m.getGovernor();profile(source.getData(),p%5);if(family)replace(m,source);if(p==5)m.getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("PsseHygovrGovernor"));assertFalse(report.checkedModels().containsKey("PsseHygovrGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;}
    @Test void validationPreservesExistingUncoveredStatusIdentityAndInactivePolicy()throws Exception{for(int p=0;p<6;p++)assertEquals(validation(false,p),validation(true,p));}
    @Test void lcfb1CompanionKeepsDefaultMeasurementAndReferenceBehavior()throws Exception{for(int other=0;other<3;other++)same(run(false,other,false,true,3,true),run(true,other,false,true,3,true));}
    @Test void receivingCorrectionsKeepRawRecordAndMatchNative()throws Exception{double[][] values=new double[2][];for(int selection=0;selection<2;selection++){var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PsseHygovrGovernor)m.getGovernor();if(selection==1)replace(m,source);data(m).setTd(.003);data(m).setTp(.003);data(m).setTt(.006);data(m).setTw(.003);var before=signature(data(m));((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getGovernor()).configureIntegrationStep(.01);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.initStates(m.getDStabBus()));assertTrue(m.getGovernor().initStates(m.getDStabBus(),m));assertArrayEquals(before,signature(data(m)));values[selection]=raw(m);assertEquals(.01,values[selection][30]);assertEquals(.01,values[selection][35]);assertEquals(0,values[selection][36]);}assertArrayEquals(values[0],values[1]);}
    private List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> policy(boolean family,boolean alias,Path file)throws Exception{var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m,(PsseHygovrGovernor)m.getGovernor());var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());var before=raw(m);var report=org.interpss.fadapter.psse.PsseGovernorBsgProcessor.apply(net,org.interpss.fadapter.psse.PsseGovernorBsgProcessor.read(file));assertArrayEquals(before,raw(m));return report;}
    @Test void bsgKeepsUnsupportedPolicyAndDuplicateReportsWithoutChangingHistories()throws Exception{for(boolean alias:new boolean[]{false,true})for(int code:new int[]{0,1,2}){Path file=temporary.resolve("policy-"+code+".bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var a=policy(false,alias,file);assertEquals(a,policy(true,alias,file));assertEquals(code==0?org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.NORMAL:org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,a.getFirst().status());}}
}
