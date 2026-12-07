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
import com.interpss.dstab.controller.gov.weccwshydd.WshyddGovernor;
import com.interpss.dstab.controller.gov.weccwshydd.WshyddGovernorData;
import com.interpss.dstab.controller.gov.weccwshydd.WshyddEquations;
import com.interpss.dstab.controller.gov.weccwshydd.WshyddModels;
import com.interpss.dstab.mach.Machine;

/** Unchanged native record/case import and explicit family attachment with reference commands and complete stage histories. */
class JavaFirstWshyddPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static final double[] DATA={.002,.0003,.08,1.7,.06,.15,4.2,.045,.12,.9,.15,.20,.18,1.10,0,.001,0,.02,.23,.20,.47,.48,.76,.78,1.05,1.08,-.30,.55,1.30,0};
    private static void profile(WshyddGovernorData d,int p){if(p==1)for(int i:new int[]{2,4,8,10,27})d.set(i,0);if(p==2)for(int i:new int[]{2,4,8,10})d.set(i,.01);if(p==3){d.set(0,.0001);d.set(15,.0002);d.set(29,200);}if(p==4){double[] points={0,0,.5,.5,.5,.75,1,1,0,0};for(int i=0;i<10;i++)d.set(16+i,points[i]);}}
    private static double[] signature(WshyddGovernorData d){double[] values=new double[42];WshyddEquations.INSTANCE.applyData(d,values);return Arrays.copyOf(values,30);}
    private com.interpss.simu.SimuContext load(boolean alias)throws Exception{
        IpssCorePlugin.init();String original=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_gastwdd.dyr"));StringBuilder record=new StringBuilder("1 '"+(alias?"wshydd":"WSHYDD")+"' 1");for(double value:DATA)record.append(' ').append(value);record.append(" /");String text=original.lines().map(line->line.contains("'GASTWDD'")?record.toString():line).collect(java.util.stream.Collectors.joining("\n"))+"\n";Path input=Files.createTempFile(temporary,"wshydd-",".dyr");Files.writeString(input,text);
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT+"SMIB_v33.raw",input.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return context;
    }
    private static WshyddGovernorData data(Machine m){return m.getGovernor() instanceof WshyddGovernor c?c.getData():((WshyddModels.Controller)m.getGovernor()).getData();}
    private static void replace(Machine m,WshyddGovernor source){m.getControllerList().remove(source);var c=assertInstanceOf(WshyddModels.Controller.class,WshyddModels.install(DynModelSelector.legacy().use("WSHYDD",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m));c.setCategory(source.getCategory());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(1,c.getFamily().size());assertEquals(9,c.staggeredStateCount());assertInstanceOf(com.interpss.dstab.controller.runtime.PreparedStaggeredController.class,c);}
    private List<Map<String,Double>> run(boolean family,int other,boolean alias,boolean fault,int p,boolean companion)throws Exception{
        var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=assertInstanceOf(WshyddGovernor.class,m.getGovernor());assertEquals("WSHYDD",source.getName());profile(source.getData(),p);var before=signature(source.getData());if(family)replace(m,source);assertArrayEquals(before,signature(data(m)));
        if(companion){var d=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05);new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",d);}
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(other==1)algo.setSolver(new DStabSolverImpl(algo));if(other==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());double pm=m.getPm();var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<200;n++){var c=m.getGovernor();if(n==30||n==110)c.setRefPoint(pm+(n==30?.02:-.01));assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}return rows;
    }
    private static double[] raw(Machine m)throws Exception{var c=m.getGovernor();double[] values=new double[47];if(c instanceof WshyddModels.Controller f){System.arraycopy(f.getRawStateSnapshot(),0,values,0,41);for(int i=0;i<5;i++)values[41+i]=f.getFamily().discrete(f.getRow(),i+1);values[46]=f.staggeredLocalStepCount();return values;}for(int k=0;k<3;k++){var field=WshyddGovernor.class.getDeclaredField(new String[]{"state","oldState","predictor"}[k]);field.setAccessible(true);Object value=field.get(c);var members=value.getClass().getRecordComponents();for(int i=0;i<9;i++){var getter=members[i].getAccessor();getter.setAccessible(true);values[9*k+i]=(double)getter.invoke(value);}}for(int i=0;i<3;i++){var field=WshyddGovernor.class.getDeclaredField(new String[]{"reference","baseScale","output"}[i]);field.setAccessible(true);values[27+i]=field.getDouble(c);}var field=WshyddGovernor.class.getDeclaredField("preparedCurve");field.setAccessible(true);var curve=(double[])field.get(c);if(curve!=null){values[30]=curve.length/2;System.arraycopy(curve,0,values,31,curve.length);}String[] held={"staggeredInputsHeld","staggeredHeldSpeed","staggeredHeldPower","staggeredHeldFrequency","staggeredOuterStep","staggeredSubsteps"};for(int i=0;i<6;i++){field=WshyddGovernor.class.getDeclaredField(held[i]);field.setAccessible(true);values[41+i]=i==0?(field.getBoolean(c)?1:0):((Number)field.get(c)).doubleValue();}return values;}
    private static Map<String,Double> sample(Machine m)throws Exception{var values=new LinkedHashMap<String,Double>();var c=m.getGovernor();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("Efd",m.getEfd());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());((ICMLStateProvider)c).getNamedStates().forEach((key,value)->values.put("named."+key,value));c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));for(String name:new String[]{"getGatePosition","getTurbineOutput"})values.put(name,(double)c.getClass().getMethod(name).invoke(c));double[] raw=raw(m);for(int i=0;i<raw.length;i++)values.put("raw."+i,raw[i]);for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((key,value)->values.put("LCFB1."+key,value));return Map.copyOf(values);}
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b){assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i),b.get(i),"sample="+i);}
    @Test void nativeRecordKeepsThirtyValuesAndNoInventedAlias(){assertEquals(30,DynamicModelCatalog.find("WSHYDD").orElseThrow().parameterCount());assertTrue(DynamicModelCatalog.find("WSHYDDU").isEmpty());}
    @Test void recordCaseAndThreeSolversMatchUnfaultedAndFaultedCommands()throws Exception{for(boolean alias:new boolean[]{false,true})for(int other=0;other<3;other++)for(boolean fault:new boolean[]{false,true})same(run(false,other,alias,fault,0,false),run(true,other,alias,fault,0,false));}
    @Test void bypassRatingDeadbandAndCurveProfilesKeepEveryHistory()throws Exception{for(int p:new int[]{1,2,3,4})for(int other=0;other<3;other++)same(run(false,other,false,true,p,false),run(true,other,false,true,p,false));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int p)throws Exception{var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(WshyddGovernor)m.getGovernor();profile(source.getData(),p%5);if(family)replace(m,source);if(p==5)m.getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("WshyddGovernor"));assertFalse(report.checkedModels().containsKey("WshyddGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;}
    @Test void validationPreservesExistingUncoveredStatusIdentityAndInactivePolicy()throws Exception{for(int p=0;p<6;p++)assertEquals(validation(false,p),validation(true,p));}
    @Test void lcfb1CompanionKeepsDefaultMeasurementAndReferenceBehavior()throws Exception{for(int other=0;other<3;other++)same(run(false,other,false,true,3,true),run(true,other,false,true,3,true));}
    @Test void importedCurveRetainsLateValidationPublication()throws Exception{double[][] curves=new double[2][];for(int selection=0;selection<2;selection++){var context=load(false);var m=context.getDStabilityNet().getMachine("Bus1-mach1");var source=(WshyddGovernor)m.getGovernor();if(selection==1)replace(m,source);data(m).set(19,.25);data(m).set(27,-1);assertFalse((boolean)m.getGovernor().getClass().getMethod("validateParameters").invoke(m.getGovernor()));curves[selection]=new double[3];for(int i=0;i<3;i++)curves[selection][i]=(double)m.getGovernor().getClass().getMethod("gateCurve",double.class).invoke(m.getGovernor(),new double[]{.23,.47,.8}[i]);}assertArrayEquals(curves[0],curves[1]);assertEquals(.25,curves[0][0],1e-15);}
    private List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> policy(boolean family,boolean alias,Path file)throws Exception{var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m,(WshyddGovernor)m.getGovernor());var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());var before=raw(m);var report=org.interpss.fadapter.psse.PsseGovernorBsgProcessor.apply(net,org.interpss.fadapter.psse.PsseGovernorBsgProcessor.read(file));assertArrayEquals(before,raw(m));return report;}
    @Test void bsgKeepsUnsupportedPolicyAndDuplicateReportsWithoutChangingHistories()throws Exception{for(boolean alias:new boolean[]{false,true})for(int code:new int[]{0,1,2}){Path file=temporary.resolve("policy-"+code+".bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var a=policy(false,alias,file);assertEquals(a,policy(true,alias,file));assertEquals(code==0?org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.NORMAL:org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,a.getFirst().status());}}
}
