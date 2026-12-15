package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.*;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.controller.gov.weccwshygp.*;
import com.interpss.simu.SimuContext;

/** Explicit imported policy to physical receiving; retained initialization stays separate. */
class JavaFirstFamilyGovernorPolicyIntegrationTest {
    static final String ROOT="testData/adpter/psse/v33/SMIB/",MACHINE="Bus1-mach1";
    static final double H=.005;
    static final NetworkIteration POLICY=NetworkIteration.converged(80,1e-11).withStepRollback();
    static final double[] DATA={.002,.0003,.08,5.5,.06,.12,8.5,.045,.12,.9,.15,.20,.18,1.10,0,.001,0,.02,.23,.20,.47,.48,.76,.78,1.05,1.08,-.30,.55,1.30,0};
    @TempDir Path temporary;
    record Loaded(PSSEMultiFileLoader loader,SimuContext context) { }
    Loaded load(String type,String policy)throws Exception {
        IpssCorePlugin.init();String original=Files.readString(Path.of(ROOT+"SMIB_v33_genrou_gastwdd.dyr"));var record=new StringBuilder("1 '").append(type).append("' 1");for(double value:DATA)record.append(' ').append(value);record.append(" /");
        String text=original.lines().map(line->line.contains("'GASTWDD'")?record.toString():line).collect(java.util.stream.Collectors.joining("\n"))+"\n";
        Path dyr=Files.createTempFile(temporary,"family-policy-",".dyr");Files.writeString(dyr,text);Path bsg=Files.createTempFile(temporary,"family-policy-",".bsg");Files.writeString(bsg,policy);
        var loader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",dyr.toString(),bsg.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());context.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return new Loaded(loader,context);
    }
    static double[] rawData(WshygpGovernor source){double[] values=new double[30];for(int k=0;k<30;k++)values[k]=source.getData().get(k);return values;}
    static double[] nativePoint(com.interpss.dstab.mach.Machine m){return new double[]{m.getAngle(),m.getSpeed(),m.getPe(),m.getPm(),m.getEfd()};}
    private static PsseFamilyDStabFactory.Checked check(Loaded loaded) {
        return loaded.loader.checkFamilyInitialPoint(loaded.context,NetworkSolver.Backend.SPARSE,H,POLICY,
                PhysicalModelPolicies.retained(),LccElectricalPolicy.RETAIN_EXISTING_OWNERS);
    }
    @Test void diagnosticReplaysTheSameOrderedBatchWithoutConsumingIt()throws Exception {
        var loaded=load("WSHYGP","999, 'MISSING', 16.5, '1', 1\n1, 'GEN', 16.5, '1', 2\n1, 'GEN', 16.5, '1', 2\n");
        var registrations=List.copyOf(loaded.loader.getLastGovernorBlockingEntries());
        var checked=check(loaded);
        assertEquals(registrations,loaded.loader.getLastGovernorBlockingEntries());
        assertEquals(checked.governorPolicyReport(),loaded.loader.getLastFamilyGovernorPolicyReport());
        assertThrows(UnsupportedOperationException.class,()->checked.governorPolicyReport().clear());
        var prepared=loaded.loader.prepareFamilyDStab(loaded.context,NetworkSolver.Backend.SPARSE,H,POLICY);
        assertEquals(prepared.governorPolicyReport(),checked.governorPolicyReport());
        assertEquals(List.of(MISSING_TARGET,APPLIED,DUPLICATE_OWNER),
                checked.governorPolicyReport().stream().map(PsseGovernorBsgProcessor.Entry::status).toList());
        var foreign=load("WSHYDD","1, 'GEN', 16.5, '1', 1\n");
        assertThrows(IllegalArgumentException.class,()->check(new Loaded(loaded.loader,foreign.context)));
        assertEquals(UNSUPPORTED_MODEL,check(foreign).governorPolicyReport().getFirst().status());
    }
    @Test void explicitLoaderRequestAppliesRegisteredPolicyToFinalFamilyWithoutNativeAdvance()throws Exception {
        var loaded=load("WSHYGP","999, 'NORMAL', 16.5, '1', 0\n1, 'GEN', 16.5, '1', 2\n1, 'GEN', 16.5, '1', 2\n");var net=loaded.context.getDStabilityNet();var machine=net.getMachine(MACHINE);var source=assertInstanceOf(WshygpGovernor.class,machine.getGovernor());var data=rawData(source);var point=nativePoint(machine);assertTrue(source.getNamedStates().isEmpty());
        assertTrue(loaded.loader.getLastGovernorBlockingEntries().stream().allMatch(e->e.status()==REGISTERED));
        var prepared=loaded.loader.prepareFamilyDStab(loaded.context,NetworkSolver.Backend.SPARSE,H,POLICY);var family=prepared.engine().family("WSHYGP");
        assertEquals(List.of(NORMAL,APPLIED,DUPLICATE_OWNER),prepared.governorPolicyReport().stream().map(PsseGovernorBsgProcessor.Entry::status).toList());assertTrue(prepared.unappliedGovernorPolicy().isEmpty());assertEquals(prepared.governorPolicyReport(),loaded.loader.getLastFamilyGovernorPolicyReport());
        assertEquals(family.state(0,WshygpEquations.GATE),family.store().p[WshygpEquations.E_MAX][0]);assertEquals(DATA[WshygpEquations.MAX],family.store().p[WshygpEquations.MAX][0]);assertEquals("1",prepared.governorPolicyReport().get(1).resolvedGeneratorId());assertTrue(prepared.governorPolicyReport().get(1).source().endsWith(".bsg"));assertEquals(2,prepared.governorPolicyReport().get(1).line());
        for(int k=0;k<10;k++)prepared.engine().step(H);for(double value:prepared.engine().sample().values())assertTrue(Double.isFinite(value));assertArrayEquals(data,rawData(source));assertArrayEquals(point,nativePoint(machine));assertTrue(source.getNamedStates().isEmpty());assertTrue(loaded.loader.getLastGovernorBlockingEntries().stream().allMatch(e->e.status()==REGISTERED));
    }
    @Test void unresolvedInactiveAndUnsupportedEntriesRemainExplicitInsteadOfWholeCaseCredit()throws Exception {
        var inactive=load("WSHYGP","999, 'MISSING', 16.5, '1', 1\n1, 'GEN', 16.5, '1', 2\n");inactive.context.getDStabilityNet().getMachine(MACHINE).getGovernor().setStatus(false);
        var prepared=inactive.loader.prepareFamilyDStab(inactive.context,NetworkSolver.Backend.SPARSE,H,POLICY);assertEquals(List.of(MISSING_TARGET,INACTIVE_TARGET),prepared.governorPolicyReport().stream().map(PsseGovernorBsgProcessor.Entry::status).toList());assertEquals(2,prepared.unappliedGovernorPolicy().size());
        var unsupported=load("WSHYDD","1, 'GEN', 16.5, '1', 1\n");var other=unsupported.loader.prepareFamilyDStab(unsupported.context,NetworkSolver.Backend.SPARSE,H,POLICY);assertEquals(UNSUPPORTED_MODEL,other.governorPolicyReport().getFirst().status());assertEquals(1,other.unappliedGovernorPolicy().size());assertEquals("WSHYDD",other.engine().family("WSHYDD").name());
    }
    @Test void loadedIdentityAndInvalidBatchRejectBeforeExposingAReadyEngine()throws Exception {
        var first=load("WSHYGP","1, 'GEN', 16.5, '1', 1\n");var foreign=load("WSHYGP","1, 'GEN', 16.5, '1', 1\n");
        assertTrue(assertThrows(IllegalArgumentException.class,()->first.loader.prepareFamilyDStab(foreign.context,NetworkSolver.Backend.SPARSE,H,POLICY)).getMessage().contains("latest successful import"));
        var entry=first.loader.getLastGovernorBlockingEntries().getFirst();var bad=new PsseGovernorBsgProcessor.Entry(entry.source(),99,entry.generator(),entry.resolvedGeneratorId(),9,entry.fields(),REGISTERED,"",null,null,null,"invalid contract control");
        var failure=assertThrows(PsseFamilyDStabFactory.PolicyException.class,()->PsseFamilyDStabFactory.prepare(first.context.getDStabilityNet(),NetworkSolver.Backend.SPARSE,H,POLICY,List.of(entry,bad)));
        assertEquals(List.of(ERROR,ERROR),failure.report().stream().map(PsseGovernorBsgProcessor.Entry::status).toList());assertEquals(99,failure.report().get(1).line());assertTrue(((WshygpGovernor)first.context.getDStabilityNet().getMachine(MACHINE).getGovernor()).getNamedStates().isEmpty());
    }
    @Test void ordinaryLoaderStillRegistersAndReplaysOnlyDuringRetainedInitialization()throws Exception {
        var loaded=load("WSHYGP","1, 'GEN', 16.5, '1', 1\n");var algo=loaded.context.getDynSimuAlgorithm();var solver=(org.interpss.dstab.algo.ImportedModelPolicySolver)algo.getSolver();assertEquals(REGISTERED,solver.getGovernorBlockingReport().getFirst().status());assertTrue(loaded.loader.getLastFamilyGovernorPolicyReport().isEmpty());
        algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());assertTrue(algo.initialization());assertEquals(APPLIED,solver.getGovernorBlockingReport().getFirst().status());assertTrue(loaded.loader.getLastFamilyGovernorPolicyReport().isEmpty());
    }
}
