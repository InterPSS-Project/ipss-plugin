package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.rexsys.RexsysEngineEquations.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.rexsys.*;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Installed-library import and graph boundaries. Core owns the block laws and
 * independent reference; see docs/java-first-rexsys-engine-integration.md. */
class JavaFirstRexsysEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private static final String[] FIELDS={"Tr","Kvp","Kvi","Vimax","Ta","Tb1","Tc1","Tb2","Tc2","Vrmax","Vrmin","Kf","Tf","Tf1","Tf2","Fbf","Kip","Kii","Tp","Vfmax","Vfmin","Kh","Ke","Te","Kc","Kd","E1","Se1","E2","Se2","Flimf"};
    private static double[] profile(int id) {
        double[] p={.125,2,1,1,.25,.5,.125,.75,.25,8,-8,.125,.5,.125,.25,0,2,1,.25,8,-8,1,1,1,0,0,1,0,2,0,0};
        if(id==1||id==2||id==14){p[KC]=.25;p[KD]=.125;p[FBF]=id==2?2:1;}
        if(id==3){p[SE1]=.1;p[SE2]=.2;}
        if(id==4){p[KVI]=0;p[KII]=0;p[VIMAX]=4;}
        int[] zero={TR,TA,TB1,TB2,TF2,TP};
        if(id>=5&&id<=10)p[zero[id-5]]=0;
        if(id==11)p[FLIMF]=1;
        if(id==12)for(int k:zero)p[k]=0;
        if(id==13)p[TR]=.003;
        if(id==15){p[KVP]=16;p[KIP]=16;p[VRMAX]=3;p[VRMIN]=-3;p[VFMAX]=3;p[VFMIN]=-3;}
        return p;
    }
    private static com.interpss.simu.SimuContext load(int id)throws Exception {
        IpssCorePlugin.init();var loader=loader();
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_ieeex1.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var m=c.getDStabilityNet().getMachine("Bus1-mach1");m.getControllerList().remove(m.getExciter());
        var data=new RexsysData();double[] p=profile(id);
        for(int k=0;k<31;k++) {
            if(k==FBF)data.setFbf((int)p[k]);
            else if(k==FLIMF)data.setFlimf((int)p[k]);
            else data.getClass().getMethod("set"+FIELDS[k],double.class).invoke(data,p[k]);
        }
        var owner=new DStabNetworkBuilder(c.getDStabilityNet()).addExcRexsys("Bus1","1",data);
        assertEquals(RexsysExciter.class,owner.getClass());assertSame(owner,m.getExciter());owner.configureIntegrationStep(Double.NaN,1);
        if(id==14){m.getParentGen().setMvaBase(200);m.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());m.setRa(.02);}
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private static PSSEMultiFileLoader loader(){return new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");}
    private static RexsysExciter source(com.interpss.simu.SimuContext c){return (RexsysExciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    private static FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void thirtyOneTypedFieldsReceiveColdWithoutRetainedInitialization()throws Exception {
        var c=load(0);var owner=source(c);var p=profile(0);var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("REXSYS");
        assertEquals(1,f.size());assertEquals(10,f.layout().stateCount());assertEquals(11,f.layout().recordingChannels().size());
        for(int k=0;k<31;k++){assertEquals(p[k],((Number)owner.getData().getClass().getMethod("get"+FIELDS[k]).invoke(owner.getData())).doubleValue());assertEquals(p[k],f.store().p[k][0]);}
        var initial=e.sample();e.run(H,.05,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,owner.reference);assertEquals(0,owner.tr);assertEquals(0,owner.outputSignal);
    }
    @Test void sixteenProfilesMoveAgreeAcrossBackendsAndReplayExactly()throws Exception {
        for(int id=0;id<16;id++) {
            var a=engine(load(id),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            var b=engine(load(id),NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++){a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->{assertTrue(Double.isFinite(value));assertEquals(expected.get(key),value,1e-10,key);});trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));}
            assertTrue(movement>1e-5,"Moving profile "+id);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void fieldBaseAndBothVoltageEdgesUseOneCoherentMachinePoint()throws Exception {
        var e=engine(load(14),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("REXSYS");var m=e.family("GENROU");boolean mva=false,mutual=false;
        for(int k=0;k<100;k++){e.step(H);double vt=m.output(0,GenrouEquations.Y_VT),ifd=m.output(0,GenrouEquations.Y_LADIFD);assertEquals(vt,f.inputValue(0,EC));assertEquals(vt,f.inputValue(0,VT));assertEquals(ifd,f.inputValue(0,IFD));assertEquals(0,f.inputValue(0,VS));assertEquals(f.output(0,EFD),e.sample().get("Bus1-mach1.efd"));mva|=Math.abs(ifd-ifd/m.store().p[GenrouEquations.IMULT][0])>.01;mutual|=Math.abs(ifd-ifd/(m.store().p[GenrouEquations.XD][0]-m.store().p[GenrouEquations.XL][0]))>.01;}
        assertTrue(mva);assertTrue(mutual);
    }
    @Test void rowOwnedPreparationAndRecordingIgnoreLaterSourceMutation()throws Exception {
        var c=load(13);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(load(13),NetworkSolver.Backend.SPARSE);var owner=source(c);var f=e.family("REXSYS");
        assertEquals(.003,f.store().p[TR][0]);assertEquals(0,f.store().p[EFFECTIVE_TR][0]);
        owner.configureIntegrationStep(1,100);owner.getData().setKvp(999);owner.getData().setTr(999);owner.setRefPoint(99);owner.kvp=Double.NaN;owner.reference=Double.NaN;owner.outputSignal=Double.NaN;
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(11,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}assertEquals(baseline.networkSolves(),e.networkSolves());
    }
    @Test void literalReceivingDataVoltageBaseAndPreparationPoliciesReject()throws Exception {
        var bad=load(0);source(bad).getData().setTf(0);assertThrows(IllegalArgumentException.class,()->engine(bad,NetworkSolver.Backend.SPARSE));
        var narrow=load(0);source(narrow).getData().setVfmax(.01);assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
        var voltage=load(0);var m=voltage.getDStabilityNet().getMachine("Bus1-mach1");m.setRatedVoltage(.8*m.getRatedVoltage());assertThrows(IllegalArgumentException.class,()->engine(voltage,NetworkSolver.Backend.SPARSE));
        var policy=load(0);source(policy).configureIntegrationStep(.005,2);assertThrows(IllegalArgumentException.class,()->engine(policy,NetworkSolver.Backend.SPARSE));
    }
    @Test void exactNativeRecordsReachInstalledPhysicalOwner(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)throws Exception {
        String template=java.nio.file.Files.readString(java.nio.file.Path.of(ROOT+"SMIB_v33_genrou_rexsys_independent.dyr"));
        for(int id:new int[]{0,1,2}) {
            var matcher=java.util.regex.Pattern.compile("(?m)^1\\s+'REXSYS'[^\\r\\n]*").matcher(template);assertTrue(matcher.find());
            var record=new StringJoiner(" ","1 'REXSYS' '1' "," /");for(double value:profile(id))record.add(Double.toString(value));var file=dir.resolve("REXSYS-"+id+".dyr");java.nio.file.Files.writeString(file,matcher.replaceFirst(java.util.regex.Matcher.quoteReplacement(record.toString())));
            IpssCorePlugin.init();var loader=loader();var c=loader.loadDStab(ROOT+"SMIB_v33.raw",file.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());assertEquals(RexsysExciter.class,source(c).getClass());assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
            var e=engine(c,NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);double initial=e.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++){e.step(H);assertEquals(e.family("REXSYS").output(0,EFD),e.sample().get("Bus1-mach1.efd"));movement=Math.max(movement,Math.abs(e.sample().get("Bus1-mach1.efd")-initial));}assertTrue(movement>1e-5);assertEquals(0,source(c).reference);
        }
    }
}
