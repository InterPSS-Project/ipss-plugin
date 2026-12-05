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
import java.util.regex.Pattern;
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
import com.interpss.dstab.controller.exc.ac7b.Ac7bData;
import com.interpss.dstab.controller.exc.ac7b.Ac7bEquations;
import com.interpss.dstab.controller.exc.ac7b.Ac7bExciter;
import com.interpss.dstab.controller.exc.ac7b.Ac7bModels;
import com.interpss.dstab.mach.Machine;

/** Real native/reordered records, both retained solvers, raw memories and native empty semantic map. */
class JavaFirstAc7bPortIntegrationTest {
    private static Path record(Path dir,String dialect,int profile)throws Exception {
        String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_ac7b.dyr"));
        var pattern=Pattern.compile("(?m)^1\\s+'AC7B'[^\\r\\n]*");var match=pattern.matcher(template);assertTrue(match.find());
        double[] p={.125,2,.5,.125,.25,4,-4,2,.5,4,-4,0,0,.25,.125,.0625,.5,0,.5,1,.5,5,-1,0,0,0,0};
        if(profile==0){String[] tokens=match.group().replaceFirst("^1\\s+'AC7B'\\s+\\S+\\s+","").replace("/","").strip().split("\\s+");assertEquals(27,tokens.length);for(int i=0;i<27;i++)p[i]=Double.parseDouble(tokens[i]);}
        if(profile==2)p[0]=p[4]=p[16]=p[20]=0;
        if(profile==3)p[8]=0;
        if(profile==4){p[11]=2;p[17]=.25;p[23]=2;p[24]=.2;p[25]=4;p[26]=.45;}
        if(profile==5){p[5]=.75;p[6]=-.75;p[9]=1;p[10]=-1;p[12]=.25;}
        if(profile==6){p[0]=p[4]=p[16]=p[20]=.0001;p[3]=p[15]=0;}
        var row=new StringJoiner(" ","1 '"+dialect+"' '1' "," /");
        if(dialect.equals("AC7B")){assertEquals(27,p.length);for(double value:p)row.add(Double.toString(value));}
        else{int[] order={0,1,2,3,4,5,6,7,8,9,10,11,12,20,21,22,19,17,18,13,14,15,16,23,24,25,26};assertEquals(27,order.length);for(int i:order)row.add(Double.toString(p[i]));row.add(profile==4?"1":"0");}
        String generated=match.replaceFirst(Matcher.quoteReplacement(row.toString()));Path result=dir.resolve(dialect+"-"+profile+".dyr");Files.writeString(result,generated);return result;
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,String dialect,int profile,boolean longer,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,dialect,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(Ac7bExciter.class,m.getExciter());Ac7bData data=imported.getData();assertEquals(dialect,imported.getModelName());if(profile!=0){assertEquals(profile==2?0:profile==6?.0001:.5,data.getTf(),"entered TF "+dialect);assertEquals(profile==6?0:.0625,data.getKf3(),"entered KF3 "+dialect);assertEquals(.25,data.getKf1());assertEquals(.125,data.getKf2());assertEquals(profile==4?.25:0,data.getKc());assertEquals(.5,data.getKd());assertEquals(dialect.equals("ESAC7B")&&profile==4?1:0,data.getSpdmlt());}
        // Explicit typed speed extension, never an extra native AC7B record field.
        if(profile==7)data.setSpdmlt(1);
        m.getControllerList().remove(imported);Ac7bModels.install(family?DynModelSelector.legacy().use(dialect,DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),dialect,data,m);
        if(family){var c=assertInstanceOf(Ac7bModels.Controller.class,m.getExciter());assertEquals(dialect,c.getFamily().name());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(Ac7bExciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(longer?.00025:.0005);algo.setTotalSimuTimeSec(longer?1:.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,longer?.05:.2,.05),"Fault");
        if(profile==6)((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getExciter()).configureIntegrationStep(algo.getSimuStepSec());
        String at=dialect+" profile="+profile+" family="+family+" base="+base+" fault="+fault;assertTrue(algo.initialization(),at);
        if(profile==6){assertEquals(.0001,data.getTe());if(family){var c=(Ac7bModels.Controller)m.getExciter();for(int k:new int[]{Ac7bEquations.TR,Ac7bEquations.TDR})assertEquals(0,c.getFamily().store().p[k][c.getRow()]);for(int k:new int[]{Ac7bEquations.TF,Ac7bEquations.TE})assertEquals(algo.getSimuStepSec(),c.getFamily().store().p[k][c.getRow()]);}else{var c=(Ac7bExciter)m.getExciter();assertEquals(0,c.tr);assertEquals(0,c.tdr);assertEquals(algo.getSimuStepSec(),c.tf);assertEquals(algo.getSimuStepSec(),c.te);}}
        var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));for(int k=0;k<(longer?4000:1000);k++){if(profile==5&&(k==400||k==700))m.getExciter().getClass().getMethod("setVuel",double.class).invoke(m.getExciter(),k==400?.5:0);assertTrue(algo.solveDEqnStep(true),at+" step="+k);samples.add(sample(m));}return samples;
    }
    private static final String[] VIEWS={"getSensedVoltage","getPidDerivativeOutput","getFieldCurrentSignal","getRateFeedback","getPidOutput","getPiOutput","getRegulatorOutput","getInternalFieldVoltage","getPidIntegralState"};
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getExciter();values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));assertTrue(((ICMLStateProvider)c).getNamedStates().isEmpty());
        for(String view:VIEWS)values.put(view,(double)c.getClass().getMethod(view).invoke(c));values.put("reference",(double)c.getClass().getMethod("getRefPoint").invoke(c));values.put("cached",c.getClass().getField("outputSignal").getDouble(c));
        double[] raw;if(c instanceof Ac7bModels.Controller controller)raw=controller.getStateSnapshot();else{var field=Ac7bExciter.class.getDeclaredField("active");field.setAccessible(true);raw=((double[])field.get(c)).clone();}for(int i=0;i<6;i++)values.put("raw."+i,raw[i]);return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at) {
        assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}
    }
    @Test void eightProfilesBothDialectsKeepBothSolversFaultsCommandsAndAllViews(@TempDir Path dir)throws Exception {
        for(String dialect:new String[]{"AC7B","ESAC7B"})for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,dialect,profile,false,dir);same(expected,run(true,base,fault,dialect,profile,false,dir),dialect+"/"+profile+"/"+base+"/"+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-4,"fault moves field");}}
    }
    @Test void originalConstantsKeepOneSecondFaultsForBothDialectsAndSolvers(@TempDir Path dir)throws Exception {
        for(String dialect:new String[]{"AC7B","ESAC7B"})for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,dialect,0,true,dir);assertEquals(4001,expected.size());same(expected,run(true,base,true,dialect,0,true,dir),dialect+" original/base="+base);}
    }
    @Test void catalogKeepsPrimaryAndReorderedRecordLengths() {
        var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("AC7B").orElseThrow();assertSame(entry,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ESAC7B").orElseThrow());assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(27,entry.parameterCount());assertTrue(entry.recordSchema().accepts(27));assertTrue(entry.recordSchema().accepts(28));assertFalse(entry.recordSchema().accepts(26));assertFalse(entry.recordSchema().accepts(29));
    }
}
