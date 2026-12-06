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
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.exc.ieee2005st3a.IEEE2005ST3AExciter;
import com.interpss.dstab.controller.exc.ieee2005st3a.Esst3aModels;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.RoundRotorMachine;

/** Exact native-schema import and both retained solvers, with raw memories and original fault profile. */
class JavaFirstEsst3aPortIntegrationTest {
    private static Path record(Path dir,int profile)throws Exception {
        Path original=Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_esst3a.dyr");
        if(profile==0)return original;
        String template=Files.readString(original);var match=Pattern.compile("(?m)^1\\s+'ESST3A'[^\\r\\n]*").matcher(template);assertTrue(match.find());
        double[] p={.125,4,-4,2,.125,.5,2,.25,4,-4,.25,1,0,4,0,0,4,0,.5,4,-4};
        if(profile==2){p[0]=p[5]=0;}
        if(profile==3)p[7]=0;
        if(profile==4)p[18]=0;
        if(profile==5){p[11]=2;p[12]=1;p[14]=.125;p[15]=.25;p[17]=15;}
        if(profile==6){p[0]=p[5]=p[7]=p[18]=.0001;}
        if(profile==7){p[1]=.125;p[2]=-.125;p[8]=.125;p[9]=-.125;p[19]=.125;p[20]=-.125;}
        var row=new StringJoiner(" ","1 'ESST3A' '1' "," /");for(double value:p)row.add(Double.toString(value));
        Path result=dir.resolve("ESST3A-"+profile+".dyr");Files.writeString(result,match.replaceFirst(Matcher.quoteReplacement(row.toString())));return result;
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean originalStudy,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(IEEE2005ST3AExciter.class,m.getExciter());var data=imported.getData();
        if(profile!=0){assertEquals(2,data.getKa());assertEquals(2,data.getKm());assertEquals(profile==6?.0001:profile==4?0:.5,data.getTm());assertEquals(profile==5?15:0,data.getAngKp());}
        m.getControllerList().remove(imported);Esst3aModels.install(family?DynModelSelector.legacy().use("ESST3A",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),data,m);
        if(family){var c=assertInstanceOf(Esst3aModels.Controller.class,m.getExciter());assertEquals("ESST3A",c.getFamily().name());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(IEEE2005ST3AExciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double step=.00025,total=originalStudy?1:.5;
        algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(total);algo.setOutPutPerSteps(1);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,originalStudy?.05:.2,.05),"Fault");
        if(profile==6)((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getExciter()).configureIntegrationStep(step);
        String at="ESST3A profile="+profile+" family="+family+" base="+base+" fault="+fault;assertTrue(algo.initialization(),at);
        if(profile==6){assertEquals(.0001,data.getTm());assertEquals(0,m.getExciter().getClass().getField("tm").getDouble(m.getExciter()));assertEquals(0,m.getExciter().getClass().getField("tr").getDouble(m.getExciter()));}
        double reference=(double)m.getExciter().getClass().getMethod("getRefPoint").invoke(m.getExciter());
        var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));
        for(int n=0;n<(int)Math.round(total/step);n++){
            if(profile==7&&(n==400||n==700)){m.getExciter().setRefPoint(reference+(n==400?-.5:.25));m.getExciter().getClass().getMethod("setVuel",double.class).invoke(m.getExciter(),n==400?.5:.75);}
            assertTrue(algo.solveDEqnStep(true),at+" step="+n);samples.add(sample(m));
        }
        return samples;
    }
    private static final String[] VIEWS={"getSensedVoltage","getLimitedInput","getHighValueInput","getLeadLagOutput","getRegulatorOutput","getFeedbackVoltage","getInnerRegulatorOutput","getBridgeVoltage","getCompoundSourceVoltage","getRefPoint","getVuel"};
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getExciter();var rotor=assertInstanceOf(RoundRotorMachine.class,m);
        Complex voltage=m.getDStabBus().getVoltage(),current=m.getIgen().subtract(voltage.multiply(m.getYgen())),power=voltage.multiply(current.conjugate());
        var network=(BaseDStabNetwork<?,?>)m.getDStabBus().getNetwork();var reference=network.getMachine("Bus2-mach1");
        values.put("Bus2.angle",reference.getAngle());values.put("Bus2.speed",reference.getSpeed());values.put("Bus2.VT",network.getBus("Bus2").getVoltageMag());values.put("pMW",power.getReal()*100);values.put("qMvar",power.getImaginary()*100);
        values.put("eqp",rotor.getEq1());values.put("psiDp",rotor.getPsikd());values.put("psiQpp",rotor.getPsikq());values.put("edp",rotor.getEd1());values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());
        c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));assertTrue(((ICMLStateProvider)c).getNamedStates().isEmpty());
        double[] raw=(double[])c.getClass().getMethod("getStateSnapshot").invoke(c);assertEquals(4,raw.length);for(int k=0;k<4;k++)values.put("raw."+k,raw[k]);
        for(String view:VIEWS)values.put(view,(double)c.getClass().getMethod(view).invoke(c));
        for(String field:new String[]{"tr","vimax","vimin","km","tc","tb","ka","ta","vrmax","vrmin","kg","kp","ki","vbmax","kc","xl","vgmax","angKp_deg","tm","vmmax","vmmin","reference","outputSignal"})values.put("effective."+field,c.getClass().getField(field).getDouble(c));
        return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at) {
        assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}
    }
    @Test void eightImportedProfilesKeepBothSolversFaultCommandsRawAndLiveViews(@TempDir Path dir)throws Exception {
        for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){
            var expected=run(false,base,fault,profile,false,dir);same(expected,run(true,base,fault,profile,false,dir),"ESST3A/"+profile+"/"+base+"/"+fault);
            if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-5,"fault/command moves field");}
        }
    }
    @Test void originalIndependentFaultProfileKeepsEveryChannelOnBothSolvers(@TempDir Path dir)throws Exception {
        for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,0,true,dir);assertEquals(4001,expected.size());same(expected,run(true,base,true,0,true,dir),"ESST3A original fault/base="+base);}
    }
    @Test void nativeCatalogKeepsExactTwentyOneConstantsAndRejectsTheUnrelatedAlias() {
        var e=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("ESST3A").orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,e.supportStatus());assertEquals(21,e.parameterCount());assertTrue(e.recordSchema().accepts(21));assertFalse(e.recordSchema().accepts(20));assertFalse(e.recordSchema().accepts(22));assertFalse(org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("EXST3A").isPresent());
    }
}
