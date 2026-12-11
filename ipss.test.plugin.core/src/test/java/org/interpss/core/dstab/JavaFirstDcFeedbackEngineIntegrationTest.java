package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ieeex1.Ieeex1Equations.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.controller.exc.ieeex1.Ieeex1Exciter;
import com.interpss.dstab.engine.*;

/** Imported native field-feedback records on the separately qualified engine.
 * Equations, block diagrams and exact reference provenance stay in private
 * Core. Boundary map: docs/java-first-dc-feedback-engine-integration.md. */
class JavaFirstDcFeedbackEngineIntegrationTest {
    private static final Path ROOT=Path.of("testData/adpter/psse/v33/SMIB");
    private static final double H=.001;
    private static com.interpss.simu.SimuContext load(String model,Path dyr)throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT.resolve("SMIB_v33.raw").toAbsolutePath().toString(),dyr.toAbsolutePath().toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=(Ieeex1Exciter)context.getDStabilityNet().getMachine("Bus1-mach1").getExciter();assertEquals(model.equals("IEEEX1")?Ieeex1Exciter.class:com.interpss.dstab.controller.exc.exdc2.Exdc2Exciter.class,c.getClass());
        var flow=context.getDynSimuAlgorithm().getAclfAlgorithm();flow.setTolerance(1e-12);assertTrue(flow.loadflow());return context;
    }
    private static com.interpss.simu.SimuContext load(String model)throws Exception{return load(model,ROOT.resolve("SMIB_v33_genrou_"+model.toLowerCase(Locale.ROOT)+".dyr"));}
    private static FamilyDStab engine(com.interpss.dstab.BaseDStabNetwork<?,?> net){return new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void originalRecordsPreserveAllFieldsAndStayFlatWithoutLegacyInitialization()throws Exception{
        for(String model:new String[]{"IEEEX1","EXDC2"}){
            var net=load(model).getDStabilityNet();var c=(Ieeex1Exciter)net.getMachine("Bus1-mach1").getExciter();var d=c.getData();assertEquals(.02,c.getSourceTransducerTimeConstant());assertEquals(40,d.getKa());assertEquals(.02,d.getTa());assertEquals(.5,d.getTb());assertEquals(1,d.getTc());assertEquals(10,d.getVrmax());assertEquals(-10,d.getVrmin());assertEquals(1,d.getKe());assertEquals(.6,d.getTe());assertEquals(.03,d.getKf());assertEquals(1,d.getTf());assertEquals(3,d.getE1());assertEquals(0,d.getSe_e1());assertEquals(4,d.getE2());assertEquals(0,d.getSe_e2());
            var e=engine(net);var f=e.family(model);assertEquals(1,f.size());assertEquals(5,f.layout().stateCount());assertEquals(25,f.layout().paramCount());assertEquals(14,f.layout().recordingChannels().size());assertEquals(7,e.family("GENROU").layout().outputCount());var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertEquals(0,c.reference);assertEquals(0,c.outputSignal);assertEquals(0,c.getLeadLagState());
        }
    }
    @Test void automaticRequestsRemainEnteredAndPreparedRowsReplay(@TempDir Path directory)throws Exception{
        for(String model:new String[]{"IEEEX1","EXDC2"})for(int profile=0;profile<3;profile++){
            var lines=Files.readAllLines(ROOT.resolve("SMIB_v33_genrou_"+model.toLowerCase(Locale.ROOT)+".dyr"));int changed=0;
            for(int row=0;row<lines.size();row++)if(lines.get(row).contains("'"+model+"'")){
                String[] fields=lines.get(row).trim().replace("/","").split("[,\\s]+");assertEquals(19,fields.length);fields[8]=profile==0?"10":"0";fields[10]=profile==1?"1":"0";fields[13]=".5";fields[15]=".8";fields[16]=".1";fields[17]="1.2";fields[18]=".3";lines.set(row,String.join(" ",fields)+" /");changed++;
            }assertEquals(1,changed);var dyr=directory.resolve(model+"-automatic-"+profile+".dyr");Files.write(dyr,lines);
            var net=load(model,dyr).getDStabilityNet();var c=(Ieeex1Exciter)net.getMachine("Bus1-mach1").getExciter();double enteredKe=profile==1?1:0,enteredMaximum=profile==0?10:0;assertEquals(enteredKe,c.getData().getKe());assertEquals(enteredMaximum,c.getData().getVrmax());assertEquals(.8,c.getData().getE1());assertEquals(.1,c.getData().getSe_e1());assertEquals(1.2,c.getData().getE2());assertEquals(.3,c.getData().getSe_e2());
            var e=engine(net);var f=e.family(model);assertEquals(enteredKe,f.store().p[KE][0]);assertEquals(enteredMaximum,f.store().p[VRMAX0][0]);assertEquals(.5,f.store().p[TF][0]);int effective=24;assertEquals("KE_EFFECTIVE",f.layout().paramName(effective));double received=f.store().p[effective][0];assertTrue(Double.isFinite(received));if(profile!=1)assertNotEquals(enteredKe,received);
            var initial=e.sample();e.run(H,.02,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));f.store().p[VREF][0]+=.01;e.checkpoint();double[] first=new double[100];for(int k=0;k<100;k++){e.step(H);first[k]=f.output(0,0);assertEquals(received,f.store().p[effective][0]);}e.restore();for(int k=0;k<100;k++){e.step(H);assertEquals(first[k],f.output(0,0));}assertTrue(Math.abs(first[99]-initial.get("Bus1-mach1.efd"))>1e-5);assertEquals(enteredKe,c.getData().getKe());assertEquals(enteredMaximum,c.getData().getVrmax());assertEquals(0,c.reference);assertEquals(0,c.outputSignal);
        }
    }
    @Test void ratedVoltageSensingAndPhysicalSupplyStaySeparate()throws Exception{
        for(String model:new String[]{"IEEEX1","EXDC2"}){
            var net=load(model).getDStabilityNet();var m=net.getMachine("Bus1-mach1");m.setRatedVoltage(.8*m.getRatedVoltage());var e=engine(net).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family(model);var rotor=e.family("GENROU");double separation=0;
            for(int k=0;k<200;k++){e.step(H);assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,VT));assertEquals(model.equals("EXDC2")?rotor.output(0,rotor.layout().outputIndex("VBUS")):0,f.inputValue(0,VBUS));assertEquals(0,f.inputValue(0,SPEED));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,0));separation=Math.max(separation,Math.abs(f.inputValue(0,VT)-rotor.output(0,rotor.layout().outputIndex("VBUS"))));}assertTrue(separation>.05);
        }
    }
    @Test void signedInternalFieldPublishesDirectlyAcrossTheImportedBoundary()throws Exception{
        for(String model:new String[]{"IEEEX1","EXDC2"}){
            var e=engine(load(model).getDStabilityNet());var f=e.family(model);var rotor=e.family("GENROU");double minimum=Double.POSITIVE_INFINITY;
            for(int k=0;k<300;k++){if(k==50)f.store().p[VREF][0]-=.5;e.step(H);double field=f.output(0,0);minimum=Math.min(minimum,field);assertEquals(f.state(0,FIELD),field);assertEquals(field,rotor.inputValue(0,rotor.layout().inputIndex("EFD")));assertEquals(field,e.sample().get("Bus1-mach1.efd"));assertEquals(0,f.inputValue(0,SPEED));}assertTrue(minimum< -1,"signed field must not acquire a zero floor");
        }
    }
    @Test void minimumPolicyAndSourceMutationFreezeAtPreparation()throws Exception{
        for(String model:new String[]{"IEEEX1","EXDC2"}){
            var net=load(model).getDStabilityNet();var c=(Ieeex1Exciter)net.getMachine("Bus1-mach1").getExciter();c.setTransducerTimeConstant(.0006);c.configureIntegrationStep(.1,2);var e=engine(net);var f=e.family(model+"_MIN_4000000000000000");assertEquals(model.equals("IEEEX1")?0:.001,f.store().p[TR][0]);assertEquals(.0006,c.getSourceTransducerTimeConstant());
            c.configureIntegrationStep(1,99);c.getData().setKa(99);c.getData().setTf(99);c.setVuel(99);c.setVoel(99);var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertEquals(40,f.store().p[KA][0]);assertEquals(1,f.store().p[TF][0]);
        }
    }
    @Test void unsupportedAlgebraicFieldOrFeedbackTimesRejectExplicitly()throws Exception{
        for(String model:new String[]{"IEEEX1","EXDC2"})for(boolean field:new boolean[]{false,true}){
            var net=load(model).getDStabilityNet();var c=(Ieeex1Exciter)net.getMachine("Bus1-mach1").getExciter();if(field)c.getData().setTe(0);else c.getData().setTf(0);assertThrows(IllegalArgumentException.class,()->engine(net));
        }
    }
    @Test void originalFaultsMeetBothRetainedSolverEnvelopes()throws Exception{
        var checks=new ArrayList<org.junit.jupiter.api.function.Executable>();for(String model:new String[]{"IEEEX1","EXDC2"})for(boolean base:new boolean[]{false,true})checks.add(()->fault(model,base));assertAll("original imported fault envelopes",checks);
    }
    private static void fault(String model,boolean base)throws Exception{
        var context=load(model);var net=context.getDStabilityNet();var e=engine(net).busFault("Bus1",new Complex(0,.2),.05,.05);var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());algo.setSolver(base?new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(algo):new com.interpss.dstab.algo.defaultImpl.DStabSolverImpl(algo));net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());double[] maximum=new double[4];double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
        for(int k=0;k<=500;k++){var sample=e.sample();var m=net.getMachine("Bus1-mach1");double[] expected={m.getAngle(),m.getSpeed(),m.getDStabBus().getVoltageMag(),m.getExciter().getOutput(m)},actual={sample.get("Bus1-mach1.angle"),sample.get("Bus1-mach1.speed"),sample.get("Bus1.vmag"),sample.get("Bus1-mach1.efd")};for(int j=0;j<4;j++){assertTrue(Double.isFinite(actual[j]));maximum[j]=Math.max(maximum[j],Math.abs(expected[j]-actual[j]));}movement=Math.max(movement,Math.abs(actual[3]-initial));if(k<500){e.step(H);assertTrue(algo.solveDEqnStep(true));}}
        System.out.println("DC_FEEDBACK_IMPORTED_FAULT model="+model+" base="+base+" maxima="+Arrays.toString(maximum));assertTrue(movement>1e-5);assertAll(()->assertTrue(maximum[0]<=.01),()->assertTrue(maximum[1]<=1e-4),()->assertTrue(maximum[2]<=1e-3),()->assertTrue(maximum[3]<=.03));
    }
}
