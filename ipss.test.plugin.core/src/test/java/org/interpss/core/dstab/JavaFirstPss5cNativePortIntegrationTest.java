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
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.pss5c.*;
import com.interpss.dstab.mach.Machine;

/** Exact native import and consumer port checks; equations and advancement remain in private Core. */
class JavaFirstPss5cNativePortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private com.interpss.simu.SimuContext load(boolean original)throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        if(!original)loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(original?"SMIB_v33_genrou_esst1a_pss5c_native.dyr":"SMIB_v33_genrou_esst1a.dyr"));
    }
    private static double[] parameters(int profile){
        double[] p={.125,.5,.75,.5,.5,.75,1.25,2,.75,.5,.125,.25,-.25,.75,.25,.5,-.5,1,.5,.75,-.75,1.25,1,1,-1,.5,.75,1.25,.75,-.75};
        int mode=profile%9;if(mode%3==1)p[1]=0;if(mode%3==2)p[0]=p[1]=p[2]=0;if(mode/3==1)p[4]=0;if(mode/3==2)p[5]=0;
        if(profile==9){p[25]=0;}
        if(profile==10){p[3]=-.5;p[8]=-.75;for(int o:new int[]{11,15,19,23,28}){p[o]=-.125;p[o+1]=-.5;}}
        if(profile==11){p[9]=p[13]=p[17]=0;p[10]=p[14]=p[18]=0;}
        return p;
    }
    private static Pss5cNativeData data(Machine m){return m.getStabilizer() instanceof Pss5cNativeStabilizer c?c.getData():((Pss5cNativeModels.Controller)m.getStabilizer()).getData();}
    private static void replace(Machine m){
        var old=(Pss5cNativeStabilizer)m.getStabilizer();var d=old.getData();String id=old.getId(),name=old.getName(),category=old.getCategory();boolean status=old.isActive();double reference=old.getRefPoint(),output=old.outputSignal;
        m.getControllerList().remove(old);var c=assertInstanceOf(Pss5cNativeModels.Controller.class,Pss5cNativeModels.install(DynModelSelector.legacy().use("PSS5C",DynModelSelector.Implementation.FAMILY),id,d,m));
        c.setName(name);c.setCategory(category);c.setStatus(status);c.setRefPoint(reference);c.outputSignal=output;
        assertSame(c,m.getStabilizer());assertSame(d,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(status,c.isActive());assertEquals(reference,c.getRefPoint());assertEquals(output,c.outputSignal);
    }
    private static double[] field(Pss5cNativeStabilizer c,String name)throws Exception{var f=c.getClass().getDeclaredField(name);f.setAccessible(true);return ((double[])f.get(c)).clone();}
    private static Map<String,Double> sample(Machine m)throws Exception{
        var result=new LinkedHashMap<String,Double>();result.put("Pm",m.getPm());result.put("Pe",m.getPe());result.put("speed",m.getSpeed());result.put("angle",m.getAngle());result.put("Efd",m.getEfd());
        for(var value:m.getDStabBus().getNetwork().getBusList()){var bus=(com.interpss.dstab.BaseDStabBus<?,?>)value;result.put(bus.getId()+".V.re",bus.getVoltage().getReal());result.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());result.put(bus.getId()+".frequency",bus.getFreq());}
        var pss=m.getStabilizer();((ICMLStateProvider)pss).getNamedStates().forEach((k,v)->result.put("named."+k,v));result.put("Vs",pss.getOutput(m));
        if(pss instanceof Pss5cNativeStabilizer c){
            result.put("bypass",c.isBypassed()?1.0:0.0);result.put("cached",c.outputSignal);result.put("low",c.getLowIntermediateInput());result.put("high",c.getHighInput());for(int b=0;b<4;b++)result.put("band"+b,c.getBandOutput(b));
            for(String name:List.of("state","oldState","oldRate")){var x=field(c,name);for(int i=0;i<13;i++)result.put(name+i,x[i]);}
        }else{
            var c=(Pss5cNativeModels.Controller)pss;result.put("bypass",c.isBypassed()?1.0:0.0);result.put("cached",c.outputSignal);result.put("low",c.getLowIntermediateInput());result.put("high",c.getHighInput());for(int b=0;b<4;b++)result.put("band"+b,c.getBandOutput(b));
            for(int i=0;i<13;i++){result.put("state"+i,c.getState(i));result.put("oldState"+i,c.getFamily().store().x0[i][c.getRow()]);result.put("oldRate"+i,c.getFamily().store().f0[i][c.getRow()]);}assertEquals(c.getNamedStates(),c.getRecordedStates());
        }
        pss.getStates(m,null).forEach((k,v)->result.put("recorded."+k,((Number)v).doubleValue()));m.getExciter().getStates(m,null).forEach((k,v)->result.put("exciter."+k,((Number)v).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((k,v)->result.put("exciter.named."+k,v));
        result.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(result);
    }
    private List<Map<String,Double>> run(boolean family,int profile,int solver,boolean fault,boolean publication,boolean original,double h)throws Exception{
        var context=load(original);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(!original)assertNotNull(new DStabNetworkBuilder(net).addPss5cNative("Bus1","1",parameters(profile)));
        double[] entered=data(m).parameters();if(family)replace(m);assertArrayEquals(entered,data(m).parameters());var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());
        algo.setSimuStepSec(h);algo.setTotalSimuTimeSec(original?.5:.08);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,original?.05:.017,original?.05:.009),"Fault");
        assertTrue(algo.initialization());var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0;
        for(int k=0;k<(original?(int)Math.round(.5/h):320);k++){
            if(publication){if(k==60||k==120)m.getStabilizer().setStatus(k!=60);if(k==180)assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));if(k==220)m.getStabilizer().getClass().getField("outputSignal").setDouble(m.getStabilizer(),.25);}
            assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));movement=Math.max(movement,Math.abs(rows.get(rows.size()-1).get("Pe")-rows.get(0).get("Pe")));
        }
        if(fault)assertTrue(movement>1e-5,"Fault must move power");assertArrayEquals(entered,data(m).parameters());return rows;
    }
    @Test void builderPreservesAllThirtyConstantsAndSourceArrayIndependence()throws Exception{
        var context=load(false);var b=new DStabNetworkBuilder(context.getDStabilityNet());double[] p=parameters(0);var c=b.addPss5cNative("Bus1","1",p);assertArrayEquals(p,c.getData().parameters());var expected=p.clone();Arrays.fill(p,-99);assertArrayEquals(expected,c.getData().parameters());var m=context.getDStabilityNet().getMachine("Bus1-mach1");replace(m);assertArrayEquals(expected,data(m).parameters());
    }
    @Test void invalidWidthsMissingMachineAndUnsupportedOrdersNeverReplaceAnAttachedFamily()throws Exception{
        var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);b.addPss5cNative("Bus1","1",parameters(0));var m=net.getMachine("Bus1-mach1");replace(m);var old=m.getStabilizer();
        for(double[] raw:new double[][]{null,new double[21],new double[29],new double[31]})assertNull(b.addPss5cNative("Bus1","1",raw));double[] unsupported=parameters(0);unsupported[1]=-1;assertNull(b.addPss5cNative("Bus1","1",unsupported));unsupported=parameters(0);unsupported[8]=Double.NaN;assertNull(b.addPss5cNative("Bus1","1",unsupported));assertNull(b.addPss5cNative("missing","1",parameters(0)));assertSame(old,m.getStabilizer());
    }
    @Test void allNineTransducerOrdersKeepBothOrdinarySolversAndFaultHistories()throws Exception{
        for(int solver=0;solver<2;solver++){assertEquals(run(false,0,solver,false,false,false,.00025),run(true,0,solver,false,false,false,.00025));for(int profile=0;profile<9;profile++)assertEquals(run(false,profile,solver,true,false,false,.00025),run(true,profile,solver,true,false,false,.00025));}
    }
    @Test void signedDormantAndWholeModelBypassKeepImportedSolverTraces()throws Exception{
        for(int solver=0;solver<2;solver++)for(int profile:new int[]{9,10,11})assertEquals(run(false,profile,solver,true,false,false,.00025),run(true,profile,solver,true,false,false,.00025));
    }
    @Test void unchangedNativeFixtureKeepsBothStepsAndBothSolverFlatAndFaultTraces()throws Exception{
        for(int solver=0;solver<2;solver++)for(double h:new double[]{.0005,.00025})for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,true,h),run(true,0,solver,fault,false,true,h));
    }
    @Test void statusReceivingAndPublicWritesKeepLiveOutputAndRecorderTiming()throws Exception{
        for(int solver=0;solver<2;solver++)assertEquals(run(false,0,solver,true,true,false,.00025),run(true,0,solver,true,true,false,.00025));
    }
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception{
        var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(variant==1?1:0);if(variant==2)p[25]=0;if(variant==3){p[11]=-.125;p[12]=-.5;}new DStabNetworkBuilder(net).addPss5cNative("Bus1","1",p);var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(variant!=4);if(family)replace(m);
        var before=((ICMLStateProvider)m.getStabilizer()).getNamedStates();double[] entered=data(m).parameters();var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.00025,2,ignored->1);assertEquals(1,report.uncoveredModels().get("Pss5cNativeStabilizer"));assertFalse(report.uncoveredModels().containsKey("Controller"));assertEquals(before,((ICMLStateProvider)m.getStabilizer()).getNamedStates());assertArrayEquals(entered,data(m).parameters());return report;
    }
    @Test void validatorPreservesNativeIdentityWithoutReceivingOrChangingData()throws Exception{for(int variant=0;variant<5;variant++)assertEquals(validation(false,variant),validation(true,variant));}
    @Test void metadataStatusAndThirteenSemanticKeysSurviveExplicitSelection()throws Exception{
        for(boolean family:new boolean[]{false,true}){var context=load(false);var net=context.getDStabilityNet();var c=new DStabNetworkBuilder(net).addPss5cNative("Bus1","1",parameters(0));c.setName("custom native");c.setCategory("custom category");c.setStatus(false);c.setRefPoint(9);c.outputSignal=.25;var m=net.getMachine("Bus1-mach1");if(family)replace(m);
            assertEquals("custom native",m.getStabilizer().getName());assertEquals("custom category",m.getStabilizer().getCategory());assertFalse(m.getStabilizer().isActive());var states=((ICMLStateProvider)m.getStabilizer()).getNamedStates();assertEquals(13,states.size());assertTrue(states.keySet().containsAll(List.of("lowPosition","highAcceleration","veryLowUpperLag","highLowerLag")));assertThrows(UnsupportedOperationException.class,()->states.put("bad",1.0));assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));assertEquals(1,m.getStabilizer().getStates(m,null).size());
        }
    }
    private static String record(double[] p){var s=new StringBuilder("1 'PSS5C' '1'");for(double value:p)s.append(' ').append(value);return s.append(" /\n").toString();}
    @Test void strictNativeRecordContainsThirtyConstantsWithoutASelector()throws Exception{
        var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(4);var file=temporary.resolve("native.dyr");Files.writeString(file,record(p));var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());var m=net.getMachine("Bus1-mach1");assertArrayEquals(p,data(m).parameters());replace(m);assertArrayEquals(p,data(m).parameters());
    }
    @Test void strictAndLenientReadersRejectOtherWidthsWithoutReplacingTheFamily()throws Exception{
        for(boolean strict:new boolean[]{false,true})for(int width:new int[]{21,29,31}){var context=load(false);var net=context.getDStabilityNet();new DStabNetworkBuilder(net).addPss5cNative("Bus1","1",parameters(0));var m=net.getMachine("Bus1-mach1");replace(m);var old=m.getStabilizer();var file=temporary.resolve("bad-"+strict+"-"+width+".dyr");Files.writeString(file,record(Arrays.copyOf(parameters(0),width)));var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(strict);
            if(strict)assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(file.toString()));else parser.parseDynFile(file.toString());assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(old,m.getStabilizer());}
    }
    @Test void nativeAndTypedBuildersKeepSeparateWidthsDataAndExplicitFamilyKeys()throws Exception{
        var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);var n=b.addPss5cNative("Bus1","1",parameters(0));assertNotNull(n);assertNull(b.addPss5c("Bus1","1",parameters(0)));assertSame(n,net.getMachine("Bus1-mach1").getStabilizer());
        double[] typed={.5,.01,.01,-.01,3,.07,.075,-.075,20,.6,.6,-.6,80,9,.6,-.6,5.736,6.883,8.259,.15,-.15};assertNull(b.addPss5cNative("Bus1","1",typed));net.getMachine("Bus1-mach1").getControllerList().remove(n);assertNotNull(b.addPss5c("Bus1","1",typed));assertInstanceOf(com.interpss.dstab.controller.pss.ieee2016pss5c.Ieee2016PSS5CStabilizer.class,net.getMachine("Bus1-mach1").getStabilizer());
    }
}
