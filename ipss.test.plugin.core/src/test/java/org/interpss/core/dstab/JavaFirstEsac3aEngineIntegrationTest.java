package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.esac3a.Esac3aEngineEquations.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.esac3a.Esac3aExciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Original native ESAC3A record through the installed physical Core owner.
 * Core owns equations/reference gates; Plugin owns strict adapter delivery.
 * Map: docs/java-first-esac3a-engine-integration.md. */
class JavaFirstEsac3aEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private com.interpss.simu.SimuContext load()throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
            "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_esac3a.dyr");assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var source=assertInstanceOf(Esac3aExciter.class,c.getDStabilityNet().getMachine("Bus1-mach1").getExciter());assertEquals("ESAC3A",source.getName());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend) {
        return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());
    }
    @Test void exactOriginalRecordReceivesFlatWithoutNativeNumericalInitialization()throws Exception {
        var c=load();var source=(Esac3aExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("ESAC3A_NATIVE");
        assertEquals(1,f.size());assertEquals(5,f.layout().stateCount());assertEquals(6,f.layout().recordingChannels().size());
        double[] entered={.1,.2,.05,20,.1,10,-10,.4,0,1,.1,.7,.2,2,0,0,1,100,0,0,0,0};
        for(int i=0;i<entered.length;i++)assertEquals(entered[i],f.store().p[i][0],"original CON "+i);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,source.ka);assertEquals(0,source.reference);assertEquals(0,source.outputSignal);
    }
    @Test void originalFaultHasBackendAgreementAndExactPublicReplay()throws Exception {
        var a=engine(load(),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var b=engine(load(),NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
        a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
        for(int k=0;k<100;k++) {
            a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));
            sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
        }
        assertTrue(movement>1e-5);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
    }
    @Test void installedBindingsUseNormalizedVoltageAndExciterCurrentWithoutSpeed()throws Exception {
        var e=engine(load(),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("ESAC3A_NATIVE");var machine=e.family("GENROU");
        for(int k=0;k<100;k++) {
            e.step(H);assertEquals(machine.output(0,GenrouEquations.Y_VT),f.inputValue(0,VT));assertEquals(machine.output(0,GenrouEquations.Y_LADIFD),f.inputValue(0,IFD));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));
        }
        assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("VBUS"));assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("SPEED"));
    }
    @Test void sourceMutationsFreezeAndPreparedRecordingStaysReadOnly()throws Exception {
        var c=load();var source=(Esac3aExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(load(),NetworkSolver.Backend.SPARSE);
        source.getData().setKa(999);source.getData().setTr(999);source.setVuel(99);source.setVoel(99);source.configureIntegrationStep(1,99);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(6,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());
    }
}
