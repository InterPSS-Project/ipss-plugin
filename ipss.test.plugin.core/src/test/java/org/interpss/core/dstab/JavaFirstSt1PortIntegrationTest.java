package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.dstab.algo.DefaultDynamicSimulationSolver;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.cml.field.adapt.CMLControlBlock1stOrderAdapter;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1Exciter;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1ExciterData;
import com.interpss.dstab.controller.exc.ieee1981st1.Ieee1981St1Models;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1Exciter.LocalInputSampling;
import com.interpss.dstab.mach.Machine;

/** Native attachment, explicit typed selection and exact coupled port comparisons. */
class JavaFirstSt1PortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String[] BLOCKS={"trDelayBlock","filterBlock","filterBlock1","kaDelayBlock","washoutBlock"};
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean exst1,boolean fault,int profile,boolean held)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(exst1?"SMIB_v33_genrou_exst1.dyr":"SMIB_v33_genrou_esst1a.dyr"));
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");var source=assertInstanceOf(IEEE1981ST1Exciter.class,m.getExciter());var d=source.getData();
        assertEquals(exst1?IEEE1981ST1ExciterData.FieldVoltageLimitConvention.EXST1:IEEE1981ST1ExciterData.FieldVoltageLimitConvention.ESST1A,d.getFieldVoltageLimitConvention());assertEquals("ESST1A",source.getName());
        if(profile==1){d.setTr(.02);d.setTc(.125);d.setTb(.5);d.setTc1(.0625);d.setTb1(.25);d.setKa(2);d.setTa(.25);d.setKf(.125);d.setTf(.5);}
        if(profile==2){d.setTr(0);d.setTc(0);d.setTb(0);d.setTc1(0);d.setTb1(0);d.setTa(0);d.setTf(0);d.setKf(0);d.setKa(2);}
        if(profile==3){d.setUel(3);d.setVos(2);d.setKlr(.25);d.setIlr(.125);}
        if(profile==4){d.setTr(.0001);d.setTc1(.0625);d.setTb1(.25);}
        if(profile==5){d.setTr(.002);d.setKa(2);d.setTa(.25);d.setTc(.125);d.setTb(.5);d.setTc1(.0625);d.setTb1(.25);d.setKf(.125);d.setTf(.5);}
        var before=dataSignature(d);
        if(family){m.getControllerList().remove(source);var c=assertInstanceOf(Ieee1981St1Models.Controller.class,Ieee1981St1Models.install(DynModelSelector.legacy().use("IEEE1981ST1",DynModelSelector.Implementation.FAMILY),source.getId(),d,m));assertSame(d,c.getData());assertSame(c,m.getExciter());assertEquals(before,dataSignature(c.getData()));assertEquals(1,c.getFamily().size());assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);}
        if(profile==5){if(m.getExciter() instanceof IEEE1981ST1Exciter c){c.setModifiedEulerLocalIntegrationSteps(4);if(held)c.setModifiedEulerLocalInputSampling(LocalInputSampling.HELD_AT_INTERVAL_START);}else {var c=(Ieee1981St1Models.Controller)m.getExciter();c.setModifiedEulerLocalIntegrationSteps(4);if(held)c.setModifiedEulerLocalInputSampling(LocalInputSampling.HELD_AT_INTERVAL_START);}}
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double step=profile==5?.005:.0005,total=.08;algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(total);algo.setOutPutPerSteps(1);algo.setSimuOutputHandler(new StateMonitor());if(base)algo.setSolver(new DStabSolverImpl(algo));else if(profile==5)assertInstanceOf(DefaultDynamicSimulationSolver.class,algo.getSolver()).setStepSensitiveModelSubstepsEnabled(false);
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");
        assertTrue(algo.initialization());double reference=(double)m.getExciter().getClass().getMethod("getRefPoint").invoke(m.getExciter());var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<(int)Math.round(total/step);n++){if(n==5||n==40)m.getExciter().setRefPoint(reference+(n==5?.02:-.01));assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}return rows;
    }
    private static List<Double> dataSignature(IEEE1981ST1ExciterData d){return List.of((double)d.getUel(),(double)d.getVos(),d.getTr(),d.getVimax(),d.getVimin(),d.getTc(),d.getTb(),d.getTc1(),d.getTb1(),d.getKa(),d.getTa(),d.getVamax(),d.getVamin(),d.getVrmax(),d.getVrmin(),d.getKc(),d.getKf(),d.getTf(),d.getKlr(),d.getIlr());}
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getExciter();Complex voltage=m.getDStabBus().getVoltage(),current=m.getIgen().subtract(voltage.multiply(m.getYgen())),power=voltage.multiply(current.conjugate());
        values.put("pMW",power.getReal()*100);values.put("qMvar",power.getImaginary()*100);values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT.re",voltage.getReal());values.put("VT.im",voltage.getImaginary());
        c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));var named=((ICMLStateProvider)c).getNamedStates();assertEquals(5,named.size());named.forEach((key,value)->values.put("raw."+key,value));
        for(String name:List.of("getSensedVoltage","getVoltageErrorOutput","getLeadLagOutput","getLeadLag1Output","getRegulatorOutput","getRateFeedback","getPreFieldVoltageSignal"))values.put(name,(double)c.getClass().getMethod(name).invoke(c));
        if(c instanceof Ieee1981St1Models.Controller f){for(int i=0;i<5;i++){values.put("firstRate."+BLOCKS[i],f.getFamily().store().f0[i][f.getRow()]);values.put("input."+BLOCKS[i],f.getFamily().inputValue(f.getRow(),9+i));}}
        else {var nativeModel=(IEEE1981ST1Exciter)c;for(int i=0;i<5;i++){var b=(CMLControlBlock1stOrderAdapter)nativeModel.getNamedStateBlocks().get(BLOCKS[i]);values.put("firstRate."+BLOCKS[i],b.getDX_dt());values.put("input."+BLOCKS[i],b.getU());}}
        values.put("reference",(double)c.getClass().getMethod("getRefPoint").invoke(c));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b,String label) {
        assertEquals(a.size(),b.size(),label);for(int n=0;n<a.size();n++){assertEquals(a.get(n).keySet(),b.get(n).keySet());for(String key:a.get(n).keySet()){assertTrue(Double.isFinite(a.get(n).get(key)),label+"/"+key);assertEquals(a.get(n).get(key),b.get(n).get(key),label+"/"+n+"/"+key);}}
        double initial=a.get(0).get("Efd");assertTrue(a.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-5,label+" responds");
    }
    @Test void bothNativeConventionsKeepBothModifiedEulerSolversAndFaults()throws Exception {for(boolean exst1:new boolean[]{false,true})for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})same(run(false,base,exst1,fault,0,false),run(true,base,exst1,fault,0,false),"import/"+exst1+"/"+base+"/"+fault);}
    @Test void typedVariantsKeepReceivingAndCoupledControlHistory()throws Exception {for(int profile=1;profile<=4;profile++)for(boolean base:new boolean[]{false,true})for(boolean exst1:new boolean[]{false,true})same(run(false,base,exst1,true,profile,false),run(true,base,exst1,true,profile,false),"typed/"+profile+"/"+base+"/"+exst1);}
    @Test void explicitWholeControllerPoliciesKeepFaultFragments()throws Exception {for(boolean held:new boolean[]{false,true})for(boolean base:new boolean[]{false,true})same(run(false,base,false,true,5,held),run(true,base,false,true,5,held),"whole/"+held+"/"+base);}
    private static org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,boolean exst1,int profile,int count)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+(exst1?"SMIB_v33_genrou_exst1.dyr":"SMIB_v33_genrou_esst1a.dyr"));var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(IEEE1981ST1Exciter)m.getExciter();var d=source.getData();
        if(profile==1){d.setKf(.125);d.setTf(0);}if(profile==2){d.setTc1(.125);d.setTb1(0);}if(profile==3){d.setVimax(-1);d.setVimin(1);}
        if(family){m.getControllerList().remove(source);Ieee1981St1Models.install(DynModelSelector.legacy().use("IEEE1981ST1",DynModelSelector.Implementation.FAMILY),source.getId(),d,m);}if(profile==4)m.getExciter().setStatus(false);
        var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->count);assertEquals(1,report.checkedModels().get("IEEE1981ST1Exciter"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;
    }
    @Test void validationRetainsNativeErrorsWarningsActivityAndLocalStepPolicy()throws Exception {
        for(boolean exst1:new boolean[]{false,true})for(int profile=0;profile<5;profile++)for(int count:new int[]{1,4}) {
            var nativeReport=validation(false,exst1,profile,count);var familyReport=validation(true,exst1,profile,count);assertEquals(nativeReport,familyReport);
            if(profile==1){assertTrue(familyReport.issues().stream().anyMatch(issue->issue.parameter().equals("Tf")&&issue.severity()==org.interpss.dstab.validation.DynamicParameterValidator.Severity.ERROR));assertThrows(IllegalArgumentException.class,familyReport::requireNoErrors);}
        }
    }
    private static final class ObservedSt1 extends IEEE1981ST1Exciter {
        int dataReads;
        ObservedSt1(){super("Observed","ESST1A","IEEE");}
        @Override public IEEE1981ST1ExciterData getData(){dataReads++;return super.getData();}
    }
    @Test void validationPreservesNativeSubtypeIdentityAndReadsItsDataOnce()throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_esst1a.dyr");var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");m.getControllerList().remove(m.getExciter());var source=new ObservedSt1();source.setMachine(m);
        var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->4);assertEquals(1,source.dataReads);assertEquals(1,report.checkedModels().get("ObservedSt1"));assertFalse(report.checkedModels().containsKey("IEEE1981ST1Exciter"));assertFalse(report.uncoveredModels().containsKey("ObservedSt1"));
    }
    @Test void nativeSchemasRetainTheirSeparateCardinalities(){assertEquals(20,DynamicModelCatalog.find("ESST1A").orElseThrow().parameterCount());assertEquals(12,DynamicModelCatalog.find("EXST1").orElseThrow().parameterCount());}
}
