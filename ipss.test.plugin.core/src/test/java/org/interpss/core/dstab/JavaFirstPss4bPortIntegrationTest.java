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
import com.interpss.dstab.controller.pss.ieee2005pss4b.Ieee2005PSS4BStabilizer;
import com.interpss.dstab.controller.pss.ieee2005pss4b.Ieee2005PSS4BStabilizerData;
import com.interpss.dstab.controller.pss.ieee2005pss4b.Pss4bModels;
import com.interpss.dstab.mach.Machine;

/** Native-record and consumer port checks; model equations and advancement stay in private Core. */
class JavaFirstPss4bPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String BASE="SMIB_v33_genrou_esst1a.dyr",REFERENCE="SMIB_v33_genrou_esst1a_pss4b.dyr";
    @TempDir Path temporary;

    private com.interpss.simu.SimuContext load(boolean reference)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        if(!reference)loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(reference?REFERENCE:BASE));
    }
    private static double[] parameters(int profile) {
        double[] p=new double[75];double[] input={.125,.0625,.5,.375,.25,2,.375,3,.25,.5,.375,.75,.5,4,.625,5};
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
        p[73]=(profile&8)!=0?-.015625:.03125;p[74]=(profile&8)!=0?.0078125:-.015625;return p;
    }
    private static Ieee2005PSS4BStabilizerData data(Machine m) {
        return m.getStabilizer() instanceof Ieee2005PSS4BStabilizer c?c.getData():((Pss4bModels.Controller)m.getStabilizer()).getData();
    }
    private static double[] signature(Ieee2005PSS4BStabilizerData d) {
        var i=d.input();double[] p=new double[75];
        double[] input={i.cli(),i.dli(),i.ali(),i.bli(),i.bwli1(),i.wli1(),i.bwli2(),i.wli2(),i.th(),i.ah(),i.bh(),i.h(),i.bwh1(),i.wh1(),i.bwh2(),i.wh2()};
        System.arraycopy(input,0,p,0,16);int o=16;
        for(var b:List.of(d.lowBand(),d.intermediateBand(),d.highBand())) {
            double[] values={b.k1(),b.k11(),b.t1(),b.t2(),b.t3(),b.t4(),b.t5(),b.t6(),b.k2(),b.k17(),b.t7(),b.t8(),b.t9(),b.t10(),b.t11(),b.t12(),b.gain(),b.max(),b.min()};
            System.arraycopy(values,0,p,o,19);o+=19;
        }
        p[73]=d.vstmax();p[74]=d.vstmin();return p;
    }
    private static void replace(Machine machine) {
        var old=(Ieee2005PSS4BStabilizer)machine.getStabilizer();var d=old.getData();
        String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();
        double output=old.outputSignal,reference=old.getRefPoint();machine.getControllerList().remove(old);
        var c=assertInstanceOf(Pss4bModels.Controller.class,Pss4bModels.install(DynModelSelector.legacy().use("PSS4B",DynModelSelector.Implementation.FAMILY),id,d,machine));
        c.setName(name);c.setCategory(category);c.setStatus(active);c.outputSignal=output;c.setRefPoint(reference);
        assertSame(c,machine.getStabilizer());assertSame(d,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());
        assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(reference,c.getRefPoint());assertEquals(output,c.outputSignal);
    }
    private static Object field(Object object,String name)throws Exception {
        var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);
    }
    private static double number(Object object,String name)throws Exception {return ((Number)field(object,name)).doubleValue();}
    private static double[] firstRates(Machine machine)throws Exception {
        double[] values=new double[32];int k=0;
        if(machine.getStabilizer() instanceof Pss4bModels.Controller c) {
            for(int i=0;i<32;i++)values[i]=c.getFamily().store().f0[i][c.getRow()];return values;
        }
        var c=(Ieee2005PSS4BStabilizer)machine.getStabilizer();
        for(String name:new String[]{"lowInputFilter","lowNotch1","lowNotch2","highInputLag","highInputFilter","highRampLag","highNotch1","highNotch2"}) {
            Object b=field(c,name);
            if(name.equals("highInputLag")||name.equals("highRampLag"))values[k++]=number(b,"oldDerivative");
            else {values[k++]=number(b,"oldPositionDerivative");values[k++]=number(b,"oldVelocityDerivative");}
        }
        for(String band:new String[]{"lowBand","intermediateBand","highBand"})for(String name:new String[]{"upper1","upper2","upper3","lower1","lower2","lower3"})
            values[k++]=number(field(field(c,band),name),"oldDerivative");
        assertEquals(32,k);return values;
    }
    private static Map<String,Double> sample(Machine machine)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("Pm",machine.getPm());values.put("Pe",machine.getPe());
        values.put("speed",machine.getSpeed());values.put("angle",machine.getAngle());values.put("Efd",machine.getEfd());
        for(var value:machine.getDStabBus().getNetwork().getBusList()) {
            var bus=(com.interpss.dstab.BaseDStabBus<?,?>)value;
            values.put(bus.getId()+".V.re",bus.getVoltage().getReal());values.put(bus.getId()+".V.im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());
        }
        var c=machine.getStabilizer();values.put("Vs",c.getOutput(machine));double[] first=firstRates(machine);
        for(int i=0;i<32;i++)values.put("first."+i,first[i]);
        ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));
        Map<String,Double> coordinates=c instanceof Ieee2005PSS4BStabilizer n?n.getPsseStateCoordinates():((Pss4bModels.Controller)c).getPsseStateCoordinates();
        coordinates.forEach((k,v)->values.put("coordinate."+k,v));c.getStates(machine,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));
        machine.getExciter().getStates(machine,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));
        ((ICMLStateProvider)machine.getExciter()).getNamedStates().forEach((k,v)->values.put("exciter.named."+k,v));
        if(c instanceof Pss4bModels.Controller f)assertEquals(f.getNamedStates(),f.getRecordedStates());
        values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int profile,int solver,boolean fault,boolean publication,boolean reference)throws Exception {
        var context=load(reference);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");
        if(!reference)assertNotNull(new DStabNetworkBuilder(net).addPss4b("Bus1","1",parameters(profile)));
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
    @Test void typedBuilderMapsAllSeventyFiveValuesAndKeepsCallerArrayIndependent()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();double[] p=new double[75];for(int i=0;i<75;i++)p[i]=i+1;
        var c=assertInstanceOf(Ieee2005PSS4BStabilizer.class,new DStabNetworkBuilder(net).addPss4b("Bus1","1",p));
        assertArrayEquals(p,signature(c.getData()));double[] expected=p.clone();Arrays.fill(p,-99);assertArrayEquals(expected,signature(c.getData()));
        var m=net.getMachine("Bus1-mach1");replace(m);assertArrayEquals(expected,signature(data(m)));
    }
    @Test void strictReaderPreservesTheExactNativeRecordBeforeExplicitSelection()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();var record=new StringBuilder("1 'PSS4B' '1'");
        double[] expected=parameters(8);for(double v:expected)record.append(' ').append(v);Path path=temporary.resolve("pss4b.dyr");Files.writeString(path,record.append(" /\n").toString());
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(path.toString());
        assertTrue(parser.getLastImportReport().isStrictlyComplete());var m=net.getMachine("Bus1-mach1");assertInstanceOf(Ieee2005PSS4BStabilizer.class,m.getStabilizer());
        assertArrayEquals(expected,signature(data(m)));replace(m);assertArrayEquals(expected,signature(data(m)));
    }
    @Test void strictAndLenientCardinalityRejectionLeaveAnExistingFamilyAttached()throws Exception {
        for(boolean strict:new boolean[]{false,true})for(int count:new int[]{74,76}) {
            var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);b.addPss4b("Bus1","1",parameters(0));
            var m=net.getMachine("Bus1-mach1");replace(m);var existing=m.getStabilizer();var record=new StringBuilder("1 'PSS4B' '1'");
            for(int i=0;i<count;i++)record.append(" 1");Path path=temporary.resolve("bad-"+strict+"-"+count+".dyr");Files.writeString(path,record.append(" /\n").toString());
            var parser=new PSSEDStabDirectParser(b).setStrictImport(strict);
            if(strict)assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(path.toString()));else parser.parseDynFile(path.toString());
            assertFalse(parser.getLastImportReport().isStrictlyComplete());assertEquals(1,parser.getLastImportReport().totalRecordCount());assertSame(existing,m.getStabilizer());
        }
    }
    @Test void invalidArrayLengthsAndMissingMachineNeverReplaceAnAttachedController()throws Exception {
        var context=load(false);var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);var c=b.addPss4b("Bus1","1",parameters(0));
        for(double[] p:new double[][]{null,new double[74],new double[76]})assertNull(b.addPss4b("Bus1","1",p));
        assertNull(b.addPss4b("missing","1",parameters(0)));assertSame(c,net.getMachine("Bus1-mach1").getStabilizer());
    }
    @Test void activeAndBypassProfilesKeepBothOrdinarySolverFlatAndFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++) {
            for(boolean fault:new boolean[]{false,true})assertEquals(run(false,0,solver,fault,false,false),run(true,0,solver,fault,false,false));
            for(int profile:new int[]{1,2,4,8,15})assertEquals(run(false,profile,solver,true,false,false),run(true,profile,solver,true,false,false));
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
        new DStabNetworkBuilder(net).addPss4b("Bus1","1",p);var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(variant!=4);if(family)replace(m);
        double[] before=signature(data(m));var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.00025,2,ignored->1);
        assertEquals(1,report.uncoveredModels().get("Ieee2005PSS4BStabilizer"));assertFalse(report.uncoveredModels().containsKey("Controller"));
        assertArrayEquals(before,signature(data(m)));assertEquals(Map.of(),((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;
    }
    @Test void validatorKeepsCanonicalUncoveredIdentityWithoutReceivingOrChangingData()throws Exception {
        for(int variant=0;variant<=4;variant++)assertEquals(validation(false,variant),validation(true,variant));
    }
    @Test void metadataStatusAndThirtyTwoOrderedStateKeysSurviveExplicitSelection()throws Exception {
        for(boolean family:new boolean[]{false,true}) {
            var context=load(false);var net=context.getDStabilityNet();var c=new DStabNetworkBuilder(net).addPss4b("Bus1","1",parameters(0));
            c.setName("Custom stabilizer");c.setCategory("Custom category");c.setStatus(false);c.setRefPoint(9);c.outputSignal=.25;var m=net.getMachine("Bus1-mach1");if(family)replace(m);
            assertEquals("Custom stabilizer",m.getStabilizer().getName());assertEquals("Custom category",m.getStabilizer().getCategory());assertFalse(m.getStabilizer().isActive());
            assertEquals(.25,m.getStabilizer().getOutput(m));assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
            var names=((ICMLStateProvider)m.getStabilizer()).getNamedStates();assertEquals(32,names.size());
            assertEquals(List.of("First signal transducer position","First signal transducer velocity"),List.copyOf(names.keySet()).subList(0,2));
            assertEquals("High band lower lead-lag 3",List.copyOf(names.keySet()).get(31));assertEquals(1,m.getStabilizer().getStates(m,null).size());
            assertThrows(UnsupportedOperationException.class,()->names.put("extra",1.0));
            double reference=m.getStabilizer() instanceof Ieee2005PSS4BStabilizer n?n.getRefPoint():((Pss4bModels.Controller)m.getStabilizer()).getRefPoint();assertEquals(9,reference);
        }
    }
    @Test void zeroLagOutputObservationKeepsTheNativeImmediateSignalAndDormantMemories()throws Exception {
        for(boolean family:new boolean[]{false,true}) {
            var context=load(false);var net=context.getDStabilityNet();double[] p=new double[75];p[16]=1;p[17]=1;p[32]=2;p[33]=1;p[34]=-1;p[73]=1;p[74]=-1;
            new DStabNetworkBuilder(net).addPss4b("Bus1","1",p);var m=net.getMachine("Bus1-mach1");if(family)replace(m);
            assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));var before=((ICMLStateProvider)m.getStabilizer()).getNamedStates();m.setSpeed(m.getSpeed()+.01);
            assertEquals(.02,m.getStabilizer().getOutput(m),1e-12);assertEquals(.02,m.getStabilizer().getOutput(m),1e-12);assertEquals(before,((ICMLStateProvider)m.getStabilizer()).getNamedStates());
        }
    }
}
