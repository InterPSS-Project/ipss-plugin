package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.StringJoiner;
import java.util.regex.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.ac7b.Ac7bExciter;
import com.interpss.dstab.engine.*;

/** Original AC7B constants and separately labeled reordered ESAC7B receiving.
 * Fixed engine envelopes are distinct from exact retained-port evidence. */
class JavaFirstAc7bEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    /** Reorder the original native constants into the existing ESAC7B schema;
     * this temporary record is not an independent ESAC7B simulator fixture. */
    private Path record(String dialect,Path directory)throws Exception {
        Path original=Path.of(ROOT+"SMIB_v33_genrou_ac7b.dyr");if(dialect.equals("AC7B"))return original;
        String text=Files.readString(original);var pattern=Pattern.compile("(?m)^1\\s+'AC7B'[^\\r\\n]*");var match=pattern.matcher(text);assertTrue(match.find());
        String[] values=match.group().replaceFirst("^1\\s+'AC7B'\\s+\\S+\\s+","").replace("/","").strip().split("\\s+");assertEquals(27,values.length);
        int[] order={0,1,2,3,4,5,6,7,8,9,10,11,12,20,21,22,19,17,18,13,14,15,16,23,24,25,26};
        var row=new StringJoiner(" ","1 'ESAC7B' '1' "," /");for(int index:order)row.add(values[index]);row.add("0");
        Path result=directory.resolve("reordered-original-esac7b.dyr");Files.writeString(result,match.replaceFirst(Matcher.quoteReplacement(row.toString())));return result;
    }
    private com.interpss.simu.SimuContext load(String dialect,Path directory)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",record(dialect,directory).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(Ac7bExciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());assertEquals(dialect,c.getModelName());
        assertEquals(.4,c.getData().getTe());assertEquals(.2,c.getData().getKf1());assertEquals(.3,c.getData().getKf2());assertEquals(.4,c.getData().getKf3());assertEquals(.05,c.getData().getTf());
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }
    @Test void bothDialectsReceiveAndStayFlatWithoutNativeInitialization(@TempDir Path directory)throws Exception {
        for(String name:new String[]{"AC7B","ESAC7B"}){var net=load(name,directory).getDStabilityNet();var c=(Ac7bExciter)net.getMachine("Bus1-mach1").getExciter();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());assertEquals(1,e.family(name).size());var initial=e.sample();e.run(H,.2,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,name+" "+key)));assertEquals(0,c.kpr);assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertTrue(c.getNamedStates().isEmpty());}
    }
    @Test void originalAndReorderedRecordsMeetFaultBoundsOnBothRetainedSolvers(@TempDir Path directory)throws Exception { faults(directory,false); }
    /** Typed optional-time/speed variation after strict receiving; no fixture edit. */
    @Test void typedFullBypassAndSpeedKeepTheSameFaultBounds(@TempDir Path directory)throws Exception { faults(directory,true); }
    private void faults(Path directory,boolean bypass)throws Exception {
        for(String name:new String[]{"AC7B","ESAC7B"})for(boolean base:new boolean[]{false,true}) {
            var context=load(name,directory);var net=context.getDStabilityNet();
            if(bypass){var d=((Ac7bExciter)net.getMachine("Bus1-mach1").getExciter()).getData();d.setTr(0);d.setTdr(0);d.setTf(0);d.setTe(0);d.setSpdmlt(1);}
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback()).busFault("Bus1",new Complex(0,.2),.05,.05);
            var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<=100;k++){var sample=e.sample();var m=net.getMachine("Bus1-mach1");String at=name+" bypass="+bypass+" base="+base+" step="+k;
                assertEquals(m.getAngle(),sample.get("Bus1-mach1.angle"),.01,at+" angle");assertEquals(m.getSpeed(),sample.get("Bus1-mach1.speed"),1e-4,at+" speed");assertEquals(m.getDStabBus().getVoltageMag(),sample.get("Bus1.vmag"),1e-3,at+" voltage");assertEquals(m.getExciter().getOutput(m),sample.get("Bus1-mach1.efd"),.03,at+" published field");movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));if(k<100){e.step(H);assertTrue(algo.solveDEqnStep(true));}}
            assertTrue(movement>1e-5,name+" must respond to fault");
        }
    }
    @Test void importedProviderKeepsNormalizedSensingSeparateFromPhysicalSupplyAndFiveCurrents(@TempDir Path directory)throws Exception {
        for(String name:new String[]{"AC7B","ESAC7B"}){var net=load(name,directory).getDStabilityNet();var m=net.getMachine("Bus1-mach1");assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);m.setRatedVoltage(.8*m.getRatedVoltage());
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback()).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family(name);var rotor=e.family("GENROU");double separation=0;
            for(int k=0;k<100;k++){e.step(H);for(String input:new String[]{"EC","EC_RATE"})assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,f.layout().inputIndex(input)));for(String input:new String[]{"IFD","IFD_FIELD","IFD_GATE","IFD_PROJECT","IFD_OUTPUT"})assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),f.inputValue(0,f.layout().inputIndex(input)));assertEquals(rotor.output(0,rotor.layout().outputIndex("VBUS")),f.inputValue(0,f.layout().inputIndex("VT")));assertEquals(rotor.state(0,com.interpss.dstab.mach.family.GenrouEquations.SPEED),f.inputValue(0,f.layout().inputIndex("SPEED")));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,f.layout().outputIndex("EFD")));separation=Math.max(separation,Math.abs(f.inputValue(0,f.layout().inputIndex("EC"))-f.inputValue(0,f.layout().inputIndex("VT"))));}assertTrue(separation>.05,name+" sensor/supply bases must differ");}
    }
}
