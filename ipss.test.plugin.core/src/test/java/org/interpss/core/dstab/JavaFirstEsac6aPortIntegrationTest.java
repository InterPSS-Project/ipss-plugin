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
import com.interpss.dstab.controller.exc.esac6a.Esac6aData;
import com.interpss.dstab.controller.exc.esac6a.Esac6aExciter;
import com.interpss.dstab.controller.exc.esac6a.Esac6aModels;
import com.interpss.dstab.mach.Machine;

/** Exact native records, both retained solvers and native raw/live/cache views. */
class JavaFirstEsac6aPortIntegrationTest {
    private static Path record(Path dir,int profile)throws Exception {
        String basename="SMIB_v33_genrou_esac6a.dyr";String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB",basename));
        if(profile==0){Path result=dir.resolve(basename);Files.writeString(result,template);return result;}
        double[] p={.02,20,.1,.02,.4,.1,10,-10,10,-10,.4,.5,.2,5,.3,.1,.05,.1,1,3,.05,4,.1};
        if(profile==2)p[0]=p[2]=p[4]=p[14]=0;
        if(profile==3){p[16]=.2;p[17]=.25;p[19]=2;p[20]=.25;p[21]=8;p[22]=.390625;}
        if(profile==4){p[6]=2;p[7]=-2;p[8]=1;p[9]=-1;}
        if(profile==5){p[2]=0;p[14]=0;}
        if(profile==6){p[4]=0;p[0]=0;}
        // The preparation profile supplies its step explicitly on both retained solvers.
        if(profile==7){p[0]=.0001;p[10]=.0001;}
        var row=new StringJoiner(" ","1 'ESAC6A' '1' "," /\n");for(double value:p)row.add(Double.toString(value));String generated=template.replaceFirst("(?m)^1\\s+'ESAC6A'[^\\r\\n]*",Matcher.quoteReplacement(row.toString().stripTrailing()));assertNotEquals(template,generated);
        Path result=dir.resolve("esac6a-"+profile+".dyr");Files.writeString(result,generated);return result;
    }
    private static void commands(Machine m,int profile,int step)throws Exception {
        if(profile==6&&step==400)m.getExciter().getClass().getMethod("setVuel",double.class).invoke(m.getExciter(),.03);
        if(profile==6&&step==700)m.getExciter().getClass().getMethod("setVuel",double.class).invoke(m.getExciter(),0.0);
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean longer,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(Esac6aExciter.class,m.getExciter());Esac6aData data=imported.getData();if(profile==1)data.setSpdmlt(1);
        m.getControllerList().remove(imported);Esac6aModels.install(family?DynModelSelector.legacy().use("ESAC6A",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),data,m);assertEquals("ESAC6A",m.getExciter().getName());if(family){var c=assertInstanceOf(Esac6aModels.Controller.class,m.getExciter());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(Esac6aExciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(longer?.00025:.0005);algo.setTotalSimuTimeSec(longer?1:.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,longer?.05:.2,.05),"Fault");
        if(profile==7)((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getExciter()).configureIntegrationStep(algo.getSimuStepSec());
        assertTrue(algo.initialization(),"initialization profile="+profile+" family="+family+" base="+base+" fault="+fault);if(profile==7){assertEquals(.0001,data.getTr());assertEquals(.0001,data.getTe());if(family){var c=(Esac6aModels.Controller)m.getExciter();assertEquals(0,c.getFamily().store().p[com.interpss.dstab.controller.exc.esac6a.Esac6aEquations.TR][c.getRow()]);assertEquals(algo.getSimuStepSec(),c.getFamily().store().p[com.interpss.dstab.controller.exc.esac6a.Esac6aEquations.TE][c.getRow()]);}else{assertEquals(0,((Esac6aExciter)m.getExciter()).tr);assertEquals(algo.getSimuStepSec(),((Esac6aExciter)m.getExciter()).te);}}var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));for(int k=0;k<(longer?4000:1000);k++){commands(m,profile,k);assertTrue(algo.solveDEqnStep(true),"step="+k+" time="+algo.getSimuTime()+" profile="+profile+" family="+family+" base="+base+" fault="+fault);samples.add(sample(m));}return samples;
    }
    private static final String[] VIEWS={"getSensedVoltage","getInternalFieldVoltage","getTaOutput","getVaOutput","getFieldFeedback","getVhOutput","getFeedbackOutput","getRegulatorOutput"};
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());m.getExciter().getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((key,value)->values.put("named."+key,value));for(String name:VIEWS)values.put(name,(double)m.getExciter().getClass().getMethod(name).invoke(m.getExciter()));values.put("reference",(double)m.getExciter().getClass().getMethod("getRefPoint").invoke(m.getExciter()));values.put("cached",m.getExciter().getClass().getField("outputSignal").getDouble(m.getExciter()));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at){assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}}
    @Test void eightImportedProfilesKeepBothSolversFaultsCommandsAndAllStateViews(@TempDir Path dir)throws Exception {for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,profile,false,dir);same(expected,run(true,base,fault,profile,false,dir),"profile="+profile+"/base="+base+"/fault="+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-4,"fault moves field");}}}
    @Test void originalRecordKeepsOneSecondFaultsOnBothSolvers(@TempDir Path dir)throws Exception {for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,0,true,dir);assertEquals(4001,expected.size());same(expected,run(true,base,true,0,true,dir),"original/base="+base);}}
    @Test void catalogKeepsTwentyThreeNativeFieldsAndTypedOnlySpeed(){var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ESAC6A").orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(23,entry.parameterCount());assertTrue(entry.recordSchema().accepts(23));assertFalse(entry.recordSchema().accepts(24));}
}
