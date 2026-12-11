package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.ieee2005st4b.IEEE2005ST4BExciter;
import com.interpss.dstab.engine.*;

/** Native ESST4B records and explicit typed profiles on the physical engine.
 * Behavioral map: docs/java-first-st4b-engine-integration.md. Model equations
 * and block/reference evidence remain in the paired private Core checkout. */
class JavaFirstSt4bEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    // Same interval as the existing ESST4B retained-port integration profile.
    private static final double H=.001;
    private com.interpss.simu.SimuContext load(int profile)throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
            "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_esst4b.dyr");assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(IEEE2005ST4BExciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());var d=c.getData();
        assertEquals("ESST4B",c.getName());assertTrue(d.isIntegralStateLimits());assertEquals(0,d.getTr());assertEquals(6.46,d.getKpr());assertEquals(6.46,d.getKir());assertEquals(1,d.getVrmax());assertEquals(-.87,d.getVrmin());
        assertEquals(.01667,d.getTa());assertEquals(1,d.getKpm());assertEquals(0,d.getKim());assertEquals(99,d.getVmmax());assertEquals(-99,d.getVmmin());assertEquals(0,d.getKg());assertEquals(5.47,d.getKp());assertEquals(0,d.getKi());assertEquals(11.63,d.getVbmax());assertEquals(.12,d.getKc());assertEquals(0,d.getXl());assertEquals(0,d.getAngKp());
        if(profile==1)d.setIntegralStateLimits(false);
        if(profile==2){d.setTr(.02);d.setKg(.2);d.setKim(.5);}
        if(profile==3){d.setTa(0);d.setKg(.2);}
        if(profile==4){d.setKir(0);d.setKim(0);d.setKg(.2);}
        if(profile==5){d.setTr(.0001);d.setTa(.0001);}
        if(profile==6){d.setTr(.02);d.setKg(.2);d.setKim(.5);d.setKi(.2);d.setXl(.05);d.setAngKp(15);}
        if(profile==7){d.setTr(.0006);d.setTa(.0006);}
        c.configureIntegrationStep(H,profile==7?2:1);
        var flow=context.getDynSimuAlgorithm().getAclfAlgorithm();flow.setTolerance(1e-12);assertTrue(flow.loadflow());return context;
    }
    private FamilyDStab engine(com.interpss.dstab.BaseDStabNetwork<?,?> net){return new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void originalRecordReceivesAndStaysFlatWithoutNativeInitialization()throws Exception{
        var net=load(0).getDStabilityNet();var c=(IEEE2005ST4BExciter)net.getMachine("Bus1-mach1").getExciter();var e=engine(net);
        assertEquals(1,e.family("ESST4B").size());assertEquals(17,e.family("ESST4B").layout().recordingChannels().size());assertEquals(11,e.family("GENROU").layout().outputCount());
        var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertTrue(c.getNamedStateBlocks().isEmpty());
    }
    @Test void originalRecordMeetsBothRetainedSolverFaultBounds()throws Exception{assertAll(()->fault(0,false),()->fault(0,true));}
    @Test void typedPiCompoundBypassAndShortProfilesMeetUnchangedFaultBounds()throws Exception{
        var cases=new ArrayList<org.junit.jupiter.api.function.Executable>();for(int profile=1;profile<=6;profile++)for(boolean base:new boolean[]{false,true}){final int p=profile;cases.add(()->fault(p,base));}assertAll("all twelve typed fault comparisons",cases);
    }
    private static final class Maximum{double value;int step;void add(double expected,double actual,int k){double error=Math.abs(expected-actual);if(!Double.isFinite(error))error=Double.POSITIVE_INFINITY;if(error>value){value=error;step=k;}}@Override public String toString(){return value+"@"+step;}}
    private void fault(int profile,boolean base)throws Exception{
        var context=load(profile);var net=context.getDStabilityNet();var e=engine(net).busFault("Bus1",new Complex(0,.2),.05,.05);
        var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());
        var nativeExciter=(IEEE2005ST4BExciter)net.getMachine("Bus1-mach1").getExciter();var family=e.family("ESST4B");
        assertEquals(nativeExciter.tr,parameter(family,"TR"));assertEquals(nativeExciter.ta,parameter(family,"TA"));
        var angle=new Maximum();var speed=new Maximum();var voltage=new Maximum();var field=new Maximum();double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
        for(int k=0;k<=500;k++){var sample=e.sample();var m=net.getMachine("Bus1-mach1");angle.add(m.getAngle(),sample.get("Bus1-mach1.angle"),k);speed.add(m.getSpeed(),sample.get("Bus1-mach1.speed"),k);voltage.add(m.getDStabBus().getVoltageMag(),sample.get("Bus1.vmag"),k);field.add(nativeExciter.getOutput(m),sample.get("Bus1-mach1.efd"),k);
            movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));if(k<500){e.step(H);assertTrue(algo.solveDEqnStep(true));}}
        String at="profile="+profile+" base="+base;System.out.println("ST4B_IMPORTED_FAULT "+at+" angle="+angle+" speed="+speed+" voltage="+voltage+" field="+field);
        assertTrue(movement>1e-5,at+" responds to fault");assertAll(at,()->assertTrue(angle.value<=.01,"angle "+angle),()->assertTrue(speed.value<=1e-4,"speed "+speed),()->assertTrue(voltage.value<=1e-3,"voltage "+voltage),()->assertTrue(field.value<=.03,"field "+field));
    }
    private static double parameter(com.interpss.dstab.controller.equation.ModelFamily<?> f,String name){for(int k=0;k<f.layout().paramCount();k++)if(name.equals(f.layout().paramName(k)))return f.store().p[k][0];throw new AssertionError(name);}
    @Test void importedProviderPreservesDistinctSensingSupplyAndCurrentBases()throws Exception{
        for(int profile:new int[]{0,2,6}){var net=load(profile).getDStabilityNet();var m=net.getMachine("Bus1-mach1");assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);m.setRatedVoltage(.8*m.getRatedVoltage());
            var e=engine(net).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("ESST4B");var rotor=e.family("GENROU");double separation=0,factor=parameter(rotor,"IMULT");assertEquals(factor,parameter(f,"IMULT"));
            var expected=m.getParentGen().getGen().divide(m.getDStabBus().getVoltage()).conjugate();assertEquals(expected.getReal(),f.inputValue(0,f.layout().inputIndex("ITR")),1e-10);assertEquals(expected.getImaginary(),f.inputValue(0,f.layout().inputIndex("ITI")),1e-10);
            for(int k=0;k<200;k++){e.step(H);for(String name:new String[]{"EC","EC_RATE"})assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,f.layout().inputIndex(name)));
                for(String name:new String[]{"VTR","VTI"})assertEquals(rotor.output(0,rotor.layout().outputIndex(name)),f.inputValue(0,f.layout().inputIndex(name)));
                for(String name:new String[]{"ITR","ITI"})assertEquals(factor*rotor.output(0,rotor.layout().outputIndex(name)),f.inputValue(0,f.layout().inputIndex(name)));
                assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),f.inputValue(0,f.layout().inputIndex("IFD")));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,f.layout().outputIndex("EFD")));
                separation=Math.max(separation,Math.abs(f.inputValue(0,f.layout().inputIndex("EC"))-rotor.output(0,rotor.layout().outputIndex("VBUS"))));}
            assertTrue(separation>.05,"normalized sensing differs from physical supply");}
    }
    @Test void explicitMinimumPolicyFreezesEnteredRecordAndPreparedGroup()throws Exception{
        var net=load(7).getDStabilityNet();var c=(IEEE2005ST4BExciter)net.getMachine("Bus1-mach1").getExciter();var e=engine(net);var f=e.family("ESST4B_MIN_4000000000000000");
        assertEquals(0,parameter(f,"TR"));assertEquals(0,parameter(f,"TA"));assertEquals(.0006,c.getData().getTr());assertEquals(.0006,c.getData().getTa());
        c.configureIntegrationStep(1,99);c.getData().setTr(99);c.getData().setTa(99);var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertTrue(c.getNamedStateBlocks().isEmpty());
    }
}
