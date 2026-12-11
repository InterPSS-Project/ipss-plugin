package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.st9c.St9cExciter;
import java.nio.file.*;
import com.interpss.dstab.engine.*;

/** Original ST9C import and explicit structural variants on the physical engine.
 * Map: docs/java-first-st9c-engine-integration.md; Core block/state map:
 * docs/dynamic-models/java-first-engine-st9c.md in the paired Core checkout. */
class JavaFirstSt9cEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    // Same 0.5 ms study interval as the existing existing ST9C port integration trace.
    private static final double H=.0005;

    private static final String[] TYPES={"ST9C"};
    private Path record(String type){assertEquals("ST9C",type);return Path.of(ROOT+"SMIB_v33_genrou_st9c.dyr");}
    private com.interpss.simu.SimuContext load(String type,int variant)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",record(type).toString());
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(St9cExciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        assertEquals(type,c.getName());
        var d=c.getData();assertEquals(.02,d.getTr());assertEquals(.05,d.getTcd());assertEquals(.05,d.getTbd());
        assertEquals(.05,d.getZa());assertEquals(25,d.getKa());assertEquals(6,d.getTa());assertEquals(2,d.getTauel());
        assertEquals(6,d.getKas());assertEquals(.02,d.getTas());assertEquals(1,d.getKp());assertEquals(8,d.getVbmax());
        // Reuse the coherent structural-profile gains from the existing port
        // fixture; variant zero always retains the complete original record.
        if(variant>0){d.setKa(2);d.setKas(1);d.setKp(4);d.setVrmin(-5);d.setVrmax(5);d.setTa(.2);d.setTauel(.5);d.setKu(10);d.setVbmax(4);}
        if(variant==1){d.setSw1(1);d.setThetaP(15);d.setKi(.1);d.setXl(.05);}
        if(variant==2){d.setTr(0);d.setTbd(0);d.setTas(0);}
        if(variant==3){d.setTr(.0004);d.setTbd(.0004);d.setTas(.0004);}
        // Explicitly match the engine's nominal policy on both reference solvers.
        c.configureIntegrationStep(H);
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }

    @Test void originalRecordsReceiveAndStayFlatWithoutNativeInitialization()throws Exception {
        for(String type:TYPES){
            var net=load(type,0).getDStabilityNet();var c=(St9cExciter)net.getMachine("Bus1-mach1").getExciter();
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());
            assertEquals(1,e.family(type).size());assertEquals(22,e.family(type).layout().recordingChannels().size());assertEquals(11,e.family("GENROU").layout().outputCount());
            var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));
            assertEquals(0,c.ka);assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertArrayEquals(new double[4],c.getStateSnapshot());
        }
    }
    @Test void originalRecordsMeetFaultBoundsAgainstBothRetainedSolvers()throws Exception {for(String type:TYPES)faults(type,0);}
    @Test void typedCompoundBypassAndShortFieldsMeetTheSameFaultBounds()throws Exception {for(String type:TYPES)for(int variant:new int[]{1,2,3})faults(type,variant);}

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
            var nativeExciter=(St9cExciter)net.getMachine("Bus1-mach1").getExciter();
            int[] positions={com.interpss.dstab.controller.exc.st9c.St9cEquations.TR,com.interpss.dstab.controller.exc.st9c.St9cEquations.TBD,com.interpss.dstab.controller.exc.st9c.St9cEquations.TAS,
                com.interpss.dstab.controller.exc.st9c.St9cEquations.KA,com.interpss.dstab.controller.exc.st9c.St9cEquations.TA,com.interpss.dstab.controller.exc.st9c.St9cEquations.TAUEL};
            double[] actual={nativeExciter.tr,nativeExciter.tbd,nativeExciter.tas,nativeExciter.ka,nativeExciter.ta,nativeExciter.tauel};
            for(int index=0;index<positions.length;index++)assertEquals(e.family(type).store().p[positions[index]][0],actual[index],"same prepared nominal policy "+type+" "+base);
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
        for(String type:TYPES)for(int variant:new int[]{0,1,3}) {
            var net=load(type,variant).getDStabilityNet();var m=net.getMachine("Bus1-mach1");
            assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);
            m.setRatedVoltage(.8*m.getRatedVoltage());
            var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback())
                    .busFault("Bus1",new Complex(0,.2),.05,.05);
            var f=e.family(type);var rotor=e.family("GENROU");double separation=0;
            for(int k=0;k<200;k++) {
                e.step(H);
                for(String input:new String[]{"VT","VT_RATE","VT_PREP","VT_COMPLETE"})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,f.layout().inputIndex(input)));
                for(String input:new String[]{"IFD"})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),f.inputValue(0,f.layout().inputIndex(input)));
                assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,f.layout().outputIndex("EFD")));
                for(String[] coordinate:new String[][]{{"VTR","V_RE"},{"VTI","V_IM"},{"ITR","I_RE"},{"ITI","I_IM"}})
                    assertEquals(rotor.output(0,rotor.layout().outputIndex(coordinate[0])),f.inputValue(0,f.layout().inputIndex(coordinate[1])));
                separation=Math.max(separation,Math.abs(f.inputValue(0,f.layout().inputIndex("VT"))-rotor.output(0,rotor.layout().outputIndex("VBUS"))));
            }
            assertTrue(separation>.05,"normalized sensing must differ from physical bus voltage");
        }
    }
}
