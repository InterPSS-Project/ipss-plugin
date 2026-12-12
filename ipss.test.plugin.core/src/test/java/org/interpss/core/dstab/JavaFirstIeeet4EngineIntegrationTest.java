package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ieeet4.Ieeet4Equations.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.ieeet4.Ieeet4Exciter;
import com.interpss.dstab.controller.exc.ieeex1.Ieeex1Exciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Typed attachment on the installed Core library; Core owns block equations
 * and independent references. Map: docs/java-first-ieeet4-engine-integration.md. */
class JavaFirstIeeet4EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.000625;
    private static double[] entered(){return new double[]{.02,20,.05,8,-8,.8,1,2,0,4,.25};}
    private static com.interpss.simu.SimuContext load(int profile)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_ieeex1.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var m=c.getDStabilityNet().getMachine("Bus1-mach1");
        var old=assertInstanceOf(Ieeex1Exciter.class,m.getExciter());m.getControllerList().remove(old);
        var p=entered();if(profile==1)p[6]=0;if(profile==2){p[3]=0;p[4]=0;}
        if(profile==3){p[7]=1;p[8]=.05;p[9]=2;p[10]=.2;}
        if(profile==4)p[1]=2;if(profile==5)p[5]=1.2;if(profile==6)p[2]=.125;
        if(profile==7)p[0]=1e6;if(profile==10){p[0]=.03125;p[2]=.0625;}
        if(profile==11){p[1]=.5;p[3]=3;p[4]=-3;}
        String model=profile==9?"EXDC4":"IEEET4";
        var source=new DStabNetworkBuilder(c.getDStabilityNet()).addExcIeeet4("Bus1","1",model,p[0],p[1],p[2],p[3],p[4],p[5],p[6],p[7],p[8],p[9],p[10]);
        assertEquals(Ieeet4Exciter.class,source.getClass());assertSame(source,m.getExciter());assertEquals(model,source.getName());
        if(profile==9)source.configureIntegrationStep(.123);
        if(profile==8){m.getParentGen().setMvaBase(200);m.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());m.setRatedVoltage(.8*m.getRatedVoltage());m.setRa(.02);}
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private static Ieeet4Exciter source(com.interpss.simu.SimuContext c){return (Ieeet4Exciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    private static FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void elevenTypedFieldsCopyToExactClassAndReceiveWithoutOldInitialization()throws Exception {
        var c=load(0);var owner=source(c);var p=entered();
        String[] getters={"Kr","Trh","Kv","Vrmax","Vrmin","Te","Ke","E1","Se1","E2","Se2"};
        for(int k=0;k<11;k++)assertEquals(p[k],((Number)owner.getData().getClass().getMethod("get"+getters[k]).invoke(owner.getData())).doubleValue());
        var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("IEEET4");assertEquals(1,f.size());assertEquals(2,f.layout().stateCount());assertEquals(3,f.layout().recordingChannels().size());
        int[] columns={KR,TRH0,KV,VRMAX0,VRMIN0,TE0,KE0,E1,SE1,E2,SE2};for(int k=0;k<11;k++)assertEquals(p[k],f.store().p[columns[k]][0]);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,owner.getRefPoint());assertEquals(0,owner.kr);assertEquals(0,owner.trh);
    }
    @Test void twelveDeclaredProfilesHaveMovingFaultsBackendAgreementAndExactReplay()throws Exception {
        for(int profile=0;profile<12;profile++) {
            var a=engine(load(profile),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            var b=engine(load(profile),NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<800;k++) {
                a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));
                sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
            }
            assertTrue(movement>1e-5,"Moving profile "+profile);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedGraphUsesNormalizedVoltageAndSingleFieldBoundaryOnUnequalBases()throws Exception {
        var e=engine(load(8),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("IEEET4");var m=e.family("GENROU");boolean distinct=false;
        for(int k=0;k<800;k++) {
            e.step(H);assertEquals(m.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));
            assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));distinct|=Math.abs(f.inputValue(0,EC)-m.output(0,GenrouEquations.Y_VBUS))>.01;
        }
        assertTrue(distinct);
    }
    @Test void referenceDataConfigurationAndRecordingDoNotAlterAttachedRows()throws Exception {
        var c=load(9);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(load(9),NetworkSolver.Backend.SPARSE);var owner=source(c);
        assertEquals(20,e.family("IEEET4").store().p[TRH][0]);assertEquals(.8,e.family("IEEET4").store().p[TE][0]);owner.setRefPoint(99);owner.configureIntegrationStep(1,100);owner.getData().setTrh(999);owner.getData().setTe(999);owner.trh=999;
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(3,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());
    }
    @Test void invalidEnteredTimeAndInsufficientClassicRailsRejectAtTheirOwnBoundaries()throws Exception {
        var bad=load(0);source(bad).getData().setTe(0);assertThrows(IllegalArgumentException.class,()->engine(bad,NetworkSolver.Backend.SPARSE));
        var narrow=load(0);source(narrow).getData().setVrmax(.1);assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
    }
    @Test void canonicalAndAliasNativeRecordsReachTheInstalledPhysicalOwner(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)throws Exception {
        String template=java.nio.file.Files.readString(java.nio.file.Path.of(ROOT+"SMIB_v33_genrou_ieeet4.dyr"));
        for(String model:new String[]{"IEEET4","EXDC4"}) {
            var matcher=java.util.regex.Pattern.compile("(?m)^1\\s+'IEEET4'[^\\r\\n]*").matcher(template);assertTrue(matcher.find());
            String record="1 '"+model+"' '1' .02 20 .05 8 -8 .8 1 2 0 4 .25 /";
            var file=dir.resolve(model+".dyr");java.nio.file.Files.writeString(file,matcher.replaceFirst(java.util.regex.Matcher.quoteReplacement(record)));
            IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
            var c=loader.loadDStab(ROOT+"SMIB_v33.raw",file.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
            var owner=source(c);assertEquals("IEEET4",owner.getName());assertEquals(Ieeet4Exciter.class,owner.getClass());
            assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
            var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("IEEET4");double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<800;k++){e.step(H);assertEquals(f.state(0,FIELD),f.output(0,EFD));movement=Math.max(movement,Math.abs(f.output(0,EFD)-initial));}
            assertTrue(movement>1e-5);assertEquals(0,owner.getRefPoint());
        }
    }
}
