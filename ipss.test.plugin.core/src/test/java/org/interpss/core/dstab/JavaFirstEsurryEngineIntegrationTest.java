package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.esurry.EsurryEngineEquations.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.esurry.EsurryExciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Original-record decoding and declared physical-engine profiles.
 * Core owns equations/reference gates; this layer proves adapter delivery.
 * Map: docs/java-first-esurry-engine-integration.md. */
class JavaFirstEsurryEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(Path record)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
            "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",record.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertInstanceOf(EsurryExciter.class,c.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private com.interpss.simu.SimuContext load()throws Exception{return load(Path.of(ROOT+"SMIB_v33_genrou_esurry.dyr"));}
    private static EsurryExciter source(com.interpss.simu.SimuContext c){return (EsurryExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    /** Caller-selected typed profile, declared and referenced in Core before
     * this import check; the supplied record is never rewritten. */
    private static void prepare(com.interpss.simu.SimuContext c,int profile){
        var d=source(c).getData();d.setTr(.02);d.setTa(.1);d.setTb(.2);d.setTc(.05);d.setTd(.3);d.setK10(10);d.setT1(.1);d.setK16(.5);d.setKf(.1);d.setTf(.2);d.setVrmax(10);d.setVrmin(-10);d.setTe(.4);d.setE1(1);d.setSe1(0);d.setE2(2);d.setSe2(0);d.setKc(.1);d.setKd(.2);d.setKe(1);
        if(profile==1){d.setSe1(.05);d.setSe2(.2);}
        if(profile==2)d.setTr(0);
        if(profile==3){d.setTa(0);d.setTb(0);}
        if(profile==4){d.setTc(0);d.setTd(0);}
        if(profile==5)d.setT1(0);
        if(profile==6)d.setKf(0);
        if(profile==7){d.setE1(2);d.setSe1(.25);d.setE2(8);d.setSe2(.390625);}
        if(profile==8){d.setTr(0);d.setTa(0);d.setTb(0);d.setTc(0);d.setTd(0);d.setT1(0);}
        if(profile==9){d.setTr(.016668);d.setTa(.8);d.setTb(.1);d.setTc(.6);d.setTd(19);d.setK10(400);d.setT1(1);d.setK16(1);d.setKf(20);d.setTf(1.6);d.setVrmax(14);d.setVrmin(-12.6);d.setTe(2);d.setE1(3.01);d.setSe1(.01);d.setE2(5.01);d.setSe2(.2);d.setKc(.001);d.setKd(0);d.setKe(.8);}
        if(profile==10)d.setK16(0);
        if(profile==11)d.setKc(0);
        if(profile==12)d.setKc(.65);
        if(profile==13)d.setKc(2);

    }
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void originalRecordCopiesEveryEnteredFieldAndReceivesFlatWithoutControllerInitialization()throws Exception {
        var c=load();var source=source(c);assertEquals("ESURRY",source.getName());var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("ESURRY_NATIVE");
        assertEquals(1,f.size());assertEquals(6,f.layout().stateCount());assertEquals(7,f.layout().recordingChannels().size());
        double[] entered={.016668,.8,.1,.6,19,400,1,1,20,1.6,14,-12.6,2,3.01,.01,5.01,.2,.001,0,.8};
        for(int k=0;k<entered.length;k++)assertEquals(entered[k],f.store().p[k][0],"original field "+k);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,source.k10);assertEquals(0,source.getRefPoint());assertNull(source.transducer);assertNull(source.fieldIntegrator);
    }
    @Test void declaredProfilesHaveFaultBackendAgreementAndExactPublicReplay()throws Exception {
        for(int profile=0;profile<14;profile++){
            if(profile==7)continue;
            var ca=load();var cb=load();prepare(ca,profile);prepare(cb,profile);var a=engine(ca,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var b=engine(cb,NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++){a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));}
            assertTrue(movement>1e-5);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedBindingsUseExciterBaseCurrentOnceOnUnequalBases()throws Exception {
        var c=load();prepare(c,0);var original=c.getDStabilityNet().getMachine("Bus1-mach1");original.getParentGen().setMvaBase(200);original.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());original.setRatedVoltage(.8*original.getRatedVoltage());
        var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("ESURRY_NATIVE");var machine=e.family("GENROU");boolean distinct=false;
        for(int k=0;k<100;k++){e.step(H);assertEquals(machine.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));assertEquals(machine.output(0,GenrouEquations.Y_LADIFD),f.inputValue(0,IFD));assertTrue(Math.abs(f.inputValue(0,IFD)-f.inputValue(0,IFD)/(machine.store().p[GenrouEquations.XD][0]-machine.store().p[GenrouEquations.XL][0]))>.01);assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));distinct|=Math.abs(f.inputValue(0,EC)-machine.output(0,GenrouEquations.Y_VBUS))>.01;}
        assertTrue(distinct);assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("I_RE"));assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("SPEED"));
    }
    @Test void sourceDataAndReferenceFreezeWhileRecordingRemainsReadOnly()throws Exception {
        var c=load();var cb=load();prepare(c,3);prepare(cb,3);var source=source(c);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(cb,NetworkSolver.Backend.SPARSE);
        source.getData().setK10(999);source.getData().setTr(999);source.setRefPoint(99);source.iref=999;
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(7,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());assertEquals(0,e.family("ESURRY_NATIVE").inputValue(0,VS));
    }
    @Test void discontinuousCutoffAndInvalidLiteralReceivingRejectExplicitly()throws Exception {
        var cutoff=load();prepare(cutoff,7);var failure=assertThrows(IllegalArgumentException.class,()->engine(cutoff,NetworkSolver.Backend.SPARSE));assertTrue(failure.getMessage().contains("discontinuous saturation"));
        for(String field:new String[]{"Te","Tf","K10"}){var c=load();prepare(c,0);var d=source(c).getData();d.getClass().getMethod("set"+field,double.class).invoke(d,0.0);assertThrows(IllegalArgumentException.class,()->engine(c,NetworkSolver.Backend.SPARSE),field);}
        var narrow=load();prepare(narrow,0);source(narrow).getData().setVrmax(.1);assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
        var extension=load();prepare(extension,0);source(extension).veMin=.1;assertThrows(IllegalArgumentException.class,()->engine(extension,NetworkSolver.Backend.SPARSE));
    }
    @Test void approvedAliasUsesTheSameColdTypedFamily(@org.junit.jupiter.api.io.TempDir Path dir)throws Exception {
        var lines=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_esurry.dyr"));assertEquals(1,lines.split("'ESURRY'",-1).length-1);var record=dir.resolve("alias.dyr");Files.writeString(record,lines.replace("'ESURRY'","'EXAC1M'"));
        var canonical=engine(load(),NetworkSolver.Backend.SPARSE);var c=load(record);var alias=engine(c,NetworkSolver.Backend.SPARSE);var a=canonical.family("ESURRY_NATIVE");var b=alias.family("ESURRY_NATIVE");
        for(int k=0;k<20;k++)assertEquals(a.store().p[k][0],b.store().p[k][0]);assertEquals(canonical.sample(),alias.sample());for(int k=0;k<40;k++){canonical.step(H);alias.step(H);assertEquals(canonical.sample(),alias.sample());}
        assertEquals(0,source(c).k10);assertEquals(0,source(c).getRefPoint());assertNull(source(c).transducer);assertNull(source(c).fieldIntegrator);
    }
}
