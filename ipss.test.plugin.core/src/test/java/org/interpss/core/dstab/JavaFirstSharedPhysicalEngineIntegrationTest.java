package org.interpss.core.dstab;
import org.interpss.test.DynamicTestSettings;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;

import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.gov.hyg3.Hyg3EngineEquations;
import com.interpss.dstab.controller.gov.hyg3.PsseHyg3Governor;
import com.interpss.dstab.controller.pss.ieee1992pss2a.Ieee1992PSS2AStabilizer;
import com.interpss.dstab.controller.pss.ieee1992pss2a.Pss2aEquations;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.family.Gentpj1EngineEquations;
import com.interpss.dstab.mach.family.IeeeVcGenrouEngineEquations;
import com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine;
import com.interpss.dstab.mach.model.Gentpj1Machine;
import com.interpss.simu.SimuContext;

/** Supplied-record import and shared physical graph boundaries. Core retains
 * equation/numerical qualification; no external reference is regenerated. */
class JavaFirstSharedPhysicalEngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/",MACHINE="Bus1-mach1";
    private static final NetworkIteration POLICY=NetworkIteration.converged(60,1e-11).withStepRollback();
    // Different publications of a converged algebraic point can differ by an
    // ULP. This bound stays below the network's 1e-11 observation tolerance;
    // exact copy arithmetic, poisoned twins and checkpoint replay are separate.
    private static final double OBSERVATION_TOLERANCE=1e-12;
    private enum Profile {
        TYPE_J("SMIB_v33_gentpj1.dyr",.005,"GENTPJ1",6,16),
        STABILIZER("SMIB_v33_genrou_esst1a_pss2a.dyr",.0025,"PSS2A",17,23),
        HYDRO("SMIB_v33_genrou_hyg3.dyr",.005,"HYG3",9,37);
        final String file,family;final double step;final int states,fields;
        Profile(String file,double step,String family,int states,int fields){this.file=file;this.step=step;this.family=family;this.states=states;this.fields=fields;}
    }

    private static SimuContext load(Profile profile)throws Exception {
        IpssCorePlugin.init();
        var loader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false)
                .setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+profile.file);
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete(),profile.name());
        var machine=context.getDStabilityNet().getMachine(MACHINE);
        if(profile==Profile.TYPE_J)assertEquals(Gentpj1Machine.class,machine.getClass());
        else {
            assertEquals(IeeeVcRoundRotorMachine.class,machine.getClass());
            assertFalse(((IeeeVcRoundRotorMachine)machine).isNetworkFrequencyDependenceEnabled(),
                    "The selected physical IEEEVC owner captures the supplied frequency-independent profile");
        }
        if(profile==Profile.STABILIZER)assertEquals(Ieee1992PSS2AStabilizer.class,machine.getStabilizer().getClass());
        if(profile==Profile.HYDRO)assertEquals(PsseHyg3Governor.class,machine.getGovernor().getClass());
        context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);
        assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return context;
    }

    private static Object sourceData(Profile profile,Machine machine) {
        return switch(profile) {
            case TYPE_J->((Gentpj1Machine)machine).getGentpj1Data();
            case STABILIZER->((Ieee1992PSS2AStabilizer)machine.getStabilizer()).getData();
            case HYDRO->((PsseHyg3Governor)machine.getGovernor()).getData();
        };
    }

    private static Map<String,Object> signature(Object data)throws Exception {
        var values=new TreeMap<String,Object>();
        if(data.getClass().isRecord()) {
            for(var component:data.getClass().getRecordComponents())values.put(component.getName(),component.getAccessor().invoke(data));
        } else for(var method:data.getClass().getMethods()) {
            if(method.getParameterCount()!=0||!(method.getName().startsWith("get")||method.getName().startsWith("is")))continue;
            Class<?> type=method.getReturnType();
            if(type.isPrimitive()||type.isEnum()||Number.class.isAssignableFrom(type))values.put(method.getName(),method.invoke(data));
            else if(type==double[].class)values.put(method.getName(),Arrays.toString((double[])method.invoke(data)));
        }
        assertFalse(values.isEmpty());return values;
    }

    private static double[] nativePoint(Machine machine) {
        return new double[]{machine.getAngle(),machine.getSpeed(),machine.getPe(),machine.getPm(),machine.getEfd()};
    }
    private static FamilyDStab engine(SimuContext context,Profile profile,NetworkSolver.Backend backend) {
        return new FamilyDStab(context.getDStabilityNet(),backend,profile.step,POLICY);
    }
    private static FamilyDStab fault(FamilyDStab engine) {return engine.busFault("Bus1",new Complex(0,.2),.05,.05);}
    private static double state(ModelFamily<?> family,String name) {
        for(int j=0;j<family.layout().stateCount();j++)if(family.layout().stateName(j).equals(name))return family.state(0,j);
        throw new IllegalArgumentException("Missing state "+name);
    }
    private static double parameter(ModelFamily<?> family,String name) {
        for(int j=0;j<family.layout().paramCount();j++)if(family.layout().paramName(j).equals(name))return family.store().p[j][0];
        throw new IllegalArgumentException("Missing parameter "+name);
    }
    private static double output(ModelFamily<?> family,String name) {return family.store().y[family.layout().outputIndex(name)][0];}
    private static double input(ModelFamily<?> family,String name) {return family.inputValue(0,family.layout().inputIndex(name));}

    private static ModelFamily<?> exciter(FamilyDStab engine) {
        var recording=engine.prepareControllerRecording(1,ControllerRecording.Selection.all(MACHINE,ControllerRecording.Role.EXCITER));
        assertFalse(recording.channels().isEmpty());return engine.family(recording.channels().get(0).family());
    }

    private static void semanticPoint(FamilyDStab engine,Profile profile) {
        if(profile==Profile.TYPE_J) {
            var machine=engine.family("GENTPJ1");var ports=Gentpj1EngineEquations.ports(machine);
            assertEquals(PhysicalMachinePorts.Bank.STATE,ports.require(PhysicalMachinePorts.Signal.SPEED).bank());
            assertEquals("POWER",ports.require(PhysicalMachinePorts.Signal.AIR_GAP_POWER).coordinate());
            assertEquals("TERMINAL_POWER",ports.require(PhysicalMachinePorts.Signal.TERMINAL_POWER).coordinate());
            double id=output(machine,"ID"),iq=output(machine,"IQ"),angle=state(machine,"Angle");
            assertEquals(iq*Math.cos(angle)+id*Math.sin(angle),output(machine,"ITR"),1e-13);
            assertEquals(iq*Math.sin(angle)-id*Math.cos(angle),output(machine,"ITI"),1e-13);
            assertEquals(Math.hypot(output(machine,"VTR"),output(machine,"VTI")),output(machine,"VBUS"),1e-13);
            assertEquals(parameter(machine,"RA")*(id*id+iq*iq),output(machine,"POWER")-output(machine,"TERMINAL_POWER"),1e-11);
        } else {
            var machine=engine.family("IEEEVC_GENROU");var controller=engine.family(profile.family);
            assertSame(IeeeVcGenrouEngineEquations.INSTANCE,machine.equations());
            if(profile==Profile.STABILIZER) {
                assertEquals(state(machine,"Speed"),input(controller,"INPUT1"));
                assertEquals(output(machine,"PE"),input(controller,"INPUT2"),OBSERVATION_TOLERANCE);
                assertEquals(output(controller,"VS"),input(exciter(engine),"VS"),OBSERVATION_TOLERANCE);
            } else {
                assertEquals(state(machine,"Speed"),input(controller,"SPEED"));
                assertEquals(output(machine,"PE"),input(controller,"PE"),OBSERVATION_TOLERANCE);
                assertEquals(output(controller,"PM"),input(machine,"PM"),OBSERVATION_TOLERANCE);
                assertEquals(output(controller,"PM_GOV")*parameter(controller,"BASE"),output(controller,"PM"),1e-14);
            }
        }
    }

    @Test void suppliedSchemasAndColdOwnersPreserveEnteredRecords()throws Exception {
        for(var profile:Profile.values()) {
            var context=load(profile);var machine=context.getDStabilityNet().getMachine(MACHINE);
            var entered=signature(sourceData(profile,machine));var nativeBefore=nativePoint(machine);
            assertEquals(profile.fields,DynamicModelCatalog.find(profile.family).orElseThrow().recordSchema().primaryParameterCount());
            var engine=engine(context,profile,NetworkSolver.Backend.SPARSE);var family=engine.family(profile.family);
            assertEquals(1,family.size());assertEquals(profile.states,family.layout().stateCount());
            if(profile==Profile.TYPE_J)assertSame(Gentpj1EngineEquations.INSTANCE,family.equations());
            if(profile==Profile.STABILIZER) {
                assertSame(Pss2aEquations.INSTANCE,family.equations());
                assertFalse(((Ieee1992PSS2AStabilizer)machine.getStabilizer()).isRuntimePlanCompiled());
            }
            if(profile==Profile.HYDRO)assertSame(Hyg3EngineEquations.INSTANCE,family.equations());
            var initial=engine.sample();
            engine.run(profile.step,.05,sample->initial.forEach((key,value)->assertEquals(value,sample.get(key),1e-7,profile+" "+key)));
            assertEquals(entered,signature(sourceData(profile,machine)));assertArrayEquals(nativeBefore,nativePoint(machine));
        }
    }

    @Test void importedMovingFaultsAgreeAcrossBackendsAndReplayEveryAcceptedPoint()throws Exception {
        for(var profile:Profile.values()) {
            var context=load(profile);var machine=context.getDStabilityNet().getMachine(MACHINE);var nativeBefore=nativePoint(machine);
            var sparse=fault(engine(context,profile,NetworkSolver.Backend.SPARSE));
            var dense=fault(engine(load(profile),profile,NetworkSolver.Backend.DENSE));
            sparse.checkpoint();var trace=new ArrayList<Map<String,Double>>();double angle=sparse.sample().get(MACHINE+".angle"),movement=0;
            for(int k=0;k<(int)Math.round(.25/profile.step);k++) {
                sparse.step(profile.step);dense.step(profile.step);var expected=dense.sample();var sample=sparse.sample();
                sample.forEach((key,value)->{assertTrue(Double.isFinite(value),key);assertEquals(expected.get(key),value,1e-10,profile+" "+key);});
                semanticPoint(sparse,profile);trace.add(sample);movement=Math.max(movement,Math.abs(sample.get(MACHINE+".angle")-angle));
            }
            assertTrue(movement>1e-6,profile+" must move under the supplied fault");
            sparse.restore();for(var expected:trace){sparse.step(profile.step);assertEquals(expected,sparse.sample());}
            assertArrayEquals(nativeBefore,nativePoint(machine));
        }
    }

    @Test void preparedSemanticConnectionsIgnoreLaterNativeSourcePoisoning()throws Exception {
        for(var profile:Profile.values()) {
            var context=load(profile);var machine=context.getDStabilityNet().getMachine(MACHINE);
            var actual=fault(engine(context,profile,NetworkSolver.Backend.SPARSE));
            var expected=fault(engine(load(profile),profile,NetworkSolver.Backend.SPARSE));
            machine.setSpeed(Double.NaN);machine.setPe(Double.NaN);machine.setPm(Double.NaN);machine.setEfd(Double.NaN);machine.setH(Double.NaN);
            if(profile==Profile.STABILIZER) {
                var source=(Ieee1992PSS2AStabilizer)machine.getStabilizer();source.getData().setKs1(Double.NaN);source.getData().setIcs1(6);
                ((com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1Exciter)machine.getExciter()).getData().setKa(Double.NaN);
            }
            if(profile==Profile.HYDRO) {
                var source=(PsseHyg3Governor)machine.getGovernor();source.getData().setRgate(Double.NaN);source.getData().setKi(Double.NaN);
                source.setRefPoint(99);source.setAuxiliaryInput(99);
            }
            for(int k=0;k<(int)Math.round(.15/profile.step);k++) {
                actual.step(profile.step);expected.step(profile.step);assertEquals(expected.sample(),actual.sample(),profile.name());semanticPoint(actual,profile);
            }
        }
    }

    @Test void importedStabilizerRequiresItsDeclaredStepAndSupportedInputs()throws Exception {
        for(double step:new double[]{0,.005,.01}) {
            var context=load(Profile.STABILIZER);
            assertTrue(assertThrows(IllegalArgumentException.class,()->new FamilyDStab(context.getDStabilityNet(),step))
                    .getMessage().contains("selected physical PSS2A requires a configured step"));
        }
        for(int code:new int[]{6}) {
            var context=load(Profile.STABILIZER);
            ((Ieee1992PSS2AStabilizer)context.getDStabilityNet().getMachine(MACHINE).getStabilizer()).getData().setIcs1(code);
            assertTrue(assertThrows(IllegalArgumentException.class,()->engine(context,Profile.STABILIZER,NetworkSolver.Backend.SPARSE))
                    .getMessage().contains("input code "+code));
        }
        var frequency=load(Profile.STABILIZER);
        ((Ieee1992PSS2AStabilizer)frequency.getDStabilityNet().getMachine(MACHINE).getStabilizer()).getData().setIcs1(2);
        assertDoesNotThrow(()->engine(frequency,Profile.STABILIZER,NetworkSolver.Backend.SPARSE));
        for(int channel=0;channel<2;channel++)for(double step:new double[]{.0012501,.0025}) {
            var context=load(Profile.STABILIZER);var machine=context.getDStabilityNet().getMachine(MACHINE);var nativeBefore=nativePoint(machine);
            var data=((Ieee1992PSS2AStabilizer)machine.getStabilizer()).getData();data.setIcs1(channel==0?4:1);data.setIcs2(channel==1?4:3);
            assertTrue(assertThrows(IllegalArgumentException.class,()->new FamilyDStab(context.getDStabilityNet(),step)).getMessage().contains("power-balance input 4"));
            assertArrayEquals(nativeBefore,nativePoint(machine));
        }
    }

    private static SimuContext powerBalanceContext()throws Exception {
        var context=load(Profile.STABILIZER);
        var source=(Ieee1992PSS2AStabilizer)context.getDStabilityNet().getMachine(MACHINE).getStabilizer();
        var entered=signature(source.getData());var selected=new TreeMap<>(entered);selected.put("getIcs1",4);
        source.getData().setIcs1(4);
        assertEquals(selected,signature(source.getData()),"Only input selection changes; supplied gains/times/limits remain exact");
        return context;
    }
    private static FamilyDStab powerBalanceEngine(SimuContext context,NetworkSolver.Backend backend) {
        return new FamilyDStab(context.getDStabilityNet(),backend,.00125,POLICY);
    }
    private static void powerBalancePoint(FamilyDStab engine) {
        var machine=engine.family("IEEEVC_GENROU");var balance=engine.family("MACHINE_POWER_DIFFERENCE");var pss=engine.family("PSS2A");
        assertSame(IeeeVcGenrouEngineEquations.INSTANCE,machine.equations());assertSame(PowerDifferenceEquations.INSTANCE,balance.equations());
        assertEquals(1,balance.size());assertEquals(0,balance.layout().stateCount());
        assertEquals(input(machine,"PM")-output(machine,"PE"),output(balance,"POWER_DIFFERENCE"),OBSERVATION_TOLERANCE);
        assertEquals(output(balance,"POWER_DIFFERENCE"),input(pss,"INPUT1"));
        assertEquals(output(machine,"PE"),input(pss,"INPUT2"),OBSERVATION_TOLERANCE);
        assertEquals(output(pss,"VS"),input(exciter(engine),"VS"),OBSERVATION_TOLERANCE);
    }
    @Test void importedPowerBalanceSelectionUsesSharedCommandRowsAndFrozenReplay()throws Exception {
        var context=powerBalanceContext();var machine=context.getDStabilityNet().getMachine(MACHINE);
        var actual=fault(powerBalanceEngine(context,NetworkSolver.Backend.SPARSE));
        var twin=fault(powerBalanceEngine(powerBalanceContext(),NetworkSolver.Backend.SPARSE));
        var dense=fault(powerBalanceEngine(powerBalanceContext(),NetworkSolver.Backend.DENSE));
        powerBalancePoint(actual);var initial=actual.sample();
        machine.setPm(Double.NaN);machine.setPe(Double.NaN);machine.setSpeed(Double.NaN);machine.setH(Double.NaN);
        ((IeeeVcRoundRotorMachine)machine).setNetworkFrequencyDependenceEnabled(true);
        var nativePss=(Ieee1992PSS2AStabilizer)machine.getStabilizer();nativePss.getData().setIcs1(6);nativePss.getData().setKs1(Double.NaN);
        actual.checkpoint();var accepted=new ArrayList<Map<String,Double>>();double movement=0;
        for(int k=0;k<200;k++) {
            actual.step(.00125);twin.step(.00125);dense.step(.00125);var sample=actual.sample();var reference=dense.sample();
            assertEquals(twin.sample(),sample,"Post-preparation native poison cannot supply the shared power input");
            sample.forEach((key,value)->{assertTrue(Double.isFinite(value));assertEquals(reference.get(key),value,1e-10,key);});
            powerBalancePoint(actual);accepted.add(sample);movement=Math.max(movement,Math.abs(sample.get(MACHINE+".angle")-initial.get(MACHINE+".angle")));
        }
        assertTrue(movement>1e-6);actual.restore();for(var point:accepted){actual.step(.00125);assertEquals(point,actual.sample());}
    }

    @Test void physicalOwnersResolveToOneInstalledCoreArtifact()throws Exception {
        var origin=FamilyDStab.class.getProtectionDomain().getCodeSource().getLocation();
        for(Class<?> type:List.of(Gentpj1EngineEquations.class,IeeeVcGenrouEngineEquations.class,Hyg3EngineEquations.class,Pss2aEquations.class,PhysicalMachinePorts.class,MachineSignalBinding.class,PowerDifferenceEquations.class))
            assertEquals(origin,type.getProtectionDomain().getCodeSource().getLocation(),type.getName());
        Path artifact=Path.of(origin.toURI());assertTrue(Files.isRegularFile(artifact));assertTrue(artifact.getFileName().toString().endsWith(".jar"));
        String expected=DynamicTestSettings.CONFIG.string("ipss.qualification.expectedCoreSha");
        if(expected!=null)assertEquals(expected,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(artifact))));
        System.out.println("SHARED_PHYSICAL_CORE_RUNTIME "+artifact.getFileName());
    }
}
