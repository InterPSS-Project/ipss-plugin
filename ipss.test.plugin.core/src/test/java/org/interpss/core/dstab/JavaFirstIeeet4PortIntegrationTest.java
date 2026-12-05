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
import com.interpss.dstab.controller.exc.ieeet4.Ieeet4Data;
import com.interpss.dstab.controller.exc.ieeet4.Ieeet4Exciter;
import com.interpss.dstab.controller.exc.ieeet4.Ieeet4Models;
import com.interpss.dstab.mach.Machine;

/** Exact imported records, both retained solvers and read-free IEEET4/EXDC4 semantic views. */
class JavaFirstIeeet4PortIntegrationTest {
    private static Path record(Path dir,int profile)throws Exception {
        String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_ieeet4.dyr"));
        if(profile==0){Path p=dir.resolve("ieeet4-original.dyr");Files.writeString(p,template);return p;}
        double[] p={.03125,.25,.125,5,-5,.5,1,0,0,0,0};
        if(profile==2)p[2]=0;
        if(profile==3){p[6]=0;p[3]=0;p[7]=2;p[8]=.25;p[9]=8;p[10]=.390625;}
        if(profile==4){p[7]=2;p[8]=.25;p[9]=8;p[10]=.390625;}
        if(profile==5){p[0]=.25;p[2]=.0625;}
        if(profile==6){p[1]=.125;p[5]=.25;}
        if(profile==7){p[3]=-5;p[4]=5;}
        String name=(profile&1)==0?"IEEET4":"EXDC4";var row=new StringJoiner(" ","1 '"+name+"' '1' "," /\n");for(double value:p)row.add(Double.toString(value));
        String generated=template.replaceFirst("(?m)^1\\s+'IEEET4'[^\\r\\n]*",Matcher.quoteReplacement(row.toString().stripTrailing()));assertNotEquals(template,generated);
        Path result=dir.resolve("ieeet4-"+profile+".dyr");Files.writeString(result,generated);return result;
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean longer,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(Ieeet4Exciter.class,m.getExciter());Ieeet4Data data=imported.getData();String name=imported.getName();
        m.getControllerList().remove(imported);Ieeet4Models.install(family?DynModelSelector.legacy().use("IEEET4",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),name,data,m);
        assertEquals(name,m.getExciter().getName());if(family){var c=assertInstanceOf(Ieeet4Models.Controller.class,m.getExciter());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(Ieeet4Exciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double step=longer?.00025:.0005;algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(longer?1:.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,longer?.05:.2,.05),"Fault");
        assertTrue(algo.initialization());var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));for(int k=0;k<(longer?4000:1000);k++){assertTrue(algo.solveDEqnStep(true));samples.add(sample(m));}return samples;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());
        m.getExciter().getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((key,value)->values.put("named."+key,value));
        double rho,field,reference;if(m.getExciter() instanceof Ieeet4Exciter c){rho=c.getRheostatOutput();field=c.getExciterFieldState();reference=c.getRefPoint();}else{var c=(Ieeet4Models.Controller)m.getExciter();rho=c.getRheostatOutput();field=c.getExciterFieldState();reference=c.getRefPoint();}
        values.put("raw.VRH",rho);values.put("raw.EFD",field);values.put("reference",reference);values.put("cached",m.getExciter().getClass().getField("outputSignal").getDouble(m.getExciter()));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at){assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}}
    @Test void eightImportedProfilesKeepBothSolversFaultsAndSemanticViews(@TempDir Path dir)throws Exception {
        for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,profile,false,dir);same(expected,run(true,base,fault,profile,false,dir),"profile="+profile+"/base="+base+"/fault="+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-4,"fault moves field");}}
    }
    @Test void originalRecordKeepsOneSecondFaultAtReferenceStepOnBothSolvers(@TempDir Path dir)throws Exception {for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,0,true,dir);assertEquals(4001,expected.size());same(expected,run(true,base,true,0,true,dir),"original one-second/base="+base);}}
    @Test void catalogRetainsExactElevenFieldsAliasAndLoadableClassification(){for(String name:new String[]{"IEEET4","EXDC4"}){var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(name).orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(11,entry.parameterCount());assertTrue(entry.recordSchema().accepts(11));assertFalse(entry.recordSchema().accepts(10));assertFalse(entry.recordSchema().accepts(12));}}
}
