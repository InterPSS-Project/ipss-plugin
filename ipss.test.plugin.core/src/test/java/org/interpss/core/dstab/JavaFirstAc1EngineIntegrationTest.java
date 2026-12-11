package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.esac1a.Esac1aExciter;
import com.interpss.dstab.controller.exc.exac1.Exac1Exciter;
import com.interpss.dstab.engine.*;

/** Original native rotating AC records, physical reverse EFD receiving and the
 * unchanged 5 ms engine envelope. Fixture data are never edited. */
class JavaFirstAc1EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String[] TYPES={"ESAC1A","EXAC1","EXAC1A"};
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(String type)throws Exception {
        IpssCorePlugin.init();
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_"+type.toLowerCase(java.util.Locale.ROOT)+".dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=context.getDStabilityNet().getMachine("Bus1-mach1").getExciter();
        assertEquals(type,c.getName());
        if(type.equals("ESAC1A"))assertEquals(0,assertInstanceOf(Esac1aExciter.class,c).getData().getSpdmlt());
        else assertEquals(0,assertInstanceOf(Exac1Exciter.class,c).getData().getSpdmlt());
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }
    @Test void allThreeNativeRecordsInitializeFlatWithoutTouchingSourceStates()throws Exception {
        for(String type:TYPES) {
            var net=load(type).getDStabilityNet();var c=net.getMachine("Bus1-mach1").getExciter();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());
            assertEquals(1,e.family(type).size());var initial=e.sample();
            e.run(H,.2,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,type+" "+key)));
            if(c instanceof Esac1aExciter ac){assertNull(ac.transducer);assertEquals(0,ac.ka);}
            else {var ac=assertInstanceOf(Exac1Exciter.class,c);assertNull(ac.transducer);assertEquals(0,ac.ka);}
        }
    }
    @Test void allThreeNativeRecordsMeetOriginalFaultBoundsOnBothReferenceSolvers()throws Exception {
        for(String type:TYPES)for(boolean base:new boolean[]{false,true}) {
            var context=load(type);var net=context.getDStabilityNet();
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
