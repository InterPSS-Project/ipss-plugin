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
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.cml.field.adapt.CMLControlBlock1stOrderAdapter;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.pss.ieee1992pss1a.Ieee1992PSS1AStabilizer;
import com.interpss.dstab.controller.pss.ieee1992pss1a.Ieee1992PSS1AStabilizerData;
import com.interpss.dstab.controller.pss.ieee1992pss1a.Pss1aModels;
import com.interpss.dstab.mach.Machine;

/** Typed builder/consumer port checks; model equations remain in private Core. */
class JavaFirstPss1aPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/",DYR="SMIB_v33_genrou_esst1a.dyr";
    private static final String[] KEYS={"delayBlock","voltageDerivativeBlock","washoutBlock","order2ndBlock","order2ndBlock","filterBlock1","filterBlock2"};
    @TempDir Path temporary;
    private com.interpss.simu.SimuContext load()throws Exception {IpssCorePlugin.init();return new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}").loadDStab(ROOT+"SMIB_v33.raw",ROOT+DYR);}
    private static Ieee1992PSS1AStabilizerData data(Machine m){return m.getStabilizer() instanceof Ieee1992PSS1AStabilizer c?c.getData():((Pss1aModels.Controller)m.getStabilizer()).getData();}
    private static double[] signature(Ieee1992PSS1AStabilizerData d){return new double[]{d.getIcs(),d.getA1(),d.getA2(),d.getT1(),d.getT2(),d.getT3(),d.getT4(),d.getT5(),d.getT6(),d.getKs(),d.getVstmax(),d.getVstmin(),d.getVcu(),d.getVcl(),d.getK1()};}
    private static Ieee1992PSS1AStabilizer attach(DStabNetworkBuilder builder,int code){return builder.addPss1a("Bus1","1",code,.375,.25,.125,.25,.0625,.125,.5,.125,3,.03125,-.015625,0,0);}
    private static void replace(Machine m){var old=(Ieee1992PSS1AStabilizer)m.getStabilizer();var d=old.getData();String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();double one=old.one,k2=old.k2;m.getControllerList().remove(old);
        var c=assertInstanceOf(Pss1aModels.Controller.class,Pss1aModels.install(DynModelSelector.legacy().use("PSS1A",DynModelSelector.Implementation.FAMILY),id,d,m));c.setName(name);c.setCategory(category);c.setStatus(active);c.one=one;c.k2=k2;
        assertSame(c,m.getStabilizer());assertSame(d,c.getData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(active,c.isActive());
    }
    private static double privateNumber(Object object,String name)throws Exception {var field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.getDouble(object);}
    private static double[] raw(Machine m,boolean first)throws Exception {double[] values=new double[7];if(m.getStabilizer() instanceof Pss1aModels.Controller c){for(int i=0;i<7;i++)values[i]=(first?c.getFamily().store().f0:c.getFamily().store().x)[i][c.getRow()];return values;}
        var c=(Ieee1992PSS1AStabilizer)m.getStabilizer();for(int i=0;i<7;i++){var block=c.getNamedStateBlocks().get(KEYS[i]);values[i]=i==4?privateNumber(block,first?"dX2_dt":"stateX2"):first?((CMLControlBlock1stOrderAdapter)block).getDX_dt():block.getStateX();}return values;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {var values=new LinkedHashMap<String,Double>();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());values.put("frequency",m.getDStabBus().getFreq());
        var c=m.getStabilizer();values.put("Vs",c.getOutput(m));for(boolean first:new boolean[]{false,true}){double[] x=raw(m,first);for(int i=0;i<7;i++)values.put((first?"first.":"state.")+i,x[i]);}
        ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));m.getExciter().getStates(m,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));
        if(c instanceof Pss1aModels.Controller f)assertEquals(f.getNamedStates(),f.getRecordedStates());values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private static void profile(Machine m,int variant){var d=data(m);if(variant==1){d.setT2(0);d.setT4(0);d.setT6(0);}if(variant==2)d.setA2(0);if(variant==3){d.setA1(0);d.setA2(0);}if(variant==4){d.setKs(-3);d.setK1(71);if(m.getStabilizer() instanceof Ieee1992PSS1AStabilizer c){c.one=1.25;c.k2=-.75;}}if(variant==5)d.setT5(0);}
    private List<Map<String,Double>> run(boolean family,int code,int solver,boolean fault,int variant,boolean publication)throws Exception {var context=load();var net=context.getDStabilityNet();var builder=new DStabNetworkBuilder(net);assertNotNull(attach(builder,code));var m=net.getMachine("Bus1-mach1");profile(m,variant);double[] entered=signature(data(m));if(family)replace(m);assertArrayEquals(entered,signature(data(m)));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.00025);algo.setTotalSimuTimeSec(.08);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.017,.009),"Fault");assertTrue(algo.initialization());assertArrayEquals(entered,signature(data(m)));
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));for(int k=0;k<320;k++){if(publication&&(k==60||k==120||k==200)){m.getStabilizer().getClass().getField("vcu").setDouble(m.getStabilizer(),k==60?.5:0);m.getStabilizer().setStatus(k!=120);}assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}assertArrayEquals(entered,signature(data(m)));return rows;
    }
    @Test void typedBuilderMapsAllThirteenRealsAndSixSelectorValues()throws Exception {for(int code=1;code<=6;code++){var context=load();var builder=new DStabNetworkBuilder(context.getDStabilityNet());var c=attach(builder,code);assertNotNull(c);assertArrayEquals(new double[]{code,.375,.25,.125,.25,.0625,.125,.5,.125,3,.03125,-.015625,0,0,1},signature(c.getData()));var m=context.getDStabilityNet().getMachine("Bus1-mach1");assertSame(c,m.getStabilizer());assertInstanceOf(Ieee1992PSS1AStabilizer.class,c);replace(m);assertArrayEquals(signature(c.getData()),signature(data(m)));}}
    @Test void invalidSelectorAndDerivativeTimeLeaveTheExistingDeviceAttached()throws Exception {var context=load();var builder=new DStabNetworkBuilder(context.getDStabilityNet());var existing=attach(builder,1);for(int code:new int[]{-1,0,7})assertNull(attach(builder,code));for(double t6:new double[]{0,-.1})assertNull(builder.addPss1a("Bus1","1",6,.375,.25,.125,.25,.0625,.125,.5,t6,3,.03125,-.015625,0,0));assertSame(existing,context.getDStabilityNet().getMachine("Bus1-mach1").getStabilizer());}
    @Test void strictAndLenientNativeRecordsNeverReplaceTheExplicitFamily()throws Exception {for(boolean strict:new boolean[]{false,true}){var context=load();var net=context.getDStabilityNet();var builder=new DStabNetworkBuilder(net);attach(builder,1);var m=net.getMachine("Bus1-mach1");replace(m);var existing=m.getStabilizer();Path path=temporary.resolve("rejected-"+strict+".dyr");Files.writeString(path,"1 'PSS1A' '1' 1 .375 .25 .125 .25 .0625 .125 .5 .125 3 .03125 -.015625 0 0 /\n");var parser=new PSSEDStabDirectParser(builder).setStrictImport(strict);if(strict)assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(path.toString()));else parser.parseDynFile(path.toString());assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(existing,m.getStabilizer());assertEquals(1,parser.getLastImportReport().totalRecordCount());}}
    @Test void allSixSelectorsKeepTwoOrdinarySolverFlatAndFaultTrajectories()throws Exception {for(int code=1;code<=6;code++)for(int solver=0;solver<2;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,code,solver,fault,0,false),run(true,code,solver,fault,0,false));}
    @Test void typedDataEditsKeepBypassAlgebraicSignedGainAndZeroWashoutBranches()throws Exception {for(int variant=1;variant<=5;variant++)for(int code:new int[]{4,6})for(int solver=0;solver<2;solver++)assertEquals(run(false,code,solver,true,variant,false),run(true,code,solver,true,variant,false));}
    @Test void liveCutoffsAndInactivePublicationKeepExciterAndRecorderTiming()throws Exception {for(int solver=0;solver<2;solver++)assertEquals(run(false,6,solver,true,3,true),run(true,6,solver,true,3,true));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception {var context=load();var net=context.getDStabilityNet();var builder=new DStabNetworkBuilder(net);attach(builder,1);var m=net.getMachine("Bus1-mach1");var d=data(m);if(variant==1)d.setA2(-1);if(variant==2)d.setT6(0);if(variant==3)d.setKs(Double.NaN);if(variant==4)d.setIcs(7);if(variant==5)m.getStabilizer().setStatus(false);if(family)replace(m);double[] entered=signature(d);var before=((ICMLStateProvider)m.getStabilizer()).getNamedStates();var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.00025,2,ignored->1);assertEquals(1,report.uncoveredModels().get("Ieee1992PSS1AStabilizer"));assertFalse(report.uncoveredModels().containsKey("Controller"));assertEquals(before,((ICMLStateProvider)m.getStabilizer()).getNamedStates());assertArrayEquals(entered,signature(d));return report;}
    @Test void validatorPreservesUncoveredNativeIdentityAndNeverInitializesOrEditsData()throws Exception {for(int variant=0;variant<=5;variant++)assertEquals(validation(false,variant),validation(true,variant));}
    @Test void metadataStatusAndSixNamedRecorderKeysSurviveExplicitSelection()throws Exception {for(boolean family:new boolean[]{false,true}){var context=load();var builder=new DStabNetworkBuilder(context.getDStabilityNet());var c=attach(builder,6);c.setName("Custom stabilizer");c.setCategory("Custom category");c.setStatus(false);var m=context.getDStabilityNet().getMachine("Bus1-mach1");if(family)replace(m);assertEquals("Custom stabilizer",m.getStabilizer().getName());assertEquals("Custom category",m.getStabilizer().getCategory());assertFalse(m.getStabilizer().isActive());assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));assertEquals(java.util.Set.of("delayBlock","voltageDerivativeBlock","washoutBlock","order2ndBlock","filterBlock1","filterBlock2"),((ICMLStateProvider)m.getStabilizer()).getNamedStates().keySet());assertEquals(1,m.getStabilizer().getStates(m,null).size());}}
    @Test void failedReceivingLeavesAnEmptySemanticRegistryOnBothConsumers()throws Exception {for(boolean family:new boolean[]{false,true}){var context=load();var builder=new DStabNetworkBuilder(context.getDStabilityNet());var c=attach(builder,1);c.getData().setA2(-1);var m=context.getDStabilityNet().getMachine("Bus1-mach1");if(family)replace(m);assertFalse(m.getStabilizer().initStates(m.getDStabBus(),m));assertEquals(Map.of(),((ICMLStateProvider)m.getStabilizer()).getNamedStates());}}
}
