package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ieeex1.Ieeex1Equations.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.ieeex2.Ieeex2Exciter;
import com.interpss.dstab.engine.*;

/** Imported IEEEX2 records on the separately qualified physical engine.
 * Boundary map: docs/java-first-ieeex2-engine-integration.md. Equations,
 * block diagrams and exact reference provenance stay in private Core. */
class JavaFirstIeeex2EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.001;
    private com.interpss.simu.SimuContext load()throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_ieeex2.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(Ieeex2Exciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());var d=c.getData();
        assertEquals(.02,c.getSourceTransducerTimeConstant());assertEquals(40,d.getKa());assertEquals(.02,d.getTa());assertEquals(.5,d.getTb());assertEquals(.1,d.getTc());
        assertEquals(10,d.getVrmax());assertEquals(-10,d.getVrmin());assertEquals(1,d.getKe());assertEquals(.6,d.getTe());assertEquals(.03,d.getKf());assertEquals(1,d.getTf());assertEquals(.7,c.getTf2());assertEquals(3,d.getE1());assertEquals(0,d.getSe_e1());assertEquals(4,d.getE2());assertEquals(0,d.getSe_e2());
        var flow=context.getDynSimuAlgorithm().getAclfAlgorithm();flow.setTolerance(1e-12);assertTrue(flow.loadflow());return context;
    }
    private FamilyDStab engine(com.interpss.dstab.BaseDStabNetwork<?,?> net) {
        return new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());
    }
    @Test void originalRecordReceivesAndStaysFlatWithoutNativeInitialization()throws Exception {
        var net=load().getDStabilityNet();var c=(Ieeex2Exciter)net.getMachine("Bus1-mach1").getExciter();var e=engine(net);var f=e.family("IEEEX2");
        assertEquals(1,f.size());assertEquals(15,f.layout().recordingChannels().size());assertEquals(7,e.family("GENROU").layout().outputCount());
        var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));
        assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertEquals(0,c.getLeadLagState());
    }
    @Test void originalFaultMeetsBothRetainedSolverEnvelopes()throws Exception {
        assertAll(()->fault(false),()->fault(true));
    }
    private void fault(boolean base)throws Exception {
        var context=load();var net=context.getDStabilityNet();var e=engine(net).busFault("Bus1",new Complex(0,.2),.05,.05);
        var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());
        var c=net.getMachine("Bus1-mach1").getExciter();double[] maximum=new double[4];double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
        for(int k=0;k<=500;k++){var sample=e.sample();var m=net.getMachine("Bus1-mach1");double[] expected={m.getAngle(),m.getSpeed(),m.getDStabBus().getVoltageMag(),c.getOutput(m)};double[] actual={sample.get("Bus1-mach1.angle"),sample.get("Bus1-mach1.speed"),sample.get("Bus1.vmag"),sample.get("Bus1-mach1.efd")};
            for(int j=0;j<4;j++){assertTrue(Double.isFinite(actual[j]));maximum[j]=Math.max(maximum[j],Math.abs(expected[j]-actual[j]));}
            movement=Math.max(movement,Math.abs(actual[3]-initial));if(k<500){e.step(H);assertTrue(algo.solveDEqnStep(true));}}
        System.out.println("IEEEX2_IMPORTED_FAULT base="+base+" maxima="+java.util.Arrays.toString(maximum));assertTrue(movement>1e-5);
        assertAll(()->assertTrue(maximum[0]<=.01),()->assertTrue(maximum[1]<=1e-4),()->assertTrue(maximum[2]<=1e-3),()->assertTrue(maximum[3]<=.03));
    }
    @Test void nonunitFeedbackTimesStayEnteredAndReceiveTheQualifiedPhysicalOwner()throws Exception {
        for(double tf1:new double[]{.5,1,2}){var net=load().getDStabilityNet();var c=(Ieeex2Exciter)net.getMachine("Bus1-mach1").getExciter();c.getData().setTf(tf1);var e=engine(net);var f=e.family("IEEEX2");assertEquals(tf1,f.store().p[TF][0]);assertEquals(.7,f.store().p[TF2][0]);
            double initial=f.output(0,0);f.store().p[VREF][0]+=.01;for(int k=0;k<200;k++)e.step(H);assertTrue(f.output(0,0)>initial);assertEquals(0,c.reference);}
    }
    @Test void importedProviderKeepsNormalizedSensingAndReverseFieldPublication()throws Exception {
        var net=load().getDStabilityNet();var m=net.getMachine("Bus1-mach1");assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);m.setRatedVoltage(.8*m.getRatedVoltage());
        var e=engine(net).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("IEEEX2");var rotor=e.family("GENROU");double separation=0;
        for(int k=0;k<200;k++){e.step(H);assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,VT));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,0));assertEquals(0,f.inputValue(0,VBUS));assertEquals(0,f.inputValue(0,SPEED));separation=Math.max(separation,Math.abs(f.inputValue(0,VT)-rotor.output(0,rotor.layout().outputIndex("VBUS"))));}
        assertTrue(separation>.05);assertEquals(7,rotor.layout().outputCount());
    }
    @Test void minimumPolicyAndEnteredRecordMutationFreezeAtPreparation()throws Exception {
        var net=load().getDStabilityNet();var c=(Ieeex2Exciter)net.getMachine("Bus1-mach1").getExciter();c.setTransducerTimeConstant(.0006);c.getData().setTa(.0006);c.configureIntegrationStep(.1,2);
        var e=engine(net);var f=e.family("IEEEX2_MIN_4000000000000000");assertEquals(0,f.store().p[TR][0]);assertEquals(0,f.store().p[TA][0]);assertEquals(.0006,c.getSourceTransducerTimeConstant());assertEquals(.0006,c.getData().getTa());
        c.configureIntegrationStep(1,99);c.setTf2(99);c.getData().setTf(99);var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertEquals(.7,f.store().p[TF2][0]);assertEquals(1,f.store().p[TF][0]);
    }
    @Test void invalidOrTypedBypassRecordsNeverSelectTheNativeBindingImplicitly()throws Exception {
        for(double tf2:new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY}){var net=load().getDStabilityNet();((Ieeex2Exciter)net.getMachine("Bus1-mach1").getExciter()).setTf2(tf2);assertThrows(IllegalArgumentException.class,()->engine(net));}
    }
    @Test void automaticRequestsRemainEnteredWhilePreparedRowsStayFlatAndReplay(
            @org.junit.jupiter.api.io.TempDir java.nio.file.Path directory)throws Exception {
        IpssCorePlugin.init();
        for(int profile=0;profile<3;profile++){
            var lines=java.nio.file.Files.readAllLines(java.nio.file.Path.of(ROOT+"SMIB_v33_genrou_ieeex2.dyr"));int changed=0;
            for(int row=0;row<lines.size();row++)if(lines.get(row).contains("'IEEEX2'")){
                String[] fields=lines.get(row).trim().replace("/","").split("[,\\s]+");assertEquals(19,fields.length);
                fields[8]=profile==0?"10":"0";fields[10]=profile==1?"1":"0";fields[13]=".5";
                fields[15]=".8";fields[16]=".1";fields[17]="1.2";fields[18]=".3";
                lines.set(row,String.join(" ",fields)+" /");changed++;
            }assertEquals(1,changed);
            var dyr=directory.resolve("automatic-"+profile+".dyr");java.nio.file.Files.write(dyr,lines);
            var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
            var context=loader.loadDStab(java.nio.file.Path.of(ROOT+"SMIB_v33.raw").toAbsolutePath().toString(),dyr.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
            var net=context.getDStabilityNet();var c=(Ieeex2Exciter)net.getMachine("Bus1-mach1").getExciter();var d=c.getData();double enteredKe=profile==1?1:0,enteredMaximum=profile==0?10:0;
            assertEquals(enteredKe,d.getKe());assertEquals(enteredMaximum,d.getVrmax());assertEquals(-10,d.getVrmin());assertEquals(.5,d.getTf());assertEquals(.8,d.getE1());assertEquals(.1,d.getSe_e1());assertEquals(1.2,d.getE2());assertEquals(.3,d.getSe_e2());
            var flow=context.getDynSimuAlgorithm().getAclfAlgorithm();flow.setTolerance(1e-12);assertTrue(flow.loadflow());var e=engine(net);var f=e.family("IEEEX2");assertEquals(25,f.layout().paramCount());assertEquals(enteredKe,f.store().p[KE][0]);assertEquals(enteredMaximum,f.store().p[VRMAX0][0]);
            int effective=com.interpss.dstab.controller.exc.ieeex2.Ieeex2EngineEquations.KE_EFFECTIVE;assertEquals("KE_EFFECTIVE",f.layout().paramName(effective));double receivedKe=f.store().p[effective][0];assertTrue(Double.isFinite(receivedKe));if(profile!=1)assertNotEquals(enteredKe,receivedKe);
            var initial=e.sample();e.run(H,.02,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));
            f.store().p[VREF][0]+=.01;e.checkpoint();double[] first=new double[100];for(int k=0;k<100;k++){e.step(H);first[k]=f.output(0,0);assertEquals(receivedKe,f.store().p[effective][0]);}
            e.restore();for(int k=0;k<100;k++){e.step(H);assertEquals(first[k],f.output(0,0));}assertTrue(Math.abs(first[99]-initial.get("Bus1-mach1.efd"))>1e-5);
            assertEquals(enteredKe,d.getKe());assertEquals(enteredMaximum,d.getVrmax());assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertEquals(0,c.getLeadLagState());
        }
    }

}
