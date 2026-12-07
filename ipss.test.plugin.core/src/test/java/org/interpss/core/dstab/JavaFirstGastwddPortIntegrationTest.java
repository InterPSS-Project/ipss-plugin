package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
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
import com.interpss.dstab.controller.gov.gastwd.PsseGastwddGovernor;
import com.interpss.dstab.controller.gov.gastwd.PsseGastwddGovernorData;
import com.interpss.dstab.controller.gov.gastwd.GastwddEquations;
import com.interpss.dstab.controller.gov.gastwd.GastwddModels;
import com.interpss.dstab.mach.Machine;

/** Unchanged native/alias import and explicit family attachment with reference commands and complete stage histories. */
class JavaFirstGastwddPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    private static void profile(PsseGastwddGovernorData d,int p){if(p==1)d.setTd(0);if(p==2){d.setTd(.0001);d.setT(.0001);d.setEcr(.0001);d.setTcd(.0001);d.setTauF(.0001);}if(p==3){d.setDbH(.0001);d.setDbL(-.0002);d.setTrate(200);}if(p==4){d.setT(0);d.setEtd(0);d.setEcr(0);d.setTcd(0);d.setTd(0);}}
    private static double[] signature(PsseGastwddGovernorData d){double[] values=new double[52];GastwddEquations.INSTANCE.applyData(new GastwddEquations.Data(d),values);return Arrays.copyOf(values,34);}
    private com.interpss.simu.SimuContext load(boolean alias)throws Exception{
        IpssCorePlugin.init();Path input=Path.of(ROOT+"SMIB_v33_genrou_gastwdd.dyr");if(alias){Path target=Files.createTempFile(temporary,"gastwddu-",".dyr");String text=Files.readString(input);assertTrue(text.contains("'GASTWDD'"));Files.writeString(target,text.replace("'GASTWDD'","'GASTWDDU'"));input=target;}
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT+"SMIB_v33.raw",input.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return context;
    }
    private static PsseGastwddGovernorData data(Machine m){return m.getGovernor() instanceof PsseGastwddGovernor c?c.getData():((GastwddModels.Controller)m.getGovernor()).getData();}
    private static void replace(Machine m,PsseGastwddGovernor source){m.getControllerList().remove(source);var c=assertInstanceOf(GastwddModels.Controller.class,GastwddModels.install(DynModelSelector.legacy().use("GASTWDD",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m));c.setCategory(source.getCategory());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(1,c.getFamily().size());assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);}
    private List<Map<String,Double>> run(boolean family,boolean other,boolean alias,boolean fault,int p,boolean companion)throws Exception{
        var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=assertInstanceOf(PsseGastwddGovernor.class,m.getGovernor());assertEquals("GASTWDD",source.getName());profile(source.getData(),p);var before=signature(source.getData());if(family)replace(m,source);assertArrayEquals(before,signature(data(m)));
        if(companion){var d=new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05);new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",d);}
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(other)algo.setSolver(new DStabSolverImpl(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());double pm=m.getPm();var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<200;n++){var c=m.getGovernor();if(n==30||n==110)c.setRefPoint(pm+(n==30?.02:-.01));boolean solved;int failureKind=0;try{solved=algo.solveDEqnStep(true);}catch(Error failure){if(p!=2||!"Calculated Current inject is NaN @ Bus1".equals(failure.getMessage()))throw failure;solved=false;failureKind=2;}if(!solved){assertEquals(2,p,"Only the declared minimum-time profile may retain native numerical rejection");var terminal=new LinkedHashMap<String,Double>(sample(m));terminal.put("terminal.failure",failureKind==2?2.:1.);terminal.put("terminal.step",(double)n);terminal.put("terminal.time",algo.getSimuTime());rows.add(Map.copyOf(terminal));return rows;}rows.add(sample(m));}return rows;
    }
    private static double[] raw(Machine m)throws Exception{if(m.getGovernor() instanceof GastwddModels.Controller c)return c.getRawStateSnapshot();var c=(PsseGastwddGovernor)m.getGovernor();double[] values=new double[31];String[] names={"powerDroop","pidIntegral","valve","fuel","radiationLag","thermocouple","tempIntegral","gasLag"},records={"state","oldState","oldDeriv"};for(int k=0;k<3;k++){var field=PsseGastwddGovernor.class.getDeclaredField(records[k]);field.setAccessible(true);Object value=field.get(c);for(int i=0;i<8;i++){var getter=value.getClass().getDeclaredMethod(names[i]);getter.setAccessible(true);values[8*k+i]=(double)getter.invoke(value);}}String[] fields={"speedReference","baseScale","committedError","committedTempError","output","outputTime","time"};for(int i=0;i<7;i++){var field=PsseGastwddGovernor.class.getDeclaredField(fields[i]);field.setAccessible(true);values[24+i]=field.getDouble(c);}return values;}
    private static Map<String,Double> sample(Machine m)throws Exception{var values=new LinkedHashMap<String,Double>();var c=m.getGovernor();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("Efd",m.getEfd());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());((ICMLStateProvider)c).getNamedStates().forEach((key,value)->values.put("named."+key,value));c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));for(String name:new String[]{"getSpeedCommand","getTemperatureCommand","getLowValueSelect","getValvePosition","getFuelFlow","getRadiationShield","getThermocouple","getTurbineDynamics"})values.put(name,(double)c.getClass().getMethod(name).invoke(c));double[] raw=raw(m);for(int i=0;i<raw.length;i++)values.put("raw."+i,raw[i]);for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((key,value)->values.put("LCFB1."+key,value));return Map.copyOf(values);}
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b){assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i),b.get(i),"sample="+i);}
    @Test void nativeRecordAndAliasKeepThirtyFourValues(){assertEquals(34,DynamicModelCatalog.find("GASTWDD").orElseThrow().parameterCount());assertEquals(DynamicModelCatalog.find("GASTWDD"),DynamicModelCatalog.find("GASTWDDU"));}
    @Test void aliasesAndBothSolversMatchUnfaultedAndFaultedCommandTrajectories()throws Exception{for(boolean alias:new boolean[]{false,true})for(boolean other:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})same(run(false,other,alias,fault,0,false),run(true,other,alias,fault,0,false));}
    @Test void bypassRatingDeadbandAndMinimumTimeProfilesKeepEveryHistory()throws Exception{for(int p:new int[]{1,3,4})for(boolean other:new boolean[]{false,true})same(run(false,other,false,true,p,false),run(true,other,false,true,p,false));}
    @Test void minimumTimeProfileRetainsNativeFailureBoundaryAndPartialHistories()throws Exception{boolean observed=false;for(boolean other:new boolean[]{false,true}){var nativeRows=run(false,other,false,true,2,false);same(nativeRows,run(true,other,false,true,2,false));observed|=nativeRows.getLast().containsKey("terminal.failure");}assertTrue(observed,"Retain the diagnosed native minimum-time failure without changing parameters or gates");}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int p)throws Exception{var context=load(false);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var source=(PsseGastwddGovernor)m.getGovernor();profile(source.getData(),p%5);if(family)replace(m,source);if(p==5)m.getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("PsseGastwddGovernor"));assertFalse(report.checkedModels().containsKey("PsseGastwddGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;}
    @Test void validationPreservesExistingUncoveredStatusIdentityAndInactivePolicy()throws Exception{for(int p=0;p<6;p++)assertEquals(validation(false,p),validation(true,p));}
    private static final class ObservedGastwdd extends PsseGastwddGovernor{int reads;ObservedGastwdd(){super("Observed","GASTWDD","test");}@Override public PsseGastwddGovernorData getData(){reads++;return super.getData();}}
    @Test void nativeSubtypeRemainsUncoveredWithoutNewBeanInspections()throws Exception{var context=load(false);var m=context.getDStabilityNet().getMachine("Bus1-mach1");m.getControllerList().remove(m.getGovernor());var source=new ObservedGastwdd();source.setMachine(m);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(context.getDStabilityNet(),.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("ObservedGastwdd"));assertEquals(0,source.reads);}
    @Test void lcfb1CompanionKeepsDefaultMeasurementAndReferenceBehavior()throws Exception{for(boolean other:new boolean[]{false,true})same(run(false,other,false,true,3,true),run(true,other,false,true,3,true));}
    private List<org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Entry> policy(boolean family,boolean alias,Path file)throws Exception{var context=load(alias);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m,(PsseGastwddGovernor)m.getGovernor());var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());var before=raw(m);var report=org.interpss.fadapter.psse.PsseGovernorBsgProcessor.apply(net,org.interpss.fadapter.psse.PsseGovernorBsgProcessor.read(file));assertArrayEquals(before,raw(m));return report;}
    @Test void bsgKeepsUnsupportedPolicyAndDuplicateReportsWithoutChangingHistories()throws Exception{for(boolean alias:new boolean[]{false,true})for(int code:new int[]{0,1,2}){Path file=temporary.resolve("policy-"+code+".bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var a=policy(false,alias,file);assertEquals(a,policy(true,alias,file));assertEquals(code==0?org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.NORMAL:org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,a.getFirst().status());}}
}
