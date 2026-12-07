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
import com.interpss.dstab.controller.gov.hyg3.*;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.controller.runtime.IntegrationStepAware;
import com.interpss.dstab.mach.Machine;

/** Record/consumer qualification of the explicit Core family; model equations remain in Core. */
class JavaFirstHyg3PortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/",DYR="SMIB_v33_genrou_hyg3_independent.dyr";
    private static final String[] SHAPES={"HYG3","HYG3U1","hyg3u1","WRAPPED"};
    private static final String[] NAMES={"Input filter","Integral","Derivative lag","Valve","Gate","Electrical power","Water flow","Double derivative 1","Double derivative 2"};
    private static final String[] FIELDS={"tdLag","integrator","k1Lag","valve","gate","peMeasured","flow","k2First","k2Second"};
    @TempDir Path temporary;
    private static PsseHyg3GovernorData data(Machine m){return m.getGovernor() instanceof PsseHyg3Governor c?c.getData():((Hyg3Models.Controller)m.getGovernor()).getData();}
    private static double[] signature(PsseHyg3GovernorData data){double[] p=new double[66];Hyg3Equations.INSTANCE.applyData(new Hyg3Equations.Data(data),p);return Arrays.copyOf(p,41);}
    private com.interpss.simu.SimuContext maintained()throws Exception {IpssCorePlugin.init();return loader().loadDStab(ROOT+"SMIB_v33.raw",ROOT+DYR);}
    private static PSSEMultiFileLoader loader(){return new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");}
    private static String record(String shape,PsseHyg3GovernorData data){
        double[] p=signature(data);var values=new ArrayList<String>();values.add(Integer.toString(data.getControlFlag()));if(shape.equals("WRAPPED"))values.add("0");
        for(int i=Hyg3Equations.RGATE;i<=Hyg3Equations.DB2;i++)values.add(Double.toString(p[i]));for(int i=0;i<6;i++){values.add(Double.toString(data.getGv(i)));values.add(Double.toString(data.getPgv(i)));}
        for(int i=Hyg3Equations.H0;i<=Hyg3Equations.DBL;i++)values.add(Double.toString(p[i]));assertEquals(shape.equals("WRAPPED")?38:37,values.size());
        return (shape.equals("WRAPPED")?"1 'USRMDL' 1 'HYG3U1' 5 0 2 36 9 5 ":"1 '"+shape+"' 1 ")+String.join(" ",values)+" /";
    }
    private com.interpss.simu.SimuContext load(String shape)throws Exception {return load(shape,data(maintained().getDStabilityNet().getMachine("Bus1-mach1")));}
    private com.interpss.simu.SimuContext load(String shape,PsseHyg3GovernorData source)throws Exception {
        String text=Files.readString(Path.of(ROOT+DYR)).replaceFirst("(?s)1\\s+'HYG3'.*?/",Matcher.quoteReplacement(record(shape,source)));
        Path path=Files.createTempFile(temporary,"hyg3-",".dyr");Files.writeString(path,text);var loader=loader();var context=loader.loadDStab(ROOT+"SMIB_v33.raw",path.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());assertInstanceOf(PsseHyg3Governor.class,context.getDStabilityNet().getMachine("Bus1-mach1").getGovernor());return context;
    }
    private static void replace(Machine m){
        var source=(PsseHyg3Governor)m.getGovernor();String id=source.getId(),name=source.getName(),category=source.getCategory();boolean active=source.isActive();var data=source.getData();m.getControllerList().remove(source);
        var c=assertInstanceOf(Hyg3Models.Controller.class,Hyg3Models.install(DynModelSelector.legacy().use("HYG3U1",DynModelSelector.Implementation.FAMILY),id,name,data,m));c.setCategory(category);c.setStatus(active);
        assertSame(c,m.getGovernor());assertSame(data,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(active,c.isActive());assertEquals(1,c.getFamily().size());assertEquals(9,c.staggeredStateCount());
    }
    private static void profile(PsseHyg3GovernorData d,int variant){
        if(variant==1)d.setControlFlag(1);
        if(variant==2){d.setTt(0);d.setTd(0);d.setTp(0);d.setTw(0);}
        if(variant==3)d.setTf(0);
        if(variant==4){d.setDb2(.001);d.setDbH(.001);d.setDbL(-.0005);d.setEps(.0005);}
        if(variant==5){d.setTrate(200);d.setPmax(.2);d.setPmin(.8);}
        if(variant==6){d.setGv(0,-1);d.setPmax(1.5);}
        if(variant==7){d.setPgv(5,.8);d.setPmax(1.25);}
        if(variant==8){d.setFrequencyDeadbandConvention(PsseHyg3GovernorData.FrequencyDeadbandConvention.HZ_HYSTERESIS);d.setBacklashConvention(PsseHyg3GovernorData.BacklashConvention.MW_ON_GOVERNOR_BASE);d.setZeroDerivativeFilterConvention(PsseHyg3GovernorData.ZeroDerivativeFilterConvention.BYPASS);d.setTf(0);}
    }
    private List<Map<String,Double>> run(boolean family,String shape,int solver,boolean fault,int variant,boolean companion)throws Exception {
        var context=load(shape);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");profile(data(m),variant);double[] before=signature(data(m));if(family)replace(m);assertArrayEquals(before,signature(data(m)));
        if(companion)new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05));
        double step=.0001;((IntegrationStepAware)m.getGovernor()).configureIntegrationStep(step);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(.06);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));if(solver==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.017,.009),"Fault");assertTrue(algo.initialization());assertArrayEquals(before,signature(data(m)));
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));for(int k=0;k<600;k++){
            if(k==100||k==400){m.getGovernor().setRefPoint(k==100?.125:.03125);if(m.getGovernor() instanceof PsseHyg3Governor g)g.setAuxiliaryInput(.002);else ((Hyg3Models.Controller)m.getGovernor()).setAuxiliaryInput(.002);}
            assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));
        }if(variant==0&&fault&&!companion){double min=rows.stream().mapToDouble(v->v.get("Pm")).min().orElseThrow(),max=rows.stream().mapToDouble(v->v.get("Pm")).max().orElseThrow();assertTrue(max-min>1e-6,"Fault/commands must move mechanical power");}return rows;
    }
    private static Object field(PsseHyg3Governor g,String name)throws Exception {var f=PsseHyg3Governor.class.getDeclaredField(name);f.setAccessible(true);return f.get(g);}
    private static double number(Object value){return value instanceof Boolean b?(b?1:0):value instanceof Enum<?> e?e.ordinal():((Number)value).doubleValue();}
    private static double[] raw(Machine m,int column)throws Exception {
        double[] v=new double[9];if(m.getGovernor() instanceof Hyg3Models.Controller c){var store=c.getFamily().store();for(int i=0;i<9;i++)v[i]=(column==0?store.x:column==1?store.x0:store.f0)[i][c.getRow()];return v;}
        var g=(PsseHyg3Governor)m.getGovernor();Object state=field(g,new String[]{"state","oldState","oldDerivatives"}[column]);for(int i=0;i<9;i++){var f=state.getClass().getDeclaredField(FIELDS[i]);f.setAccessible(true);v[i]=f.getDouble(state);}return v;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());var c=m.getGovernor();
        for(int column=0;column<3;column++){double[] v=raw(m,column);for(int i=0;i<9;i++)values.put("raw."+column+"."+i,v[i]);}
        var state=(IntegrationStateAccess)c;state.getIntegrationStates().forEach((k,v)->values.put("state."+k,v));state.getIntegrationHistories().forEach((k,v)->values.put("history."+k,v));var snapshot=state.getStateDerivativeSnapshot();values.put("stage",(double)snapshot.stage().ordinal());snapshot.evaluationStates().forEach((k,v)->values.put("evaluated."+k,v));snapshot.rates().forEach((k,v)->values.put("rate."+k,v));
        if(c instanceof Hyg3Models.Controller f){for(int i=0;i<9;i++)assertEquals(raw(m,0)[i],f.getNamedStates().get(NAMES[i]));assertEquals(f.getNamedStates(),f.getRecordedStates());for(int i=0;i<3;i++)values.put("accepted."+i,f.getFamily().discrete(f.getRow(),Hyg3Equations.ACCEPT_INTEGRAL+i));}
        else{var g=(PsseHyg3Governor)c;for(int i=0;i<3;i++)values.put("accepted."+i,number(field(g,new String[]{"acceptedIntegrator","acceptedGate","acceptedFlow"}[i])));}
        c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));double[] published=new double[9];c.getClass().getMethod("readPublishedState",double[].class,int.class).invoke(c,published,0);for(int i=0;i<9;i++)values.put("published."+i,published[i]);
        for(String method:List.of("getRefPoint","getAuxiliaryInput","getGateOutput","getControlValveCommand","getBacklashInputHistory","getEffectivePmax","getEffectivePmin","getEffectiveTw","getEffectiveAt","getGovernorBaseMva","getEffectiveDerivativeFilterTime","getEffectiveBacklashWidth","getK1Output","getK2FirstOutput","getK2SecondOutput","getK2FirstCanonicalState","getTurbineHead","getMeasuredElectricalPower","getStaggeredEvaluationCount","getGateCurvePreparationCount"))values.put(method,((Number)c.getClass().getMethod(method).invoke(c)).doubleValue());
        for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((k,v)->values.put("LCFB1."+k,v));values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    @Test void recordShapesPreserveAllFieldsAliasesAndImportedConventions()throws Exception {
        var source=data(maintained().getDStabilityNet().getMachine("Bus1-mach1"));
        String[] names={"Rgate","Relec","Tt","Td","K2","Ki","K1","Tf","Kg","Tp","Velopen","Velclose","Pmax","Pmin","Db2","H0","Qnl","Tw","At","Dturb","Trate","DbH","Eps","DbL"};
        double[] values={.07,.03,.16,.04,.18,1.9,.22,.08,4.8,.09,.24,-.23,1.1,.01,.005,1.05,.11,.9,1.3,.12,55,.014,.001,-.016};for(int i=0;i<names.length;i++)source.setValue(names[i],values[i]);
        source.setGv(new double[]{.12,.27,.52,.72,.87,.99});source.setPgv(new double[]{.02,.21,.53,.76,.92,.98});
        for(int flag:new int[]{0,1}){source.setControlFlag(flag);var expected=signature(source);for(String shape:SHAPES){var m=load(shape,source).getDStabilityNet().getMachine("Bus1-mach1");assertArrayEquals(expected,signature(data(m)));assertEquals("HYG3",m.getGovernor().getName());}}
        var schema=DynamicModelCatalog.find("HYG3U1").orElseThrow().recordSchema();assertEquals(37,schema.primaryParameterCount());assertTrue(schema.accepts(44));
    }
    @Test void fourRecordShapesKeepThreeSolverFaultAndCommandHistories()throws Exception {for(String shape:SHAPES)for(int solver=0;solver<3;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,shape,solver,fault,0,false),run(true,shape,solver,fault,0,false));}
    @Test void controlBypassTfCurveAndBaseProfilesKeepCompleteHistories()throws Exception {for(int variant=1;variant<=8;variant++)for(int solver=0;solver<3;solver++)assertEquals(run(false,"HYG3U1",solver,true,variant,false),run(true,"HYG3U1",solver,true,variant,false));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception {
        var context=load("HYG3U1");var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");var d=data(m);
        if(variant==1)d.setTf(0);if(variant==2)d.setTf(.00005);if(variant==3){d.setControlFlag(1);d.setTd(.01);d.setTf(.01);}if(variant==4)d.setControlFlag(7);if(variant==5)d.setGv(2,Double.NaN);if(variant==6)d.setTw(0);if(variant==7)d.setTw(-.1);
        if(variant==8){d.setControlFlag(1);d.setTd(0);d.setTf(0);d.setK1(0);d.setRgate(.05);d.setK2(-20);}if(variant==9){d.setPmax(.2);d.setPmin(.8);d.setTrate(200);}if(variant==10)m.getGovernor().setStatus(false);if(variant==11){d.setZeroDerivativeFilterConvention(PsseHyg3GovernorData.ZeroDerivativeFilterConvention.BYPASS);d.setTf(0);}
        if(family)replace(m);var c=(IntegrationStateAccess)m.getGovernor();var states=c.getIntegrationStates();var history=c.getIntegrationHistories();var rates=c.getStateDerivativeSnapshot();double[] before=signature(d);
        var result=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.0001,2,ignored->128);assertEquals(1,result.checkedModels().get("PsseHyg3Governor"));assertFalse(result.uncoveredModels().containsKey("Controller"));assertEquals(states,c.getIntegrationStates());assertEquals(history,c.getIntegrationHistories());assertEquals(rates,c.getStateDerivativeSnapshot());assertArrayEquals(before,signature(d));return result;
    }
    @Test void validatorKeepsNativeReportsIdentityNonmutationAndInactivePolicy()throws Exception {for(int variant=0;variant<=11;variant++)assertEquals(validation(false,variant),validation(true,variant));}
    @Test void receivingCorrectionsKeepEnteredDataAndPreparedOuterTime()throws Exception {
        var samples=new ArrayList<Map<String,Double>>();for(boolean family:new boolean[]{false,true}){var context=load("HYG3");var m=context.getDStabilityNet().getMachine("Bus1-mach1");var d=data(m);d.setAt(0);d.setTw(.0001);d.setTf(0);d.setPmax(.2);d.setPmin(.8);if(family)replace(m);double[] before=signature(d);if(m.getGovernor() instanceof PsseHyg3Governor c)c.configureIntegrationStep(.001,2);else ((Hyg3Models.Controller)m.getGovernor()).configureIntegrationStep(.001,2);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.initStates(m.getDStabBus()));assertArrayEquals(before,signature(d));samples.add(sample(m));assertEquals(.002,samples.getLast().get("getEffectiveTw"));assertEquals(.002,samples.getLast().get("getEffectiveAt"));assertEquals(.004,samples.getLast().get("getEffectiveDerivativeFilterTime"));}assertEquals(samples.get(0),samples.get(1));
    }
    @Test void lcfb1CompanionKeepsInitializedReferenceAndAllPhysicalHistory()throws Exception {for(int solver=0;solver<3;solver++)for(int variant:new int[]{0,1,4})assertEquals(run(false,"WRAPPED",solver,true,variant,true),run(true,"WRAPPED",solver,true,variant,true));}
    private List<PsseGovernorBsgProcessor.Entry> policy(boolean family,int code,boolean inactive,Path file)throws Exception {var context=load("HYG3U1");var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0001);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());if(inactive)m.getGovernor().setStatus(false);var before=sample(m);var report=PsseGovernorBsgProcessor.apply(net,PsseGovernorBsgProcessor.read(file));assertEquals(before,sample(m));return report;}
    @Test void bsgNormalUnsupportedDuplicateAndInactiveReportsDoNotMutateState()throws Exception {for(int code=0;code<=2;code++)for(boolean inactive:new boolean[]{false,true}){Path file=temporary.resolve("policy.bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var report=policy(false,code,inactive,file);assertEquals(report,policy(true,code,inactive,file));assertEquals(code==0?PsseGovernorBsgProcessor.Status.NORMAL:inactive?PsseGovernorBsgProcessor.Status.INACTIVE_TARGET:PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL,report.getFirst().status());}}
    @Test void recorderNamedChannelsAndInactiveDisplayKeepNativeSchema()throws Exception {for(boolean family:new boolean[]{false,true}){var context=load("HYG3");var m=context.getDStabilityNet().getMachine("Bus1-mach1");assertInstanceOf(ICMLStateProvider.class,m.getGovernor());if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0001);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());m.getGovernor().setStatus(false);assertEquals(m.getGovernor().getOutput(m),m.getGovernor().getStates(m,null).get(com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_GOV_PM));assertEquals(java.util.Set.of(NAMES),((ICMLStateProvider)m.getGovernor()).getNamedStates().keySet());if(family)assertEquals(((Hyg3Models.Controller)m.getGovernor()).getNamedStates(),((Hyg3Models.Controller)m.getGovernor()).getRecordedStates());}}
    @Test void malformedWrappersAndInvalidSelectorsRemainStrictlyRejected()throws Exception {for(int kind=0;kind<4;kind++){var context=maintained();var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");String row=record("WRAPPED",data(m));if(kind==0)row=row.replace("5 0 2 36 9 5 ","5 0 2 35 9 5 ");if(kind==1)row=row.replace("5 0 2 36 9 5 0 0 ","5 0 2 36 9 5 0 1 ");if(kind==2)row=row.replace("5 0 2 36 9 5 0 0 ","5 0 2 36 9 5 -1 0 ");if(kind==3)row=row.replace(" /"," 9 /");m.getControllerList().remove(m.getGovernor());Path path=temporary.resolve("rejected.dyr");Files.writeString(path,row+"\n");var parser=new org.interpss.fadapter.psse.PSSEDStabDirectParser(new org.interpss.fadapter.builder.DStabNetworkBuilder(net)).setStrictImport(true);assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(path.toString()));assertFalse(parser.getLastImportReport().isStrictlyComplete());assertNull(m.getGovernor());}}
    @Test void metadataAndInactiveStatusSurviveExplicitReplacement()throws Exception {var context=load("HYG3U1");var m=context.getDStabilityNet().getMachine("Bus1-mach1");var before=signature(data(m));m.getGovernor().setName("Custom governor");m.getGovernor().setCategory("Custom category");m.getGovernor().setStatus(false);replace(m);assertEquals("Custom governor",m.getGovernor().getName());assertEquals("Custom category",m.getGovernor().getCategory());assertFalse(m.getGovernor().isActive());assertArrayEquals(before,signature(data(m)));}
}
