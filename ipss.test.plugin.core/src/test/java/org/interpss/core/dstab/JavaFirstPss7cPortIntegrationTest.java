package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.ieee2016pss7c.Ieee2016PSS7CStabilizer;
import com.interpss.dstab.controller.pss.ieee2016pss7c.Ieee2016PSS7CStabilizerData;
import com.interpss.dstab.controller.pss.ieee2016pss7c.Pss7cModels;
import com.interpss.dstab.mach.Machine;

/** Native-record and consumer port checks; model equations and advancement stay in private Core. */
class JavaFirstPss7cPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String BASE="SMIB_v33_genrou_esst1a.dyr",REFERENCE="SMIB_v33_genrou_esst1a_pss7c.dyr";
    @TempDir Path temporary;

    private com.interpss.simu.SimuContext load(boolean reference)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        if(!reference)loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(reference?REFERENCE:BASE));
    }
    private static double[] parameters(int profile) {
        double[] p={1,0,3,0,2,2,.5,.75,.125,.625,.875,.25,.5,1.5,.125,.375,2,1.25,.25,.5,.75,1,.875,1.125,1.5,1.25,1.75,1.5,2,-2,2,-2,.125,-.0625,.6,.4,.125,.25,.125};
        if((profile&1)!=0)for(int i:new int[]{6,7,9,10,16,17,22,23,25,27})p[i]=0;
        if((profile&2)!=0){p[12]=-.5;p[13]=-1.5;p[24]=-1.5;p[26]=-1.75;for(int i:new int[]{28,30,32}){p[i]=-.25;p[i+1]=.5;}}
        if((profile&4)!=0){p[4]=2;p[5]=4;p[34]=p[35]=0;}
        if((profile&8)!=0){p[0]=2;p[1]=2;p[2]=6;p[3]=2;p[8]=p[11]=p[36]=p[38]=0;}
        if((profile&16)!=0){p[0]=7;p[2]=6;p[3]=2;p[37]=-.25;}
        if((profile&32)!=0){p[1]=999;p[3]=998;p[4]=p[5]=0;}
        return p;
    }
    private static Ieee2016PSS7CStabilizerData data(Machine m) {
        return m.getStabilizer() instanceof Ieee2016PSS7CStabilizer c?c.getData():((Pss7cModels.Controller)m.getStabilizer()).getData();
    }
    private static double[] signature(Ieee2016PSS7CStabilizerData d) {
        return new double[]{d.ics1(),d.remoteBus1(),d.ics2(),d.remoteBus2(),d.m(),d.n(),d.tw1(),d.tw2(),d.t6(),d.tw3(),d.tw4(),d.t7(),d.ks2(),d.ks3(),d.t8(),d.t9(),d.ks1(),d.k0(),d.k1(),d.k2(),d.k3(),d.k4(),d.ti1(),d.ti2(),d.ki3(),d.ti3(),d.ki4(),d.ti4(),d.vsi1max(),d.vsi1min(),d.vsi2max(),d.vsi2min(),d.vstmax(),d.vstmin(),d.pssActivation(),d.pssDeactivation(),d.tpgfilt(),d.xcomp(),d.tcomp()};
    }
    private static com.interpss.dstab.BaseDStabBus<?,?> inputBus(Machine machine,int code,int remote){
        return code==1||code==3||code==4||code==7||remote==0?machine.getDStabBus():(com.interpss.dstab.BaseDStabBus<?,?>)machine.getDStabBus().getNetwork().getBus("Bus"+remote);
    }
    private static void replace(Machine machine) {
        var old=(Ieee2016PSS7CStabilizer)machine.getStabilizer();var d=old.getData();
        String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();
        double output=old.outputSignal,reference=old.getRefPoint();machine.getControllerList().remove(old);
        var c=assertInstanceOf(Pss7cModels.Controller.class,Pss7cModels.install(DynModelSelector.legacy().use("PSS7C",DynModelSelector.Implementation.FAMILY),id,d,machine));
        c.setInputSignalBuses(inputBus(machine,d.ics1(),d.remoteBus1()),inputBus(machine,d.ics2(),d.remoteBus2()));
        c.setName(name);c.setCategory(category);c.setStatus(active);c.outputSignal=output;c.setRefPoint(reference);
        assertSame(c,machine.getStabilizer());assertSame(d,c.getData());
        assertEquals(1,c.getFamily().store().p[com.interpss.dstab.controller.pss.ieee2016pss7c.Pss7cEquations.KS3_PLACEMENT][c.getRow()]);assertEquals(id,c.getId());assertEquals(name,c.getName());
        assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());assertEquals(output,c.outputSignal);
    }
    private static Object field(Object object,String name)throws Exception {
        for(Class<?> type=object.getClass();type!=null;type=type.getSuperclass())try{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(NoSuchFieldException ignored){ }throw new NoSuchFieldException(name);
    }
    private static double[] firstRates(Machine machine)throws Exception {
        double[] values=new double[20];int k=0;
        if(machine.getStabilizer() instanceof Pss7cModels.Controller c) {
            for(int i=0;i<20;i++)values[i]=c.getFamily().store().f0[i][c.getRow()];return values;
        }
        return ((double[])field(machine.getStabilizer(),"oldDerivative")).clone();
    }
    private static Map<String,Double> sample(Machine machine)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("Pm",machine.getPm());values.put("Pe",machine.getPe());
        values.put("speed",machine.getSpeed());values.put("angle",machine.getAngle());values.put("Efd",machine.getEfd());
        for(var value:machine.getDStabBus().getNetwork().getBusList()) {
            var bus=(com.interpss.dstab.BaseDStabBus<?,?>)value;
            values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());
        }
        var c=machine.getStabilizer();values.put("Vs",c.getOutput(machine));double[] first=firstRates(machine);
        for(int i=0;i<20;i++)values.put("first."+i,first[i]);
        ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        if(c instanceof Ieee2016PSS7CStabilizer n){values.put("input1",n.getInput1Signal());values.put("input2",n.getInput2Signal());values.put("powerFilter",n.getFilteredPgen());values.put("active",n.isPssActive()?1.0:0.0);values.put("rawOutput",n.outputSignal);
            for(String name:List.of("active","state","trial")){double[] x=(double[])field(n,name);for(int i=0;i<20;i++)values.put(name+"."+i,x[i]);}
        }else{var f=(Pss7cModels.Controller)c;values.put("input1",f.getInput1Signal());values.put("input2",f.getInput2Signal());values.put("powerFilter",f.getFilteredPgen());values.put("active",f.isPssActive()?1.0:0.0);values.put("rawOutput",f.outputSignal);
            for(int i=0;i<20;i++){values.put("active."+i,f.getState(i));values.put("state."+i,f.getFamily().discrete(f.getRow(),3+i));values.put("trial."+i,f.getFamily().discrete(f.getRow(),23+i));}
        }
        c.getStates(machine,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));
        machine.getExciter().getStates(machine,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));
        ((ICMLStateProvider)machine.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));
        if(c instanceof Pss7cModels.Controller f)assertEquals(f.getNamedStates(),f.getRecordedStates());
        values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int profile,int solver,boolean fault,boolean publication,boolean reference)throws Exception {
        var context=load(reference);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");
        if(!reference)assertNotNull(new DStabNetworkBuilder(net).addPss7c("Bus1","1",parameters(profile)));
        double[] entered=signature(data(m));if(family)replace(m);assertArrayEquals(entered,signature(data(m)));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double h=reference?.0005:.00025;
        algo.setSimuStepSec(h);algo.setTotalSimuTimeSec(reference?1:.08);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,reference?.05:.017,reference?.05:.009),"Fault");
        assertTrue(algo.initialization());assertArrayEquals(entered,signature(data(m)));var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0;
        for(int k=0;k<(reference?2000:320);k++) {
            if(publication&&(k==60||k==120||k==200)) {m.getStabilizer().setStatus(k!=60);if(k==200)m.getStabilizer().getClass().getField("outputSignal").setDouble(m.getStabilizer(),.25);}
            assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));movement=Math.max(movement,Math.abs(rows.get(rows.size()-1).get("Pe")-rows.get(0).get("Pe")));
        }
        if(fault)assertTrue(movement>1e-5,"Fault must move power");assertArrayEquals(entered,signature(data(m)));return rows;
    }
    @Test void typedBuilderMapsBothExactWidthsAndKeepsCallerArrayIndependent()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] p=new double[39];for(int i=0;i<39;i++)p[i]=i+1;p[0]=1;p[1]=999;p[2]=3;p[3]=998;p[4]=p[5]=2;p[34]=p[35]=0;
        var c=assertInstanceOf(Ieee2016PSS7CStabilizer.class,new DStabNetworkBuilder(net).addPss7c("Bus1","1",p));
        assertArrayEquals(p,signature(c.getData()));double[] expected=p.clone();Arrays.fill(p,-99);assertArrayEquals(expected,signature(c.getData()));
        var m=net.getMachine("Bus1-mach1");replace(m);assertArrayEquals(expected,signature(data(m)));
    }
    @Test void invalidArrayLengthsAndMissingMachineNeverReplaceAnAttachedController()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);var c=b.addPss7c("Bus1","1",parameters(0));
        for(double[] p:new double[][]{null,new double[37],new double[40]})assertNull(b.addPss7c("Bus1","1",p));
        assertNull(b.addPss7c("missing","1",parameters(0)));assertSame(c,net.getMachine("Bus1-mach1").getStabilizer());
    }
    @Test void activeAndBypassProfilesKeepBothOrdinarySolverFlatAndFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++) {
            for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,false),run(true,0,solver,fault,false,false));
            for(int profile:new int[]{1,2,4,8,16,32})assertEquals(run(false,profile,solver,true,false,false),run(true,profile,solver,true,false,false));
        }
    }
    @Test void exactIndependentReferenceInputsKeepBothSolverFlatAndThreeCycleFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,true),run(true,0,solver,fault,false,true));
    }
    @Test void inactiveReactivationAndPublicOutputWritesKeepExciterAndRecorderTiming()throws Exception {
        for(int solver=0;solver<2;solver++)assertEquals(run(false,2,solver,true,true,false),run(true,2,solver,true,true,false));
    }
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(0);if(variant==1)p[13]=Double.NaN;if(variant==2)p[17]=-1;if(variant==3)p[32]=-.5;
        new DStabNetworkBuilder(net).addPss7c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(variant!=4);if(family)replace(m);
        double[] before=signature(data(m));var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.00025,2,ignored->1);
        assertEquals(1,report.uncoveredModels().get("Ieee2016PSS7CStabilizer"));assertFalse(report.uncoveredModels().containsKey("Controller"));
        assertArrayEquals(before,signature(data(m)));assertThrows(NullPointerException.class,()->((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;
    }
    @Test void validatorKeepsCanonicalUncoveredIdentityWithoutReceivingOrChangingData()throws Exception {
        for(int variant=0;variant<=4;variant++)assertEquals(validation(false,variant),validation(true,variant));
    }
    @Test void metadataStatusAndNineteenNativeStateKeysSurviveExplicitSelection()throws Exception {
        for(boolean family:new boolean[]{false,true}) {
            var context=load(false);var net=context.getDStabilityNet();var c=new DStabNetworkBuilder(net).addPss7c("Bus1","1",parameters(0));
            c.setName("Custom stabilizer");c.setCategory("Custom category");c.setStatus(false);c.setRefPoint(9);c.outputSignal=.25;var m=net.getMachine("Bus1-mach1");if(family)replace(m);
            assertEquals("Custom stabilizer",m.getStabilizer().getName());assertEquals("Custom category",m.getStabilizer().getCategory());assertFalse(m.getStabilizer().isActive());
            assertEquals(0,m.getStabilizer().getOutput(m));assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
            var names=((ICMLStateProvider)m.getStabilizer()).getNamedStates();assertEquals(19,names.size());
            assertTrue(names.keySet().containsAll(List.of("input1Transducer","input2Washout1","canonicalIntegrator4","compensatedFrequencyWashout")));assertEquals(1,m.getStabilizer().getStates(m,null).size());
            assertThrows(UnsupportedOperationException.class,()->names.put("extra",1.0));
            double reference=m.getStabilizer() instanceof Ieee2016PSS7CStabilizer n?n.getRefPoint():((Pss7cModels.Controller)m.getStabilizer()).getRefPoint();assertEquals(9,reference);
        }
    }
    private static double[] nativeParameters(double[] extended){double[] p=new double[38];System.arraycopy(extended,0,p,0,36);p[36]=extended[37];p[37]=extended[38];return p;}
    private static String record(double[] p){var b=new StringBuilder("1 'PSS7C' '1'");for(double x:p)b.append(' ').append(x);return b.append(" /\n").toString();}
    @Test void strictNativeTailMapsCompensationWithoutInventingAPowerFilter()throws Exception{
        var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(0);p[37]=.217;p[38]=.043;var input=temporary.resolve("native.dyr");Files.writeString(input,record(nativeParameters(p)));
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(input.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
        var m=net.getMachine("Bus1-mach1");p[36]=0;assertArrayEquals(p,signature(data(m)));replace(m);assertArrayEquals(p,signature(data(m)));
    }
    @Test void strictAndLenientWidthsRejectExtensionsWithoutReplacingAnAttachedFamily()throws Exception{
        for(boolean strict:new boolean[]{false,true})for(int count:new int[]{37,39}){
            var context=load(false);var net=context.getDStabilityNet();new DStabNetworkBuilder(net).addPss7c("Bus1","1",parameters(0));var m=net.getMachine("Bus1-mach1");replace(m);var old=m.getStabilizer();
            var path=temporary.resolve("bad-"+count+"-"+strict+".dyr");Files.writeString(path,record(java.util.Arrays.copyOf(nativeParameters(parameters(0)),count)));var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(strict);
            if(strict)assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(path.toString()));else parser.parseDynFile(path.toString());assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(old,m.getStabilizer());
        }
    }
    @Test void nativeAndExtendedBuildersRetainTheirDifferentPowerFilterSemantics()throws Exception{
        for(boolean nativeWidth:new boolean[]{false,true}){var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(0);assertNotNull(new DStabNetworkBuilder(net).addPss7c("Bus1","1",nativeWidth?nativeParameters(p):p));var m=net.getMachine("Bus1-mach1");replace(m);assertEquals(nativeWidth?0:.125,data(m).tpgfilt());assertEquals(.25,data(m).xcomp());assertEquals(.125,data(m).tcomp());}
    }
    @Test void receivingCorrectionsAndExplicitGainDialectPreserveSourceWithoutMutatingSource()throws Exception{
        for(boolean family:new boolean[]{false,true}){var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(2);p[16]=p[17]=0;new DStabNetworkBuilder(net).addPss7c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");if(family)replace(m);var c=m.getStabilizer();
            c.getClass().getMethod("configureIntegrationStep",double.class,double.class).invoke(c,.01,3);assertTrue(c.initStates(m.getDStabBus(),m));var d=c instanceof Ieee2016PSS7CStabilizer n?n.getEffectiveData():((Pss7cModels.Controller)c).getEffectiveData();
            assertEquals(.03,d.k0());assertEquals(.03,d.ks1());assertEquals(.5,d.vstmax());assertEquals(-.25,d.vstmin());assertArrayEquals(p,signature(data(m)));
        }
    }
}
