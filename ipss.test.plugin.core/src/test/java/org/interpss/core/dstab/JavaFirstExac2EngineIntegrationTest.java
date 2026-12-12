package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.exac2.Exac2EngineEquations.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.exac2.Exac2Exciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Original-record decoding and declared physical-engine profiles.
 * Core owns equations/reference gates; this layer proves adapter delivery.
 * Map: docs/java-first-exac2-engine-integration.md. */
class JavaFirstExac2EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(Path record)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
            "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",record.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertInstanceOf(Exac2Exciter.class,c.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private com.interpss.simu.SimuContext load()throws Exception{return load(Path.of(ROOT+"SMIB_v33_genrou_exac2.dyr"));}
    private static Exac2Exciter source(com.interpss.simu.SimuContext c){return (Exac2Exciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    /** Caller-selected typed profile, declared and referenced in Core before
     * this import check; the supplied record is never rewritten. */
    private static void prepare(com.interpss.simu.SimuContext c,int profile){
        var d=source(c).getData();d.setTr(.02);d.setTb(.2);d.setTc(.05);d.setKa(10);d.setTa(.1);d.setVamax(10);d.setVamin(-10);d.setKb(2);d.setVrmax(10);d.setVrmin(-10);d.setTe(.4);d.setKl(4);d.setKh(.5);d.setKf(.1);d.setTf(.2);d.setKc(.1);d.setKd(.2);d.setKe(1);d.setVlr(10);d.setE1(1);d.setSe1(0);d.setE2(2);d.setSe2(0);
        if(profile==1){d.setSe1(.05);d.setSe2(.2);}
        if(profile==2)d.setTr(0);
        if(profile==3){d.setTb(0);d.setTc(0);}
        if(profile==4)d.setTa(0);
        if(profile==5){d.setTr(0);d.setTb(0);d.setTc(0);d.setTa(0);}
        if(profile==6)d.setKf(0);
        if(profile==7){d.setE1(2);d.setSe1(.25);d.setE2(8);d.setSe2(.390625);}
        if(profile==8){d.setTr(.003);d.setTb(.006);d.setTc(.001);d.setTa(.006);d.setKf(.001);d.setTf(.006);}
        if(profile==9){d.setTr(.1);d.setTb(.4);d.setTc(.1);d.setKa(20);d.setTa(.1);d.setKb(1);d.setKl(.5);d.setKh(.5);d.setKf(.1);d.setTf(.7);d.setKc(0);d.setKd(0);d.setE1(0);d.setE2(0);}
        if(profile==10)d.setVlr(3);
        if(profile==11)d.setKc(.65);
        if(profile==12)d.setKc(2);

    }
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void originalRecordCopiesEveryEnteredFieldAndReceivesFlatWithoutControllerInitialization()throws Exception {
        var c=load();var source=source(c);assertEquals("EXAC2",source.getName());var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("EXAC2_NATIVE");
        assertEquals(1,f.size());assertEquals(5,f.layout().stateCount());assertEquals(6,f.layout().recordingChannels().size());
        double[] entered={.1,.4,.1,20,.1,10,-10,1,10,-10,.4,.5,.5,.1,.7,0,0,1,10,0,0,0,0};
        for(int k=0;k<entered.length;k++)assertEquals(entered[k],f.store().p[k][0],"original field "+k);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,source.ka);assertEquals(0,source.getRefPoint());assertNull(source.transducer);assertNull(source.fieldIntegrator);
    }
    @Test void declaredProfilesHaveFaultBackendAgreementAndExactPublicReplay()throws Exception {
        for(int profile=0;profile<13;profile++){
            if(profile==7)continue;
            var ca=load();var cb=load();prepare(ca,profile);prepare(cb,profile);var a=engine(ca,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var b=engine(cb,NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++){a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));}
            assertTrue(movement>1e-5);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedBindingsUseExciterBaseCurrentOnceOnUnequalBases()throws Exception {
        var c=load();prepare(c,0);var original=c.getDStabilityNet().getMachine("Bus1-mach1");original.getParentGen().setMvaBase(200);original.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());original.setRatedVoltage(.8*original.getRatedVoltage());
        var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("EXAC2_NATIVE");var machine=e.family("GENROU");boolean distinct=false;
        for(int k=0;k<100;k++){e.step(H);assertEquals(machine.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));assertEquals(machine.output(0,GenrouEquations.Y_LADIFD),f.inputValue(0,IFD));assertTrue(Math.abs(f.inputValue(0,IFD)-f.inputValue(0,IFD)/(machine.store().p[GenrouEquations.XD][0]-machine.store().p[GenrouEquations.XL][0]))>.01);assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));distinct|=Math.abs(f.inputValue(0,EC)-machine.output(0,GenrouEquations.Y_VBUS))>.01;}
        assertTrue(distinct);assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("I_RE"));assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("SPEED"));
    }
    @Test void sourceDataPolicyAndReferenceFreezeWhileRecordingRemainsReadOnly()throws Exception {
        var c=load();var cb=load();prepare(c,3);prepare(cb,3);var source=source(c);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(cb,NetworkSolver.Backend.SPARSE);
        source.getData().setKa(999);source.getData().setTr(999);source.setRefPoint(99);source.configureIntegrationStep(1,99);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(6,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());assertEquals(0,e.family("EXAC2_NATIVE").inputValue(0,VS));
    }
    @Test void discontinuousCutoffAndInvalidLiteralReceivingRejectExplicitly()throws Exception {
        var cutoff=load();prepare(cutoff,7);var failure=assertThrows(IllegalArgumentException.class,()->engine(cutoff,NetworkSolver.Backend.SPARSE));assertTrue(failure.getMessage().contains("discontinuous saturation"));
        for(String field:new String[]{"Te","Tf","Kb","Kl"}){var c=load();prepare(c,0);var d=source(c).getData();d.getClass().getMethod("set"+field,double.class).invoke(d,0.0);assertThrows(IllegalArgumentException.class,()->engine(c,NetworkSolver.Backend.SPARSE),field);}
        var narrow=load();prepare(narrow,0);source(narrow).getData().setVamax(.1);assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
        var gate=load();prepare(gate,0);source(gate).getData().setVlr(0);assertThrows(IllegalStateException.class,()->engine(gate,NetworkSolver.Backend.SPARSE));
    }
}
