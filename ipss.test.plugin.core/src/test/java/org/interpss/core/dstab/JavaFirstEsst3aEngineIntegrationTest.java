package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ieee2005st3a.Esst3aEquations.*;
import static com.interpss.dstab.controller.exc.ieee2005st3a.Esst3aEngineEquations.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.ieee2005st3a.IEEE2005ST3AExciter;
import com.interpss.dstab.controller.exc.ieeex1.Ieeex1Exciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Installed Core attachment and physical boundaries; Core owns model laws
 * and independent references. Map: docs/java-first-esst3a-engine-integration.md. */
class JavaFirstEsst3aEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private static double[] entered(){return new double[]{.125,4,-4,2,.125,.5,2,.25,8,-8,.25,1,0,8,0,0,4,0,.5,8,-8};}
    private static double[] profile(int profile) {
        var p=entered();if(profile==1)p[14]=.25;if(profile==2||profile==9){p[12]=.5;p[15]=.1;p[17]=30;}
        if(profile==3)p[13]=.75;if(profile==4)p[16]=.125;if(profile==5)p[0]=0;if(profile==6)p[7]=0;
        if(profile==7){p[4]=0;p[5]=0;}if(profile==8)p[18]=0;if(profile==10)p[0]=.003;
        if(profile==11){p[6]=20;p[3]=3;p[8]=2;p[9]=-2;p[19]=4;p[20]=-4;}return p;
    }
    private static com.interpss.simu.SimuContext load(int profile)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_ieeex1.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var m=c.getDStabilityNet().getMachine("Bus1-mach1");
        var old=assertInstanceOf(Ieeex1Exciter.class,m.getExciter());m.getControllerList().remove(old);
        var p=profile(profile);
        var owner=new DStabNetworkBuilder(c.getDStabilityNet()).addExcEsst3a("Bus1","1",
                p[0],p[1],p[2],p[3],p[4],p[5],p[6],p[7],p[8],p[9],p[10],p[11],p[12],p[13],p[14],p[15],p[16],p[17],p[18],p[19],p[20]);
        assertEquals(IEEE2005ST3AExciter.class,owner.getClass());assertSame(owner,m.getExciter());assertEquals("ESST3A",owner.getName());
        owner.configureIntegrationStep(Double.NaN,1);
        if(profile==9){m.getParentGen().setMvaBase(200);m.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());m.setRa(.02);}
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private static IEEE2005ST3AExciter source(com.interpss.simu.SimuContext c){return (IEEE2005ST3AExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    private static FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void twentyOneTypedFieldsCopyAndReceiveWithoutOldInitialization()throws Exception {
        var c=load(0);var owner=source(c);var p=entered();
        String[] getters={"Tr","Vimax","Vimin","Km","Tc","Tb","Ka","Ta","Vrmax","Vrmin","Kg","Kp","Ki","Vbmax","Kc","Xl","Vgmax","AngKp","Tm","Vmmax","Vmmin"};
        for(int k=0;k<21;k++)assertEquals(p[k],((Number)owner.getData().getClass().getMethod("get"+getters[k]).invoke(owner.getData())).doubleValue());
        var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("ESST3A");assertEquals(1,f.size());assertEquals(4,f.layout().stateCount());assertEquals(5,f.layout().recordingChannels().size());
        for(int k=0;k<21;k++)assertEquals(p[k],f.store().p[k][0]);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,owner.getRefPoint());assertEquals(0,owner.ka);assertEquals(0,owner.outputSignal);
    }
    @Test void twelveProfilesHaveMovingFaultsBackendAgreementAndExactReplay()throws Exception {
        for(int profile=0;profile<12;profile++) {
            var a=engine(load(profile),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            var b=engine(load(profile),NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++) {
                a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));
                sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
            }
            assertTrue(movement>1e-5,"Moving profile "+profile);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedGraphUsesMachineCurrentAndExciterFieldBasesExactlyOnce()throws Exception {
        var e=engine(load(9),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("ESST3A");var m=e.family("GENROU");
        boolean currentCounterfactual=false,fieldCounterfactual=false;
        for(int k=0;k<100;k++) {
            e.step(H);assertEquals(m.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));
            for(String name:new String[]{"VTR","VTI","ITR","ITI"})assertEquals(m.output(0,m.layout().outputIndex(name)),f.inputValue(0,f.layout().inputIndex(name)));
            assertEquals(m.output(0,GenrouEquations.Y_LADIFD),f.inputValue(0,IFD));assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));
            assertEquals(0,f.inputValue(0,STABILIZER));assertEquals(0,f.inputValue(0,UEL_PRESENT));
            currentCounterfactual|=Math.abs(f.inputValue(0,ITR)-f.inputValue(0,ITR)/m.store().p[GenrouEquations.IMULT][0])>.01;
            double mutual=m.store().p[GenrouEquations.XD][0]-m.store().p[GenrouEquations.XL][0];fieldCounterfactual|=Math.abs(f.inputValue(0,IFD)-f.inputValue(0,IFD)/mutual)>.01;
        }
        assertTrue(currentCounterfactual);assertTrue(fieldCounterfactual);
    }
    @Test void sourceMutationAndFiveChannelRecordingDoNotAlterAttachedRows()throws Exception {
        var c=load(10);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(load(10),NetworkSolver.Backend.SPARSE);var owner=source(c);
        assertEquals(0,e.family("ESST3A").store().p[TR][0]);assertEquals(.25,e.family("ESST3A").store().p[TA][0]);
        owner.setRefPoint(99);owner.configureIntegrationStep(1,100);owner.getData().setKa(999);owner.ka=999;owner.setVuel(Double.NaN);
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(5,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());
    }
    @Test void invalidDataReceivingAndUnqualifiedCombinationsRejectExplicitly()throws Exception {
        var bad=load(0);source(bad).getData().setTr(-1);assertThrows(IllegalArgumentException.class,()->engine(bad,NetworkSolver.Backend.SPARSE));
        var narrow=load(0);source(narrow).getData().setVimax(.01);assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
        var combined=load(0);source(combined).getData().setTr(0);source(combined).getData().setTm(0);assertThrows(IllegalArgumentException.class,()->engine(combined,NetworkSolver.Backend.SPARSE));
        var voltage=load(0);var m=voltage.getDStabilityNet().getMachine("Bus1-mach1");m.setRatedVoltage(.8*m.getRatedVoltage());assertThrows(IllegalArgumentException.class,()->engine(voltage,NetworkSolver.Backend.SPARSE));
        var policy=load(0);source(policy).configureIntegrationStep(.005,2);assertThrows(IllegalArgumentException.class,()->engine(policy,NetworkSolver.Backend.SPARSE));
    }
    @Test void exactNativeRecordsReachTheInstalledPhysicalOwner(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)throws Exception {
        String template=java.nio.file.Files.readString(java.nio.file.Path.of(ROOT+"SMIB_v33_genrou_esst3a.dyr"));
        for(int profile:new int[]{0,1,2}) {
            var matcher=java.util.regex.Pattern.compile("(?m)^1\\s+'ESST3A'[^\\r\\n]*").matcher(template);assertTrue(matcher.find());
            var record=new StringJoiner(" ","1 'ESST3A' '1' "," /");for(double value:profile(profile))record.add(Double.toString(value));
            var file=dir.resolve("ESST3A-"+profile+".dyr");java.nio.file.Files.writeString(file,matcher.replaceFirst(java.util.regex.Matcher.quoteReplacement(record.toString())));
            IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
            var c=loader.loadDStab(ROOT+"SMIB_v33.raw",file.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
            var owner=source(c);assertEquals("ESST3A",owner.getName());assertEquals(IEEE2005ST3AExciter.class,owner.getClass());
            assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
            var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("ESST3A");double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++){e.step(H);assertEquals(f.output(0,EFD),e.sample().get("Bus1-mach1.efd"));movement=Math.max(movement,Math.abs(f.output(0,EFD)-initial));}
            assertTrue(movement>1e-5);assertEquals(0,owner.getRefPoint());
        }
    }
}
