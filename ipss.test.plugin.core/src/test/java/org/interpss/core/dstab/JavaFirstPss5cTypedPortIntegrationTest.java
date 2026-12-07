package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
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
import com.interpss.dstab.controller.pss.ieee2016pss5c.Ieee2016PSS5CStabilizer;
import com.interpss.dstab.controller.pss.ieee2016pss5c.Ieee2016PSS5CStabilizerData;
import com.interpss.dstab.controller.pss.ieee2016pss5c.Pss5cTypedModels;
import com.interpss.dstab.mach.Machine;

/** Native-record and consumer port checks; model equations and advancement stay in private Core. */
class JavaFirstPss5cTypedPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String BASE="SMIB_v33_genrou_esst1a.dyr";

    private com.interpss.simu.SimuContext load(boolean reference)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+BASE);
    }
    private static double[] parameters(int profile) {
        double[] p={2,.125,.125,-.0625,3,.5,.25,-.125,4,1.25,.375,-.25,5,4,.5,-.375,5.74,6.88,8.26,.03125,-.015625};
        if((profile&2)!=0){p[0]=-2;p[4]=-3;p[8]=-4;p[12]=-5;for(int o:new int[]{2,6,10,14,19}){p[o]=-.125;p[o+1]=.25;}}
        if((profile&4)!=0)p[16]=p[17]=p[18]=1e13;
        if((profile&8)!=0)for(int o:new int[]{1,5,9,13})p[o]=Double.POSITIVE_INFINITY;
        return p;
    }
    private static Ieee2016PSS5CStabilizerData data(Machine m) {
        return m.getStabilizer() instanceof Ieee2016PSS5CStabilizer c?c.getData():((Pss5cTypedModels.Controller)m.getStabilizer()).getData();
    }
    private static double[] signature(Ieee2016PSS5CStabilizerData d) {
        double[] p=new double[21];int o=0;for(var b:List.of(d.veryLowBand(),d.lowBand(),d.intermediateBand(),d.highBand())){
            p[o++]=b.gain();p[o++]=b.frequency();p[o++]=b.max();p[o++]=b.min();
        }p[16]=d.k1();p[17]=d.k2();p[18]=d.k3();p[19]=d.vstmax();p[20]=d.vstmin();return p;
    }
    private static void replace(Machine machine) {
        var old=(Ieee2016PSS5CStabilizer)machine.getStabilizer();var d=old.getData();
        String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();
        double output=old.outputSignal,reference=old.getRefPoint();machine.getControllerList().remove(old);
        var c=assertInstanceOf(Pss5cTypedModels.Controller.class,Pss5cTypedModels.install(DynModelSelector.legacy().use("PSS5C_TYPED",DynModelSelector.Implementation.FAMILY),id,d,machine));
        c.setName(name);c.setCategory(category);c.setStatus(active);c.outputSignal=output;c.setRefPoint(reference);
        assertSame(c,machine.getStabilizer());assertSame(d,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());
        assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());assertEquals(output,c.outputSignal);
    }
    private static Object field(Object object,String name)throws Exception {
        for(Class<?> type=object.getClass();type!=null;type=type.getSuperclass())try{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(NoSuchFieldException ignored){ }throw new NoSuchFieldException(name);
    }
    private static double[] firstRates(Machine machine)throws Exception {
        double[] values=new double[13];int k=0;
        if(machine.getStabilizer() instanceof Pss5cTypedModels.Controller c) {
            for(int i=0;i<13;i++)values[i]=c.getFamily().store().f0[i][c.getRow()];return values;
        }
        var c=(Ieee2016PSS5CStabilizer)machine.getStabilizer();
        var blocks=new ArrayList<Object>();for(String name:new String[]{"lowIntermediateTransducer","highTransducer"})blocks.add(field(c,name));
        for(String band:new String[]{"veryLowBand","lowBand","intermediateBand","highBand"})for(String side:new String[]{"upper","lower"})blocks.add(field(field(c,band),side));
        for(Object block:blocks)for(double value:(double[])field(block,"oldDerivative"))values[k++]=value;
        assertEquals(13,k);return values;
    }
    private static Map<String,Double> sample(Machine machine)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("Pm",machine.getPm());values.put("Pe",machine.getPe());
        values.put("speed",machine.getSpeed());values.put("angle",machine.getAngle());values.put("Efd",machine.getEfd());
        for(var value:machine.getDStabBus().getNetwork().getBusList()) {
            var bus=(com.interpss.dstab.BaseDStabBus<?,?>)value;
            values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());
        }
        var c=machine.getStabilizer();values.put("Vs",c.getOutput(machine));double[] first=firstRates(machine);
        for(int i=0;i<13;i++)values.put("first."+i,first[i]);
        ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        if(c instanceof Ieee2016PSS5CStabilizer n){values.put("veryLow",n.getVeryLowOutput());values.put("low",n.getLowOutput());values.put("intermediate",n.getIntermediateOutput());values.put("high",n.getHighOutput());}
        else{var f=(Pss5cTypedModels.Controller)c;values.put("veryLow",f.getVeryLowOutput());values.put("low",f.getLowOutput());values.put("intermediate",f.getIntermediateOutput());values.put("high",f.getHighOutput());}
        c.getStates(machine,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));
        machine.getExciter().getStates(machine,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));
        ((ICMLStateProvider)machine.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));
        if(c instanceof Pss5cTypedModels.Controller f)assertEquals(f.getNamedStates(),f.getRecordedStates());
        values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int profile,int solver,boolean fault,boolean publication,boolean reference)throws Exception {
        var context=load(reference);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");
        assertNotNull(new DStabNetworkBuilder(net).addPss5c("Bus1","1",reference?new double[]{.5,.01,.01,-.01,3,.07,.075,-.075,20,.6,.6,-.6,80,9,.6,-.6,5.736,6.883,8.259,.15,-.15}:parameters(profile)));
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
    @Test void typedBuilderMapsAllTwentyOneValuesAndKeepsCallerArrayIndependent()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] p=new double[21];for(int i=0;i<21;i++)p[i]=i+1;
        var c=assertInstanceOf(Ieee2016PSS5CStabilizer.class,new DStabNetworkBuilder(net).addPss5c("Bus1","1",p));
        assertArrayEquals(p,signature(c.getData()));double[] expected=p.clone();Arrays.fill(p,-99);assertArrayEquals(expected,signature(c.getData()));
        var m=net.getMachine("Bus1-mach1");replace(m);assertArrayEquals(expected,signature(data(m)));
    }
    @Test void invalidArrayLengthsAndMissingMachineNeverReplaceAnAttachedController()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);var c=b.addPss5c("Bus1","1",parameters(0));
        for(double[] p:new double[][]{null,new double[20],new double[22],new double[30]})assertNull(b.addPss5c("Bus1","1",p));
        assertNull(b.addPss5c("missing","1",parameters(0)));assertSame(c,net.getMachine("Bus1-mach1").getStabilizer());
    }
    @Test void activeAndBypassProfilesKeepBothOrdinarySolverFlatAndFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++) {
            for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,false),run(true,0,solver,fault,false,false));
            for(int profile:new int[]{2,4,8,14})assertEquals(run(false,profile,solver,true,false,false),run(true,profile,solver,true,false,false));
        }
    }
    @Test void exactIndependentReferenceInputsKeepBothSolverFlatAndThreeCycleFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,true),run(true,0,solver,fault,false,true));
    }
    @Test void inactiveReactivationAndPublicOutputWritesKeepExciterAndRecorderTiming()throws Exception {
        for(int solver=0;solver<2;solver++)assertEquals(run(false,2,solver,true,true,false),run(true,2,solver,true,true,false));
    }
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(0);if(variant==1)p[2]=Double.NaN;if(variant==2)p[1]=-1;if(variant==3)p[19]=-.5;
        new DStabNetworkBuilder(net).addPss5c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(variant!=4);if(family)replace(m);
        double[] before=signature(data(m));var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.00025,2,ignored->1);
        assertEquals(1,report.uncoveredModels().get("Ieee2016PSS5CStabilizer"));assertFalse(report.uncoveredModels().containsKey("Controller"));
        assertArrayEquals(before,signature(data(m)));assertEquals(Map.of(),((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;
    }
    @Test void validatorKeepsCanonicalUncoveredIdentityWithoutReceivingOrChangingData()throws Exception {
        for(int variant=0;variant<=4;variant++)assertEquals(validation(false,variant),validation(true,variant));
    }
    @Test void metadataStatusAndTwentyThreeNamedStateKeysSurviveExplicitSelection()throws Exception {
        for(boolean family:new boolean[]{false,true}) {
            var context=load(false);var net=context.getDStabilityNet();var c=new DStabNetworkBuilder(net).addPss5c("Bus1","1",parameters(0));
            c.setName("Custom stabilizer");c.setCategory("Custom category");c.setStatus(false);c.setRefPoint(9);c.outputSignal=.25;var m=net.getMachine("Bus1-mach1");if(family)replace(m);
            assertEquals("Custom stabilizer",m.getStabilizer().getName());assertEquals("Custom category",m.getStabilizer().getCategory());assertFalse(m.getStabilizer().isActive());
            assertEquals(.25,m.getStabilizer().getOutput(m));assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
            var names=((ICMLStateProvider)m.getStabilizer()).getNamedStates();assertEquals(23,names.size());
            assertTrue(names.keySet().containsAll(List.of("lowIntermediatePosition","highAcceleration","k3FVL","k2FH")));assertEquals(1,m.getStabilizer().getStates(m,null).size());
            assertThrows(UnsupportedOperationException.class,()->names.put("extra",1.0));
            double reference=m.getStabilizer() instanceof Ieee2016PSS5CStabilizer n?n.getRefPoint():((Pss5cTypedModels.Controller)m.getStabilizer()).getRefPoint();assertEquals(9,reference);
        }
    }
    @Test void receivingCorrectionsKeepSourceAndCachedOutputsIndependent()throws Exception {
        for(boolean family:new boolean[]{false,true}){
            var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(2);p[0]=0;p[1]=0;p[16]=0;p[17]=-1;p[18]=0;
            new DStabNetworkBuilder(net).addPss5c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");if(family)replace(m);var c=m.getStabilizer();
            c.getClass().getMethod("configureIntegrationStep",double.class,double.class).invoke(c,.01,3);assertTrue(c.initStates(m.getDStabBus(),m));
            var d=c instanceof Ieee2016PSS5CStabilizer n?n.getEffectiveData():((Pss5cTypedModels.Controller)c).getEffectiveData();
            assertEquals(.03,d.k1());assertEquals(.03,d.veryLowBand().gain());assertEquals(.03,d.veryLowBand().frequency());assertArrayEquals(p,signature(data(m)));
            m.setSpeed(m.getSpeed()+.01);assertEquals(0,c.getOutput(m));assertEquals(0,c.getOutput(m));
        }
    }
}
