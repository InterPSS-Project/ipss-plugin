package org.interpss.core.dstab;
import org.interpss.test.DynamicTestSettings;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import com.google.gson.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelImportStatus;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.Machine;
import com.interpss.simu.SimuContext;

/** Original records exercise shared controller roles and machine ports. Scalar
 * laws and independent physical references are qualified in the Core slices. */
class JavaFirstSharedPhysicalBatchIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/",HOST="Bus1-mach1";
    private static final NetworkIteration POLICY=NetworkIteration.converged(80,1e-11).withStepRollback();
    private record Profile(String dyr,String family,ControllerRecording.Role role,double step,String machineFamily) { }
    private static Profile stabilizer(String suffix,String family){return new Profile("SMIB_v33_genrou_esst1a_"+suffix+".dyr",family,ControllerRecording.Role.STABILIZER,.0025,"IEEEVC_GENROU");}
    private static final List<Profile> STABILIZERS=List.of(stabilizer("pss4b","PSS4B"),stabilizer("pss4c","PSS4C"),stabilizer("pss5c_native","PSS5C_NATIVE"));
    private static final List<Profile> EXCITERS=List.of(new Profile("SMIB_v33_genrou_ac9c.dyr","AC9C",ControllerRecording.Role.EXCITER,.0025,"IEEEVC_GENROU"),new Profile("SMIB_v33_genrou_ac11c.dyr","AC11C",ControllerRecording.Role.EXCITER,.0025,"IEEEVC_GENROU"));
    private static final Profile GENQEJ=new Profile("SMIB_v33_genqej.dyr","GENQEJ_0",null,.00025,"GENQEJ_0");
    private record Loaded(PSSEMultiFileLoader loader,SimuContext context,Profile profile) { }
    private record Bound(FamilyDStab engine,ModelFamily<?> node,ModelFamily<?> machine,ModelFamily<?> exciter) { }
    private static Loaded load(Profile profile)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+profile.dyr);
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete(),profile.dyr);assertTrue(loader.getLastGovernorBlockingEntries().isEmpty());
        var flow=context.getDynSimuAlgorithm().getAclfAlgorithm();flow.setTolerance(1e-12);assertTrue(flow.loadflow());return new Loaded(loader,context,profile);
    }
    private static List<Machine> machines(Loaded source){
        var result=new ArrayList<Machine>();for(var bus:source.context.getDStabilityNet().getBusList())for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof Machine m)result.add(m);assertFalse(result.isEmpty());return result;
    }
    private static double[] nativePoint(Machine m){return new double[]{m.getAngle(),m.getSpeed(),m.getPe(),m.getPm(),m.getEfd()};}
    private static Map<String,double[]> nativePoints(Loaded source){var points=new LinkedHashMap<String,double[]>();for(var m:machines(source))points.put(m.getId(),nativePoint(m));return points;}
    private static void sameNative(Loaded source,Map<String,double[]> expected){for(var m:machines(source))assertArrayEquals(expected.get(m.getId()),nativePoint(m),m.getId());}
    private static Object data(Loaded source)throws Exception {
        var machine=source.context.getDStabilityNet().getMachine(HOST);
        if(source.profile.role==null)return machine.getClass().getMethod("getGenqejData").invoke(machine);
        Object controller=source.profile.role==ControllerRecording.Role.STABILIZER?machine.getStabilizer():machine.getExciter();
        return controller.getClass().getMethod("getData").invoke(controller);
    }
    private static JsonElement signature(Loaded source)throws Exception{return new Gson().toJsonTree(data(source));}
    private static Bound prepare(Loaded source,NetworkSolver.Backend backend) {
        var prepared=source.loader.prepareFamilyDStab(source.context,backend,source.profile.step,POLICY);
        assertTrue(prepared.governorPolicyReport().isEmpty());assertTrue(prepared.unappliedGovernorPolicy().isEmpty());var engine=prepared.engine();ModelFamily<?> exciter=null;
        if(source.profile.role==ControllerRecording.Role.STABILIZER){var channels=engine.prepareControllerRecording(1,ControllerRecording.Selection.all(HOST,ControllerRecording.Role.EXCITER));exciter=engine.family(channels.channels().getFirst().family());}
        return new Bound(engine,engine.family(source.profile.family),engine.family(source.profile.machineFamily),exciter);
    }
    private static double state(ModelFamily<?> f,String name){for(int k=0;k<f.layout().stateCount();k++)if(f.layout().stateName(k).equals(name))return f.state(0,k);throw new IllegalArgumentException(name);}
    private static double output(ModelFamily<?> f,String name){return f.store().y[f.layout().outputIndex(name)][0];}
    private static double input(ModelFamily<?> f,String name){return f.inputValue(0,f.layout().inputIndex(name));}
    private static boolean hasInput(ModelFamily<?> f,String name){for(int k=0;k<f.layout().inputColumnCount();k++)if(f.layout().inputName(k).equals(name))return true;return false;}
    private static void ports(Bound b,Profile profile){
        if(profile.role==ControllerRecording.Role.STABILIZER){
            assertEquals(state(b.machine,"Speed"),input(b.node,"SPEED"));
            if(hasInput(b.node,"POWER"))assertEquals(output(b.machine,"PE"),input(b.node,"POWER"),1e-12);
            assertEquals(output(b.node,"VS"),input(b.exciter,"VS"),1e-12);
        } else if(profile.role==ControllerRecording.Role.EXCITER){
            for(String key:new String[]{"VTR","VTI","ITR","ITI"})assertEquals(output(b.machine,key),input(b.node,key));
            assertEquals(input(b.node,"ITR"),input(b.node,"I2R"));assertEquals(input(b.node,"ITI"),input(b.node,"I2I"));
            for(String key:new String[]{"IFD","IFD_AFTER"})assertEquals(output(b.machine,"LADIFD"),input(b.node,key));
            assertEquals(output(b.node,"EFD"),input(b.machine,"EFD"),1e-12);
        } else {
            assertEquals(output(b.machine,"PE"),b.engine.sample().get(HOST+".pe"));
            assertTrue(output(b.machine,"MAGNETIC_ARGUMENT")>=output(b.machine,"AIR_GAP_FLUX"));
        }
    }
    private static void poison(Loaded source)throws Exception {
        for(var m:machines(source)){m.setSpeed(Double.NaN);m.setPe(Double.NaN);m.setPm(Double.NaN);m.setEfd(Double.NaN);m.setH(Double.NaN);m.getMachData().setXd(Double.NaN);}
        Object entered=data(source);for(var method:entered.getClass().getMethods())if(method.getName().startsWith("set")&&Arrays.equals(method.getParameterTypes(),new Class<?>[]{double.class})) {
            try{method.invoke(entered,Double.NaN);}catch(java.lang.reflect.InvocationTargetException rejected){assertInstanceOf(IllegalArgumentException.class,rejected.getCause());}
        }
    }
    private static void qualify(Profile profile)throws Exception {
        var source=load(profile);var nativeBefore=nativePoints(source);var entered=signature(source);var actual=prepare(source,NetworkSolver.Backend.SPARSE);
        sameNative(source,nativeBefore);assertEquals(entered,signature(source));var twin=prepare(load(profile),NetworkSolver.Backend.SPARSE);var dense=prepare(load(profile),NetworkSolver.Backend.DENSE);
        assertEquals(twin.engine.sample(),actual.engine.sample());ports(actual,profile);
        int steps=(int)Math.round(.08/profile.step);ControllerRecording recording=profile.role==null?null:actual.engine.prepareControllerRecording(steps+1,ControllerRecording.Selection.all(HOST,profile.role));
        if(recording!=null){assertFalse(recording.channels().isEmpty());assertEquals(profile.role==ControllerRecording.Role.STABILIZER?"VS":"EFD",recording.channels().getFirst().declaration().coordinate());}
        for(var b:List.of(actual,twin,dense))b.engine.busFault("Bus1",new Complex(0,.2),.02,.02);
        poison(source);var poisoned=nativePoints(source);actual.engine.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=actual.engine.sample().get(HOST+".angle"),movement=0;
        for(int k=0;k<steps;k++) {
            actual.engine.step(profile.step);twin.engine.step(profile.step);dense.engine.step(profile.step);
            var sample=actual.engine.sample();var reference=dense.engine.sample();assertEquals(twin.engine.sample(),sample,"Prepared graph reads native source after cold attachment: "+profile.family);
            for(var p:sample.entrySet()){assertTrue(Double.isFinite(p.getValue()));assertEquals(reference.get(p.getKey()),p.getValue(),1e-10,p.getKey());}ports(actual,profile);
            if(recording!=null){long solves=actual.engine.networkSolves();recording.record();assertEquals(solves,actual.engine.networkSolves());assertEquals(sample,actual.engine.sample());for(int c=0;c<recording.channels().size();c++)assertTrue(Double.isFinite(recording.value(c,k)));assertEquals(output(actual.node,profile.role==ControllerRecording.Role.STABILIZER?"VS":"EFD"),recording.value(0,k));}
            trace.add(sample);movement=Math.max(movement,Math.abs(sample.get(HOST+".angle")-initial));
        }
        assertTrue(movement>1e-6,profile.family);actual.engine.restore();for(var sample:trace){actual.engine.step(profile.step);assertEquals(sample,actual.engine.sample());ports(actual,profile);}
        sameNative(source,poisoned);System.out.println("IMPORTED_SHARED_BATCH family="+profile.family+" steps="+steps+" movement="+movement);
    }
    @Test void importedContinuousStabilizersReuseSharedRolesAndRecording()throws Exception {for(var profile:STABILIZERS)qualify(profile);}
    @Test void importedDualSupplyExcitersReuseOnePhysicalPortMap()throws Exception {for(var profile:EXCITERS)qualify(profile);}
    @Test void importedGenqejRetainsDistinctMagneticClosureAndReplay()throws Exception {qualify(GENQEJ);}
    @Test void legacyTypedPss5FixtureCannotMasqueradeAsNativeThirtyFieldRecord()throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_esst1a_pss5c.dyr");var report=loader.getLastDynamicImportReport();
        assertFalse(report.isStrictlyComplete());assertEquals(1,report.failures().size());var entry=report.failures().getFirst();
        assertEquals("PSS5C",entry.canonicalModelName());assertEquals(21,entry.parameterCount());assertEquals(DynamicModelImportStatus.REJECTED,entry.status());
        assertTrue(entry.message().contains("30"));assertTrue(entry.message().contains("21"));assertFalse(entry.aliasConverted());
        assertTrue(DynamicModelCatalog.find("PSS5C").orElseThrow().recordSchema().accepts(30));assertFalse(DynamicModelCatalog.find("PSS5C").orElseThrow().recordSchema().accepts(21));
        assertNull(context.getDStabilityNet().getMachine(HOST).getStabilizer(),"No silent typed/native model substitution");
    }
    @Test void numericalBatchUsesOneActualInstalledCoreArtifact()throws Exception {
        var origin=FamilyDStab.class.getProtectionDomain().getCodeSource().getLocation();var artifact=Path.of(origin.toURI());assertTrue(Files.isRegularFile(artifact));assertTrue(artifact.getFileName().toString().endsWith(".jar"));
        for(String name:List.of("com.interpss.dstab.engine.SynchronousMachines","com.interpss.dstab.engine.PhysicalMachineObservation","com.interpss.dstab.engine.PhysicalMachinePorts","com.interpss.dstab.engine.ContinuousKernelEquations","com.interpss.dstab.engine.ControllerRecording","com.interpss.dstab.controller.equation.ModelFamily","com.interpss.dstab.controller.equation.FamilyGraph","com.interpss.dstab.controller.equation.PureProjectedControllerEquations","com.interpss.dstab.mach.family.GenqejPhysicalEquations","com.interpss.dstab.mach.family.GenqejEngineEquations","com.interpss.dstab.mach.family.GenqejCoherentStator","com.interpss.dstab.controller.exc.ac9c.Ac9cEngineEquations","com.interpss.dstab.controller.exc.ac11c.Ac11cEngineEquations"))assertEquals(origin,Class.forName(name).getProtectionDomain().getCodeSource().getLocation(),name);
        var expected=DynamicTestSettings.CONFIG.string("ipss.qualification.expectedCoreSha");if(expected!=null)assertEquals(expected,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(artifact))));
    }
}
