package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ieeex1.Ieeex1Equations.*;
import java.nio.file.Path;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.exdc2a.Exdc2aExciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Typed-builder boundary for the separate primary TF2=0 field owner.
 * Equations, diagrams and source qualification stay in private Core.
 * Map: docs/java-first-exdc2a-field-integration.md. */
class JavaFirstExdc2aFieldIntegrationTest {
    private static final Path ROOT=Path.of("testData/adpter/psse/v33/SMIB");
    private static final double H=.001;
    private static com.interpss.simu.SimuContext load(double tf1,double tf2)throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT.resolve("SMIB_v33.raw").toString(),ROOT.resolve("SMIB_v33_genrou.dyr").toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());new DStabNetworkBuilder(context.getDStabilityNet()).addExcExdc2a("Bus1","1",.02,40,.02,.5,1,10,-10,1,.6,.03,tf1,tf2,.8,.1,1.2,.3);var flow=context.getDynSimuAlgorithm().getAclfAlgorithm();flow.setTolerance(1e-12);assertTrue(flow.loadflow());return context;
    }
    private static FamilyDStab engine(com.interpss.dstab.BaseDStabNetwork<?,?> net){return new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void typedBuilderPreservesAllEnteredFieldsAndReceivesTheSeparateFieldOwner()throws Exception{
        for(double tf1:new double[]{.5,2}){var net=load(tf1,0).getDStabilityNet();var c=assertInstanceOf(Exdc2aExciter.class,net.getMachine("Bus1-mach1").getExciter());var d=c.getData();assertEquals(.02,c.getSourceTransducerTimeConstant());assertEquals(40,d.getKa());assertEquals(.02,d.getTa());assertEquals(.5,d.getTb());assertEquals(1,d.getTc());assertEquals(10,d.getVrmax());assertEquals(-10,d.getVrmin());assertEquals(1,d.getKe());assertEquals(.6,d.getTe());assertEquals(.03,d.getKf());assertEquals(tf1,d.getTf());assertEquals(0,c.getTf2());assertEquals(.8,d.getE1());assertEquals(.1,d.getSe_e1());assertEquals(1.2,d.getE2());assertEquals(.3,d.getSe_e2());var e=engine(net);var f=e.family("EXDC2A_FIELD");assertEquals(5,f.layout().stateCount());assertEquals(14,f.layout().recordingChannels().size());assertThrows(IllegalArgumentException.class,()->e.family("EXDC2A"));var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertEquals(0,c.getLeadLagState());}
    }
    @Test void speedSupplyAndSignedFieldReachTheMachineOnIndependentInputs()throws Exception{
        var net=load(.5,0).getDStabilityNet();var m=net.getMachine("Bus1-mach1");m.setRatedVoltage(.8*m.getRatedVoltage());var e=engine(net);var f=e.family("EXDC2A_FIELD");var rotor=e.family("GENROU");double separation=0,minimum=Double.POSITIVE_INFINITY;
        for(int k=0;k<300;k++){if(k==50)f.store().p[VREF][0]-=.5;e.step(H);assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,VT));assertEquals(rotor.output(0,rotor.layout().outputIndex("VBUS")),f.inputValue(0,VBUS));assertEquals(rotor.state(0,GenrouEquations.SPEED),f.inputValue(0,SPEED));assertEquals(f.output(0,0),rotor.inputValue(0,rotor.layout().inputIndex("EFD")));assertEquals(f.output(0,0),e.sample().get("Bus1-mach1.efd"));minimum=Math.min(minimum,f.output(0,0));separation=Math.max(separation,Math.abs(f.inputValue(0,VT)-f.inputValue(0,VBUS)));}assertTrue(separation>.05);assertTrue(minimum< -1,"signed field must remain observable");
    }
    @Test void frozenPoliciesDoNotAdmitAnUnsourcedPositiveTf2Branch()throws Exception{
        var net=load(.5,0).getDStabilityNet();var c=(Exdc2aExciter)net.getMachine("Bus1-mach1").getExciter();c.setTransducerTimeConstant(.0006);c.configureIntegrationStep(.1,2);var e=engine(net);var f=e.family("EXDC2A_FIELD_MIN_4000000000000000");assertEquals(.001,f.store().p[TR][0]);assertEquals(.0006,c.getSourceTransducerTimeConstant());c.setTf2(.25);c.getData().setKa(99);c.configureIntegrationStep(1,99);var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertEquals(0,f.store().p[TF2][0]);assertEquals(40,f.store().p[KA][0]);
        var unsupported=load(.5,.25).getDStabilityNet();var failure=assertThrows(IllegalArgumentException.class,()->engine(unsupported));assertTrue(failure.getMessage().contains("TF2=0"));
    }
    @Test void typedRecordingAndAcceptedFaultReplayStayReadOnly()throws Exception{
        var e=engine(load(.5,0).getDStabilityNet()).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("EXDC2A_FIELD");var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);var recording=monitor.prepareControllerMonitoring(e,128);assertEquals(14,recording.channels().size());e.checkpoint();var trace=new ArrayList<Map<String,Double>>();
        for(int k=0;k<100;k++){e.step(H);var sample=e.sample();double[] before=new double[5],after=new double[5];f.read(0,before,0);monitor.recordControllers();f.read(0,after,0);assertArrayEquals(before,after);assertEquals(sample,e.sample());trace.add(sample);for(int channel=0;channel<14;channel++){var d=recording.channels().get(channel).declaration();if(d.kind()==com.interpss.dstab.controller.equation.FamilyRecorder.Kind.OUTPUT)assertEquals(f.output(0,f.layout().outputIndex(d.coordinate())),recording.value(channel,k));}}
        e.restore();for(var sample:trace){e.step(H);assertEquals(sample,e.sample());}
    }
}
