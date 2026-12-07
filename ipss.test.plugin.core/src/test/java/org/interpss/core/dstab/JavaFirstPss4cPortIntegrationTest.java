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
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.ieee2016pss4c.Ieee2016PSS4CStabilizer;
import com.interpss.dstab.controller.pss.ieee2016pss4c.Ieee2016PSS4CStabilizerData;
import com.interpss.dstab.controller.pss.ieee2016pss4c.Pss4cModels;
import com.interpss.dstab.mach.Machine;

/** Native-record and consumer port checks; model equations and advancement stay in private Core. */
class JavaFirstPss4cPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String BASE="SMIB_v33_genrou_esst1a.dyr",REFERENCE="SMIB_v33_genrou_esst1a_pss4c.dyr";
    @TempDir Path temporary;

    private com.interpss.simu.SimuContext load(boolean reference)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(reference?REFERENCE:BASE));
    }
    private static double[] parameters(int profile) {
        double[] p=new double[94];double[] input={.125,.0625,.5,.375,.25,2,.375,3,.25,.5,.375,.75,.5,4,.625,5};
        System.arraycopy(input,0,p,0,16);
        for(int o:new int[]{16,35,54}) {
            double[] band={2,1.5,.125,.25,.0625,.5,.25,.375,1.25,.75,.25,.5,.125,.375,.0625,.25,3,.125,-.0625};
            System.arraycopy(band,0,p,o,19);
            if((profile&1)!=0)for(int j:new int[]{3,5,7,11,13,15})p[o+j]=0;
            if((profile&8)!=0){p[o+1]=-1.5;p[o+16]=-3;p[o+17]=-.03125;p[o+18]=.015625;}
        }
        if((profile&1)!=0){p[8]=0;p[9]=0;p[11]=0;}
        if((profile&2)!=0){p[5]=0;p[7]=-1;p[13]=1e-12;p[15]=0;}
        if((profile&4)!=0){p[2]=0;p[9]=-1;}
        p[73]=(profile&8)!=0?-.015625:.03125;p[74]=(profile&8)!=0?.0078125:-.015625;
        double[] veryLow={1.25,-.75,.5,.125,.25,.375,.625,.25,.75,1.5,.25,.5,.125,.25,.375,.5,-2,.03125,-.015625};System.arraycopy(veryLow,0,p,75,19);
        if((profile&1)!=0)for(int j:new int[]{3,5,7,11,13,15})p[75+j]=0;
        if((profile&8)!=0){p[92]=-.03125;p[93]=.015625;}
        if((profile&16)!=0){p[8]=1;p[9]=1;p[10]=1;}
        if((profile&32)!=0){p[75]=0;p[83]=-1;}
        return p;
    }
    private static Ieee2016PSS4CStabilizerData data(Machine m) {
        return m.getStabilizer() instanceof Ieee2016PSS4CStabilizer c?c.getData():((Pss4cModels.Controller)m.getStabilizer()).getData();
    }
    private static double[] signature(Ieee2016PSS4CStabilizerData d) {
        var base=d.threeBandData();var i=base.input();double[] p=new double[94];
        double[] input={i.cli(),i.dli(),i.ali(),i.bli(),i.bwli1(),i.wli1(),i.bwli2(),i.wli2(),i.th(),i.ah(),i.bh(),i.h(),i.bwh1(),i.wh1(),i.bwh2(),i.wh2()};
        System.arraycopy(input,0,p,0,16);int o=16;
        for(var b:List.of(base.lowBand(),base.intermediateBand(),base.highBand(),d.veryLowBand())) {
            if(o==73)o=75;
            double[] values={b.k1(),b.k11(),b.t1(),b.t2(),b.t3(),b.t4(),b.t5(),b.t6(),b.k2(),b.k17(),b.t7(),b.t8(),b.t9(),b.t10(),b.t11(),b.t12(),b.gain(),b.max(),b.min()};
            System.arraycopy(values,0,p,o,19);o+=19;
        }
        p[73]=base.vstmax();p[74]=base.vstmin();return p;
    }
    private static void replace(Machine machine) {
        var old=(Ieee2016PSS4CStabilizer)machine.getStabilizer();var d=old.getData();
        String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();
        double output=old.outputSignal,reference=old.getRefPoint();machine.getControllerList().remove(old);
        var c=assertInstanceOf(Pss4cModels.Controller.class,Pss4cModels.install(DynModelSelector.legacy().use("PSS4C",DynModelSelector.Implementation.FAMILY),id,d,machine));
        c.setName(name);c.setCategory(category);c.setStatus(active);c.outputSignal=output;c.setRefPoint(reference);
        assertSame(c,machine.getStabilizer());assertSame(d,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());
        assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());assertEquals(output,c.outputSignal);
    }
    private static Object field(Object object,String name)throws Exception {
        var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);
    }
    private static double number(Object object,String name)throws Exception {return ((Number)field(object,name)).doubleValue();}
    private static double[] firstRates(Machine machine)throws Exception {
        double[] values=new double[38];int k=0;
        if(machine.getStabilizer() instanceof Pss4cModels.Controller c) {
            for(int i=0;i<38;i++)values[i]=c.getFamily().store().f0[i][c.getRow()];return values;
        }
        var outer=(Ieee2016PSS4CStabilizer)machine.getStabilizer();
        var c=(com.interpss.dstab.controller.pss.ieee2005pss4b.Ieee2005PSS4BStabilizer)field(outer,"threeBandModel");
        for(String name:new String[]{"lowInputFilter","lowNotch1","lowNotch2","highInputLag","highInputFilter","highRampLag","highNotch1","highNotch2"}) {
            Object b=field(c,name);
            if(name.equals("highInputLag")||name.equals("highRampLag"))values[k++]=number(b,"oldDerivative");
            else {values[k++]=number(b,"oldPositionDerivative");values[k++]=number(b,"oldVelocityDerivative");}
        }
        for(String band:new String[]{"lowBand","intermediateBand","highBand"})for(String name:new String[]{"upper1","upper2","upper3","lower1","lower2","lower3"})
            values[k++]=number(field(field(c,band),name),"oldDerivative");
        for(String name:new String[]{"upper1","upper2","upper3","lower1","lower2","lower3"})values[k++]=number(field(field(outer,"veryLowBand"),name),"oldDerivative");
        assertEquals(38,k);return values;
    }
    private static Map<String,Double> sample(Machine machine)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("Pm",machine.getPm());values.put("Pe",machine.getPe());
        values.put("speed",machine.getSpeed());values.put("angle",machine.getAngle());values.put("Efd",machine.getEfd());
        for(var value:machine.getDStabBus().getNetwork().getBusList()) {
            var bus=(com.interpss.dstab.BaseDStabBus<?,?>)value;
            values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());
        }
        var c=machine.getStabilizer();values.put("Vs",c.getOutput(machine));double[] first=firstRates(machine);
        for(int i=0;i<38;i++)values.put("first."+i,first[i]);
        ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        if(c instanceof Ieee2016PSS4CStabilizer n){values.put("veryLow",n.getVeryLowOutput());values.put("low",n.getLowOutput());values.put("intermediate",n.getIntermediateOutput());values.put("high",n.getHighOutput());}
        else{var f=(Pss4cModels.Controller)c;values.put("veryLow",f.getVeryLowOutput());values.put("low",f.getLowOutput());values.put("intermediate",f.getIntermediateOutput());values.put("high",f.getHighOutput());}
        c.getStates(machine,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));
        machine.getExciter().getStates(machine,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));
        ((ICMLStateProvider)machine.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));
        if(c instanceof Pss4cModels.Controller f)assertEquals(f.getNamedStates(),f.getRecordedStates());
        values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int profile,int solver,boolean fault,boolean publication,boolean reference)throws Exception {
        var context=load(reference);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");
        if(!reference)assertNotNull(new DStabNetworkBuilder(net).addPss4c("Bus1","1",parameters(profile)));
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
    @Test void typedBuilderMapsAllNinetyFourValuesAndKeepsCallerArrayIndependent()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] p=new double[94];for(int i=0;i<94;i++)p[i]=i+1;
        var c=assertInstanceOf(Ieee2016PSS4CStabilizer.class,new DStabNetworkBuilder(net).addPss4c("Bus1","1",p));
        assertArrayEquals(p,signature(c.getData()));double[] expected=p.clone();Arrays.fill(p,-99);assertArrayEquals(expected,signature(c.getData()));
        var m=net.getMachine("Bus1-mach1");replace(m);assertArrayEquals(expected,signature(data(m)));
    }
    private static String serializedRecord(double[] p){
        var record=new StringBuilder("1 'PSS4C' '1'");record.append(' ').append(p[0]).append(" 998 ").append(p[1]).append(" 999");
        for(int i=2;i<92;i++)record.append(' ').append(p[i]);return record.append(" /\n").toString();
    }
    @Test void strictReaderKeepsObjectReferenceSlotsAndOmittedBoundsDistinctFromTypedData()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] expected=parameters(8);
        Path path=temporary.resolve("pss4c.dyr");Files.writeString(path,serializedRecord(expected));expected[92]=.01;expected[93]=-.01;
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(path.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
        var m=net.getMachine("Bus1-mach1");assertInstanceOf(Ieee2016PSS4CStabilizer.class,m.getStabilizer());assertArrayEquals(expected,signature(data(m)));replace(m);assertArrayEquals(expected,signature(data(m)));
    }
    @Test void strictAndLenientCardinalityRejectionLeaveAnExistingFamilyAttached()throws Exception {
        for(boolean strict:new boolean[]{false,true})for(int count:new int[]{93,95}) {
            var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);b.addPss4c("Bus1","1",parameters(0));
            var m=net.getMachine("Bus1-mach1");replace(m);var existing=m.getStabilizer();var record=new StringBuilder("1 'PSS4C' '1'");
            for(int i=0;i<count;i++)record.append(" 1");Path path=temporary.resolve("bad-"+strict+"-"+count+".dyr");Files.writeString(path,record.append(" /\n").toString());
            var parser=new PSSEDStabDirectParser(b).setStrictImport(strict);
            if(strict)assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(path.toString()));else parser.parseDynFile(path.toString());
            assertFalse(parser.getLastImportReport().isStrictlyComplete());assertEquals(1,parser.getLastImportReport().totalRecordCount());assertSame(existing,m.getStabilizer());
        }
    }
    @Test void invalidArrayLengthsAndMissingMachineNeverReplaceAnAttachedController()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);var c=b.addPss4c("Bus1","1",parameters(0));
        for(double[] p:new double[][]{null,new double[93],new double[95]})assertNull(b.addPss4c("Bus1","1",p));
        assertNull(b.addPss4c("missing","1",parameters(0)));assertSame(c,net.getMachine("Bus1-mach1").getStabilizer());
    }
    @Test void activeAndBypassProfilesKeepBothOrdinarySolverFlatAndFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++) {
            for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,false),run(true,0,solver,fault,false,false));
            for(int profile:new int[]{1,2,4,8,15,16,17,31,32})assertEquals(run(false,profile,solver,true,false,false),run(true,profile,solver,true,false,false));
        }
    }
    @Test void exactNativeReferenceFixtureKeepsBothSolverFlatAndThreeCycleFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,true),run(true,0,solver,fault,false,true));
    }
    @Test void inactiveReactivationAndPublicOutputWritesKeepExciterAndRecorderTiming()throws Exception {
        for(int solver=0;solver<2;solver++)assertEquals(run(false,3,solver,true,true,false),run(true,3,solver,true,true,false));
    }
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(0);if(variant==1)p[2]=Double.NaN;if(variant==2)p[8]=-1;if(variant==3)p[73]=-.5;
        new DStabNetworkBuilder(net).addPss4c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(variant!=4);if(family)replace(m);
        double[] before=signature(data(m));var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.00025,2,ignored->1);
        assertEquals(1,report.uncoveredModels().get("Ieee2016PSS4CStabilizer"));assertFalse(report.uncoveredModels().containsKey("Controller"));
        assertArrayEquals(before,signature(data(m)));assertEquals(Map.of(),((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;
    }
    @Test void validatorKeepsCanonicalUncoveredIdentityWithoutReceivingOrChangingData()throws Exception {
        for(int variant=0;variant<=4;variant++)assertEquals(validation(false,variant),validation(true,variant));
    }
    @Test void metadataStatusAndThirtyEightOrderedStateKeysSurviveExplicitSelection()throws Exception {
        for(boolean family:new boolean[]{false,true}) {
            var context=load(false);var net=context.getDStabilityNet();var c=new DStabNetworkBuilder(net).addPss4c("Bus1","1",parameters(0));
            c.setName("Custom stabilizer");c.setCategory("Custom category");c.setStatus(false);c.setRefPoint(9);c.outputSignal=.25;var m=net.getMachine("Bus1-mach1");if(family)replace(m);
            assertEquals("Custom stabilizer",m.getStabilizer().getName());assertEquals("Custom category",m.getStabilizer().getCategory());assertFalse(m.getStabilizer().isActive());
            assertEquals(.25,m.getStabilizer().getOutput(m));assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
            var names=((ICMLStateProvider)m.getStabilizer()).getNamedStates();assertEquals(38,names.size());
            assertEquals(List.of("First signal transducer position","First signal transducer velocity"),List.copyOf(names.keySet()).subList(0,2));
            assertEquals("Very low band lower lead-lag 3",List.copyOf(names.keySet()).get(37));assertEquals(1,m.getStabilizer().getStates(m,null).size());
            assertThrows(UnsupportedOperationException.class,()->names.put("extra",1.0));
            double reference=m.getStabilizer() instanceof Ieee2016PSS4CStabilizer n?n.getRefPoint():((Pss4cModels.Controller)m.getStabilizer()).getRefPoint();assertEquals(9,reference);
        }
    }
    @Test void zeroLagOutputObservationKeepsTheNativeImmediateSignalAndDormantMemories()throws Exception {
        for(boolean family:new boolean[]{false,true}) {
            var context=load(false);var net=context.getDStabilityNet();double[] p=new double[94];p[16]=1;p[17]=1;p[32]=2;p[33]=1;p[34]=-1;p[73]=1;p[74]=-1;
            new DStabNetworkBuilder(net).addPss4c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");if(family)replace(m);
            assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));var before=((ICMLStateProvider)m.getStabilizer()).getNamedStates();m.setSpeed(m.getSpeed()+.01);
            assertEquals(.02,m.getStabilizer().getOutput(m),1e-12);assertEquals(.02,m.getStabilizer().getOutput(m),1e-12);assertEquals(before,((ICMLStateProvider)m.getStabilizer()).getNamedStates());
        }
    }
    @Test void veryLowReceivingCorrectionsRetainTheTypedSourceAndItsOwnBandLimits()throws Exception {
        for(boolean family:new boolean[]{false,true}){
            var context=load(false);var net=context.getDStabilityNet();double[] p=parameters(0);p[75]=0;p[83]=-1;p[92]=-.4;p[93]=.2;
            new DStabNetworkBuilder(net).addPss4c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");if(family)replace(m);var c=m.getStabilizer();
            c.getClass().getMethod("configureIntegrationStep",double.class,double.class).invoke(c,.01,3);assertTrue(c.initStates(m.getDStabBus(),m));
            var b=c instanceof Ieee2016PSS4CStabilizer n?n.getEffectiveVeryLowBand():((Pss4cModels.Controller)c).getEffectiveVeryLowBand();
            assertEquals(.03,b.k1());assertEquals(.03,b.k2());assertEquals(.2,b.max());assertEquals(-.4,b.min());assertArrayEquals(p,signature(data(m)));
        }
    }
}
