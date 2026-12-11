package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1Exciter;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1ExciterData;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1Exciter.LocalInputSampling;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.engine.*;

/** Original ST1 imports and explicit structural/local-policy variants on the
 * physical engine. Map: docs/java-first-st1-engine-integration.md. Equations
 * and block maps remain in the paired private Core checkout. */
class JavaFirstSt1EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.0005;
    private static final String[] TYPES={"ESST1A","EXST1"};
    private static String group(String type,int variant){return variant<3?type:"ESST1A_LOCAL_5_"+(variant==4?"HELD_AT_INTERVAL_START":"INTERPOLATED_ENDPOINTS");}
    private static ModelFamily<?> family(FamilyDStab e,String type,int variant){return e.family(group(type,variant));}
    private com.interpss.simu.SimuContext load(String type,int variant)throws Exception{
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(type.equals("EXST1")?"SMIB_v33_genrou_exst1.dyr":"SMIB_v33_genrou_esst1a.dyr"));assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var c=assertInstanceOf(IEEE1981ST1Exciter.class,context.getDStabilityNet().getMachine("Bus1-mach1").getExciter());assertEquals("ESST1A",c.getName());var d=c.getData();
        assertEquals(type.equals("EXST1")?IEEE1981ST1ExciterData.FieldVoltageLimitConvention.EXST1:IEEE1981ST1ExciterData.FieldVoltageLimitConvention.ESST1A,d.getFieldVoltageLimitConvention());
        if(type.equals("ESST1A"))assertArrayEquals(new double[]{1,1,.02,.8,-.8,.2,.8,.1,.4,80,.04,99,-99,7.3,-7.3,0,.1,1,0,1},new double[]{d.getUel(),d.getVos(),d.getTr(),d.getVimax(),d.getVimin(),d.getTc(),d.getTb(),d.getTc1(),d.getTb1(),d.getKa(),d.getTa(),d.getVamax(),d.getVamin(),d.getVrmax(),d.getVrmin(),d.getKc(),d.getKf(),d.getTf(),d.getKlr(),d.getIlr()});
        else assertArrayEquals(new double[]{.02,.8,-.8,.2,.8,80,.04,7.3,-7.3,0,.1,1},new double[]{d.getTr(),d.getVimax(),d.getVimin(),d.getTc(),d.getTb(),d.getKa(),d.getTa(),d.getVrmax(),d.getVrmin(),d.getKc(),d.getKf(),d.getTf()});
        // Variant zero preserves every original field. Typed variants exercise
        // already declared structural and local-policy capabilities separately.
        if(variant>0){d.setTr(.02);d.setTc(.125);d.setTb(.5);d.setTc1(.0625);d.setTb1(.25);d.setKa(2);d.setTa(.25);d.setKf(.125);d.setTf(.5);}
        if(variant==2){d.setTr(0);d.setTc(0);d.setTb(0);d.setTc1(0);d.setTb1(0);d.setTa(0);d.setTf(0);d.setKf(0);}
        if(variant>=3){assertEquals("ESST1A",type);d.setTr(.0001);c.setModifiedEulerLocalIntegrationSteps(5);if(variant==4)c.setModifiedEulerLocalInputSampling(LocalInputSampling.HELD_AT_INTERVAL_START);}
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }
    @Test void originalRecordsReceiveAndRemainFlatWithoutNativeInitialization()throws Exception{
        for(String type:TYPES){var net=load(type,0).getDStabilityNet();var c=(IEEE1981ST1Exciter)net.getMachine("Bus1-mach1").getExciter();var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback());assertEquals(1,family(e,type,0).size());assertEquals(24,family(e,type,0).layout().recordingChannels().size());assertEquals(7,e.family("GENROU").layout().outputCount());var initial=e.sample();e.run(H,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,key)));assertFalse(c.hasInitializedBlocks());assertTrue(c.getNamedStateBlocks().isEmpty());}
    }
    @Test void originalRecordsMeetFaultBoundsAgainstBothRetainedSolvers()throws Exception{for(String type:TYPES)faults(type,0);}
    @Test void typedBypassAndLocalSamplingVariantsMeetTheSameFaultBounds()throws Exception{for(String type:TYPES)for(int variant=1;variant<=(type.equals("ESST1A")?4:2);variant++)faults(type,variant);}
    private void faults(String type,int variant)throws Exception{
        for(boolean base:new boolean[]{false,true}){
            var context=load(type,variant);var net=context.getDStabilityNet();var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback()).busFault("Bus1",new Complex(0,.2),.05,.05);
            var algo=context.getDynSimuAlgorithm();algo.setSimuStepSec(H);algo.setTotalSimuTimeSec(.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
            net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());
            var c=(IEEE1981ST1Exciter)net.getMachine("Bus1-mach1").getExciter();assertEquals(variant>=3?5:1,c.getModifiedEulerLocalIntegrationSteps());assertEquals(c.getModifiedEulerLocalIntegrationSteps(),family(e,type,variant).substeps(0));
            double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<=1000;k++){var sample=e.sample();var m=net.getMachine("Bus1-mach1");String at="type="+type+" variant="+variant+" base="+base+" step="+k;
                assertEquals(m.getAngle(),sample.get("Bus1-mach1.angle"),.01,at+" angle");assertEquals(m.getSpeed(),sample.get("Bus1-mach1.speed"),1e-4,at+" speed");assertEquals(m.getDStabBus().getVoltageMag(),sample.get("Bus1.vmag"),1e-3,at+" voltage");assertEquals(c.getOutput(m),sample.get("Bus1-mach1.efd"),.03,at+" physical field");movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));if(k<1000){e.step(H);assertTrue(algo.solveDEqnStep(true));}
            }assertTrue(movement>1e-5,"fault must move physical field");
        }
    }
    @Test void importedProvidersSeparateSensingTerminalVoltageAndExciterCurrent()throws Exception{
        for(String type:TYPES)for(int variant:new int[]{0,1,2}){
            var net=load(type,variant).getDStabilityNet();var m=net.getMachine("Bus1-mach1");assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine.class,m);m.setRatedVoltage(.8*m.getRatedVoltage());var e=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(40,1e-11).withStepRollback()).busFault("Bus1",new Complex(0,.2),.05,.05);var f=family(e,type,variant);var rotor=e.family("GENROU");double separation=0;
            for(int k=0;k<200;k++){e.step(H);for(String input:new String[]{"EC","EC_RATE"})assertEquals(rotor.output(0,rotor.layout().outputIndex("VT")),f.inputValue(0,f.layout().inputIndex(input)));assertEquals(rotor.output(0,rotor.layout().outputIndex("VBUS")),f.inputValue(0,f.layout().inputIndex("VT")));assertEquals(rotor.output(0,rotor.layout().outputIndex("LADIFD")),f.inputValue(0,f.layout().inputIndex("IFD")));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,f.layout().outputIndex("EFD")));separation=Math.max(separation,Math.abs(f.inputValue(0,f.layout().inputIndex("EC"))-f.inputValue(0,f.layout().inputIndex("VT"))));}assertTrue(separation>.05,"sensed and physical voltage must differ");
        }
    }
}
