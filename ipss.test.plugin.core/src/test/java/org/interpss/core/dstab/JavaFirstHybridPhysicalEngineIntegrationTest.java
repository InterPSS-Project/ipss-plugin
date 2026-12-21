package org.interpss.core.dstab;
import org.interpss.test.DynamicTestSettings;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.common.DStabOutSymbol;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.gov.tgov1.*;
import com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor;
import com.interpss.dstab.controller.pss.ieee1992pss2b.*;
import com.interpss.dstab.controller.pss.ieee2016pss2c.*;
import com.interpss.dstab.controller.gov.hygov2.*;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.model.GenqecMachine;
import com.interpss.simu.SimuContext;

/** Original imported records exercise public preparation and shared physical
 * ports. Equation/reference qualification remains in Core. */
class JavaFirstHybridPhysicalEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/",MACHINE="Bus1-mach1",SECONDARY="Bus2-mach1";
    private static final Complex FAULT=new Complex(0,.2);
    private static final NetworkIteration POLICY=NetworkIteration.converged(80,1e-11).withStepRollback();
    private static final double OBSERVATION=1e-12;
    @TempDir Path temporary;
    private enum Profile {
        STABILIZER("SMIB/SMIB_v33.raw","HspModels/pss2b.dyr",.0025,"PSS2B_ACCEPTED"),
        STABILIZER_C("SMIB/SMIB_v33.raw","SMIB/SMIB_v33_genrou_esst1a_pss2c.dyr",.0025,"PSS2C"),
        HYDRAULIC("SMIB/SMIB_v33.raw","SMIB/SMIB_v33_genrou_hygov2d.dyr",.0025,"HYGOV2D"),
        DUAL_SHAFT("HspModels/dual-network.raw","HspModels/wsieg1-dual.dyr",.0025,"WSIEG1"),
        MACHINE_CURVE("SMIB/SMIB_v33.raw","SMIB/SMIB_v33_genqec.dyr",.00025,"GENQEC_0");
        final String raw,dyr,family;final double step;
        Profile(String raw,String dyr,double step,String family){this.raw=raw;this.dyr=dyr;this.step=step;this.family=family;}
    }
    private record Loaded(PSSEMultiFileLoader loader,SimuContext context,Profile profile) { }
    private static Loaded load(Profile profile)throws Exception {
        IpssCorePlugin.init();var loader=loader();var context=loader.loadDStab(ROOT+profile.raw,ROOT+profile.dyr);
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete(),profile.name());strictLoadflow(context);
        assertTrue(loader.getLastGovernorBlockingEntries().isEmpty(),"The three supplied cases request no governor policy");return new Loaded(loader,context,profile);
    }
    private static PSSEMultiFileLoader loader() {
        return new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
    }
    private static void strictLoadflow(SimuContext context)throws Exception {
        var algorithm=context.getDynSimuAlgorithm().getAclfAlgorithm();algorithm.setTolerance(1e-12);assertTrue(algorithm.loadflow());
    }
    private static List<Machine> machines(Loaded loaded) {
        var net=loaded.context.getDStabilityNet();var result=new ArrayList<Machine>();
        for(var bus:net.getBusList())for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof Machine machine)result.add(machine);
        assertFalse(result.isEmpty());return result;
    }
    private static double[] nativePoint(Machine m) {return new double[]{m.getAngle(),m.getSpeed(),m.getPe(),m.getPm(),m.getEfd()};}
    private static Map<String,double[]> nativePoints(Loaded loaded) {
        var result=new LinkedHashMap<String,double[]>();for(var machine:machines(loaded))result.put(machine.getId(),nativePoint(machine));return result;
    }
    private static void sameNative(Map<String,double[]> before,Loaded loaded) {
        for(var machine:machines(loaded))assertArrayEquals(before.get(machine.getId()),nativePoint(machine),machine.getId());
    }
    private static Object enteredData(Loaded loaded) {
        var m=loaded.context.getDStabilityNet().getMachine(MACHINE);
        return switch(loaded.profile) {
            case STABILIZER -> ((Ieee1992PSS2BStabilizer)m.getStabilizer()).getData();
            case STABILIZER_C -> ((Ieee2016PSS2CStabilizer)m.getStabilizer()).getData();
            case HYDRAULIC -> ((PsseHygov2dGovernor)m.getGovernor()).getData();
            case DUAL_SHAFT -> ((Wsieg1Governor)m.getGovernor()).getConstants();
            case MACHINE_CURVE -> ((GenqecMachine)m).getGenqecData();
        };
    }
    private static Map<String,Object> signature(Object data)throws Exception {
        var result=new TreeMap<String,Object>();
        if(data instanceof double[] values)result.put("values",Arrays.toString(values));
        else if(data.getClass().isRecord())for(var part:data.getClass().getRecordComponents())result.put(part.getName(),part.getAccessor().invoke(data));
        else for(var method:data.getClass().getMethods()) {
            if(method.getParameterCount()!=0||!(method.getName().startsWith("get")||method.getName().startsWith("is")))continue;
            Class<?> type=method.getReturnType();if(type.isPrimitive()||type.isEnum()||Number.class.isAssignableFrom(type))result.put(method.getName(),method.invoke(data));
        }
        assertFalse(result.isEmpty());return result;
    }
    private static FamilyDStab prepare(Loaded loaded,NetworkSolver.Backend backend) {
        var result=loaded.loader.prepareFamilyDStab(loaded.context,backend,loaded.profile.step,POLICY);
        assertTrue(result.governorPolicyReport().isEmpty());assertTrue(result.unappliedGovernorPolicy().isEmpty());return result.engine();
    }
    private static double state(ModelFamily<?> family,int row,String name) {
        for(int k=0;k<family.layout().stateCount();k++)if(family.layout().stateName(k).equals(name))return family.state(row,k);throw new IllegalArgumentException(name);
    }
    private static double input(ModelFamily<?> family,int row,String name) {return family.inputValue(row,family.layout().inputIndex(name));}
    private static double output(ModelFamily<?> family,int row,String name) {return family.store().y[family.layout().outputIndex(name)][row];}
    private static double parameter(ModelFamily<?> family,int row,String name) {
        for(int k=0;k<family.layout().paramCount();k++)if(family.layout().paramName(k).equals(name))return family.store().p[k][row];throw new IllegalArgumentException(name);
    }
    private static ModelFamily<?> exciter(FamilyDStab engine) {
        var recording=engine.prepareControllerRecording(1,ControllerRecording.Selection.all(MACHINE,ControllerRecording.Role.EXCITER));
        assertFalse(recording.channels().isEmpty());return engine.family(recording.channels().getFirst().family());
    }
    private static void semanticPoint(FamilyDStab engine,Profile profile) {
        var selected=engine.family(profile.family);
        switch(profile) {
            case STABILIZER -> {
                var machine=engine.family("IEEEVC_GENROU");assertEquals(12,selected.layout().discreteCount());
                assertEquals(state(machine,0,"Speed")-1,input(selected,0,"RAW1"));
                assertEquals(output(machine,0,"TERMINAL_P"),input(selected,0,"RAW2"),OBSERVATION);
                assertEquals(output(selected,0,"VS"),input(exciter(engine),0,"VS"),OBSERVATION);
            }
            case STABILIZER_C -> {
                var machine=engine.family("IEEEVC_GENROU");
                assertEquals(state(machine,0,"Speed")-1,input(selected,0,"RAW1"));
                assertEquals(output(machine,0,"TERMINAL_P"),input(selected,0,"RAW2"),OBSERVATION);
                assertEquals(output(selected,0,"VS"),input(exciter(engine),0,"VS"),OBSERVATION);
            }
            case HYDRAULIC -> {
                var machine=engine.family("IEEEVC_GENROU");
                assertEquals(state(machine,0,"Speed"),input(selected,0,"SPEED"));
                assertEquals(output(selected,0,"PM"),input(machine,0,"PM"),OBSERVATION);
            }
            case DUAL_SHAFT -> {
                assertEquals(1,selected.size(),"One shared turbine owns both shafts");var machine=engine.family("IEEEVC_GENROU");assertEquals(2,machine.size());
                assertEquals(output(selected,0,"PRIMARY"),input(machine,0,"PM"),OBSERVATION);
                assertEquals(output(selected,0,"SECONDARY"),input(machine,1,"PM"),OBSERVATION);
            }
            case MACHINE_CURVE -> {
                assertEquals(1,selected.size());assertEquals(0,parameter(selected,0,"SAT_FUNC"));
                assertEquals(output(selected,0,"PE"),engine.sample().get(MACHINE+".pe"));
                assertTrue(Double.isFinite(output(selected,0,"SENSED_V")));assertTrue(Double.isFinite(output(selected,0,"VT")));
            }
        }
    }
    private static void poison(Loaded loaded) {
        for(var machine:machines(loaded)){machine.setSpeed(Double.NaN);machine.setPe(Double.NaN);machine.setPm(Double.NaN);machine.setEfd(Double.NaN);machine.setH(Double.NaN);}
        var machine=loaded.context.getDStabilityNet().getMachine(MACHINE);
        switch(loaded.profile) {
            case STABILIZER -> {var source=(Ieee1992PSS2BStabilizer)machine.getStabilizer();source.getData().setKs1(Double.NaN);source.getData().setIcs1(6);}
            case STABILIZER_C -> {var source=(Ieee2016PSS2CStabilizer)machine.getStabilizer();source.getData().setKs1(Double.NaN);source.getData().setIcs1(6);}
            case HYDRAULIC -> machine.getGovernor().setRefPoint(99);
            case DUAL_SHAFT -> {var source=(Wsieg1Governor)machine.getGovernor();source.setRefPoint(99);}
            case MACHINE_CURVE -> {machine.getMachData().setXd(Double.NaN);((GenqecMachine)machine).setNetworkFrequencyDependenceEnabled(true);}
        }
    }
    private void pairedBatch(Profile profile)throws Exception {
        var loaded=load(profile);var entered=signature(enteredData(loaded));var nativeBefore=nativePoints(loaded);
        var sparse=prepare(loaded,NetworkSolver.Backend.SPARSE);sameNative(nativeBefore,loaded);assertEquals(entered,signature(enteredData(loaded)));
        var twin=prepare(load(profile),NetworkSolver.Backend.SPARSE);var dense=prepare(load(profile),NetworkSolver.Backend.DENSE);
        assertEquals(twin.sample(),sparse.sample());semanticPoint(sparse,profile);
        int steps=(int)Math.round(.08/profile.step);ControllerRecording recording=null;
        if(profile==Profile.DUAL_SHAFT) {
            recording=sparse.prepareControllerRecording(steps+1,
                    ControllerRecording.Selection.channels(MACHINE,ControllerRecording.Role.GOVERNOR,DStabOutSymbol.OUT_SYMBOL_GOV_PM),
                    ControllerRecording.Selection.channels(SECONDARY,ControllerRecording.Role.GOVERNOR,DStabOutSymbol.OUT_SYMBOL_GOV_PM));
            assertEquals(2,recording.channels().size());var first=recording.channels().get(0);var second=recording.channels().get(1);
            assertEquals(first.family(),second.family());assertEquals(first.row(),second.row());assertEquals("PRIMARY",first.declaration().coordinate());assertEquals("SECONDARY",second.declaration().coordinate());
        }
        ControllerRecording stabilizerRecording=profile==Profile.STABILIZER_C?sparse.prepareControllerRecording(steps+1,
                ControllerRecording.Selection.all(MACHINE,ControllerRecording.Role.STABILIZER)):null;
        if(stabilizerRecording!=null)assertFalse(stabilizerRecording.channels().isEmpty());
        for(var engine:List.of(sparse,twin,dense))engine.busFault("Bus1",FAULT,.02,.02);
        poison(loaded);var poisoned=nativePoints(loaded);sparse.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=sparse.sample().get(MACHINE+".angle"),movement=0;
        for(int k=0;k<steps;k++) {
            sparse.step(profile.step);twin.step(profile.step);dense.step(profile.step);var sample=sparse.sample();var reference=dense.sample();
            assertEquals(twin.sample(),sample,"Prepared graph must ignore later native source changes");
            sample.forEach((key,value)->{assertTrue(Double.isFinite(value));assertEquals(reference.get(key),value,1e-10,key);});semanticPoint(sparse,profile);
            if(stabilizerRecording!=null){
                stabilizerRecording.record();
                for(int c=0;c<stabilizerRecording.channels().size();c++)assertTrue(Double.isFinite(stabilizerRecording.value(c,k)));
                var channel=stabilizerRecording.channels().getFirst();
                assertEquals("VS",channel.declaration().coordinate());
                assertEquals(output(sparse.family("PSS2C"),0,"VS"),stabilizerRecording.value(0,k));
            }
            if(recording!=null){recording.record();var family=sparse.family("WSIEG1");assertEquals(output(family,0,"PRIMARY"),recording.value(0,k));assertEquals(output(family,0,"SECONDARY"),recording.value(1,k));}
            movement=Math.max(movement,Math.abs(sample.get(MACHINE+".angle")-initial));trace.add(sample);
        }
        assertTrue(movement>1e-6,profile+" must execute a moving fault");
        if(recording!=null) {
            // This supplied operating point normalizes both shaft outputs to
            // the same per-unit value. Probe only the prepared column gather,
            // restoring both publications before any observation or advance.
            var family=sparse.family("WSIEG1");int primary=family.layout().outputIndex("PRIMARY"),secondary=family.layout().outputIndex("SECONDARY");
            double oldPrimary=family.store().y[primary][0],oldSecondary=family.store().y[secondary][0];
            var probe=sparse.prepareControllerRecording(1,
                    ControllerRecording.Selection.channels(MACHINE,ControllerRecording.Role.GOVERNOR,DStabOutSymbol.OUT_SYMBOL_GOV_PM),
                    ControllerRecording.Selection.channels(SECONDARY,ControllerRecording.Role.GOVERNOR,DStabOutSymbol.OUT_SYMBOL_GOV_PM));
            try {family.store().y[primary][0]=7;family.store().y[secondary][0]=-3;probe.record();assertEquals(7,probe.value(0,0));assertEquals(-3,probe.value(1,0));}
            finally {family.store().y[primary][0]=oldPrimary;family.store().y[secondary][0]=oldSecondary;}
        }
        sparse.restore();for(var expected:trace){sparse.step(profile.step);assertEquals(expected,sparse.sample());semanticPoint(sparse,profile);}
        sameNative(poisoned,loaded);System.out.println("IMPORTED_HYBRID_PHYSICAL profile="+profile+" steps="+steps+" movement="+movement);
    }
    @Test void importedPss2cUsesSharedSignalsRecordingAndReplay()throws Exception {pairedBatch(Profile.STABILIZER_C);}
    @Test void importedHydraulicUsesSharedMachinePortsAndReplay()throws Exception {pairedBatch(Profile.HYDRAULIC);}
    @Test void importedPss2bAcceptedHistoryUsesSharedInputsAndReplay()throws Exception {pairedBatch(Profile.STABILIZER);}
    @Test void importedWsieg1SharesOneTurbineAndDistinctShaftViews()throws Exception {pairedBatch(Profile.DUAL_SHAFT);}
    @Test void importedGenqecCurveKeepsDistinctOwnerAndReplay()throws Exception {pairedBatch(Profile.MACHINE_CURVE);}

    @Test void importedTgovPolicyUsesActualStatusAndExactAdditiveCap()throws Exception {
        IpssCorePlugin.init();Path bsg=temporary.resolve("explicit-governor.bsg");Files.writeString(bsg,"1, 'GEN', 16.5, '1', 2\n");
        var loader=loader();var context=loader.loadDStab(ROOT+"SMIB/SMIB_v33.raw",ROOT+"SMIB/SMIB_v33_genrou_tgov1.dyr",bsg.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());strictLoadflow(context);
        var machine=context.getDStabilityNet().getMachine(MACHINE);var source=assertInstanceOf(PsseTGov1SteamTurGovernor.class,machine.getGovernor());var entered=source.getData().getvMax();var before=nativePoint(machine);
        assertEquals(1,loader.getLastGovernorBlockingEntries().size());assertEquals(PsseGovernorBsgProcessor.Status.REGISTERED,loader.getLastGovernorBlockingEntries().getFirst().status());
        var prepared=loader.prepareFamilyDStab(context,NetworkSolver.Backend.SPARSE,.0025,POLICY);var entry=prepared.governorPolicyReport().getFirst();var family=prepared.engine().family("TGOV1");
        double expected=entry.oldMaximum()+(entry.position()-entry.oldMaximum());
        assertEquals(entry.position().doubleValue()==entry.oldMaximum().doubleValue()?PsseGovernorBsgProcessor.Status.UNCHANGED:PsseGovernorBsgProcessor.Status.APPLIED,entry.status());
        assertEquals(expected,parameter(family,0,"VMAX"),"Declared numeric additive arithmetic, not a direct assignment assumption");assertEquals(entered,parameter(family,0,"VMAX_0"));
        assertEquals(entered,source.getData().getvMax());assertArrayEquals(before,nativePoint(machine));assertTrue(prepared.unappliedGovernorPolicy().isEmpty());
        assertEquals(1,entry.line());assertEquals(2,entry.code());assertEquals("1",entry.resolvedGeneratorId());assertTrue(entry.source().endsWith(".bsg"));
        for(int k=0;k<8;k++)prepared.engine().step(.0025);assertArrayEquals(before,nativePoint(machine));assertEquals(entered,source.getData().getvMax());
        System.out.println("IMPORTED_TGOV_CAP status="+entry.status()+" old="+entry.oldMaximum()+" requested="+entry.position()+" effective="+parameter(family,0,"VMAX"));
    }
    @Test void numericalOwnersResolveToTheExpectedActualCoreJar()throws Exception {
        var origin=FamilyDStab.class.getProtectionDomain().getCodeSource().getLocation();Path artifact=Path.of(origin.toURI());assertTrue(Files.isRegularFile(artifact));assertTrue(artifact.getFileName().toString().endsWith(".jar"));
        for(String name:List.of("com.interpss.dstab.engine.SynchronousMachines","com.interpss.dstab.engine.ControllerRecording","com.interpss.dstab.engine.InitialGovernorTravelCaps",
                "com.interpss.dstab.engine.PhysicalMachinePorts","com.interpss.dstab.controller.equation.ModelFamily","com.interpss.dstab.controller.equation.FamilyGraph",
                "com.interpss.dstab.controller.equation.ModifiedEulerScheme","com.interpss.dstab.controller.pss.ieee1992pss2b.Pss2bEngineEquations",
                "com.interpss.dstab.controller.pss.ieee1992pss2b.Pss2bAcceptedEngineEquations","com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1EngineEquations",
                "com.interpss.dstab.mach.family.GenqecCoherentStator","com.interpss.dstab.mach.family.GenqecEngineEquations","com.interpss.dstab.mach.family.GenqecWindingEquations",
                "com.interpss.dstab.mach.family.GenqecPhysicalEquations","com.interpss.dstab.controller.pss.ieee2016pss2c.Pss2cEngineEquations","com.interpss.dstab.controller.gov.hygov2.Hygov2dEngineEquations","com.interpss.dstab.controller.equation.PhysicalTimeProjection"))assertEquals(origin,Class.forName(name).getProtectionDomain().getCodeSource().getLocation(),name);
        String expected=DynamicTestSettings.CONFIG.string("ipss.qualification.expectedCoreSha");
        if(expected!=null)assertEquals(expected,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(artifact))));
    }
}
