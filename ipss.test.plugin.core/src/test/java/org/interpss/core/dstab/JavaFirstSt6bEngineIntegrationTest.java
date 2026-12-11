package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.st6b.St6bExciter;
import java.nio.file.*;
import com.interpss.dstab.engine.*;

/** Original ST6B and reordered ESST6B records with typed variants on the physical engine.
 * Map: docs/java-first-st6b-engine-integration.md; Core block/state map:
 * docs/dynamic-models/java-first-engine-st6b.md in the paired Core checkout. */
class JavaFirstSt6bEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    // Same 0.5 ms study interval as the existing original ST6B conformance trace.
    private static final double H=.0005;

    @org.junit.jupiter.api.io.TempDir Path temporary;
    private static final String[] TYPES={"ST6B","ESST6B"};
    private Path record(String type)throws Exception {
        Path path=Path.of(ROOT+"SMIB_v33_genrou_st6b.dyr");
        if(type.equals("ST6B"))return path;
        // ESST6B has a different 17-field order and no derivative fields.
        // Use the existing independently parsed alias fixture values.
        String text=Files.readString(path),source=text.lines().filter(line->line.contains("'ST6B'")).findFirst().orElseThrow();
        Path copy=Files.createTempFile(temporary,"esst6b-",".dyr");
        Files.writeString(copy,text.replace(source,"1 'ESST6B' 1 .1 3 4 10 -10 .4 .6 .2 .3 5 -5 1 0 100 1 1 .1 /"));return copy;
    }
    private static double[] nativeRaw(St6bExciter source)throws Exception {
        // Cold receiving must not initialize the retained native coordinates.
        var field=St6bExciter.class.getDeclaredField("state");field.setAccessible(true);return ((double[])field.get(source)).clone();
    }
    private com.interpss.simu.SimuContext load(String type,int variant)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",record(type).toString());
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(St6bExciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        assertEquals(type,c.getModelName());
        var d=c.getData();assertEquals(.1,d.getTr());assertEquals(3,d.getKpa());assertEquals(4,d.getKia());
        assertEquals(.4,d.getKff());assertEquals(.6,d.getKm());assertEquals(.2,d.getKg());assertEquals(.3,d.getTg());
        assertEquals(type.equals("ST6B")?.5:0,d.getKda());assertEquals(type.equals("ST6B")?.1:0,d.getTda());
        assertEquals(type.equals("ST6B")?0:.1,d.getTs());assertEquals(1,d.getVrmult());
        if(variant==1){d.setTr(0);d.setTg(0);d.setTs(0);d.setTda(0);d.setVrmult(0);}
        if(variant==2){d.setTr(.0004);d.setTg(.0004);d.setTs(.0004);d.setKda(0);d.setTda(0);}
        // Explicitly match the engine's nominal policy on both reference solvers.
        c.configureIntegrationStep(H);
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }

    @Test void originalRecordsReceiveAndStayFlatWithoutNativeInitialization()throws Exception {
        for(String type:TYPES){
            var net=load(type,0).getDStabilityNet();var c=(St6bExciter)net.getMachine("Bus1-mach1").getExciter();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());
            assertEquals(1,e.family(type).size());assertEquals(17,e.family(type).layout().recordingChannels().size());assertEquals(7,e.family("GENROU").layout().outputCount());
            var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));
            assertEquals(0,c.kpa);assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertArrayEquals(new double[5],nativeRaw(c));
        }
    }
    @Test void originalRecordsMeetFaultBoundsAgainstBothRetainedSolvers()throws Exception {for(String type:TYPES)faults(type,0);}
    @Test void typedBypassesAndRuntimeSpecificShortFieldsMeetTheSameFaultBounds()throws Exception {for(String type:TYPES)for(int variant:new int[]{1,2})faults(type,variant);}

    private void faults(String type,int variant)throws Exception {
        for(boolean base:new boolean[]{false,true}) {
            var context=load(type,variant);var net=context.getDStabilityNet();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback())
                    .busFault("Bus1",new Complex(0,.2),.05,.05);
            var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());
            algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,
                    com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");
            assertTrue(algo.initialization());
            var nativeExciter=(St6bExciter)net.getMachine("Bus1-mach1").getExciter();
            int[] positions={com.interpss.dstab.controller.exc.st6b.St6bEquations.TR,com.interpss.dstab.controller.exc.st6b.St6bEquations.TG,com.interpss.dstab.controller.exc.st6b.St6bEquations.TS};
            double[] actual={nativeExciter.tr,nativeExciter.tg,nativeExciter.ts};
            for(int index=0;index<positions.length;index++)assertEquals(e.family(type).store().p[positions[index]][0],actual[index],"same prepared nominal policy "+type+" "+base);
            assertEquals(e.family(type).store().p[com.interpss.dstab.controller.exc.st6b.St6bEquations.TDA][0],nativeExciter.tda);
            double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<=1000;k++) {
                var sample=e.sample();var m=net.getMachine("Bus1-mach1");String at="type="+type+" variant="+variant+" base="+base+" step="+k;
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
        for(String type:TYPES)for(int variant:new int[]{0,2}) {
            var net=load(type,variant).getDStabilityNet();var m=net.getMachine("Bus1-mach1");
            assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);
            m.setRatedVoltage(.8*m.getRatedVoltage());
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback())
                    .busFault("Bus1",new Complex(0,.2),.05,.05);
            var f=e.family(type);var rotor=e.family("GENROU");double separation=0;
            for(int k=0;k<200;k++) {
                e.step(H);
                for(String input:new String[]{"EC","EC_RATE"})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,f.layout().inputIndex(input)));
                for(String input:new String[]{"IFD"})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),f.inputValue(0,f.layout().inputIndex(input)));
                assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,f.layout().outputIndex("EFD")));
                assertEquals(rotor.output(0,rotor.layout().outputIndex("VBUS")),f.inputValue(0,f.layout().inputIndex("VBUS")));
                separation=Math.max(separation,Math.abs(f.inputValue(0,f.layout().inputIndex("EC"))-rotor.output(0,rotor.layout().outputIndex("VBUS"))));
            }
            assertTrue(separation>.05,"normalized sensing must differ from physical bus voltage");
        }
    }
}
