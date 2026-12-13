package org.interpss.core.dstab;

import com.interpss.dstab.engine.*;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.controller.equation.FamilyRecorder;
import com.interpss.dstab.controller.equation.DynModelSelector;

/** Original IEEE9 physical-engine check using the shared original profile,
 * thirty channels and every accepted/event-side point. Test instrumentation
 * reuses existing automatic recording without adding a network solve. The
 * source-compatible stage-Q observation is distinct from settled terminal VI.
 * Mapping: docs/java-first-original-ieee9-physical-qualification.md. */
public class OriginalIeee9PhysicalEngineLgTest {
    private static final ObjectMapper JSON=new ObjectMapper();
    private static final List<String> MACHINES=OriginalIeee9Profile.machineIds();

    @Test public void originalFiveMillisecondPhysicalArmRetainsAllThirtyChannelsAndEventSides()throws Exception {
        IpssCorePlugin.init();
        Path inputs=OriginalIeee9Profile.inputRoot();OriginalIeee9Profile.verifyInputs(inputs);
        var nativeReference=OriginalIeee9Profile.run(false);save("native-reference",nativeReference);
        var selector=DynModelSelector.legacy();
        for(String key:List.of("IEEEVC_GENROU","IEEEVC_SALIENT","IEEET1","TCDR"))selector.use(key,DynModelSelector.Implementation.LEGACY);
        var loader=new PSSEMultiFileLoader().setDynamicModelSelector(selector);
        String root=inputs.toAbsolutePath()+java.io.File.separator;
        var context=loader.loadDStab(root+"ieee9.raw",root+"ieee9.seq",root+"ieee9_dyn_fullModel_v33.dyr");
        var source=context.getDStabilityNet();
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertEquals(9,loader.getLastDynamicImportReport().totalRecordCount());
        assertEquals(9,loader.getLastDynamicImportReport().count(org.interpss.fadapter.psse.dyr.DynamicModelImportStatus.ATTACHED));
        assertFalse(source.isDStabNetInitialized());
        assertEquals(com.interpss.dstab.StaticLoadModel.CONST_I,source.getStaticLoadModel());
        assertEquals(com.interpss.dstab.StaticLoadModel.CONST_Z,source.getReactiveStaticLoadModel());
        assertFalse(source.isStaticLoadIncludedInYMatrix());
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
        // No native dynamic initialization or initialized native state is read.
        var sourceImage=new OriginalIeee9SourceImage(source);var unprimed=sourceImage.snapshot();
        Class<?> circuitClass=Class.forName("org.interpss.core.dstab.IndependentIeee9Network");
        Method capture=circuitClass.getDeclaredMethod("capture",com.interpss.dstab.BaseDStabNetwork.class);capture.setAccessible(true);
        Object circuit=capture.invoke(null,source);OriginalIeee9SourceImage.primeMetadata(source);
        var cold=sourceImage.snapshot();var primingDeltas=OriginalIeee9SourceImage.differences(unprimed,cold);
        var allBuses=new ArrayList<String>();for(int k=1;k<=9;k++)allBuses.add("Bus"+k);
        var prepared=loader.prepareFamilyDStab(context,NetworkSolver.Backend.SPARSE,.005,
                NetworkIteration.converged(80,1e-11).withStepRollback(),
                new EngineMeasurementSelection(allBuses).withCorrectorStageReactivePower(MACHINES),new EngineFaultSelection(List.of("Bus5")),
                PhysicalModelPolicies.retained().withIeeeVcSalientFiveMillisecondMe());
        assertTrue(prepared.unappliedGovernorPolicy().isEmpty());
        assertEquals(prepared.governorPolicyReport(),loader.getLastFamilyGovernorPolicyReport());
        FamilyDStab engine=prepared.engine();
        engine.busFault("Bus5",SimpleFaultCode.GROUND_LG,Complex.ZERO,1.,.05);
        var channelAdapter=new OriginalIeee9PhysicalChannels(engine);
        FamilyRecorder recorder=channelAdapter.prepareRecorder();
        // Cold independent network checker is supplied by the separate oracle
        // helper; absence rejects rather than silently omitting physical KCL.
        Method check=circuitClass.getDeclaredMethod("check",double.class,String.class,boolean.class,double[].class,double[].class,double[].class,double[].class);check.setAccessible(true);
        Field active=FamilyDStab.class.getDeclaredField("automaticRecording");active.setAccessible(true);
        assertNull(active.get(engine));Class<?> automatic=Class.forName(FamilyDStab.class.getName()+"$AutomaticRecording");
        Constructor<?> constructor=automatic.getDeclaredConstructor(FamilyDStab.class,double.class,double.class,int.class,FamilyRecorder.Batch.class);constructor.setAccessible(true);
        Object observer=constructor.newInstance(engine,.005,15.,5,recorder.prepareBatch(4));
        var coldDeltas=OriginalIeee9SourceImage.coldMetadataDeltas(cold,sourceImage.snapshot());
        var runtimeSource=sourceImage.snapshot();
        recorder.record(0);active.set(engine,observer);Throwable stepFailure=null;
        try{for(int step=0;step<3000;step++)engine.step(.005);}
        catch(RuntimeException|Error failure){stepFailure=failure;}
        finally{active.set(engine,null);}
        var rawColumns=new ArrayList<Map<String,Object>>();
        for(int k=0;k<recorder.channelCount();k++){var selection=recorder.channel(k);rawColumns.add(Map.of("family",selection.family().name(),"row",selection.row(),"kind",selection.kind().name(),"name",selection.name(),"values",recorder.values(k)));}
        var runtimeAfter=sourceImage.snapshot();
        save("physical-raw",Map.of("times",recorder.times(),"columns",rawColumns,"terminalTime",engine.time(),"failure",stepFailure==null?"":stepFailure.toString(),"sourceBeforeRuntime",runtimeSource,"sourceAfterRuntime",runtimeAfter,"coldMetadataDeltas",coldDeltas,"coldPrimingDeltas",primingDeltas));
        if(stepFailure instanceof RuntimeException failure)throw failure;
        if(stepFailure instanceof Error failure)throw failure;
        assertEquals(15.,engine.time(),1e-12);
        var points=new ArrayList<Map<String,Object>>();
        for(int n=0;n<recorder.size();n++) {
            double t=recorder.time(n);String side=side(recorder,n);
            var values=channelAdapter.decoded(recorder,n);
            double[] vr=new double[9],vi=new double[9],ir=new double[3],ii=new double[3];
            for(int b=1;b<=9;b++){vr[b-1]=channelAdapter.raw(recorder,n,"Bus"+b+"/VR");vi[b-1]=channelAdapter.raw(recorder,n,"Bus"+b+"/VI");}
            for(int m=0;m<3;m++){ir[m]=channelAdapter.raw(recorder,n,MACHINES.get(m)+"/CURRENT_REAL");ii[m]=channelAdapter.raw(recorder,n,MACHINES.get(m)+"/CURRENT_IMAG");}
            Object physics;Map<String,Double> freshQ=channelAdapter.freshTerminalQ(recorder,n);
            var qErrors=new TreeMap<String,Double>();
            try{
                physics=check.invoke(circuit,t,side,faultActive(t,side),vr,vi,ir,ii);
                var independent=(Map<?,?>)physics;
                for(String id:MACHINES){double expected=((Number)independent.get(id+".TERMINAL_Q_SYSTEM")).doubleValue()/channelAdapter.machineRating(id);
                    double error=Math.abs(expected-freshQ.get(id));qErrors.put(id,error);
                    assertTrue(error<=2e-12,"Independent accepted physical terminal Q/base identity "+id+" #"+n+" "+side+": "+error);}
            }
            catch(ReflectiveOperationException|RuntimeException|Error failure){
                save("physical-network-failure",Map.of("position",n,"time",t,"side",side,"values",values,
                        "failure",failure.toString(),"availableRawPoints",recorder.size(),"previousCheckedPoints",points));
                throw failure;
            }
            points.add(Map.of("position",n,"time",t,"side",side,"values",values,"physics",physics,
                    "physicalFreshQMachinePu",freshQ,"independentPhysicalQErrors",qErrors));
        }
        save("physical-trajectory",Map.of("points",points,"count",recorder.size(),"outputChannels",30,
                "passiveMeasurementRows",9,"machineRows",3,"controllerRows",6,"governorPolicy",prepared.governorPolicyReport(),
                "qgenObservationRole","EXPLICIT_NATIVE_CORRECTOR_STAGE_CACHE"));
        assertEquals(603,recorder.size(),"All canonical and both event-side points retained");
        assertEquals(runtimeSource,runtimeAfter,"Native source fields untouched by physical runtime");
        assertFalse(source.isDStabNetInitialized());
        var nativeTree=nativeReference.channels();
        var maxima=new TreeMap<String,Double>();var failures=new ArrayList<Map<String,Object>>();
        for(String channel:channelAdapter.decoded(recorder,0).keySet()) {
            var original=nativeTree.get(channel);assertNotNull(original,channel);assertEquals(603,original.size());
            double rail=rail(channel,channelAdapter),maximum=0;
            for(int n=0;n<603;n++) {
                double t=original.get(n).time();assertEquals(t,recorder.time(n),1e-12,"Same original side/time "+channel+" #"+n);
                double expected=original.get(n).value();
                if(channel.endsWith(".angle")||channel.endsWith(".absoluteAngle"))expected=Math.toRadians(expected);
                double actual=channelAdapter.decoded(recorder,n).get(channel),error=Math.abs(expected-actual);maximum=Math.max(maximum,error);
                if(error>rail)failures.add(Map.of("channel",channel,"position",n,"time",t,"side",side(recorder,n),"expected",expected,"actual",actual,"error",error,"rail",rail));
            }
            maxima.put(channel,maximum);
        }
        save("physical-comparison",Map.of("channels",30,"points",603,"maxima",maxima,"failures",failures,"referenceRole","fresh original native retained runtime from shared profile fixture"));
        assertTrue(failures.isEmpty(),"Original full-case numeric channel discrepancies: "+failures.size());
        assertEquals(.71639,channelAdapter.decoded(recorder,0).get("Bus1-mach1.pe"),1e-4);
        assertEquals(.71639,channelAdapter.decoded(recorder,20).get("Bus1-mach1.pe"),1e-4);
    }
    static boolean faultActive(double t,String side){if(t==1.)return side.equals("POST_EVENT");if(t==1.05)return side.equals("PRE_EVENT");return t>1.&&t<1.05;}
    static String side(FamilyRecorder r,int n){double t=r.time(n);if(t==1.||t==1.05){boolean prior=n>0&&r.time(n-1)==t;return prior?"POST_EVENT":"PRE_EVENT";}return "CANONICAL";}
    private static double rail(String c,OriginalIeee9PhysicalChannels a){if(c.endsWith(".ifd"))return a.ifdRail(c.substring(0,c.lastIndexOf('.')));if(c.endsWith(".angle")||c.endsWith(".absoluteAngle"))return .01;if(c.endsWith(".speed")||c.endsWith(".frequency"))return 1e-4;if(c.endsWith(".efd"))return .03;return 1e-3;}
    /** Optional private diagnostic export; default test runs create no files. */
    private static void save(String name,Object value)throws Exception {
        String selected=System.getProperty("interpss.ieee9Physical.evidence");if(selected==null||selected.isBlank())return;
        Path root=Path.of(selected);Files.createDirectories(root);
        byte[] bytes=JSON.writerWithDefaultPrettyPrinter().writeValueAsBytes(value);
        if(bytes.length>16*1024*1024)throw new IllegalStateException("Bounded diagnostic export exhausted");
        if(Files.getFileStore(root).getUsableSpace()<2L*1024*1024*1024)throw new IllegalStateException("Diagnostic disk reserve unavailable");
        Files.write(root.resolve(name+".json"),bytes);
    }
}
