package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.exeli.ExeliEngineEquations.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.exeli.ExeliExciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Original-record decoding and declared physical-engine profiles.
 * Core owns equations/reference gates; this layer proves adapter delivery.
 * Map: docs/java-first-exeli-engine-integration.md. */
class JavaFirstExeliEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(Path record)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
            "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",record.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertInstanceOf(ExeliExciter.class,c.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private com.interpss.simu.SimuContext load()throws Exception{return load(Path.of(ROOT+"SMIB_v33_genrou_exeli.dyr"));}
    private static ExeliExciter source(com.interpss.simu.SimuContext c){return (ExeliExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    /** Caller-selected typed profile, declared and referenced in Core before
     * this import check; the supplied record is never rewritten. */
    private static void prepare(com.interpss.simu.SimuContext c,int profile){
        var d=source(c).getData();d.setTfv(.05);d.setTfi(.04);d.setTnu(.2);d.setVpu(2);d.setVpi(3);d.setVpnf(.4);d.setDpnf(.02);d.setEfdmin(-4);d.setEfdmax(5);d.setXe(.1);d.setTw(.3);d.setKs1(1.2);d.setKs2(.5);d.setTs1(.2);d.setTs2(.15);d.setSmax(.25);
        if(profile==1){d.setKs1(0);d.setKs2(0);}
        if(profile==2)d.setTfv(0);
        if(profile==3)d.setTfi(0);
        if(profile==4)d.setTs1(0);
        if(profile==5)d.setTw(0);
        if(profile==6)d.setTs2(0);
        if(profile==7)d.setVpnf(0);
        if(profile==8)d.setDpnf(1);
        if(profile>=9&&profile<=11){double time=profile==9?.0003:profile==10?.01:Math.nextUp(.01);d.setTfv(time);d.setTfi(time);d.setTw(time);d.setTs1(time);d.setTs2(time);}
        if(profile==12){d.setVpu(-2);d.setVpi(-3);}

    }
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return engine(c,backend,H);}
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend,double h){return new FamilyDStab(c.getDStabilityNet(),backend,h,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void originalRecordCopiesEveryEnteredFieldAndReceivesFlatWithoutControllerInitialization()throws Exception {
        var c=load();var source=source(c);assertEquals("EXELI",source.getName());var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("EXELI_NATIVE");
        assertEquals(1,f.size());assertEquals(8,f.layout().stateCount());assertEquals(9,f.layout().recordingChannels().size());
        double[] entered={.05,.04,.2,2,3,.4,.02,-4,5,.1,.3,1.2,.5,.2,.15,.25};
        for(int k=0;k<entered.length;k++)assertEquals(entered[k],f.store().p[k][0],"original field "+k);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,source.vpu);assertEquals(0,source.getRefPoint());assertTrue(Arrays.stream(source.getStateSnapshot()).allMatch(x->x==0));
    }
    @Test void declaredProfilesHaveFaultBackendAgreementAndExactPublicReplay()throws Exception {
        for(int profile=0;profile<13;profile++){
            var ca=load();var cb=load();prepare(ca,profile);prepare(cb,profile);double h=profile==11?.000625:H;var a=engine(ca,NetworkSolver.Backend.SPARSE,h).busFault("Bus1",new Complex(0,.2),.05,.05);var b=engine(cb,NetworkSolver.Backend.DENSE,h).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<(int)Math.round(.5/h);k++){a.step(h);b.step(h);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));}
            assertTrue(movement>1e-5);a.restore();for(var expected:trace){a.step(h);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedBindingsUseTerminalPowerAndExciterCurrentOnUnequalBasesWithStatorLoss()throws Exception {
        var c=load();prepare(c,0);var original=c.getDStabilityNet().getMachine("Bus1-mach1");original.getParentGen().setMvaBase(200);original.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());original.setRatedVoltage(.8*original.getRatedVoltage());original.setRa(.02);
        var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("EXELI_NATIVE");var machine=e.family("GENROU");boolean distinct=false,lossDistinct=false;
        for(int k=0;k<100;k++){e.step(H);assertEquals(machine.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));assertEquals(machine.output(0,GenrouEquations.Y_LADIFD),f.inputValue(0,IFD));assertEquals(machine.output(0,GenrouEquations.Y_TERMINAL_P),f.inputValue(0,PE));lossDistinct|=Math.abs(f.inputValue(0,PE)-machine.output(0,GenrouEquations.Y_PE))>1e-5;assertTrue(Math.abs(f.inputValue(0,IFD)-f.inputValue(0,IFD)/(machine.store().p[GenrouEquations.XD][0]-machine.store().p[GenrouEquations.XL][0]))>.01);assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));distinct|=Math.abs(f.inputValue(0,EC)-machine.output(0,GenrouEquations.Y_VBUS))>.01;}
        assertTrue(distinct);assertTrue(lossDistinct);assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("I_RE"));assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("SPEED"));
    }
    @Test void sourceDataAndReferenceFreezeWhileRecordingRemainsReadOnly()throws Exception {
        var c=load();var cb=load();prepare(c,3);prepare(cb,3);var source=source(c);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(cb,NetworkSolver.Backend.SPARSE);
        source.getData().setVpu(999);source.getData().setTfv(999);source.setRefPoint(99);source.outputSignal=999;source.configureIntegrationStep(1,99);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(9,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());assertThrows(IllegalArgumentException.class,()->e.family("EXELI_NATIVE").layout().inputIndex("VS"));
    }
    @Test void invalidParametersLiteralRailsAndUnqualifiedPoliciesRejectExplicitly()throws Exception {
        for(String field:new String[]{"Tnu","Vpi","Smax"}){var c=load();prepare(c,0);var d=source(c).getData();d.getClass().getMethod("set"+field,double.class).invoke(d,0.0);assertThrows(IllegalArgumentException.class,()->engine(c,NetworkSolver.Backend.SPARSE),field);}
        var narrow=load();prepare(narrow,0);source(narrow).getData().setEfdmax(.1);assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
        var extension=load();prepare(extension,0);source(extension).configureIntegrationStep(H,2);assertThrows(IllegalArgumentException.class,()->engine(extension,NetworkSolver.Backend.SPARSE));
    }
}
