package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.exac4.Ac4EngineEquations.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.exac4.Exac4Exciter;
import com.interpss.dstab.controller.exc.esac4a.Esac4aExciter;
import com.interpss.dstab.controller.runtime.BaseControllerData;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Strict original records -> cold native owners -> physical engine bindings.
 * Equations and coupled-reference gates live in Core; this tests the adapter
 * and installed-artifact boundary. Map: docs/java-first-ac4-engine-integration.md. */
class JavaFirstAc4EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String[] TYPES={"EXAC4","ESAC4A"};
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(String type)throws Exception {
        IpssCorePlugin.init();
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_"+type.toLowerCase(Locale.ROOT)+".dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var source=c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();
        assertEquals(type,source.getName());
        assertEquals(type.equals("EXAC4")?Exac4Exciter.class:Esac4aExciter.class,source.getClass());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private BaseControllerData data(Object c) {return c instanceof Exac4Exciter x?x.getData():((Esac4aExciter)c).getData();}
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend) {
        return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());
    }
    @Test void originalRecordsReceiveFlatWithoutNativeInitialization()throws Exception {
        for(String type:TYPES) {
            var c=load(type);var source=c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();
            var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family(type+"_NATIVE");
            assertEquals(1,f.size());assertEquals(3,f.layout().stateCount());assertEquals(4,f.layout().recordingChannels().size());
            // The original ten entered fields survive parsing and cold preparation.
            double[] values={.02,7,-2,.2,.4,80,.04,8,-1,.05};
            for(int p=0;p<values.length;p++)assertEquals(values[p],f.store().p[p][0],type+" field "+p);
            var initial=e.sample();e.run(H,.2,s->initial.forEach((k,v)->assertEquals(v,s.get(k),1e-7,type+" "+k)));
            if(source instanceof Exac4Exciter x){assertEquals(0,x.ka);assertEquals(0,x.reference);assertEquals(0,x.outputSignal);}
            else {var x=(Esac4aExciter)source;assertEquals(0,x.ka);assertEquals(0,x.reference);assertEquals(0,x.outputSignal);}
        }
    }
    @Test void originalFaultTrajectoriesAgreeAcrossBackendsAndReplayExactly()throws Exception {
        for(String type:TYPES) {
            var a=engine(load(type),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            var b=engine(load(type),NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++) {
                a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();
                sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,type+" "+key));
                sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);
                movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
            }
            assertTrue(movement>1e-5);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void selectedNativeRowsUseNormalizedVoltageAndExciterBaseCurrent()throws Exception {
        for(String type:TYPES) {
            var e=engine(load(type),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            var f=e.family(type+"_NATIVE");var machine=e.family("GENROU");
            for(int k=0;k<100;k++) {
                e.step(H);assertEquals(machine.output(0,GenrouEquations.Y_VT),f.inputValue(0,VT));
                assertEquals(machine.output(0,GenrouEquations.Y_LADIFD),f.inputValue(0,IFD));
                assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));
            }
            assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("VBUS"));
            assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("SPEED"));
        }
    }
    @Test void coldDataCommandsAndPolicyFreezeWhileRecordingIsReadOnly()throws Exception {
        for(String type:TYPES) {
            var c=load(type);var source=c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();var e=engine(c,NetworkSolver.Backend.SPARSE);
            var baseline=engine(load(type),NetworkSolver.Backend.SPARSE);var initial=e.sample();
            data(source).setValue("ka",999);data(source).setValue("tr",999);
            if(source instanceof Exac4Exciter x){x.setVuel(99);x.setVoel(99);x.configureIntegrationStep(1,99);}
            else {var x=(Esac4aExciter)source;x.setVuel(99);x.setVoel(99);x.configureIntegrationStep(1,99);}
            var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);
            var recording=monitor.prepareControllerMonitoring(e,64);assertEquals(4,recording.channels().size());
            for(int k=0;k<20;k++) {
                e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();
                assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());
                initial.forEach((key,value)->assertEquals(value,e.sample().get(key),1e-7));
            }
            assertEquals(baseline.networkSolves(),e.networkSolves());
        }
    }
}
