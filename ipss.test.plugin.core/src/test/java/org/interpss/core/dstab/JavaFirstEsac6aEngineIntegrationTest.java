package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.esac6a.Esac6aExciter;
import com.interpss.dstab.engine.*;

/** Original native ESAC6A record, physical reverse EFD receiving and the
 * unchanged 5 ms engine envelope. Fixture data are never edited. */
class JavaFirstEsac6aEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String[] TYPES={"ESAC6A"};
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(String type)throws Exception {
        IpssCorePlugin.init();
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_"+type.toLowerCase(java.util.Locale.ROOT)+".dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=context.getDStabilityNet().getMachine("Bus1-mach1").getExciter();
        assertEquals(type,c.getName());
        assertInstanceOf(Esac6aExciter.class,c);
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }
    @Test void nativeRecordInitializeFlatWithoutTouchingSourceStates()throws Exception {
        for(String type:TYPES) {
            var net=load(type).getDStabilityNet();var c=net.getMachine("Bus1-mach1").getExciter();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());
            assertEquals(1,e.family(type).size());var initial=e.sample();
            e.run(H,.2,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,type+" "+key)));
            var ac=assertInstanceOf(Esac6aExciter.class,c);assertEquals(0,ac.ka);assertEquals(0,ac.reference);assertEquals(0,ac.outputSignal);
        }
    }
    @Test void nativeRecordMeetOriginalFaultBoundsOnBothReferenceSolvers()throws Exception { faults(0); }

    /** Explicit typed speed/transfer-bypass profile after strict original-record import. */
    @Test void typedSpeedAndTransferBypassesMeetTheSameFaultBounds()throws Exception { faults(2); }
    /** Imported zero-compensation IEEE voltage provider senses on machine base;
     * regulator limits remain on the physical terminal-voltage base. */
    @Test void knownVoltageProviderUsesPreparedMachineBaseWithoutRuntimeCallbacks()throws Exception {
        var net=load("ESAC6A").getDStabilityNet();var machine=net.getMachine("Bus1-mach1");
        assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,machine);
        machine.setRatedVoltage(.8*machine.getRatedVoltage());
        var engine=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback())
                .busFault("Bus1",new Complex(0,.2),.05,.05);
        var field=engine.family("ESAC6A");var rotor=engine.family("GENROU");double separation=0;
        for(int k=0;k<100;k++) {
            engine.step(H);
            for(String input:new String[]{"EC","EC_RATE","EC_PROJECT"})
                assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),field.inputValue(0,field.layout().inputIndex(input)));
            for(String input:new String[]{"IFD","IFD_OUTPUT"})
                assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),field.inputValue(0,field.layout().inputIndex(input)));
            assertEquals(rotor.output(0,rotor.layout().outputIndex("VBUS")),field.inputValue(0,field.layout().inputIndex("VBUS")));
            assertEquals(rotor.state(0,com.interpss.dstab.mach.family.GenrouEquations.SPEED),field.inputValue(0,field.layout().inputIndex("SPEED")));
            assertEquals(engine.sample().get("Bus1-mach1.efd"),field.output(0,field.layout().outputIndex("EFD")));
            separation=Math.max(separation,Math.abs(rotor.output(0,rotor.layout().outputIndex("VT"))-rotor.output(0,rotor.layout().outputIndex("VBUS"))));
        }
        assertTrue(separation>.05,"nonuniform machine voltage must distinguish sensor from limit base");
    }
    private void faults(int profile)throws Exception {
        for(String type:TYPES)for(boolean base:new boolean[]{false,true}) {
            var context=load(type);var net=context.getDStabilityNet();
            if(profile>0){var data=((Esac6aExciter)net.getMachine("Bus1-mach1").getExciter()).getData();data.setTa(0);if(profile==2){data.setTr(0);data.setTb(0);data.setTh(0);data.setSpdmlt(1);}}
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback()).busFault("Bus1",new Complex(0,.2),.05,.05);
            var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");
            assertTrue(algo.initialization());double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<=100;k++) {
                var sample=e.sample();var m=net.getMachine("Bus1-mach1");
                assertEquals(m.getAngle(),sample.get("Bus1-mach1.angle"),.01,type+" angle "+k);assertEquals(m.getSpeed(),sample.get("Bus1-mach1.speed"),1e-4,type+" speed "+k);
                assertEquals(m.getDStabBus().getVoltageMag(),sample.get("Bus1.vmag"),1e-3,type+" voltage "+k);
                assertEquals(m.getExciter().getOutput(m),sample.get("Bus1-mach1.efd"),.03,type+" published field "+k);
                movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
                if(k<100){e.step(H);assertTrue(algo.solveDEqnStep(true));}
            }
            assertTrue(movement>1e-5,type+" must respond to the fault");
        }
    }
}
