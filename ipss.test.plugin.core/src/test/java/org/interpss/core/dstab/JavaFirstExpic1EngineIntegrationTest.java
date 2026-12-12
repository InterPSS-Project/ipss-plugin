package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.expic1.Expic1EngineEquations.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.exc.expic1.*;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Exact-record decoding and selected installed-library engine behavior.
 * Core owns equations and physical-reference gates.
 * Map: docs/java-first-expic1-engine-integration.md. */
class JavaFirstExpic1EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    @TempDir Path directory;
    private int nextRecord;
    private static double[] entered() {return new double[]{.04,5,.2,8,-8,.15,.06,.08,8,-8,.04,.3,.12,8,-8,1,.4,1,.05,2,.2,1.2,.3,.15};}
    private Path record(double[] values)throws Exception {
        String template=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_exac2.dyr"));
        assertEquals(1,template.lines().filter(s->s.contains("'EXAC2'")).count());
        var row=new StringJoiner(" ","1 'EXPIC1' '1' "," /");for(double value:values)row.add(Double.toString(value));
        String generated=template.replaceFirst("(?m)^1\\s+'EXAC2'[^\\r\\n]*",Matcher.quoteReplacement(row.toString()));
        assertNotEquals(template,generated);Path path=directory.resolve("record-"+(nextRecord++)+".dyr");Files.writeString(path,generated);return path;
    }
    private com.interpss.simu.SimuContext load(double[] values)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",record(values).toString());
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());assertInstanceOf(Expic1Exciter.class,c.getDStabilityNet().getMachine("Bus1-mach1").getExciter());
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private com.interpss.simu.SimuContext load()throws Exception {return load(entered());}
    private static Expic1Exciter source(com.interpss.simu.SimuContext c) {return (Expic1Exciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    private static void prepare(com.interpss.simu.SimuContext c,int profile) {
        var p=entered();
        if(profile==1)p[KP]=p[KI]=0;if(profile==2)p[TE]=0;if(profile==3)p[KF]=0;
        if(profile==4)p[TR]=0;if(profile==5)p[TA2]=p[TA3]=0;
        if(profile==6)p[TA4]=0;if(profile==7)p[TF2]=0;if(profile==8)p[TA2]=p[TA3]=p[TA4]=p[TF2]=0;
        if(profile==9||profile==10){double time=profile==9?.01:Math.nextUp(.01);p[TR]=p[TA2]=p[TA4]=p[TF2]=time;p[TA3]=.004;}
        if(profile==11){p[KA]=50;p[VR1]=p[VRMAX]=3;p[VR2]=p[VRMIN]=-3;p[EFDMAX]=4;p[EFDMIN]=-4;}
        if(profile==13)p[SE1]=p[SE2]=0;
        var m=c.getDStabilityNet().getMachine("Bus1-mach1");var old=m.getExciter();m.getControllerList().remove(old);
        Expic1Models.install(DynModelSelector.legacy(),old.getId(),Expic1Data.fromNativeParameters(p),m);
        if(profile==12){m.getParentGen().setMvaBase(200);m.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());m.setRatedVoltage(.8*m.getRatedVoltage());m.setRa(.02);}
    }
    private FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend) {
        return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());
    }
    @Test void exactRecordCopiesAllTwentyFourValuesAndReceivesWithoutRetainedInitialization()throws Exception {
        var c=load();var source=source(c);assertEquals("EXPIC1",source.getName());
        var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("EXPIC1_NATIVE");
        assertEquals(1,f.size());assertEquals(7,f.layout().stateCount());assertEquals(10,f.layout().recordingChannels().size());
        var values=entered();for(int k=0;k<24;k++)assertEquals(values[k],f.store().p[k][0],"record field "+k);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,source.reference);assertEquals(0,source.outputSignal);assertEquals(0,source.getRefPoint());
    }
    @Test void fourteenDeclaredProfilesHaveMovingFaultsBackendAgreementAndExactReplay()throws Exception {
        for(int profile=0;profile<14;profile++) {
            var ca=load();var cb=load();prepare(ca,profile);prepare(cb,profile);
            var a=engine(ca,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            var b=engine(cb,NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++) {
                a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();
                sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));
                sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);
                movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
            }
            assertTrue(movement>1e-5,"Moving profile "+profile);a.restore();
            for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedGraphUsesCoherentMachineVoltageStatorAndExciterCurrentBases()throws Exception {
        var c=load();prepare(c,12);var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
        var f=e.family("EXPIC1_NATIVE");var m=e.family("GENROU");boolean voltageDistinct=false,currentDistinct=false,fieldDistinct=false;
        for(int k=0;k<100;k++) {
            e.step(H);double multiplier=m.store().p[GenrouEquations.VMULT][0];
            assertEquals(m.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));
            assertEquals(m.output(0,m.layout().outputIndex("VTR"))/multiplier,f.inputValue(0,VT_RE),1e-14);
            assertEquals(m.output(0,m.layout().outputIndex("VTI"))/multiplier,f.inputValue(0,VT_IM),1e-14);
            assertEquals(m.output(0,m.layout().outputIndex("ITR")),f.inputValue(0,IT_RE));
            assertEquals(m.output(0,m.layout().outputIndex("ITI")),f.inputValue(0,IT_IM));
            assertEquals(m.output(0,GenrouEquations.Y_LADIFD),f.inputValue(0,IFD));
            assertEquals(m.output(0,GenrouEquations.Y_TERMINAL_P),f.inputValue(0,VT_RE)*f.inputValue(0,IT_RE)+f.inputValue(0,VT_IM)*f.inputValue(0,IT_IM),1e-12);
            assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));
            voltageDistinct|=Math.abs(f.inputValue(0,VT_RE)-m.output(0,m.layout().outputIndex("VTR")))>.01;
            currentDistinct|=Math.abs(f.inputValue(0,IT_RE)-2*f.inputValue(0,IT_RE))>.01;
            fieldDistinct|=Math.abs(f.inputValue(0,IFD)-f.inputValue(0,IFD)/(m.store().p[GenrouEquations.XD][0]-m.store().p[GenrouEquations.XL][0]))>.01;
        }
        assertTrue(voltageDistinct);assertTrue(currentDistinct);assertTrue(fieldDistinct);
    }
    @Test void sourceReferenceConfigurationAndRecordingDoNotAlterAttachedRows()throws Exception {
        var c=load();var cb=load();var source=source(c);
        var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(cb,NetworkSolver.Backend.SPARSE);
        source.setRefPoint(99);source.outputSignal=999;source.configureIntegrationStep(1);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);
        assertEquals(10,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());assertEquals(0,e.family("EXPIC1_NATIVE").inputValue(0,VS));
    }
    @Test void invalidDataAndIncompatibleLiteralReceivingRejectSeparately()throws Exception {
        var p=entered();p[VR2]=9;var bad=load(p);
        assertThrows(IllegalArgumentException.class,()->engine(bad,NetworkSolver.Backend.SPARSE));
        p=entered();p[EFDMAX]=.1;var narrow=load(p);
        assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
    }
}
