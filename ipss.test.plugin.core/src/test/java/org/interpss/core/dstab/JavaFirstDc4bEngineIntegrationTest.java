package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.dc4b.Dc4bEngineEquations.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.dc4b.Dc4bExciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Original-record decoding and declared ordinary physical-engine profiles.
 * Core owns equations/reference gates; this layer proves adapter delivery.
 * Map: docs/java-first-dc4b-engine-integration.md. */
class JavaFirstDc4bEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private com.interpss.simu.SimuContext load(Path record)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
            "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",record.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertInstanceOf(Dc4bExciter.class,c.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private com.interpss.simu.SimuContext load()throws Exception{return load(Path.of(ROOT+"SMIB_v33_genrou_dc4b.dyr"));}
    private static Dc4bExciter source(com.interpss.simu.SimuContext c){return (Dc4bExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    /** Caller-selected typed profile, declared and referenced in Core before
     * this import check; the supplied record is never rewritten. */
    private static void prepare(com.interpss.simu.SimuContext c,int profile){
        var source=source(c);var d=source.getData();d.setOel(1);d.setUel(1);
        String[] fields={"tr","kp","ki","kd","td","vrmax","vrmin","ka","ta","ke","te","kf","tf","vemin","e1","se1","e2","se2"};
        double[] values={.02,3,4,.05,.1,10,-10,2,.1,1,.4,.1,.2,.2,1,0,2,0};for(int k=0;k<fields.length;k++)d.setValue(fields[k],values[k]);
        if(profile==1){d.setSe1(.05);d.setSe2(.2);}
        if(profile==2){d.setTr(0);d.setTd(0);d.setKd(0);d.setTa(0);}
        if(profile==3){d.setOel(2);d.setUel(2);source.setVuel(0);source.setVoel(5);}
    }
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void originalRecordCopiesEveryEnteredFieldAndReceivesFlatWithoutControllerInitialization()throws Exception {
        var c=load();var source=source(c);assertEquals("DC4B",source.getModelName());var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("DC4B_NATIVE");
        assertEquals(1,f.size());assertEquals(6,f.layout().stateCount());assertEquals(7,f.layout().recordingChannels().size());
        double[] entered={0,0,.017,60,6,16,.017,4,-3.6,1,.017,.3,.95,.1,1,0,3.61,.22,4.82,.95};
        for(int k=0;k<entered.length;k++)assertEquals(entered[k],f.store().p[k][0],"original field "+k);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,source.ka);assertEquals(0,source.reference);assertEquals(0,source.outputSignal);
    }
    @Test void declaredOrdinaryProfilesHaveFaultBackendAgreementAndExactPublicReplay()throws Exception {
        for(int profile=0;profile<4;profile++){
            var ca=load();var cb=load();prepare(ca,profile);prepare(cb,profile);var a=engine(ca,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var b=engine(cb,NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++){a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));}
            assertTrue(movement>1e-5);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedBindingsKeepUnequalSensingAndSupplyBasesWithoutCurrentOrSpeed()throws Exception {
        var c=load();prepare(c,0);var original=c.getDStabilityNet().getMachine("Bus1-mach1");original.setRatedVoltage(.8*original.getRatedVoltage());
        var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("DC4B_NATIVE");var machine=e.family("GENROU");boolean distinct=false;
        for(int k=0;k<100;k++){e.step(H);assertEquals(machine.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));assertEquals(machine.output(0,GenrouEquations.Y_VBUS),f.inputValue(0,VT));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));distinct|=Math.abs(f.inputValue(0,EC)-f.inputValue(0,VT))>.01;}
        assertTrue(distinct);assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("IFD"));assertThrows(IllegalArgumentException.class,()->f.layout().inputIndex("SPEED"));
    }
    @Test void sourceDataPolicyAndCommandsFreezeWhileRecordingRemainsReadOnly()throws Exception {
        var c=load();var cb=load();prepare(c,3);prepare(cb,3);var source=source(c);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(cb,NetworkSolver.Backend.SPARSE);
        source.getData().setKa(999);source.getData().setTr(999);source.setVuel(99);source.setVoel(99);source.configureIntegrationStep(1,99);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(7,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());assertEquals(1,e.family("DC4B_NATIVE").inputValue(0,HAS_OEL));assertEquals(5,e.family("DC4B_NATIVE").inputValue(0,VOEL));
    }
    @Test void automaticDegenerateAndAliasDomainsRemainExplicitlyUnadmitted(@org.junit.jupiter.api.io.TempDir Path dir)throws Exception {
        for(String field:new String[]{"ke","vrmax","e1","e2"}){var c=load();prepare(c,0);source(c).getData().setValue(field,0);assertThrows(IllegalArgumentException.class,()->engine(c,NetworkSolver.Backend.SPARSE),field);}
        var lines=Files.readAllLines(Path.of(ROOT+"SMIB_v33_genrou_dc4b.dyr"));for(int k=0;k<lines.size();k++)if(lines.get(k).contains("'DC4B'"))lines.set(k,"1 'ESDC4B' 1 .017 1 .017 60 6 16 .017 4 -3.6 .3 .95 .1 1 3.61 .22 4.82 .95 0 0 0 1 /");
        var alias=dir.resolve("alias.dyr");Files.write(alias,lines);var c=load(alias);assertEquals("ESDC4B",source(c).getModelName());assertThrows(IllegalArgumentException.class,()->engine(c,NetworkSolver.Backend.SPARSE));
    }
}
