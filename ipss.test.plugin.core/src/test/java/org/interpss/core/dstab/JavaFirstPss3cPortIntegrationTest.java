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
import com.interpss.dstab.controller.pss.ieee2016pss3c.Ieee2016PSS3CStabilizer;
import com.interpss.dstab.controller.pss.ieee2016pss3c.Ieee2016PSS3CStabilizerData;
import com.interpss.dstab.controller.pss.ieee2016pss3c.Pss3cModels;
import com.interpss.dstab.mach.Machine;

/** Typed builder/consumer port checks; model equations remain in private Core. */
class JavaFirstPss3cPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/",DYR="SMIB_v33_genrou_esst1a.dyr",REFERENCE="SMIB_v33_genrou_esst1a_pss3c.dyr";
    private static final String[] KEYS={"input1Transducer","input1Washout","input2Transducer","input2Washout","mainWashout","notch1","notch1","notch2","notch2"};
    @TempDir Path temporary;
    private com.interpss.simu.SimuContext load()throws Exception {return load(false);}
    private com.interpss.simu.SimuContext load(boolean reference)throws Exception {IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();if(reference)return loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+REFERENCE);return loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}").loadDStab(ROOT+"SMIB_v33.raw",ROOT+DYR);}
    private static Ieee2016PSS3CStabilizerData data(Machine m){return m.getStabilizer() instanceof Ieee2016PSS3CStabilizer c?c.getPss3cData():((Pss3cModels.Controller)m.getStabilizer()).getPss3cData();}
    private static double[] signature(Ieee2016PSS3CStabilizerData d){return new double[]{d.ics1(),d.remoteBus1(),d.ics2(),d.remoteBus2(),d.k1(),d.t1(),d.tw1(),d.k2(),d.t2(),d.tw2(),d.tw3(),d.a1(),d.a2(),d.a3(),d.a4(),d.a5(),d.a6(),d.a7(),d.a8(),d.vstmax(),d.vstmin(),d.pssActivation(),d.pssDeactivation(),d.xcomp(),d.tcomp(),d.tpgfilt()};}
    private static double[] parameters(int code1,int code2,int variant,boolean remote){
        return new double[]{code1,remote?2:0,code2,remote?999:0,
                variant==4?-3:3,variant==1?0:.125,variant==1?0:.5,
                -2,variant==1?0:.25,variant==1?0:.75,variant==1?0:variant==5?-1:1,
                .375,.125,variant==3?0:.25,variant==2||variant==3?0:.0625,
                .25,.0625,variant==3?0:.5,variant==2||variant==3?0:.125,
                .03125,-.015625,variant==6?.6:-.1,variant==6?.4:-.1,.2,.02,variant==7?0:.05};
    }
    private static Ieee2016PSS3CStabilizer attach(DStabNetworkBuilder builder,int code1,int code2,int variant,boolean remote){return builder.addPss3c("Bus1","1",parameters(code1,code2,variant,remote));}
    private static Object privateField(Object object,String name)throws Exception {var field=com.interpss.dstab.controller.pss.ieee2005pss3b.Ieee2005PSS3BStabilizer.class.getDeclaredField(name);field.setAccessible(true);return field.get(object);}
    private static void replace(Machine m)throws Exception {var old=(Ieee2016PSS3CStabilizer)m.getStabilizer();var d=old.getPss3cData();String id=old.getId(),name=old.getName(),category=old.getCategory();boolean active=old.isActive();double one=old.one,reference=old.getRefPoint();
        var first=(com.interpss.dstab.BaseDStabBus<?,?>)privateField(old,"input1Bus");var second=(com.interpss.dstab.BaseDStabBus<?,?>)privateField(old,"input2Bus");m.getControllerList().remove(old);
        var c=assertInstanceOf(Pss3cModels.Controller.class,Pss3cModels.install(DynModelSelector.legacy().use("PSS3C",DynModelSelector.Implementation.FAMILY),id,d,m));c.setName(name);c.setCategory(category);c.setStatus(active);c.one=one;c.setRefPoint(reference);c.setInputSignalBuses(first,second);
        assertSame(c,m.getStabilizer());assertSame(d,c.getPss3cData());assertEquals(id,c.getId());assertEquals(name,c.getName());assertEquals(category,c.getCategory());assertEquals(active,c.isActive());
    }
    private static double privateNumber(Object object,String name)throws Exception {var field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.getDouble(object);}
    private static double[] raw(Machine m,boolean first)throws Exception {double[] values=new double[11];if(m.getStabilizer() instanceof Pss3cModels.Controller c){for(int i=0;i<11;i++)values[i]=(first?c.getFamily().store().f0:c.getFamily().store().x)[i][c.getRow()];return values;}
        var c=(Ieee2016PSS3CStabilizer)m.getStabilizer();for(int i=0;i<9;i++){var block=c.getNamedStateBlocks().get(KEYS[i]);if(i>=5){values[i]=!first&&i%2==1?block.getStateX():privateNumber(block,first?(i%2==1?"oldX1Derivative":"oldX2Derivative"):"x2");}else values[i]=first?((CMLControlBlock1stOrderAdapter)block).getDX_dt():block.getStateX();}values[9]=privateNumber(c,first?"compensatedWashoutDerivative":"compensatedWashoutState");values[10]=privateNumber(c,first?"pgenFilterDerivative":"filteredPgen");return values;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {var values=new LinkedHashMap<String,Double>();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());values.put("frequency",m.getDStabBus().getFreq());
        var c=m.getStabilizer();values.put("Vs",c.getOutput(m));for(boolean first:new boolean[]{false,true}){double[] x=raw(m,first);for(int i=0;i<11;i++)values.put((first?"first.":"state.")+i,x[i]);}
        ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));m.getExciter().getStates(m,null).forEach((k,v)->values.put("exciter."+k,((Number)v).doubleValue()));
        if(c instanceof Ieee2016PSS3CStabilizer n){values.put("signal",n.getCompensatedFrequencySignal());values.put("filteredPower",n.getFilteredPgen());values.put("active",n.isPssActive()?1.0:0.0);values.put("compensatedTrial",privateNumber(n,"compensatedWashoutTrial"));values.put("powerTrial",privateNumber(n,"pgenFilterTrial"));}
        else{var f=(Pss3cModels.Controller)c;values.put("signal",f.getCompensatedFrequencySignal());values.put("filteredPower",f.getFilteredPgen());values.put("active",f.isPssActive()?1.0:0.0);values.put("compensatedTrial",f.getFamily().discrete(f.getRow(),3));values.put("powerTrial",f.getFamily().discrete(f.getRow(),5));}
        if(c instanceof Pss3cModels.Controller f)assertEquals(f.getNamedStates(),f.getRecordedStates());values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    private List<Map<String,Double>> run(boolean family,int code1,int code2,int solver,boolean fault,int variant,boolean publication,boolean remote)throws Exception {return run(family,code1,code2,solver,fault,variant,publication,remote,false);}
    private List<Map<String,Double>> run(boolean family,int code1,int code2,int solver,boolean fault,int variant,boolean publication,boolean remote,boolean reference)throws Exception {var context=load(reference);var net=context.getDStabilityNet();var builder=new DStabNetworkBuilder(net);if(!reference)assertNotNull(attach(builder,code1,code2,variant,remote));var m=net.getMachine("Bus1-mach1");if(variant==4)((Ieee2016PSS3CStabilizer)m.getStabilizer()).one=-.75;double[] entered=signature(data(m));if(family)replace(m);assertArrayEquals(entered,signature(data(m)));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(reference?.0005:.00025);algo.setTotalSimuTimeSec(reference?1:.08);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,reference?.05:.017,reference?.05:.009),"Fault");assertTrue(algo.initialization());assertArrayEquals(entered,signature(data(m)));
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));double movement=0;for(int k=0;k<(reference?2000:320);k++){if(publication&&(k==60||k==120||k==200)){m.getStabilizer().getClass().getField("vstmax").setDouble(m.getStabilizer(),k==60?0:.03125);m.getStabilizer().getClass().getField("vstmin").setDouble(m.getStabilizer(),k==60?0:-.015625);m.getStabilizer().setStatus(k!=120);}assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));movement=Math.max(movement,Math.abs(rows.get(rows.size()-1).get("Pe")-rows.get(0).get("Pe")));}if(fault)assertTrue(movement>1e-5,"Fault must move power");assertArrayEquals(entered,signature(data(m)));return rows;
    }
    @Test void typedBuilderKeepsAllTwentySixValuesAndEveryAdmittedSelectorPair()throws Exception {
        for(int code1=1;code1<=6;code1++)for(int code2=0;code2<=5;code2++){
            var context=load();var net=context.getDStabilityNet();double[] p=parameters(code1,code2,0,false);var c=new DStabNetworkBuilder(net).addPss3c("Bus1","1",p);assertNotNull(c);
            assertArrayEquals(p,signature(c.getPss3cData()));double[] expected=p.clone();java.util.Arrays.fill(p,-99);assertArrayEquals(expected,signature(c.getPss3cData()));
            var m=net.getMachine("Bus1-mach1");replace(m);assertArrayEquals(expected,signature(data(m)));
        }
    }
    @Test void parserKeepsNativeSchemaAndExactRecordBeforeExplicitSelection()throws Exception {var context=load();var net=context.getDStabilityNet();Path path=temporary.resolve("pss3c.dyr");Files.writeString(path,"1 'PSS3C' '1' 5 2 3 999 3 .125 .5 -2 .25 .75 1 .375 .125 .25 .0625 .25 .0625 .5 .125 .03125 -.015625 -.1 -.1 .2 .02 .05 /\n");var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(path.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());var m=net.getMachine("Bus1-mach1");var nativeController=assertInstanceOf(Ieee2016PSS3CStabilizer.class,m.getStabilizer());assertEquals(2,nativeController.getPss3cData().remoteBus1());assertEquals(999,nativeController.getPss3cData().remoteBus2());assertSame(net.getDStabBus("Bus2"),privateField(nativeController,"input1Bus"));var expected=signature(nativeController.getPss3cData());replace(m);assertArrayEquals(expected,signature(data(m)));assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));}
    @Test void allSelectorsKeepOrdinarySolverFlatAndFaultTraces()throws Exception {for(int[] codes:new int[][]{{1,3},{2,5},{3,4},{4,1},{5,2},{6,0}})for(int solver=0;solver<2;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,codes[0],codes[1],solver,fault,0,false,false),run(true,codes[0],codes[1],solver,fault,0,false,false));}
    @Test void bypassReducedSignedAndNegativeWashoutGraphsKeepConsumerTraces()throws Exception {for(int variant=1;variant<=7;variant++)for(int solver=0;solver<2;solver++)assertEquals(run(false,6,5,solver,true,variant,false,false),run(true,6,5,solver,true,variant,false,false));}
    @Test void remoteVoltageFrequencyAndDerivativeHistoriesKeepBothSolverTraces()throws Exception {for(int code:new int[]{2,5,6})for(int solver=0;solver<2;solver++)assertEquals(run(false,code,3,solver,true,0,false,true),run(true,code,3,solver,true,0,false,true));}
    @Test void liveClampsAndInactivePublicationKeepExciterAndRecorderTiming()throws Exception {for(int solver=0;solver<2;solver++)assertEquals(run(false,6,5,solver,true,3,true,false),run(true,6,5,solver,true,3,true,false));}
    @Test void invalidSelectorsCardinalityConstantsAndMissingMachineKeepExistingDevice()throws Exception {
        var context=load();var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);attach(b,1,3,0,false);var m=net.getMachine("Bus1-mach1");replace(m);var existing=m.getStabilizer();
        for(int index:new int[]{0,2})for(int code:index==0?new int[]{-1,0,7}:new int[]{-1,6,7}){double[] p=parameters(1,3,0,false);p[index]=code;assertNull(b.addPss3c("Bus1","1",p));}
        for(int index:new int[]{24,25}){double[] p=parameters(1,3,0,false);p[index]=-1;assertNull(b.addPss3c("Bus1","1",p));}
        for(int index:new int[]{23,24}){double[] p=parameters(6,3,0,false);p[index]=0;assertNull(b.addPss3c("Bus1","1",p));}
        double[] badLogic=parameters(1,3,0,false);badLogic[21]=.2;badLogic[22]=.4;assertNull(b.addPss3c("Bus1","1",badLogic));
        for(double[] p:new double[][]{null,new double[25],new double[27]})assertNull(b.addPss3c("Bus1","1",p));assertNull(b.addPss3c("missing","1",parameters(1,3,0,false)));assertSame(existing,m.getStabilizer());
    }
    @Test void strictAndLenientCardinalityRejectionRetainTheSelectedController()throws Exception {
        for(boolean strict:new boolean[]{false,true})for(int count:new int[]{25,27}){
            var context=load();var net=context.getDStabilityNet();var b=new DStabNetworkBuilder(net);attach(b,1,3,0,false);var m=net.getMachine("Bus1-mach1");replace(m);var existing=m.getStabilizer();
            var record=new StringBuilder("1 'PSS3C' '1'");for(int i=0;i<count;i++)record.append(" 1");Path path=temporary.resolve("bad-"+strict+"-"+count+".dyr");Files.writeString(path,record.append(" /\n").toString());
            var parser=new PSSEDStabDirectParser(b).setStrictImport(strict);if(strict)assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(path.toString()));else parser.parseDynFile(path.toString());assertFalse(parser.getLastImportReport().isStrictlyComplete());assertSame(existing,m.getStabilizer());
        }
    }
    @Test void missingRemoteSignalBusesFallBackToLocalWithoutEditingTheRecord()throws Exception {
        var context=load();var net=context.getDStabilityNet();double[] p=parameters(5,2,0,true);p[1]=998;p[3]=999;var c=new DStabNetworkBuilder(net).addPss3c("Bus1","1",p);var m=net.getMachine("Bus1-mach1");
        assertSame(m.getDStabBus(),privateField(c,"input1Bus"));assertSame(m.getDStabBus(),privateField(c,"input2Bus"));replace(m);assertArrayEquals(p,signature(data(m)));assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));
    }
    @Test void exactNativeReferenceFixtureKeepsBothSolverFlatAndFaultTraces()throws Exception {
        for(int solver=0;solver<2;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,6,3,solver,fault,0,false,false,true),run(true,6,3,solver,fault,0,false,false,true));
    }
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,boolean inactive)throws Exception {var context=load();var net=context.getDStabilityNet();attach(new DStabNetworkBuilder(net),1,3,0,false);var m=net.getMachine("Bus1-mach1");m.getStabilizer().setStatus(!inactive);if(family)replace(m);var before=signature(data(m));var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(net,.00025,2,ignored->1);assertEquals(1,report.uncoveredModels().get("Ieee2016PSS3CStabilizer"));assertFalse(report.uncoveredModels().containsKey("Controller"));assertArrayEquals(before,signature(data(m)));assertThrows(NullPointerException.class,()->((ICMLStateProvider)m.getStabilizer()).getNamedStates());return report;}
    @Test void validatorKeepsCanonicalUncoveredIdentityWithoutReceivingOrDataEdits()throws Exception {for(boolean inactive:new boolean[]{false,true})assertEquals(validation(false,inactive),validation(true,inactive));}
    @Test void metadataStatusAndElevenNamedKeysSurviveExplicitSelection()throws Exception {for(boolean family:new boolean[]{false,true}){var context=load();var net=context.getDStabilityNet();var c=attach(new DStabNetworkBuilder(net),6,5,0,false);c.setName("Custom stabilizer");c.setCategory("Custom category");c.setStatus(false);var m=net.getMachine("Bus1-mach1");if(family)replace(m);assertEquals("Custom stabilizer",m.getStabilizer().getName());assertEquals("Custom category",m.getStabilizer().getCategory());assertFalse(m.getStabilizer().isActive());assertTrue(m.getStabilizer().initStates(m.getDStabBus(),m));assertEquals(java.util.Set.of("input1Transducer","input1Washout","input2Transducer","input2Washout","mainWashout","notch1State1","notch1State2","notch2State1","notch2State2","compensatedFrequencyWashout","generatorPowerFilter"),((ICMLStateProvider)m.getStabilizer()).getNamedStates().keySet());assertEquals(1,m.getStabilizer().getStates(m,null).size());}}
}
