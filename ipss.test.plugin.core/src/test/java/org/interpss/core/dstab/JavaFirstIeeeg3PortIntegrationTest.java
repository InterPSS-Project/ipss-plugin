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
import org.interpss.fadapter.psse.PsseGovernorBsgProcessor;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.gov.ieeehydro1981type3.*;
import com.interpss.dstab.mach.Machine;

/** Native record defaults and explicit family ownership, histories and affected adapter policies. */
class JavaFirstIeeeg3PortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double[] DATA={.52,.1,.1,-.1,1.2,0,.058,.4,8,1.4,.2,1,.6,1,.0001,-.0002,100};
    private static final String[] PUBLIC={"pmin","pmax","sigma","dbH","dbL","ratingScale","invRatingScale","k1","tg","k_tg","tp","velClose","velOpen","k_it","t","delta","tr","a23","a11","a13","a21","tw","t1","tw_2"};
    @TempDir Path temporary;
    private com.interpss.simu.SimuContext load(String model)throws Exception {
        IpssCorePlugin.init();String original=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_ieeeg3d.dyr"));
        StringBuilder record=new StringBuilder("1 '"+model+"' 1");for(int i=0;i<(model.equals("IEEEG3")?14:17);i++)record.append(' ').append(DATA[i]);record.append(" /");
        String text=original.lines().map(line->line.contains("'IEEEG3D'")?record.toString():line).collect(java.util.stream.Collectors.joining("\n"))+"\n";
        Path input=Files.createTempFile(temporary,"ieeeg3-",".dyr");Files.writeString(input,text);
        var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",input.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());assertInstanceOf(Ieee1981Type3HydroGovernor.class,context.getDStabilityNet().getMachine("Bus1-mach1").getGovernor());return context;
    }
    private static Ieee1981Type3HydroGovernorData data(Machine m){return m.getGovernor() instanceof Ieee1981Type3HydroGovernor g?g.getData():((Ieeeg3Models.Controller)m.getGovernor()).getData();}
    private static void profile(Ieee1981Type3HydroGovernorData d,int p){if(p==1)d.setTp(0);if(p==2){d.setTg(.0001);d.setTp(.0001);d.setTr(.0001);d.setTw(.0001);}if(p==3){d.setTrate(200);d.setDbH(.001);d.setDbL(-.002);}if(p==4){d.setPmax(.2);d.setPmin(.8);d.setVelOpen(-.2);d.setVelClose(.1);}}
    private static double[] signature(Ieee1981Type3HydroGovernorData d){double[] p=new double[32];Ieeeg3Equations.INSTANCE.applyData(new Ieeeg3Equations.Data(d),p);return Arrays.copyOf(p,17);}
    private static void replace(Machine m){var source=(Ieee1981Type3HydroGovernor)m.getGovernor();m.getControllerList().remove(source);var c=(Ieeeg3Models.Controller)Ieeeg3Models.install(DynModelSelector.legacy().use("IEEEG3",DynModelSelector.Implementation.FAMILY),source.getId(),source.getName(),source.getData(),m);c.setCategory(source.getCategory());c.setStatus(source.isActive());assertSame(c,m.getGovernor());assertSame(source.getData(),c.getData());assertEquals(1,c.getFamily().size());assertEquals(4,c.staggeredStateCount());assertEquals(source.getId(),c.getId());assertEquals(source.getName(),c.getName());}
    private List<Map<String,Double>> run(boolean family,String model,int solver,boolean fault,int variant,boolean companion)throws Exception {
        var context=load(model);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");profile(data(m),variant);var before=signature(data(m));if(family)replace(m);assertArrayEquals(before,signature(data(m)));
        if(companion)new com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController(m.getDStabBus(),m,"1",new com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data(1,1,10,.1,.0001,.1,1,1,.05));
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());double step=Math.min(.0005,.5*data(m).getA11()*data(m).getTw());algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));if(solver==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());
        var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));for(int k=0;k<(int)Math.round(.1/step);k++){if(k==(int)Math.round(.015/step)||k==(int)Math.round(.055/step))m.getGovernor().setRefPoint(k==(int)Math.round(.015/step)?.5:.4);assertTrue(algo.solveDEqnStep(true));rows.add(sample(m));}return rows;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {var values=sampleUnchecked(m);values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return values;}
    private static Map<String,Double> sampleUnchecked(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getGovernor();values.put("Pm",m.getPm());values.put("Pe",m.getPe());values.put("speed",m.getSpeed());values.put("angle",m.getAngle());values.put("Efd",m.getEfd());values.put("V.re",m.getDStabBus().getVoltage().getReal());values.put("V.im",m.getDStabBus().getVoltage().getImaginary());
        ((ICMLStateProvider)c).getNamedStates().forEach((k,v)->values.put("named."+k,v));c.getStates(m,null).forEach((k,v)->values.put("recorded."+k,((Number)v).doubleValue()));double[] raw=raw(m);for(int i=0;i<47;i++)values.put("raw."+i,raw[i]);
        for(var device:m.getDStabBus().getDynamicBusDeviceList())if(device instanceof com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController aux)aux.getNamedStates().forEach((k,v)->values.put("LCFB1."+k,v));
        return Map.copyOf(values);
    }
    private static double[] record(Ieee1981Type3HydroGovernor g,String name)throws Exception {var f=Ieee1981Type3HydroGovernor.class.getDeclaredField(name);f.setAccessible(true);Object value=f.get(g);var members=value.getClass().getRecordComponents();double[] v=new double[4];for(int i=0;i<4;i++){var method=members[i].getAccessor();method.setAccessible(true);v[i]=(double)method.invoke(value);}return v;}
    private static double[] raw(Machine m)throws Exception {
        var c=m.getGovernor();if(c instanceof Ieeeg3Models.Controller g)return g.getRawStateSnapshot();var g=(Ieee1981Type3HydroGovernor)c;double[] v=new double[47];
        for(int k=0;k<3;k++)System.arraycopy(record(g,new String[]{"state","oldState","oldDerivatives"}[k]),0,v,4*k,4);
        String[] privateNames={"reference","integrationStep","minimumTimeConstantMultiplier","initialized"};for(int i=0;i<4;i++){var f=Ieee1981Type3HydroGovernor.class.getDeclaredField(privateNames[i]);f.setAccessible(true);Object value=f.get(g);v[12+i]=value instanceof Boolean b?(b?1:0):((Number)value).doubleValue();}
        for(int i=0;i<24;i++)v[16+i]=g.getClass().getField(PUBLIC[i]).getDouble(g);
        String[] held={"staggeredInputsHeld","staggeredHeldSpeed","staggeredHeldPower","staggeredHeldFrequency","staggeredOuterStep","staggeredSubsteps"};for(int i=0;i<6;i++){var f=Ieee1981Type3HydroGovernor.class.getDeclaredField(held[i]);f.setAccessible(true);Object value=f.get(g);v[40+i]=value instanceof Boolean b?(b?1:0):((Number)value).doubleValue();}v[46]=g.getRefPoint();return v;
    }
    @Test void nativeRecordsKeepExactFieldCountsAndEstablishedAlias()throws Exception {
        for(String model:new String[]{"IEEEG3","IEEEG3D","ieeeg3du"}){assertEquals(model.equals("IEEEG3")?14:17,DynamicModelCatalog.find(model).orElseThrow().parameterCount());var m=load(model).getDStabilityNet().getMachine("Bus1-mach1");assertEquals(model.equals("IEEEG3")?0:100,data(m).getTrate());assertEquals(model.equals("IEEEG3")?"IEEEG3":"IEEEG3D",m.getGovernor().getName());}
    }
    @Test void recordCasesAndAllThreeSolversKeepFaultedAndUnfaultedCommands()throws Exception {for(String model:new String[]{"IEEEG3D","ieeeg3du"})for(int solver=0;solver<3;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,model,solver,fault,0,false),run(true,model,solver,fault,0,false));}
    @Test void pilotRatingDeadbandAndLimitProfilesKeepCompleteHistories()throws Exception {for(int variant=1;variant<=4;variant++)for(int solver=0;solver<3;solver++)assertEquals(run(false,"IEEEG3D",solver,true,variant,false),run(true,"IEEEG3D",solver,true,variant,false));}
    private org.interpss.dstab.validation.DynamicParameterValidator.Report validation(boolean family,int variant)throws Exception {var context=load("IEEEG3D");var m=context.getDStabilityNet().getMachine("Bus1-mach1");profile(data(m),variant%5);if(family)replace(m);if(variant==5)m.getGovernor().setStatus(false);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(context.getDStabilityNet(),.005,2,ignored->1);assertEquals(1,report.uncoveredModels().get("Ieee1981Type3HydroGovernor"));assertFalse(report.uncoveredModels().containsKey("Controller"));return report;}
    @Test void validatorRetainsNativeUncoveredIdentityAndInactivePolicy()throws Exception {for(int variant=0;variant<6;variant++)assertEquals(validation(false,variant),validation(true,variant));}
    @Test void lcfb1KeepsInheritedReferenceGetterAndPowerHistory()throws Exception {for(String model:new String[]{"IEEEG3","IEEEG3D"})for(int solver=0;solver<3;solver++)assertEquals(run(false,model,solver,true,3,true),run(true,model,solver,true,3,true));}
    @Test void receivingCorrectionsPreserveRawDataAndPublicEffectiveFields()throws Exception {
        double[][] values=new double[2][];for(int choice=0;choice<2;choice++){var context=load("IEEEG3D");var m=context.getDStabilityNet().getMachine("Bus1-mach1");if(choice==1)replace(m);var d=data(m);d.setTg(.003);d.setTp(.003);d.setTr(.003);d.setTw(.003);var before=signature(d);((com.interpss.dstab.controller.runtime.IntegrationStepAware)m.getGovernor()).configureIntegrationStep(.01);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(m.initStates(m.getDStabBus()));assertTrue(m.getGovernor().initStates(m.getDStabBus(),m));assertArrayEquals(before,signature(d));values[choice]=raw(m);assertEquals(.01,values[choice][24]);assertEquals(.005,values[choice][26]);assertEquals(.01,values[choice][32]);assertEquals(.01,values[choice][37]);}assertArrayEquals(values[0],values[1]);
    }
    private List<PsseGovernorBsgProcessor.Entry> policy(boolean family,String model,Path file,boolean unchanged)throws Exception {
        var context=load(model);var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());
        if(unchanged){double gate=raw(m)[1];if(m.getGovernor() instanceof Ieee1981Type3HydroGovernor g)g.applyInitialUpperTravelLimit(gate);else ((Ieeeg3Models.Controller)m.getGovernor()).applyInitialUpperTravelLimit(gate);}
        var before=raw(m);var report=PsseGovernorBsgProcessor.apply(net,PsseGovernorBsgProcessor.read(file));var after=raw(m);after[17]=before[17];assertArrayEquals(before,after);return report;
    }
    @Test void bsgKeepsQualifiedShortRecordAndUnsupportedLongRecordPolicies()throws Exception {
        for(String model:new String[]{"IEEEG3","IEEEG3D","ieeeg3du"})for(int code=0;code<=2;code++)for(boolean unchanged:new boolean[]{false,true}){Path file=temporary.resolve("policy.bsg");Files.writeString(file,"1, 'GEN', 16.5, '1', "+code+"\n1, 'GEN', 16.5, '1', "+code+"\n");var a=policy(false,model,file,unchanged);assertEquals(a,policy(true,model,file,unchanged));var expected=code==0?PsseGovernorBsgProcessor.Status.NORMAL:!model.equals("IEEEG3")?PsseGovernorBsgProcessor.Status.UNSUPPORTED_MODEL:unchanged?PsseGovernorBsgProcessor.Status.UNCHANGED:PsseGovernorBsgProcessor.Status.APPLIED;assertEquals(expected,a.getFirst().status());assertEquals(code==0||!model.equals("IEEEG3")?expected:PsseGovernorBsgProcessor.Status.DUPLICATE_OWNER,a.get(1).status());}
    }
    @Test void shorterRecordKeepsFamilyMachineBaseAndCoupledHistories()throws Exception {for(int solver=0;solver<3;solver++)for(boolean fault:new boolean[]{false,true})assertEquals(run(false,"IEEEG3",solver,fault,0,false),run(true,"IEEEG3",solver,fault,0,false));}
    @Test void compatibilityGetterAndInactiveRecorderRemainNative()throws Exception {
        for(boolean family:new boolean[]{false,true}){var context=load("IEEEG3D");var m=context.getDStabilityNet().getMachine("Bus1-mach1");if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());m.getGovernor().setRefPoint(.8);assertNotEquals(0,raw(m)[12]);assertEquals(0,raw(m)[46]);m.getGovernor().setStatus(false);assertEquals(0,m.getGovernor().getStates(m,null).get(com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_GOV_PM));}
    }
    @Test void coarseProfileMatrixRetainsNativeAcceptanceAndFirstFailure()throws Exception {
        int failures=0;
        for(int variant=1;variant<=4;variant++)for(int solver=0;solver<3;solver++){
            var contexts=new ArrayList<com.interpss.simu.SimuContext>();
            for(boolean family:new boolean[]{false,true}){var context=load("IEEEG3D");var net=context.getDStabilityNet();var m=net.getMachine("Bus1-mach1");profile(data(m),variant);if(family)replace(m);var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());if(solver==1)algo.setSolver(new DStabSolverImpl(algo));if(solver==2)algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.027,.016),"Fault");assertTrue(algo.initialization());contexts.add(context);}
            boolean rejected=false;
            for(int k=0;k<200;k++){
                boolean[] success=new boolean[2];int i=0;
                for(var context:contexts){var m=context.getDStabilityNet().getMachine("Bus1-mach1");if(k==30||k==110)m.getGovernor().setRefPoint(k==30?.5:.4);success[i++]=context.getDynSimuAlgorithm().solveDEqnStep(true);}
                assertEquals(success[0],success[1]);var nativeRow=sampleUnchecked(contexts.get(0).getDStabilityNet().getMachine("Bus1-mach1"));var familyRow=sampleUnchecked(contexts.get(1).getDStabilityNet().getMachine("Bus1-mach1"));assertEquals(nativeRow,familyRow,"coarse step="+k);
                if(!success[0]||nativeRow.values().stream().anyMatch(v->!Double.isFinite(v))){rejected=true;System.out.println("IEEEG3_NATIVE_COARSE_REJECTION variant="+variant+" solver="+solver+" step="+k+" time="+contexts.get(0).getDynSimuAlgorithm().getSimuTime());break;}
            }
            if(rejected)failures++;System.out.println("IEEEG3_NATIVE_COARSE_STATUS variant="+variant+" solver="+solver+" finite="+!rejected);
        }
        assertTrue(failures>0,"Retain the original matrix failure, without assuming which solver caused it");
    }

}
