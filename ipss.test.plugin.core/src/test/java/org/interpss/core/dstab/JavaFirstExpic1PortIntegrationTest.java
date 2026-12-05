package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.controller.exc.expic1.Expic1Data;
import com.interpss.dstab.controller.exc.expic1.Expic1Exciter;
import com.interpss.dstab.controller.exc.expic1.Expic1Models;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.mach.Machine;

/** Public-record import, both reference solvers and all published EXPIC1 state views. */
class JavaFirstExpic1PortIntegrationTest {
    private static double[] parameters(int profile) {
        if(profile==0)return new double[]{0,3.5,1,1,-.87,0,0,0,1,-.87,0,1,0,7.5,0,0,0,1,0,1.2,0,6.4,0,.08};
        double[] p={.1,2,.2,20,-20,.15,.03,.2,20,-20,.3,.4,.1,10,-10,1,.5,0,0,0,0,5,.2,.08};
        if(profile==2)p[0]=0;
        if(profile==3)p[5]=p[6]=0;
        if(profile==4)p[7]=0;
        if(profile==5)p[10]=0;
        if(profile==6)p[12]=0;
        if(profile==7)p[16]=0;
        if(profile==8){p[0]=p[5]=p[6]=p[7]=p[10]=p[12]=p[16]=0;}
        if(profile==9){p[17]=2;p[18]=.25;p[19]=8;p[20]=.390625;p[21]=p[22]=0;}
        if(profile==10)p[2]=0;
        if(profile==11)p[1]=0;
        return p;
    }
    private static Path record(Path dir,int profile) throws Exception {
        String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_exac2.dyr"));
        var row=new StringJoiner(" ","1 'EXPIC1' '1' "," /\n");for(double value:parameters(profile))row.add(Double.toString(value));
        String generated=template.replaceFirst("(?m)^1\\s+'EXAC2'[^\\r\\n]*",Matcher.quoteReplacement(row.toString().stripTrailing()));
        assertNotEquals(template,generated,"replace exactly the public exciter record");
        Path result=dir.resolve("expic1-"+profile+".dyr");Files.writeString(result,generated);return result;
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean longer,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(Expic1Exciter.class,m.getExciter());Expic1Data data=imported.getData();assertEquals("EXPIC1",imported.getName());
        m.getControllerList().remove(imported);Expic1Models.install(family?DynModelSelector.legacy().use("EXPIC1",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),data,m);
        if(family){var c=assertInstanceOf(Expic1Models.Controller.class,m.getExciter());assertEquals(1,c.getFamily().size());assertSame(ModifiedEulerScheme.TIME_FIRST_FROM_START,c.getFamily().scheme());assertEquals(data,c.getData());}
        else assertInstanceOf(Expic1Exciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(longer?1:.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,longer?.05:.2,.05),"Fault");
        assertTrue(algo.initialization());var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));
        for(int k=0;k<(longer?2000:1000);k++){assertTrue(algo.solveDEqnStep(true));samples.add(sample(m));}return samples;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());
        m.getExciter().getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((key,value)->values.put("named."+key,value));
        var diagnostics=(IntegrationStateAccess)m.getExciter();diagnostics.getIntegrationStates().forEach((key,value)->values.put("integrated."+key,value));var stage=diagnostics.getStateDerivativeSnapshot();values.put("stage",(double)stage.stage().ordinal());stage.evaluationStates().forEach((key,value)->values.put("evaluation."+key,value));stage.rates().forEach((key,value)->values.put("rate."+key,value));
        double[] states;double pi,vr,reference;
        if(m.getExciter() instanceof Expic1Exciter c){states=c.getKernel().getNativeStates();pi=c.getKernel().getPiOutput();vr=c.getKernel().getRegulatorOutput();reference=c.getRefPoint();}
        else{var c=(Expic1Models.Controller)m.getExciter();states=c.getNativeStates();pi=c.getPiOutput();vr=c.getRegulatorOutput();reference=c.getRefPoint();}
        for(int i=0;i<7;i++)values.put("raw."+i,states[i]);values.put("pi",pi);values.put("vr",vr);values.put("reference",reference);values.put("cached",m.getExciter().getClass().getField("outputSignal").getDouble(m.getExciter()));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at){
        assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at+" channels");for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}
    }
    @Test void twelveImportedProfilesKeepBothRetainedSolversAndAllStateViews(@TempDir Path dir)throws Exception {
        for(int profile=0;profile<12;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){
            var expected=run(false,base,fault,profile,false,dir);same(expected,run(true,base,fault,profile,false,dir),"profile="+profile+"/base="+base+"/fault="+fault);
            if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-4,"fault moves field output");}
        }
    }
    @Test void defaultImportedRecordKeepsOneSecondFaultAndNativeDiagnostics(@TempDir Path dir)throws Exception {
        for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,0,true,dir);assertEquals(2001,expected.size());same(expected,run(true,base,true,0,true,dir),"default one-second/base="+base);}
    }
    @Test void catalogKeepsExactTwentyFourFieldsAndLoadableClassification(){
        var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("EXPIC1").orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(24,entry.parameterCount());assertTrue(entry.recordSchema().accepts(24));assertFalse(entry.recordSchema().accepts(23));assertFalse(entry.recordSchema().accepts(25));
    }
}
