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
import com.interpss.dstab.controller.exc.ieee1968type1.Ieee1968Type1Exciter;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieeet1Models;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.RoundRotorMachine;

/** Four-block import, live/raw views, both solver trajectories and unchanged reference profiles. */
class JavaFirstIeeet1PortIntegrationTest {
    private static Path record(Path dir,int profile)throws Exception {
        String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_ieeet1.dyr"));
        var match=Pattern.compile("(?m)^1\\s+'IEEET1'[^\\r\\n]*").matcher(template);assertTrue(match.find());
        if(profile==0)return Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_ieeet1.dyr");
        double[] p={.125,2,.25,4,-4,1,.5,.125,.5,0,0,0,0,0};
        if(profile==2){p[0]=p[2]=0;}
        if(profile==3){p[0]=p[2]=p[8]=0;}
        if(profile==4){p[5]=0;p[10]=2;p[11]=.125;p[12]=3;p[13]=1./3;}
        if(profile==5)p=java.util.Arrays.copyOf(p,15);
        if(profile==5)p[14]=1;
        // A stable fast-time profile isolates correction without a stiff washout loop.
        if(profile==6){p[0]=p[2]=p[6]=p[8]=.0001;p[1]=.1;p[7]=0;}
        if(profile==7){p[3]=.75;p[4]=-.75;p[9]=1;}
        var row=new StringJoiner(" ","1 'IEEET1' '1' "," /");for(double value:p)row.add(Double.toString(value));
        Path result=dir.resolve("IEEET1-"+profile+".dyr");Files.writeString(result,match.replaceFirst(Matcher.quoteReplacement(row.toString())));return result;
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,int study,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        if(study!=2)loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(Ieee1968Type1Exciter.class,m.getExciter());var data=imported.getData();
        if(profile!=0){assertEquals(profile==4?0:1,data.getKe());assertEquals(profile==5?1:0,data.getSpdmlt());assertEquals(profile==6?.0001:.5,data.getTe());assertEquals(profile==3?0:profile==6?.0001:.5,data.getTf());}
        m.getControllerList().remove(imported);Ieeet1Models.install(family?DynModelSelector.legacy().use("IEEET1",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),data,m);
        if(family){var c=assertInstanceOf(Ieeet1Models.Controller.class,m.getExciter());assertEquals("IEEET1",c.getFamily().name());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(Ieee1968Type1Exciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double step=.0005,total=study==2?5:study==1?1:.5;
        algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(total);algo.setOutPutPerSteps(1);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        if(study==2){var outage=DStabObjectFactory.createDEvent("TripLine1","TripLine1",com.interpss.dstab.devent.DynamicSimuEventType.BRANCH_OUTAGE,net);outage.setStartTimeSec(1);outage.setDurationSec(999);outage.setPermanent(true);outage.setBranchDynamicEvent(DStabObjectFactory.createBranchOutageEvent(net.getBranch("Bus1","Bus2","1").getId(),net));net.addDynamicEvent(outage,"TripLine1");}
        else if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,study==1?.05:.2,.05),"Fault");
        if(profile==6)((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getExciter()).configureIntegrationStep(step);
        String at="IEEET1 profile="+profile+" family="+family+" base="+base+" study="+study+" fault="+fault;assertTrue(algo.initialization(),at);
        if(profile==6){assertEquals(.0001,data.getTe());assertEquals(step,(double)m.getExciter().getClass().getField("te").get(m.getExciter()));assertEquals(0,(double)m.getExciter().getClass().getField("tr").get(m.getExciter()));}
        double reference=(double)m.getExciter().getClass().getMethod("getRefPoint").invoke(m.getExciter());
        var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));for(int n=0;n<(int)Math.round(total/step);n++){if(profile==7&&(n==400||n==700))m.getExciter().setRefPoint(reference+(n==400?-.5:.25));assertTrue(algo.solveDEqnStep(true),at+" step="+n);samples.add(sample(m));}return samples;
    }
    private static final String[] VIEWS={"getSensedVoltage","getVoltageError","getRegulatorOutput","getFieldVoltageState","getSaturationFactor","getSaturationVoltage","getCombinedFieldFeedback","getRateFeedback","getRefPoint"};
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getExciter();var rotor=assertInstanceOf(RoundRotorMachine.class,m);
        Complex voltage=m.getDStabBus().getVoltage();Complex current=m.getIgen().subtract(voltage.multiply(m.getYgen()));Complex power=voltage.multiply(current.conjugate());
        var network=(BaseDStabNetwork<?,?>)m.getDStabBus().getNetwork();var reference=network.getMachine("Bus2-mach1");
        values.put("Bus2.angle",reference.getAngle());values.put("Bus2.speed",reference.getSpeed());values.put("Bus2.VT",network.getBus("Bus2").getVoltageMag());values.put("pMW",power.getReal()*100);values.put("qMvar",power.getImaginary()*100);
        values.put("eqp",rotor.getEq1());values.put("psiDp",rotor.getPsikd());values.put("psiQpp",rotor.getPsikq());values.put("edp",rotor.getEd1());values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());
        c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));var named=((ICMLStateProvider)c).getNamedStates();assertEquals(4,named.size());named.forEach((key,value)->values.put("raw."+key,value));
        for(String view:VIEWS)values.put(view,(double)c.getClass().getMethod(view).invoke(c));for(String field:new String[]{"ke","tr","ta","te","tf","kint","k","vrmax","vrmin","spdmlt"})values.put("effective."+field,c.getClass().getField(field).getDouble(c));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at) {
        assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}
    }
    @Test void eightImportedProfilesKeepBothSolversFaultsCommandsAndAllViews(@TempDir Path dir)throws Exception {
        for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,profile,0,dir);same(expected,run(true,base,fault,profile,0,dir),"IEEET1/"+profile+"/"+base+"/"+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-5,"fault/command moves field");}}
    }
    @Test void originalIndependentFaultProfileKeepsEveryChannelOnBothSolvers(@TempDir Path dir)throws Exception {
        for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,0,1,dir);assertEquals(2001,expected.size());same(expected,run(true,base,true,0,1,dir),"IEEET1 original fault/base="+base);}
    }
    @Test void originalAndesLineTripProfileKeepsFiveSecondsAndEveryChannel(@TempDir Path dir)throws Exception {
        for(boolean base:new boolean[]{false,true}){var expected=run(false,base,false,0,2,dir);assertEquals(10001,expected.size());same(expected,run(true,base,false,0,2,dir),"IEEET1 original line/base="+base);}
    }
    @Test void nativeCatalogKeepsFourteenAndFifteenConstantSchemas() {
        var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("IEEET1").orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(14,entry.parameterCount());assertTrue(entry.recordSchema().accepts(14));assertTrue(entry.recordSchema().accepts(15));assertFalse(entry.recordSchema().accepts(13));assertFalse(entry.recordSchema().accepts(16));
    }
}
