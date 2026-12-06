package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tEquations.Convention;
import com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tEquations.Data;
import com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tGovernor;
import com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tModels;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.mach.Machine;

/** Existing 33-value import, explicit family attachment, both conventions and covered validation. */
class JavaFirstUrgs3tPortIntegrationTest {
    private static final Path CASE=Path.of("testData/adpter/psse/v33/HspModels");
    @TempDir Path temporary;
    private static double[] constants(int profile){
        double[] c={.05,.1,.2,.5,1,2,1.2,0,0,0,99,99,1,99,0,1,0,0,0,0,0,1,1,0,0,0,0,0,0,0,0,0,100};
        if(profile==1){c[14]=.3;c[15]=1.2;c[29]=1.3;c[30]=.03;c[31]=.12;}
        if(profile==2){c[16]=.0001;c[17]=.00005;c[18]=.001;}
        if(profile==3){c[32]=80;c[9]=.1;c[8]=.3;}
        if(profile==4){c[6]=.4;c[7]=.1;c[10]=.1;c[11]=.001;c[13]=.03;c[4]=.51;}
        return c;
    }
    private com.interpss.simu.SimuContext load(boolean family,boolean diagram,int profile)throws Exception{
        IpssCorePlugin.init();IpssCorePlugin.configureSparseSolver("java-klu");
        String machine=Files.readAllLines(CASE.resolve("hyg3u1-1.dyr")).getFirst();var record=new StringBuilder(machine).append("\n1 'URGS3T' '1' ");for(double c:constants(profile))record.append(c).append(' ');record.append("/\n2 'GENCLS' '1' 99999 0 /\n");
        Path input=Files.createTempFile(temporary,"urgs3t-",".dyr");Files.writeString(input,record);
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(CASE.resolve("network.raw").toString(),input.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var m=context.getDStabilityNet().getMachine("Bus1-mach1");var nativeModel=assertInstanceOf(Urgs3tGovernor.class,m.getGovernor());assertArrayEquals(constants(profile),nativeModel.getConstants());assertEquals(Urgs3tGovernor.RuntimeConvention.SOURCE_RECORD,nativeModel.getRuntimeConvention());
        if(family||diagram){m.getControllerList().remove(nativeModel);var selector=DynModelSelector.legacy();if(family)selector.use("URGS3T",DynModelSelector.Implementation.FAMILY);Urgs3tModels.install(selector,nativeModel.getId(),new Data(nativeModel.getConstants(),diagram?Convention.PUBLISHED_DIAGRAM:Convention.SOURCE_RECORD),m);}
        return context;
    }
    private List<Map<String,Double>> run(boolean family,boolean diagram,boolean otherSolver,boolean fault,int profile,boolean companion)throws Exception{
        var context=load(family,diagram,profile);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(companion){var d=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05);new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",d);}
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.04);algo.setSimuOutputHandler(new StateMonitor());if(otherSolver)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.012,.008),"Fault");assertTrue(algo.initialization());
        double reference=(double)m.getGovernor().getClass().getMethod("getRefPoint").invoke(m.getGovernor());var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<80;n++){if(n==5||n==40)m.getGovernor().setRefPoint(reference+(n==5?.02:-.01));assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}return rows;
    }
    private static Map<String,Double> sample(Machine m)throws Exception{
        var values=new LinkedHashMap<String,Double>();values.put("Pm",m.getPm());values.put("Efd",m.getEfd());values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Pe",m.getPe());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());
        var c=m.getGovernor();((ICMLStateProvider)c).getNamedStates().forEach((key,value)->values.put("named."+key,value));var observed=(IntegrationStateAccess)c;observed.getIntegrationStates().forEach((key,value)->values.put("raw."+key,value));observed.getIntegrationHistories().forEach((key,value)->values.put("history."+key,value));var monitor=observed.getStateDerivativeSnapshot();monitor.evaluationStates().forEach((key,value)->values.put("evaluation."+key,value));monitor.rates().forEach((key,value)->values.put("rate."+key,value));
        for(String method:new String[]{"readPublishedVariables","readPublishedStates"}){double[] point=new double[5];c.getClass().getMethod(method,double[].class,int.class).invoke(c,point,0);for(int i=0;i<5;i++)values.put(method+"."+i,point[i]);}
        for(var d:m.getDStabBus().getDynamicBusDeviceList())if(d instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((key,value)->values.put("LCFB1."+key,value));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b){assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i),b.get(i),"sample="+i);}
    @Test void recordAndDefaultImportKeepThirtyThreeValuesAndSourceConvention()throws Exception{assertEquals(33,DynamicModelCatalog.find("URGS3T").orElseThrow().parameterCount());load(false,false,0);}
    @Test void bothConventionsAndSolversMatchFlatAndFaultedImportedTrajectories()throws Exception{for(boolean diagram:new boolean[]{false,true})for(boolean other:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})same(run(false,diagram,other,fault,0,false),run(true,diagram,other,fault,0,false));}
    @Test void leadLagDeadbandRatingAndEnteredLimitVariantsRetainEveryObservedHistory()throws Exception{for(int profile=1;profile<=4;profile++)for(boolean other:new boolean[]{false,true})same(run(false,false,other,true,profile,false),run(true,false,other,true,profile,false));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,boolean diagram,int profile)throws Exception{
        var context=load(family,diagram,profile%5);var net=context.getDStabilityNet();if(profile==5)net.getMachine("Bus1-mach1").getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(1,report.checkedModels().get("Urgs3tGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;
    }
    @Test void validationPreservesCoveredIdentityConventionSpecificPolesAndInactivePolicy()throws Exception{for(boolean diagram:new boolean[]{false,true})for(int p=0;p<6;p++)assertEquals(validation(false,diagram,p),validation(true,diagram,p));}
    @Test void lcfb1CompanionRetainsDefaultMeasurementAndReferenceBehavior()throws Exception{for(boolean other:new boolean[]{false,true})same(run(false,false,other,true,3,true),run(true,false,other,true,3,true));}
}
