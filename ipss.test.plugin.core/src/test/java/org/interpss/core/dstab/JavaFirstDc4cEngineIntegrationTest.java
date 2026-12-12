package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.dc4c.Dc4cEngineEquations.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.dc4c.Dc4cExciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Original-record decoding and declared physical-engine profiles.
 * Core owns equations/reference gates; this layer proves adapter delivery.
 * Map: docs/java-first-dc4c-engine-integration.md. */
class JavaFirstDc4cEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(Path record)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
            "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",record.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertInstanceOf(Dc4cExciter.class,c.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private com.interpss.simu.SimuContext load()throws Exception{return load(Path.of(ROOT+"SMIB_v33_genrou_dc4c.dyr"));}
    private static Dc4cExciter source(com.interpss.simu.SimuContext c){return (Dc4cExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    /** Caller-selected typed profile, declared and referenced in Core before
     * this import check; the supplied record is never rewritten. */
    private static void prepare(com.interpss.simu.SimuContext c,int profile){
        var source=source(c);var d=source.getData();d.setOel(1);d.setUel(1);d.setScl(1);d.setSw1(2);
        String[] fields={"tr","kpr","kir","kdr","tdr","vrmax","vrmin","ka","ta","ke","te","kf","tf","vemin","e1","se1","e2","se2","kp","ki","xl","thetap","kc1","vbmax"};
        double[] values={.02,3,4,.05,.1,10,-10,2,.1,1,.4,.1,.2,.2,1,0,2,0,2,.3,.1,10,0,3.5};for(int k=0;k<fields.length;k++)d.setValue(fields[k],values[k]);
        if(profile==1||profile==2||profile==3||profile==5||profile==7){d.setSw1(1);d.setKp(1.2);d.setSe1(.05);d.setSe2(.2);d.setKc1(.2);}
        if(profile==2)d.setTr(0);
        if(profile==3){d.setTr(0);d.setTdr(0);d.setKdr(0);d.setTa(0);}
        if(profile==4){d.setOel(2);d.setUel(2);source.setVuel(0);source.setVoel(5);}
        if(profile==5){d.setTr(.003);d.setTdr(.006);d.setKdr(.001);d.setTa(.006);d.setKf(.001);d.setTf(.006);source.setVuel(.02);source.setVoel(-.01);}
        if(profile==6){d.setKdr(0);d.setTdr(0);d.setKf(0);}
        if(profile==7)d.setKe(0);
        if(profile==8)d.setVbmax(.6);
    }
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void originalRecordDecodesEveryFieldAndRejectsUnqualifiedDegeneratePreparation()throws Exception {
        var c=load();var source=source(c);var d=source.getData();
        double[] entered={d.getOel(),d.getUel(),d.getScl(),d.getSw1(),d.getTr(),d.getKpr(),d.getKir(),d.getKdr(),d.getTdr(),d.getVrmax(),d.getVrmin(),d.getKa(),d.getTa(),d.getKe(),d.getTe(),d.getKf(),d.getTf(),d.getVemin(),d.getE1(),d.getSe1(),d.getE2(),d.getSe2(),d.getKp(),d.getKi(),d.getXl(),d.getThetaP(),d.getKc1(),d.getVbmax()};
        assertArrayEquals(new double[]{0,0,0,1,.1,3,4,.5,.1,10,-10,2,.2,1,.4,.2,.3,0,0,0,0,0,.9,.1,.05,10,0,10},entered);
        var failure=assertThrows(IllegalArgumentException.class,()->engine(c,NetworkSolver.Backend.SPARSE));assertTrue(failure.getMessage().contains("DC4C degenerate source parameters"));
        assertEquals(0,source.ka);assertEquals(0,source.reference);assertEquals(0,source.outputSignal);
    }
    @Test void declaredProfilesHaveFaultBackendAgreementAndExactPublicReplay()throws Exception {
        for(int profile=0;profile<9;profile++){
            var ca=load();var cb=load();prepare(ca,profile);prepare(cb,profile);var a=engine(ca,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var b=engine(cb,NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++){a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));}
            assertTrue(movement>1e-5);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedBindingsKeepUnequalSensingAndSupplyBasesWithoutCurrentOrSpeed()throws Exception {
        var c=load();prepare(c,0);var original=c.getDStabilityNet().getMachine("Bus1-mach1");original.setRatedVoltage(.8*original.getRatedVoltage());
        var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("DC4C_NATIVE");var machine=e.family("GENROU");boolean distinct=false;
        for(int k=0;k<100;k++){e.step(H);assertEquals(machine.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));assertEquals(machine.output(0,com.interpss.dstab.mach.family.GenrouEngineEquations.Y_VTR),f.inputValue(0,V_RE));assertEquals(machine.output(0,com.interpss.dstab.mach.family.GenrouEngineEquations.Y_VTI),f.inputValue(0,V_IM));assertEquals(machine.output(0,com.interpss.dstab.mach.family.GenrouEngineEquations.Y_ITR),f.inputValue(0,I_RE));assertEquals(machine.output(0,com.interpss.dstab.mach.family.GenrouEngineEquations.Y_ITI),f.inputValue(0,I_IM));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));distinct|=Math.abs(f.inputValue(0,EC)-Math.hypot(f.inputValue(0,V_RE),f.inputValue(0,V_IM)))>.01;}
        assertTrue(distinct);assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("IFD"));assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("SPEED"));
    }
    @Test void sourceDataPolicyAndCommandsFreezeWhileRecordingRemainsReadOnly()throws Exception {
        var c=load();var cb=load();prepare(c,4);prepare(cb,4);var source=source(c);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(cb,NetworkSolver.Backend.SPARSE);
        source.getData().setKa(999);source.getData().setTr(999);source.setVuel(99);source.setVoel(99);source.configureIntegrationStep(1,99);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(7,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());assertEquals(1,e.family("DC4C_NATIVE").inputValue(0,HAS_OEL));assertEquals(5,e.family("DC4C_NATIVE").inputValue(0,VOEL));
    }
    @Test void unqualifiedDegenerateAndRetainedExtensionDomainsRejectExplicitly()throws Exception {
        for(String field:new String[]{"vrmax","e1","e2","tf","te"}){var c=load();prepare(c,0);source(c).getData().setValue(field,0);assertThrows(IllegalArgumentException.class,()->engine(c,NetworkSolver.Backend.SPARSE),field);}
        var speed=load();prepare(speed,0);source(speed).getData().setSpdmlt(1);assertThrows(IllegalArgumentException.class,()->engine(speed,NetworkSolver.Backend.SPARSE));
        var scl=load();prepare(scl,0);source(scl).setVsclSum(0);assertThrows(IllegalArgumentException.class,()->engine(scl,NetworkSolver.Backend.SPARSE));
    }
}
