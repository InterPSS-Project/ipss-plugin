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
import com.interpss.dstab.controller.exc.st1c.St1cData;
import com.interpss.dstab.controller.exc.st1c.St1cExciter;
import com.interpss.dstab.controller.exc.st1c.St1cModels;
import com.interpss.dstab.mach.Machine;

/** Exact native records, both retained solvers and native raw/live/cache views. */
class JavaFirstSt1cPortIntegrationTest {
    private static Path record(Path dir,int profile)throws Exception {
        String basename="SMIB_v33_genrou_st1c.dyr";String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB",basename));
        if(profile==0){Path result=dir.resolve(basename);Files.writeString(result,template);return result;}
        // Three integer selectors followed by eighteen native constants.
        double[] p={1,1,1,.125,4,-4,.125,.5,.0625,.25,2,.25,4,-4,4,-4,.25,.125,.5,.5,.25};
        if(profile==2){p[3]=p[7]=p[9]=p[11]=p[17]=0;}
        if(profile==3){p[3]=p[7]=p[9]=p[11]=0;}
        if(profile==4){p[1]=2;p[4]=.75;p[5]=-.75;p[12]=1;p[13]=-1;p[14]=2;p[15]=-1;}
        if(profile==5){p[0]=2;p[2]=3;p[1]=2;}
        if(profile==6){p[0]=3;p[2]=2;p[3]=p[11]=0;}
        // Explicit configuration bypasses TR/TB/TB1/TF; TA remains entered.
        if(profile==7){p[3]=p[7]=p[9]=p[18]=.0001;}
        var row=new StringJoiner(" ","1 'ST1C' '1' "," /\n");for(int i=0;i<p.length;i++)row.add(i<3?Integer.toString((int)p[i]):Double.toString(p[i]));
        String generated=template.replaceFirst("(?m)^1\\s+'ST1C'[^\\r\\n]*",Matcher.quoteReplacement(row.toString().stripTrailing()));assertNotEquals(template,generated);
        Path result=dir.resolve("st1c-"+profile+".dyr");Files.writeString(result,generated);return result;
    }
    private static void commands(Machine m,int profile,int step)throws Exception {
        if((profile==5||profile==6)&&step==400)m.getExciter().getClass().getMethod("setVuel",double.class).invoke(m.getExciter(),1.5);
        if((profile==5||profile==6)&&step==500)m.getExciter().getClass().getMethod("setVoel",double.class).invoke(m.getExciter(),0.0);
        if((profile==5||profile==6)&&step==700){m.getExciter().getClass().getMethod("clearVuel").invoke(m.getExciter());m.getExciter().getClass().getMethod("clearVoel").invoke(m.getExciter());}
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean longer,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(St1cExciter.class,m.getExciter());St1cData data=imported.getData();
        m.getControllerList().remove(imported);St1cModels.install(family?DynModelSelector.legacy().use("ST1C",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),data,m);assertEquals("ST1C",m.getExciter().getName());m.getExciter().getClass().getMethod("useNativeAlgebraicSampling").invoke(m.getExciter());if(family){var c=assertInstanceOf(St1cModels.Controller.class,m.getExciter());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(St1cExciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(longer?.00025:.0005);algo.setTotalSimuTimeSec(longer?1:.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,longer?.05:.2,.05),"Fault");
        if(profile==7)((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getExciter()).configureIntegrationStep(algo.getSimuStepSec());
        assertTrue(algo.initialization(),"initialization profile="+profile+" family="+family+" base="+base+" fault="+fault);if(profile==7){assertEquals(.0001,data.getTr());assertEquals(.0001,data.getTb());assertEquals(.0001,data.getTf());
            if(family){var c=(St1cModels.Controller)m.getExciter();for(int i:new int[]{com.interpss.dstab.controller.exc.st1c.St1cEquations.TR,com.interpss.dstab.controller.exc.st1c.St1cEquations.TB,com.interpss.dstab.controller.exc.st1c.St1cEquations.TB1,com.interpss.dstab.controller.exc.st1c.St1cEquations.TF})assertEquals(0,c.getFamily().store().p[i][c.getRow()]);assertEquals(.25,c.getFamily().store().p[com.interpss.dstab.controller.exc.st1c.St1cEquations.TA][c.getRow()]);}
            else{var c=(St1cExciter)m.getExciter();assertEquals(0,c.tr);assertEquals(0,c.tb);assertEquals(0,c.tb1);assertEquals(0,c.tf);assertEquals(.25,c.ta);}}
        var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));for(int k=0;k<(longer?4000:1000);k++){commands(m,profile,k);assertTrue(algo.solveDEqnStep(true),"step="+k+" time="+algo.getSimuTime()+" profile="+profile+" family="+family+" base="+base+" fault="+fault);samples.add(sample(m));}return samples;
    }
    private static final String[] VIEWS={"getSensedVoltage","getRateFeedback","getVoltageError","getLimitedVoltageError","getFirstGateOutput","getFirstLeadLagOutput","getSecondLeadLagOutput","getRegulatorOutput","getPreFieldSignal","getFieldLowerLimit","getFieldUpperLimit"};
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());m.getExciter().getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((key,value)->values.put("named."+key,value));for(String name:VIEWS)values.put(name,(double)m.getExciter().getClass().getMethod(name).invoke(m.getExciter()));values.put("reference",(double)m.getExciter().getClass().getMethod("getRefPoint").invoke(m.getExciter()));values.put("cached",m.getExciter().getClass().getField("outputSignal").getDouble(m.getExciter()));double[] raw=(double[])m.getExciter().getClass().getMethod("getStateSnapshot").invoke(m.getExciter());for(int i=0;i<5;i++)values.put("raw."+i,raw[i]);return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at){assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}}
    @Test void eightImportedProfilesKeepBothSolversFaultsCommandsAndAllStateViews(@TempDir Path dir)throws Exception {for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,profile,false,dir);same(expected,run(true,base,fault,profile,false,dir),"profile="+profile+"/base="+base+"/fault="+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-4,"fault moves field");}}}
    @Test void originalRecordKeepsOneSecondFaultsOnBothSolvers(@TempDir Path dir)throws Exception {for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,0,true,dir);assertEquals(4001,expected.size());same(expected,run(true,base,true,0,true,dir),"original/base="+base);}}
    @Test void catalogKeepsThreeSelectorsAndEighteenConstants(){var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ST1C").orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(21,entry.parameterCount());assertTrue(entry.recordSchema().accepts(21));assertFalse(entry.recordSchema().accepts(20));assertFalse(entry.recordSchema().accepts(22));}
}
