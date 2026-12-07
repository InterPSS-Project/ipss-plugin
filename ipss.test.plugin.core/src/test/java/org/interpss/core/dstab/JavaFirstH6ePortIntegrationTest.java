package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PsseGovernorBsgProcessor;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.gov.h6e.*;
import com.interpss.dstab.mach.Machine;

/** Existing record shapes and explicit Core family attachment; no model equations live in this adapter test. */
class JavaFirstH6ePortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String[] SHAPES={"H6E","H6EU1","h6eu1","WRAPPED","H6E1"};
    private static final String[] NAMES={"PElecMeas","SpeedMeas","Integrator","Derivative","Velocity","Gate","GateDeadband","Blade","TurbineFlow"};
    @TempDir Path temporary;
    private static PsseH6eGovernorData data(Machine m){return m.getGovernor() instanceof PsseH6eGovernor c?c.getData():((H6eModels.Controller)m.getGovernor()).getData();}
    private static double[] signature(PsseH6eGovernorData d){double[] values=new double[91];H6eEquations.INSTANCE.applyData(new H6eEquations.Data(d),values);return Arrays.copyOf(values,64);}
    private com.interpss.simu.SimuContext maintained()throws Exception {IpssCorePlugin.init();return new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}").loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_h6e_independent.dyr");}
    private static String record(String shape,PsseH6eGovernorData d){
        double[] p=signature(d);var values=new ArrayList<String>();values.add(Integer.toString(d.getFd()));
        if(shape.equals("H6E")){
            values.add(Double.toString(p[H6eEquations.TRATE]));for(int i=H6eEquations.RE;i<=H6eEquations.TW;i++)values.add(Double.toString(p[i]));values.add(Double.toString(p[H6eEquations.SPRATE]));
            for(int i=H6eEquations.GV0;i<=H6eEquations.BGV9;i++)values.add(Double.toString(p[i]));
        }else{
            for(int i=H6eEquations.RE;i<=H6eEquations.HDAM;i++)values.add(Double.toString(p[i]));
            if(!shape.equals("H6E1"))values.add(Double.toString(d.getTw()));for(int i=H6eEquations.GV0;i<=H6eEquations.BGV9;i++)values.add(Double.toString(p[i]));
            if(shape.equals("H6E1"))values.add(Double.toString(d.getTw()));values.add(Double.toString(d.getSprate()));values.add(Double.toString(d.getDb1()));values.add(Double.toString(d.getEps()));values.add(Double.toString(d.getTrate()));
        }
        assertEquals(shape.equals("H6E")?61:63,values.size());String header=shape.equals("WRAPPED")?"1 'USRMDL' 1 'H6EU1' 5 0 1 62 9 24 ":"1 '"+shape+"' 1 ";return header+String.join(" ",values)+" /";
    }
    private com.interpss.simu.SimuContext load(String shape)throws Exception {
        var original=maintained();var source=data(original.getDStabilityNet().getMachine("Bus1-mach1"));
        String text=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_h6e_independent.dyr")).replaceFirst("(?s)1\\s+'H6E'.*?/",Matcher.quoteReplacement(record(shape,source)));
        Path path=Files.createTempFile(temporary,"h6e-",".dyr");Files.writeString(path,text);var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var context=loader.loadDStab(ROOT+"SMIB_v33.raw",path.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());assertInstanceOf(PsseH6eGovernor.class,context.getDStabilityNet().getMachine("Bus1-mach1").getGovernor());return context;
    }
    private static void replace(Machine m){
        var source=(PsseH6eGovernor)m.getGovernor();m.getControllerList().remove(source);var c=assertInstanceOf(H6eModels.Controller.class,H6eModels.install(DynModelSelector.legacy().use("H6E",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m));
        c.setCategory(source.getCategory());c.setStatus(source.isActive());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(source.getId(),c.getId());assertEquals(source.getName(),c.getName());assertEquals(source.getCategory(),c.getCategory());assertEquals(1,c.getFamily().size());assertEquals(9,c.staggeredStateCount());
    }
    private static void profile(PsseH6eGovernorData d,int variant){
        if(variant==1){d.setFd(0);d.setRg(.05);}if(variant==2){d.setTpe(0);d.setTd(0);d.setTg(0);d.setTw(0);}
        if(variant==3){d.setTsp(-.02);d.setDb1(.001);d.setEps(.0005);d.setBlg(.001);d.setBlb(.001);d.setDbbd(.001);d.setDbbs(.001);d.setTbd(.05);d.setTbs(.1);}
        if(variant==4){d.setTrate(200);d.setSprate(.125);d.setGmax(.2);d.setGmin(.8);d.setVelm(-.2);d.setBuv(-.05);}
        if(variant==5){d.setTpe(.0001);d.setTsp(-.0001);d.setTd(.0001);d.setTg(.0001);d.setTw(.0001);}
        if(variant==6)for(int i=0;i<10;i++)d.setPgv(i,i/100.0);
    }
    private List<Map<String,Double>> run(boolean family,String shape,int solver,boolean fault,int variant,boolean companion)throws Exception {
        var context=load(shape);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");profile(data(m),variant);var before=signature(data(m));if(family)replace(m);assertArrayEquals(before,signature(data(m)));
        if(companion)new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double step=variant==5?.000025:.0005;algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));if(solver==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());
        if(variant==6)assertEquals(1,raw(m)[74]);else assertEquals(0,raw(m)[74]);
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));for(int k=0;k<(int)Math.round(.1/step);k++){
            if(k==(int)Math.round(.015/step)||k==(int)Math.round(.055/step)){m.getGovernor().setRefPoint(k==(int)Math.round(.015/step)?1.125:1);if(m.getGovernor() instanceof PsseH6eGovernor c)c.setAuxiliaryInput(.002);else ((H6eModels.Controller)m.getGovernor()).setAuxiliaryInput(.002);}
            assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));
        }return rows;
    }
    private static Object field(PsseH6eGovernor g,String name)throws Exception {var f=PsseH6eGovernor.class.getDeclaredField(name);f.setAccessible(true);return f.get(g);}
    private static double number(Object value){return value instanceof Boolean b?(b?1:0):value instanceof Enum<?> e?e.ordinal():((Number)value).doubleValue();}
    private static double[] recordValues(PsseH6eGovernor g,String name)throws Exception {Object record=field(g,name);var members=record.getClass().getRecordComponents();double[] v=new double[members.length];for(int i=0;i<v.length;i++){var method=members[i].getAccessor();method.setAccessible(true);v[i]=number(method.invoke(record));}return v;}
    private static double[] raw(Machine m)throws Exception {
        var c=m.getGovernor();if(c instanceof H6eModels.Controller g)return g.getRawStateSnapshot();var g=(PsseH6eGovernor)c;double[] v=new double[75];
        for(int i=0;i<3;i++)System.arraycopy(recordValues(g,new String[]{"state","oldState","oldDerivatives"}[i]),0,v,9*i,9);if(field(g,"effective")!=null)System.arraycopy(recordValues(g,"effective"),0,v,27,22);
        String[] memory={"committedGateCommand","committedGate","committedBladeDemand","committedBlade","deadbandMode","currentGateCommand","currentGate","currentBlade","currentHead","currentOutput","staggeredInputsHeld","staggeredHeldSpeed","staggeredHeldPower","staggeredHeldFrequency","staggeredOuterStep"};for(int i=0;i<15;i++)v[49+i]=number(field(g,memory[i]));
        String[] metadata={"targetPref","movingPref","auxiliaryInput","integrationStep","minimumTimeConstantMultiplier","governorBaseMva","governorToMachineBase","initialized"};for(int i=0;i<8;i++)v[64+i]=number(field(g,metadata[i]));v[72]=field(g,"effective")==null?0:1;v[73]=number(field(g,"staggeredSubsteps"));v[74]=g.isInitializationBypassed()?1:0;return v;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());
        var c=m.getGovernor();double[] raw=raw(m);for(int i=0;i<75;i++)values.put("raw."+i,raw[i]);for(int i=0;i<9;i++)values.put("named."+NAMES[i],raw[i]);
        if(c instanceof H6eModels.Controller f){for(int i=0;i<9;i++)assertEquals(raw[i],f.getNamedStates().get(NAMES[i]));assertTrue(f.getRecordedStates().isEmpty());}
        c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));for(String method:List.of("getGateCommand","getGateOutput","getBladePosition","getWaterFlow","getHead","getMovingReference","getAuxiliaryInput","getGovernorBaseMva"))values.put(method,((Number)c.getClass().getMethod(method).invoke(c)).doubleValue());
        for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((k,v)->values.put("LCFB1."+k,v));values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    @Test void recordShapesKeepNativeLayoutsCurvesAndDerivativeIdentity()throws Exception {
        var original=signature(data(maintained().getDStabilityNet().getMachine("Bus1-mach1")));for(String shape:SHAPES){var m=load(shape).getDStabilityNet().getMachine("Bus1-mach1");var expected=original.clone();expected[63]=shape.equals("H6E1")?1:0;assertArrayEquals(expected,signature(data(m)));assertEquals("H6E",m.getGovernor().getName());}
        var schema=DynamicModelCatalog.find("H6E").orElseThrow().recordSchema();assertTrue(schema.accepts(61));assertTrue(schema.accepts(63));assertTrue(schema.accepts(69));
    }
    @Test void allRecordShapesKeepThreeSolverFaultedAndUnfaultedHistories()throws Exception {for(String shape:SHAPES)for(int solver=0;solver<3;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,shape,solver,fault,0,false),run(true,shape,solver,fault,0,false));}
    @Test void feedbackBypassBladeRateAndFastProfilesKeepCompleteHistories()throws Exception {for(int variant=1;variant<=5;variant++)for(int solver=0;solver<3;solver++)assertEquals(run(false,"H6E1",solver,true,variant,false),run(true,"H6E1",solver,true,variant,false));}
    @Test void overloadBypassRemainsConstantPowerOnAllThreeSolvers()throws Exception {for(String shape:new String[]{"H6EU1","H6E1"})for(int solver=0;solver<3;solver++){var rows=run(false,shape,solver,true,6,false);assertEquals(rows,run(true,shape,solver,true,6,false));double initial=rows.getFirst().get("Pm");for(var row:rows)assertEquals(initial,row.get("Pm"));}}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception {var context=load("H6EU1");var m=context.getDStabilityNet().getMachine("Bus1-mach1");profile(data(m),variant%7);if(family)replace(m);if(variant==7)m.getGovernor().setStatus(false);var result=org.interpss.dstab.validation.DynamicParameterValidator.validate(context.getDStabilityNet(),.005,2,ignored->1);assertEquals(1,result.uncoveredModels().get("PsseH6eGovernor"));assertFalse(result.uncoveredModels().containsKey("Controller"));return result;}
    @Test void validatorKeepsNativeUncoveredIdentityAndInactivePolicy()throws Exception {for(int variant=0;variant<=7;variant++)assertEquals(validation(false,variant),validation(true,variant));}
    @Test void receivingCorrectionsKeepEnteredDataAndCompletePhysicalDiagnostics()throws Exception {
        double[][] values=new double[2][];for(int family=0;family<2;family++){var context=load("H6E1");var m=context.getDStabilityNet().getMachine("Bus1-mach1");if(family==1)replace(m);var d=data(m);d.setTpe(.003);d.setTsp(-.003);d.setTd(.003);d.setTg(.003);d.setTw(.003);var before=signature(d);((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getGovernor()).configureIntegrationStep(.01);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.initStates(m.getDStabBus()));assertTrue(m.getGovernor().initStates(m.getDStabBus(),m));assertArrayEquals(before,signature(d));values[family]=raw(m);assertEquals(0,values[family][28]);assertEquals(-.01,values[family][29]);assertEquals(0,values[family][31]);assertEquals(0,values[family][36]);assertEquals(.01,values[family][48]);}assertArrayEquals(values[0],values[1]);
    }
    @Test void lcfb1CompanionKeepsExistingReferenceFallbackAndPowerHistory()throws Exception {for(String shape:new String[]{"H6EU1","H6E1"})for(int solver=0;solver<3;solver++)assertEquals(run(false,shape,solver,true,3,true),run(true,shape,solver,true,3,true));}
    private List<PsseGovernorBsgProcessor.Entry> policy(boolean family,String shape,Path file)throws Exception {var context=load(shape);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());var before=raw(m);var report=PsseGovernorBsgProcessor.apply(net,PsseGovernorBsgProcessor.read(file));assertArrayEquals(before,raw(m));return report;}
    @Test void bsgKeepsNormalUnsupportedAndDuplicateReportsWithoutMutation()throws Exception {for(String shape:SHAPES)for(int code=0;code<=2;code++){Path file=temporary.resolve("policy.bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var report=policy(false,shape,file);assertEquals(report,policy(true,shape,file));assertEquals(code==0?PsseGovernorBsgProcessor.Status.NORMAL:PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,report.getFirst().status());}}
    @Test void explicitSemanticDiagnosticsDoNotAddAutomaticChannelsOrChangeInactiveDisplay()throws Exception {
        for(boolean family:new boolean[]{false,true}){var context=load("H6E");var m=context.getDStabilityNet().getMachine("Bus1-mach1");var source=m.getGovernor();assertFalse(source instanceof ICMLStateProvider);if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());m.getGovernor().setStatus(false);assertEquals(m.getGovernor().getOutput(m),m.getGovernor().getStates(m,null).get(com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_GOV_PM));if(family){var f=(H6eModels.Controller)m.getGovernor();assertEquals(9,f.getNamedStates().size());assertTrue(f.getRecordedStates().isEmpty());}}
    }
    @Test void nativeAsymmetricDeadbandAndWrappedHeaderRemainStrictlyRejected()throws Exception {
        for(boolean wrapped:new boolean[]{false,true}){var context=maintained();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=data(m);d.setDb1(.001);String row=record("H6E1",d);if(wrapped)row=row.replace("1 'H6E1' 1 ","1 'USRMDL' 1 'H6E1' 5 0 1 62 9 24 ");m.getControllerList().remove(m.getGovernor());Path path=temporary.resolve("rejected.dyr");Files.writeString(path,row+"\n");var parser=new org.interpss.fadapter.psse.PSSEDStabDirectParser(new org.interpss.fadapter.builder.DStabNetworkBuilder(net)).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(path.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertNull(m.getGovernor());}
    }
}
