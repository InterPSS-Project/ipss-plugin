package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.ac8b.Ac8bExciter;
import com.interpss.dstab.engine.*;

/** Original separately supplied AC8B/ESAC8B records and physical engine receiving.
 * Fixed engine envelopes are distinct from exact retained-port evidence. */
class JavaFirstAc8EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    /** Existing staging changes only AC8B's archived export order. ESAC8B
     * uses its own supplied 15-field record, not a synthesized dialect. */
    private Path record(String dialect,Path directory)throws Exception {
        Path original=Path.of(ROOT+"SMIB_v33_genrou_"+dialect.toLowerCase(java.util.Locale.ROOT)+"_independent.dyr");
        return dialect.equals("AC8B")?Ac8bIndependentSmibConformanceTest.stageNativeAc8b(original,directory.resolve("native-ac8b.dyr")):original;
    }
    private com.interpss.simu.SimuContext load(String dialect,Path directory)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",record(dialect,directory).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(Ac8bExciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());assertEquals(dialect,c.getName());
        assertEquals(.4,c.getData().getTe());assertEquals(15,c.getData().getKpr());assertEquals(.8,c.getData().getKir());assertEquals(10,c.getData().getKdr());assertEquals(.03,c.getData().getTdr());assertEquals(.6,c.getData().getKa());assertEquals(.04,c.getData().getTa());
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }
    @Test void bothDialectsReceiveAndStayFlatWithoutNativeInitialization(@TempDir Path directory)throws Exception {
        for(String name:new String[]{"AC8B","ESAC8B"}){var net=load(name,directory).getDStabilityNet();var c=(Ac8bExciter)net.getMachine("Bus1-mach1").getExciter();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());assertEquals(1,e.family(name).size());var initial=e.sample();e.run(H,.2,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,name+" "+key)));assertEquals(0,c.kpr);assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertTrue(c.getNamedStates().isEmpty());}
    }
    @Test void bothOriginalRecordsMeetFaultBoundsOnBothRetainedSolvers(@TempDir Path directory)throws Exception { faults(directory,false); }
    /** Typed supported optional-time variation after strict receiving; no fixture edit. */
    @Test void typedSupportedBypassesKeepTheSameFaultBounds(@TempDir Path directory)throws Exception { faults(directory,true); }
    private void faults(Path directory,boolean bypass)throws Exception {
        for(String name:new String[]{"AC8B","ESAC8B"})for(boolean base:new boolean[]{false,true}) {
            var context=load(name,directory);var net=context.getDStabilityNet();
            if(bypass){var d=((Ac8bExciter)net.getMachine("Bus1-mach1").getExciter()).getData();d.setTr(0);d.setTdr(0);d.setTa(0);if(name.equals("AC8B"))d.setTe(0);}
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback()).busFault("Bus1",new Complex(0,.2),.05,.05);
            var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<=100;k++){var sample=e.sample();var m=net.getMachine("Bus1-mach1");String at=name+" bypass="+bypass+" base="+base+" step="+k;
                assertEquals(m.getAngle(),sample.get("Bus1-mach1.angle"),.01,at+" angle");assertEquals(m.getSpeed(),sample.get("Bus1-mach1.speed"),1e-4,at+" speed");assertEquals(m.getDStabBus().getVoltageMag(),sample.get("Bus1.vmag"),1e-3,at+" voltage");assertEquals(m.getExciter().getOutput(m),sample.get("Bus1-mach1.efd"),.03,at+" published field");movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));if(k<100){e.step(H);assertTrue(algo.solveDEqnStep(true));}}
            assertTrue(movement>1e-5,name+" must respond to fault");
        }
    }
    @Test void importedProviderKeepsNormalizedSensingAndFiveExciterBaseCurrents(@TempDir Path directory)throws Exception {
        for(String name:new String[]{"AC8B","ESAC8B"}){var net=load(name,directory).getDStabilityNet();var m=net.getMachine("Bus1-mach1");assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);m.setRatedVoltage(.8*m.getRatedVoltage());
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback()).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family(name);var rotor=e.family("GENROU");double separation=0;
            for(int k=0;k<100;k++){e.step(H);for(String input:new String[]{"VT","VT_RATE"})assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,f.layout().inputIndex(input)));for(String input:new String[]{"IFD_INIT","IFD_ALG","IFD_RATE","IFD_PROJECT","IFD_RECT"})assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),f.inputValue(0,f.layout().inputIndex(input)));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,f.layout().outputIndex("EFD")));separation=Math.max(separation,Math.abs(f.inputValue(0,f.layout().inputIndex("VT"))-rotor.output(0,rotor.layout().outputIndex("VBUS"))));}assertTrue(separation>.05,name+" normalized sensing must differ from physical bus voltage");}
    }
}
