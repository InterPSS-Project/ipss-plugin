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
import com.interpss.dstab.controller.gov.pidgov.PssePidgovdGovernor;
import com.interpss.dstab.controller.gov.pidgov.PssePidgovdGovernorData;
import com.interpss.dstab.controller.gov.pidgov.PidgovdEquations;
import com.interpss.dstab.controller.gov.pidgov.PidgovdModels;
import com.interpss.dstab.mach.Machine;

/** Unchanged native record/case import and explicit family attachment with reference commands and complete stage histories. */
class JavaFirstPidgovdPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static final double[] DATA={1,.04,.1,1.5,.5,.2,.02,.1,.1,0,.3,.2,.6,.8,1,1,0,1,.5,.2,-.2,.0001,-.0002,100};
    private static void profile(PssePidgovdGovernorData d,int p){if(p==1){d.setTreg(0);d.setTa(0);d.setTw(0);}if(p==2){d.setTa(.0001);d.setTb(.0001);d.setTw(.0001);}if(p==3){d.setFeedback(0);d.setTrate(200);d.setDbH(.001);d.setDbL(-.002);}if(p==4){d.setGmax(.2);d.setGmin(.8);d.setVelmax(-.2);d.setVelmin(.1);d.setP1(0);}if(p==5)d.setTb(0);}
    private static double[] signature(PssePidgovdGovernorData d){double[] values=new double[34];PidgovdEquations.INSTANCE.applyData(new PidgovdEquations.Data(d),values);return Arrays.copyOf(values,24);}
    private com.interpss.simu.SimuContext load(boolean alias)throws Exception{return load(alias?"pidgovdu":"PIDGOVD");}
    private com.interpss.simu.SimuContext load(String name)throws Exception{
        IpssCorePlugin.init();String original=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_pidgovd.dyr"));StringBuilder record=new StringBuilder("1 '"+name+"' 1");for(int i=0;i<(name.equalsIgnoreCase("PIDGOV")?21:24);i++){record.append(' ');if(i==0)record.append((int)DATA[i]);else record.append(DATA[i]);}record.append(" /");String text=original.lines().map(line->line.contains("'PIDGOVD'")?record.toString():line).collect(java.util.stream.Collectors.joining("\n"))+"\n";Path input=Files.createTempFile(temporary,"pidgovd-",".dyr");Files.writeString(input,text);
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT+"SMIB_v33.raw",input.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return context;
    }
    private static PssePidgovdGovernorData data(Machine m){return m.getGovernor() instanceof PssePidgovdGovernor c?c.getData():((PidgovdModels.Controller)m.getGovernor()).getData();}
    private static void replace(Machine m,PssePidgovdGovernor source){m.getControllerList().remove(source);var c=assertInstanceOf(PidgovdModels.Controller.class,PidgovdModels.install(DynModelSelector.legacy().use("PIDGOVD",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m));c.setCategory(source.getCategory());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(1,c.getFamily().size());assertEquals(7,c.staggeredStateCount());assertInstanceOf(com.interpss.dstab.controller.runtime.PreparedStaggeredController.class,c);}
    private List<Map<String,Double>> run(boolean family,int other,boolean alias,boolean fault,int p,boolean companion)throws Exception{
        return runModel(family,other,alias?"pidgovdu":"PIDGOVD",fault,p,companion);
    }
    private List<Map<String,Double>> runModel(boolean family,int other,String model,boolean fault,int p,boolean companion)throws Exception{
        var context=load(model);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=assertInstanceOf(PssePidgovdGovernor.class,m.getGovernor());assertEquals(model.equals("PIDGOV")?"PIDGOV":"PIDGOVD",source.getName());profile(source.getData(),p);var before=signature(source.getData());if(family)replace(m,source);assertArrayEquals(before,signature(data(m)));
        if(companion){var d=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05);new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",d);}
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(other==1)algo.setSolver(new DStabSolverImpl(algo));if(other==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<200;n++){var c=m.getGovernor();if(n==30||n==110){c.setRefPoint((n==30?.5:.4));if(c instanceof PssePidgovdGovernor g)g.setAuxiliaryInput(n==30?.02:-.01);else ((PidgovdModels.Controller)c).setAuxiliaryInput(n==30?.02:-.01);}assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}return rows;
    }
    private static double[] record(PssePidgovdGovernor n,String name)throws Exception{var f=PssePidgovdGovernor.class.getDeclaredField(name);f.setAccessible(true);Object value=f.get(n);var components=value.getClass().getRecordComponents();double[] v=new double[7];for(int i=0;i<7;i++){var method=components[i].getAccessor();method.setAccessible(true);v[i]=(double)method.invoke(value);}return v;}
    private static double[] raw(Machine m)throws Exception {
        var c=m.getGovernor();if(c instanceof PidgovdModels.Controller f)return f.getRawStateSnapshot();var n=(PssePidgovdGovernor)c;double[] v=new double[42];
        for(int k=0;k<3;k++)System.arraycopy(record(n,new String[]{"state","oldState","oldDerivatives"}[k]),0,v,7*k,7);
        String[] names={"reference","auxiliaryInput","governorToMachineBase","integrationStep","minimumTimeConstantMultiplier","effectiveTa","effectiveTb","effectiveTw","effectiveGmax","effectiveGmin","effectiveVelmax","effectiveVelmin","committedControlError","currentOutput","initialized","staggeredInputsHeld","staggeredHeldSpeed","staggeredHeldPower","staggeredHeldFrequency","staggeredOuterStep","staggeredSubsteps"};
        for(int i=0;i<names.length;i++){var field=PssePidgovdGovernor.class.getDeclaredField(names[i]);field.setAccessible(true);Object value=field.get(n);v[21+i]=value instanceof Boolean b?(b?1:0):((Number)value).doubleValue();}return v;
    }
    private static Map<String,Double> sample(Machine m)throws Exception{var values=new LinkedHashMap<String,Double>();var c=m.getGovernor();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("Efd",m.getEfd());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));for(String name:new String[]{"getReference","getGatePosition","getDroopFilterOutput","getPiOutput","getDerivativeOutput","getRegulatorOutput","getWaterColumnOutput","getWaterState","getInputSensorState","getPiControllerState","getFirstRegulatorState","getDerivativeControllerState","getSecondRegulatorState","getWaterInertiaState","getEffectiveTa","getEffectiveTb","getEffectiveTw","getEffectiveGmax","getEffectiveGmin","getEffectiveVelmax","getEffectiveVelmin"})values.put(name,(double)c.getClass().getMethod(name).invoke(c));double[] raw=raw(m);for(int i=0;i<raw.length;i++)values.put("raw."+i,raw[i]);for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((key,value)->values.put("LCFB1."+key,value));return Map.copyOf(values);}
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b){assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i),b.get(i),"sample="+i);}
    @Test void nativeRecordsKeepExactFieldCountsAndEstablishedAlias()throws Exception{for(String name:new String[]{"PIDGOV","PIDGOVD","pidgovdu"}){assertEquals(name.equals("PIDGOV")?21:24,DynamicModelCatalog.find(name).orElseThrow().parameterCount());var m=load(name).getDStabilityNet().getMachine("Bus1-mach1");assertInstanceOf(PssePidgovdGovernor.class,m.getGovernor());assertEquals(name.equals("PIDGOV")?0:100,((PssePidgovdGovernor)m.getGovernor()).getData().getTrate());}}
    @Test void recordCaseAndThreeSolversMatchUnfaultedAndFaultedCommands()throws Exception{for(boolean alias:new boolean[]{false,true})for(int other=0;other<3;other++)for(boolean fault:new boolean[]{false,true})same(run(false,other,alias,fault,0,false),run(true,other,alias,fault,0,false));}
    @Test void bypassRatingDeadbandAndCurveProfilesKeepEveryHistory()throws Exception{for(int p:new int[]{1,2,3,4})for(int other=0;other<3;other++)same(run(false,other,false,true,p,false),run(true,other,false,true,p,false));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int p)throws Exception{var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PssePidgovdGovernor)m.getGovernor();profile(source.getData(),p%5);if(family)replace(m,source);if(p==5)m.getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("PssePidgovdGovernor"));assertFalse(report.checkedModels().containsKey("PssePidgovdGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;}
    @Test void validationPreservesExistingUncoveredStatusIdentityAndInactivePolicy()throws Exception{for(int p=0;p<6;p++)assertEquals(validation(false,p),validation(true,p));}
    @Test void lcfb1CompanionKeepsDefaultMeasurementAndReferenceBehavior()throws Exception{for(int other=0;other<3;other++)same(run(false,other,false,true,3,true),run(true,other,false,true,3,true));}
    @Test void receivingCorrectionsKeepRawRecordAndMatchNative()throws Exception{double[][] values=new double[2][];for(int selection=0;selection<2;selection++){var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PssePidgovdGovernor)m.getGovernor();if(selection==1)replace(m,source);data(m).setTa(.003);data(m).setTb(.003);data(m).setTw(.003);var before=signature(data(m));((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getGovernor()).configureIntegrationStep(.01);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.initStates(m.getDStabBus()));assertTrue(m.getGovernor().initStates(m.getDStabBus(),m));assertArrayEquals(before,signature(data(m)));values[selection]=raw(m);assertEquals(.005,values[selection][26]);assertEquals(.01,values[selection][27]);assertEquals(.01,values[selection][28]);}assertArrayEquals(values[0],values[1]);}
    private List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> policy(boolean family,boolean alias,Path file)throws Exception{var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m,(PssePidgovdGovernor)m.getGovernor());var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());var before=raw(m);var report=org.interpss.fadapter.psse.PsseGovernorBsgProcessor.apply(net,org.interpss.fadapter.psse.PsseGovernorBsgProcessor.read(file));assertArrayEquals(before,raw(m));return report;}
    @Test void bsgKeepsUnsupportedPolicyAndDuplicateReportsWithoutChangingHistories()throws Exception{for(boolean alias:new boolean[]{false,true})for(int code:new int[]{0,1,2}){Path file=temporary.resolve("policy-"+code+".bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var a=policy(false,alias,file);assertEquals(a,policy(true,alias,file));assertEquals(code==0?org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.NORMAL:org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,a.getFirst().status());}}
    @Test void pidgovTwentyOneFieldRecordKeepsFamilyMachineBaseAndCoupledHistories()throws Exception{for(int solver=0;solver<3;solver++)for(boolean fault:new boolean[]{false,true})same(runModel(false,solver,"PIDGOV",fault,0,false),runModel(true,solver,"PIDGOV",fault,0,false));}
    @Test void unsupportedNativeLocalResolutionRemainsRejectedByFamily()throws Exception{String[] failure=new String[2];double[][] values=new double[2][];for(int choice=0;choice<2;choice++){var context=load(false);var m=context.getDStabilityNet().getMachine("Bus1-mach1");var source=(PssePidgovdGovernor)m.getGovernor();source.getData().setTa(0);source.getData().setTb(0);if(choice==1)replace(m,source);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.005);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));var rejected=assertThrows(IllegalArgumentException.class,()->algo.initialization());failure[choice]=rejected.getMessage();values[choice]=raw(m);}assertEquals("Controller requires more than 1024 local integration steps",failure[0]);assertEquals(failure[0],failure[1]);assertArrayEquals(values[0],values[1]);}

}
