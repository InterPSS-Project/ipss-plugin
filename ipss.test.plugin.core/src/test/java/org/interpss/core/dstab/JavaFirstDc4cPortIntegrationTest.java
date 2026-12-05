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
import com.interpss.dstab.controller.exc.dc4c.Dc4cData;
import com.interpss.dstab.controller.exc.dc4c.Dc4cExciter;
import com.interpss.dstab.controller.exc.dc4c.Dc4cModels;
import com.interpss.dstab.mach.Machine;

/** Exact flat/wrapped records, both retained solvers and native raw/live/cache views. */
class JavaFirstDc4cPortIntegrationTest {
    private static Path record(Path dir,int profile)throws Exception {
        String basename=profile==1?"SMIB_v33_genrou_dc4cu1.dyr":"SMIB_v33_genrou_dc4c.dyr";String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB",basename));
        if(profile<2){Path result=dir.resolve(basename);Files.writeString(result,template);return result;}
        double[] p={0,0,0,2,.1,3,4,.5,.1,10,-10,2,.2,1,.4,.2,.3,0,0,0,0,0,1,0,0,0,0,10};
        if(profile==3){p[4]=p[8]=p[12]=p[14]=p[16]=0;p[5]=1;p[6]=p[7]=p[15]=0;}
        if(profile==4){p[14]=0;p[18]=2;p[19]=.25;p[20]=8;p[21]=.390625;p[26]=.15;}
        if(profile==5)p[12]=0;
        if(profile==6)p[0]=p[1]=p[2]=1;
        if(profile==7)p[0]=p[1]=p[2]=2;
        var row=new StringJoiner(" ","1 'DC4C' '1' "," /\n");for(int i=0;i<p.length;i++)row.add(i<4?Integer.toString((int)p[i]):Double.toString(p[i]));String generated=template.replaceFirst("(?m)^1\\s+'DC4C'[^\\r\\n]*",Matcher.quoteReplacement(row.toString().stripTrailing()));assertNotEquals(template,generated);
        Path result=dir.resolve("dc4c-"+profile+".dyr");Files.writeString(result,generated);return result;
    }
    private static void command(Machine m,String name,double value)throws Exception {m.getExciter().getClass().getMethod(name,double.class).invoke(m.getExciter(),value);}
    private static void commands(Machine m,int profile,int step)throws Exception {
        if(profile==6&&step==400){command(m,"setVuel",.03);command(m,"setVoel",.01);command(m,"setVsclSum",.02);}
        if(profile==7&&step==400){command(m,"setVuel",.8);command(m,"setVsclUel",.9);command(m,"setVoel",.7);command(m,"setVsclOel",.6);}
        if(profile>=6&&step==700){m.getExciter().getClass().getMethod("clearVuel").invoke(m.getExciter());m.getExciter().getClass().getMethod("clearVoel").invoke(m.getExciter());}
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean longer,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(Dc4cExciter.class,m.getExciter());Dc4cData data=imported.getData();if(profile==2)data.setSpdmlt(1);
        m.getControllerList().remove(imported);Dc4cModels.install(family?DynModelSelector.legacy().use(profile==1?"DC4CU1":"DC4C",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),data,m);assertEquals("DC4C",m.getExciter().getName());if(family){var c=assertInstanceOf(Dc4cModels.Controller.class,m.getExciter());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(Dc4cExciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(longer?.00025:.0005);algo.setTotalSimuTimeSec(longer?1:.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,longer?.05:.2,.05),"Fault");
        assertTrue(algo.initialization());var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));for(int k=0;k<(longer?4000:1000);k++){commands(m,profile,k);assertTrue(algo.solveDEqnStep(true));samples.add(sample(m));}return samples;
    }
    private static final String[] VIEWS={"getSensedVoltage","getInternalFieldVoltage","getFieldFeedback","getPidError","getPidIntegralState","getProportionalIntegralOutput","getPidUnlimitedOutput","getPidOutput","getDerivativeOutput","getGatedPidOutput","getRegulatorOutput","getAvailableSupply","getExciterInput","getFeedbackOutput"};
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());m.getExciter().getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((key,value)->values.put("named."+key,value));for(String name:VIEWS)values.put(name,(double)m.getExciter().getClass().getMethod(name).invoke(m.getExciter()));values.put("reference",(double)m.getExciter().getClass().getMethod("getRefPoint").invoke(m.getExciter()));values.put("cached",m.getExciter().getClass().getField("outputSignal").getDouble(m.getExciter()));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at){assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}}
    @Test void eightImportedProfilesKeepBothSolversFaultsCommandsAndAllStateViews(@TempDir Path dir)throws Exception {for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,profile,false,dir);same(expected,run(true,base,fault,profile,false,dir),"profile="+profile+"/base="+base+"/fault="+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-4,"fault moves field");}}}
    @Test void originalFlatAndWrappedRecordsKeepOneSecondFaultsOnBothSolvers(@TempDir Path dir)throws Exception {for(int profile=0;profile<2;profile++)for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,profile,true,dir);assertEquals(4001,expected.size());same(expected,run(true,base,true,profile,true,dir),"original="+profile+"/base="+base);}}
    @Test void catalogKeepsPhysicalPayloadAndWrapperAllocationSeparateFromTypedSpeed(){for(String name:new String[]{"DC4C","DC4CU1"}){var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(name).orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(28,entry.parameterCount());assertTrue(entry.recordSchema().accepts(28));assertTrue(entry.recordSchema().accepts(34));assertFalse(entry.recordSchema().accepts(29));}}
}
