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
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.exc.rexsys.RexsysData;
import com.interpss.dstab.controller.exc.rexsys.RexsysEquations;
import com.interpss.dstab.controller.exc.rexsys.RexsysExciter;
import com.interpss.dstab.controller.exc.rexsys.RexsysModels;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.RoundRotorMachine;

/** Native 31-field import, ten raw coordinates, live views and both retained solver trajectories. */
class JavaFirstRexsysPortIntegrationTest {
    private static Path record(Path dir,int profile)throws Exception {
        String template=Files.readString(Path.of("testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_rexsys_independent.dyr"));
        var pattern=Pattern.compile("(?m)^1\\s+'REXSYS'[^\\r\\n]*");var match=pattern.matcher(template);assertTrue(match.find());
        double[] p={.125,2,.5,4,.25,.5,.125,.25,.0625,4,-4,.125,.5,.125,.25,1,2,.5,.5,4,-4,.5,1,.5,0,.5,0,0,0,0,0};assertEquals(31,p.length);
        if(profile==0){String[] tokens=match.group().replaceFirst("^1\\s+'REXSYS'\\s+\\S+\\s+","").replace("/","").strip().split("\\s+");assertEquals(31,tokens.length);for(int i=0;i<31;i++)p[i]=Double.parseDouble(tokens[i]);}
        if(profile==2){p[15]=0;p[0]=p[4]=p[5]=p[7]=p[18]=0;}
        if(profile==3)p[15]=2;
        if(profile==4){p[2]=p[17]=0;p[24]=.25;p[26]=2;p[27]=.2;p[28]=4;p[29]=.45;}
        if(profile==5){p[30]=1;p[9]=.75;p[10]=-.75;p[19]=1;p[20]=-1;}
        if(profile==6){p[0]=p[4]=p[5]=p[7]=p[12]=p[14]=p[18]=p[23]=.0001;}
        if(profile==7){p[15]=0;p[4]=p[11]=p[12]=p[14]=0;}
        var row=new StringJoiner(" ","1 'REXSYS' '1' "," /");for(double value:p)row.add(Double.toString(value));
        Path result=dir.resolve("REXSYS-"+profile+".dyr");Files.writeString(result,match.replaceFirst(Matcher.quoteReplacement(row.toString())));return result;
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean longer,Path dir)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw",record(dir,profile).toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var imported=assertInstanceOf(RexsysExciter.class,m.getExciter());RexsysData data=imported.getData();
        if(profile!=0){assertEquals(profile==2||profile==7?0:profile==3?2:1,data.getFbf());assertEquals(profile==5?1:0,data.getFlimf());assertEquals(profile==4?0:.5,data.getKvi());assertEquals(profile==4?0:.5,data.getKii());assertEquals(profile==4?.25:0,data.getKc());assertEquals(profile==6?.0001:.5,data.getTe());assertEquals(profile==7?0:.125,data.getKf());}
        m.getControllerList().remove(imported);RexsysModels.install(family?DynModelSelector.legacy().use("REXSYS",DynModelSelector.Implementation.FAMILY):DynModelSelector.legacy(),imported.getId(),data,m);
        if(family){var c=assertInstanceOf(RexsysModels.Controller.class,m.getExciter());assertEquals("REXSYS",c.getFamily().name());assertEquals(1,c.getFamily().size());assertSame(data,c.getData());}else assertInstanceOf(RexsysExciter.class,m.getExciter());
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(longer?.00025:.0005);algo.setTotalSimuTimeSec(longer?1:.5);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,longer?.05:.2,.05),"Fault");
        if(profile==6)((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getExciter()).configureIntegrationStep(algo.getSimuStepSec());
        String at="REXSYS profile="+profile+" family="+family+" base="+base+" fault="+fault;assertTrue(algo.initialization(),at);
        if(profile==6){assertEquals(.0001,data.getTe());if(family){var c=(RexsysModels.Controller)m.getExciter();for(int k:new int[]{RexsysEquations.TR,RexsysEquations.TA,RexsysEquations.TB1,RexsysEquations.TB2,RexsysEquations.TF,RexsysEquations.TF2})assertEquals(0,c.getFamily().store().p[k][c.getRow()]);for(int k:new int[]{RexsysEquations.TP,RexsysEquations.TE})assertEquals(algo.getSimuStepSec(),c.getFamily().store().p[k][c.getRow()]);}else{var c=(RexsysExciter)m.getExciter();assertEquals(0,c.tr);assertEquals(0,c.ta);assertEquals(0,c.tb1);assertEquals(0,c.tb2);assertEquals(0,c.tf);assertEquals(0,c.tf2);assertEquals(algo.getSimuStepSec(),c.tp);assertEquals(algo.getSimuStepSec(),c.te);}}
        var samples=new ArrayList<Map<String,Double>>();samples.add(sample(m));for(int n=0;n<(longer?4000:1000);n++){if(profile==5&&(n==400||n==700))m.getExciter().setRefPoint(n==400?1.5:1);assertTrue(algo.solveDEqnStep(true),at+" step="+n);samples.add(sample(m));}return samples;
    }
    private static final String[] VIEWS={"getInternalFieldVoltage","getVoltagePiIntegralState","getCurrentPiIntegralState","getSensedVoltage","getVoltageErrorInput","getVoltagePiOutput","getFirstVoltageLeadLagOutput","getSecondVoltageLeadLagOutput","getFeedbackWashoutOutput","getFeedbackLeadLagOutput","getRegulatorOutput","getCurrentPiOutput","getBridgeOutput"};
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getExciter();
        var rotor=assertInstanceOf(RoundRotorMachine.class,m);Complex voltage=m.getDStabBus().getVoltage();Complex current=m.getIgen().subtract(voltage.multiply(m.getYgen()));Complex power=voltage.multiply(current.conjugate());
        var network=(BaseDStabNetwork<?,?>)m.getDStabBus().getNetwork();var referenceMachine=network.getMachine("Bus2-mach1");values.put("Bus2.angle",referenceMachine.getAngle());values.put("Bus2.speed",referenceMachine.getSpeed());values.put("Bus2.VT",network.getBus("Bus2").getVoltageMag());values.put("pMW",power.getReal()*100);values.put("qMvar",power.getImaginary()*100);values.put("eqp",rotor.getEq1());values.put("psiDp",rotor.getPsikd());values.put("psiQpp",rotor.getPsikq());values.put("edp",rotor.getEd1());
        values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));assertTrue(((ICMLStateProvider)c).getNamedStates().isEmpty());
        for(String view:VIEWS)values.put(view,(double)c.getClass().getMethod(view).invoke(c));values.put("reference",(double)c.getClass().getMethod("getRefPoint").invoke(c));values.put("cached",c.getClass().getField("outputSignal").getDouble(c));
        double[] raw;if(c instanceof RexsysModels.Controller controller)raw=controller.getStateSnapshot();else{var field=RexsysExciter.class.getDeclaredField("active");field.setAccessible(true);raw=((double[])field.get(c)).clone();}for(int i=0;i<10;i++)values.put("raw."+i,raw[i]);return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> expected,List<Map<String,Double>> actual,String at) {
        assertEquals(expected.size(),actual.size(),at);for(int row=0;row<expected.size();row++){assertEquals(expected.get(row).keySet(),actual.get(row).keySet(),at);for(String key:expected.get(row).keySet()){double value=expected.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,actual.get(row).get(key),at+" row="+row+" "+key);}}
    }
    @Test void eightNativeProfilesKeepBothSolversFaultsCommandsAndAllViews(@TempDir Path dir)throws Exception {
        for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,profile,false,dir);same(expected,run(true,base,fault,profile,false,dir),"REXSYS/"+profile+"/"+base+"/"+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-4,"fault moves field");}}
    }
    @Test void independentReferenceProfileKeepsOneSecondFaultTrajectoryOnBothSolvers(@TempDir Path dir)throws Exception {
        for(boolean base:new boolean[]{false,true}){var expected=run(false,base,true,0,true,dir);assertEquals(4001,expected.size());same(expected,run(true,base,true,0,true,dir),"REXSYS original/base="+base);}
    }
    @Test void nativeCatalogRetainsExactlyThirtyOneConstantsAndNoInventedAlias() {
        var entry=org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("REXSYS").orElseThrow();assertEquals(org.interpss.fadapter.psse.dyr.DynamicModelSupportStatus.LOADABLE,entry.supportStatus());assertEquals(31,entry.parameterCount());assertTrue(entry.recordSchema().accepts(31));assertFalse(entry.recordSchema().accepts(30));assertFalse(entry.recordSchema().accepts(32));assertTrue(org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("REXSY1").isEmpty());
    }
}
