package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.st2c.St2cExciter;
import com.interpss.dstab.engine.*;

/** Original ST2C DYR and typed continuous/bypass variants on the physical engine.
 * Map: docs/java-first-st2c-engine-integration.md; Core block/state map:
 * docs/dynamic-models/java-first-engine-st2c.md in the paired Core checkout. */
class JavaFirstSt2cEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    // Same 0.5 ms study interval as the existing original ST2C conformance trace.
    private static final double H=.0005;

    private com.interpss.simu.SimuContext load(int variant)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_st2c.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(St2cExciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        assertEquals("ST2C",c.getName());
        var d=c.getData();assertEquals(.1,d.getTr());assertEquals(3,d.getKpr());assertEquals(4,d.getKir());
        assertEquals(2,d.getKa());assertEquals(.4,d.getTa());assertEquals(.5,d.getTe());
        assertEquals(1.2,d.getKe());assertEquals(.2,d.getKf());assertEquals(.3,d.getTf());
        // Typed variants after strict import; the original DYR is never rewritten.
        if(variant==1){d.setKp(1);d.setKi(.1);d.setXl(.2);d.setThetaP(15);d.setKc(.1);}
        if(variant==2){d.setTr(0);d.setTa(0);d.setTe(0);d.setTf(0);d.setTdr(0);}
        if(variant==3){d.setTe(0);d.setKp(1);d.setKi(.1);d.setXl(.2);d.setThetaP(15);d.setKc(.1);}
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }

    @Test void originalRecordReceivesAndStaysFlatWithoutNativeInitialization()throws Exception {
        var net=load(0).getDStabilityNet();var c=(St2cExciter)net.getMachine("Bus1-mach1").getExciter();
        var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());
        assertEquals(1,e.family("ST2C").size());assertEquals(17,e.family("ST2C").layout().recordingChannels().size());
        var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));
        assertEquals(0,c.ka);assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertArrayEquals(new double[6],c.getStateSnapshot());
    }

    @Test void originalRecordMeetsFaultBoundsAgainstBothRetainedSolvers()throws Exception {faults(0);}
    @Test void typedLoadedAndAlgebraicBypassesMeetTheSameFaultBounds()throws Exception {
        for(int variant:new int[]{1,2,3})faults(variant);
    }

    private void faults(int variant)throws Exception {
        for(boolean base:new boolean[]{false,true}) {
            var context=load(variant);var net=context.getDStabilityNet();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback())
                    .busFault("Bus1",new Complex(0,.2),.05,.05);
            var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());
            algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,
                    com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");
            assertTrue(algo.initialization());double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<=1000;k++) {
                var sample=e.sample();var m=net.getMachine("Bus1-mach1");String at="variant="+variant+" base="+base+" step="+k;
                assertEquals(m.getAngle(),sample.get("Bus1-mach1.angle"),.01,at+" angle");
                assertEquals(m.getSpeed(),sample.get("Bus1-mach1.speed"),1e-4,at+" speed");
                assertEquals(m.getDStabBus().getVoltageMag(),sample.get("Bus1.vmag"),1e-3,at+" voltage");
                assertEquals(m.getExciter().getOutput(m),sample.get("Bus1-mach1.efd"),.03,at+" physical field");
                movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
                if(k<1000){e.step(H);assertTrue(algo.solveDEqnStep(true));}
            }
            assertTrue(movement>1e-5,"fault must move the physical field");
        }
    }

    @Test void importedProviderSeparatesNormalizedSensingFromPhysicalSupplyAndUsesExciterCurrents()throws Exception {
        for(int variant:new int[]{1,3}) {
            var net=load(variant).getDStabilityNet();var m=net.getMachine("Bus1-mach1");
            assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);
            m.setRatedVoltage(.8*m.getRatedVoltage());
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback())
                    .busFault("Bus1",new Complex(0,.2),.05,.05);
            var f=e.family("ST2C");var rotor=e.family("GENROU");double separation=0;
            for(int k=0;k<200;k++) {
                e.step(H);
                for(String input:new String[]{"EC","EC_RATE"})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,f.layout().inputIndex(input)));
                for(String input:new String[]{"IFD"})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),f.inputValue(0,f.layout().inputIndex(input)));
                assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,f.layout().outputIndex("EFD")));
                for(String phasor:new String[]{"VTR","VTI","ITR","ITI"})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex(phasor)),f.inputValue(0,f.layout().inputIndex(phasor)));
                separation=Math.max(separation,Math.abs(f.inputValue(0,f.layout().inputIndex("EC"))-rotor.output(0,rotor.layout().outputIndex("VBUS"))));
            }
            assertTrue(separation>.05,"normalized sensing must differ from physical bus voltage");
        }
    }
}
