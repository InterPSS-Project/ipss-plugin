package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;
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
import com.interpss.dstab.controller.gov.gast.PsseGASTGasTurGovernor;
import com.interpss.dstab.controller.gov.gast.PsseGASTGasTurGovernorData;
import com.interpss.dstab.controller.gov.gast.GastModels;
import com.interpss.dstab.mach.Machine;

/** Unchanged native import, explicit family selection and complete gas-turbine histories. */
class JavaFirstGastPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static void profile(PsseGASTGasTurGovernorData d,int p){if(p==1){d.setR(.17);d.setKt(.37);d.setT1(.17);d.setT2(.31);d.setT3(.43);}if(p==2){d.setT1(0);d.setT2(0);}if(p==3){d.setDbH(.0001);d.setDbL(-.0002);d.setTrate(200);}if(p==4){d.setVMax(.5);d.setVMin(.8);}}
    private static List<Double> signature(PsseGASTGasTurGovernorData d){return List.of(d.getR(),d.getT1(),d.getT2(),d.getT3(),d.getLoadLimit(),d.getKt(),d.getVMax(),d.getVMin(),d.getDturb(),d.getDbH(),d.getDbL(),d.getTrate());}
    private static PSSEMultiFileLoader loader(){IpssCorePlugin.init();return new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");}
    private com.interpss.simu.SimuContext load(PSSEMultiFileLoader loader,boolean alias)throws Exception {Path input=Path.of(ROOT+"SMIB_v33_genrou_gastd.dyr");if(alias){Path target=Files.createTempFile(temporary,"gastdu-",".dyr");String nativeText=Files.readString(input);assertTrue(nativeText.contains("GASTD"));Files.writeString(target,nativeText.replace("GASTD","GASTDU"));input=target;}return loader.loadDStab(ROOT+"SMIB_v33.raw",input.toString());}
    private static void replace(Machine m,PsseGASTGasTurGovernor source){m.getControllerList().remove(source);var c=assertInstanceOf(GastModels.Controller.class,GastModels.install(DynModelSelector.legacy().use("GAST",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m));c.setCategory(source.getCategory());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(1,c.getFamily().size());assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);}
    private List<Map<String,Double>> run(boolean family,boolean base,boolean alias,boolean fault,int p,boolean companion)throws Exception {
        var loader=loader();var context=load(loader,alias);assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=assertInstanceOf(PsseGASTGasTurGovernor.class,m.getGovernor());assertEquals("GASTD",source.getName());profile(source.getData(),p);var before=signature(source.getData());if(family)replace(m,source);
        if(companion){var data=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05);var aux=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",data);assertSame(m.getGovernor(),aux.getGovernor());}
        assertEquals(before,signature(family?((GastModels.Controller)m.getGovernor()).getData():source.getData()));var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.08);algo.setOutPutPerSteps(1);algo.setSimuOutputHandler(new StateMonitor());if(base)algo.setSolver(new DStabSolverImpl(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());double initial=m.getPm();var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));for(int n=0;n<160;n++){if(n==5||n==80)m.getGovernor().setRefPoint(initial+(n==5?.02:-.01));assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}return rows;
    }
    private static double[] raw(Machine m){if(m.getGovernor() instanceof GastModels.Controller c)return c.getRawStateSnapshot();var c=(PsseGASTGasTurGovernor)m.getGovernor();double[] values=new double[9];String[] names={"t1DelayBlock","t2DelayBlock","t3DelayBlock"};for(int i=0;i<3;i++){var block=(com.interpss.dstab.controller.cml.field.adapt.CMLControlBlock1stOrderAdapter)c.getNamedStateBlocks().get(names[i]);values[3*i]=block.getU();values[3*i+1]=block.getStateX();values[3*i+2]=block.getDX_dt();}return values;}
    private static Map<String,Double> sample(Machine m)throws Exception {var v=new LinkedHashMap<String,Double>();var c=m.getGovernor();var voltage=m.getDStabBus().getVoltage();var current=m.getIgen().subtract(voltage.multiply(m.getYgen()));var power=voltage.multiply(current.conjugate());v.put("pMW",power.getReal()*100);v.put("qMvar",power.getImaginary()*100);v.put("angle",m.getAngle());v.put("speed",m.getSpeed());v.put("Pm",m.getPm());v.put("Efd",m.getEfd());v.put("VT.re",voltage.getReal());v.put("VT.im",voltage.getImaginary());c.getStates(m,null).forEach((key,value)->v.put("recorded."+key,((Number)value).doubleValue()));if(c instanceof ICMLStateProvider named)named.getNamedStates().forEach((key,value)->v.put("named."+key,value));for(String view:new String[]{"getFuelValve","getFuelFlow","getExhaustTemperature"})v.put("view."+view,(double)c.getClass().getMethod(view).invoke(c));double[] raw=raw(m);for(int i=0;i<raw.length;i++)v.put("history."+i,raw[i]);for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux){aux.getNamedStates().forEach((key,value)->v.put("LCFB1."+key,value));v.put("LCFB1.bias",aux.getReferenceBias());v.put("LCFB1.reference",aux.getGovernorReference());}return Map.copyOf(v);}
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b){assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i),b.get(i),"sample="+i);}
    @Test void nativeRecordsAndAliasKeepNineAndTwelveValues(){assertEquals(9,DynamicModelCatalog.find("GAST").orElseThrow().parameterCount());assertEquals(12,DynamicModelCatalog.find("GASTD").orElseThrow().parameterCount());assertEquals(DynamicModelCatalog.find("GASTD"),DynamicModelCatalog.find("GASTDU"));}
    @Test void bothAliasesAndSolversMatchFlatAndFaultedTrajectories()throws Exception {for(boolean alias:new boolean[]{false,true})for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})same(run(false,base,alias,fault,0,false),run(true,base,alias,fault,0,false));}
    @Test void typedLagDeadbandRatingAndLimitProfilesRetainEveryHistory()throws Exception {for(int p=1;p<=4;p++)for(boolean base:new boolean[]{false,true})same(run(false,base,false,true,p,false),run(true,base,false,true,p,false));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int p)throws Exception {var context=load(loader(),false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PsseGASTGasTurGovernor)m.getGovernor();profile(source.getData(),p%5);if(family)replace(m,source);if(p==5)m.getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("PsseGASTGasTurGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;}
    @Test void validationPreservesTheExistingUncoveredIdentityWithoutAddingRules()throws Exception {for(int p=0;p<6;p++)assertEquals(validation(false,p),validation(true,p));}
    private static final class ObservedGast extends PsseGASTGasTurGovernor {int reads;ObservedGast(){super("Observed","GASTD","test");}@Override public PsseGASTGasTurGovernorData getData(){reads++;return super.getData();}}
    @Test void nativeSubtypeValidationStillDoesNotInspectUnsupportedData()throws Exception {var context=load(loader(),false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");m.getControllerList().remove(m.getGovernor());var source=new ObservedGast();source.setMachine(m);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(0,source.reads);assertEquals(1,report.uncoveredModels().get("ObservedGast"));assertFalse(report.uncoveredModels().containsKey("PsseGASTGasTurGovernor"));}
    @Test void lcfb1CompanionRetainsInitializedReferenceAndCoupledStates()throws Exception {for(boolean base:new boolean[]{false,true})for(int p:new int[]{0,3})same(run(false,base,false,true,p,true),run(true,base,false,true,p,true));}
    private List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> policy(boolean family,Path file)throws Exception {var context=load(loader(),false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PsseGASTGasTurGovernor)m.getGovernor();if(family)replace(m,source);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());var before=raw(m);var report=org.interpss.fadapter.psse.PsseGovernorBsgProcessor.apply(net,org.interpss.fadapter.psse.PsseGovernorBsgProcessor.read(file));assertArrayEquals(before,raw(m));return report;}
    @Test void bsgRetainsUnsupportedStatusAndDoesNotAlterHistories()throws Exception {for(int code:new int[]{0,1,2}){Path file=temporary.resolve("governor-"+code+".bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var a=policy(false,file);var b=policy(true,file);assertEquals(a,b);assertEquals(code==0?org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.NORMAL:org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,a.getFirst().status());}}
}
