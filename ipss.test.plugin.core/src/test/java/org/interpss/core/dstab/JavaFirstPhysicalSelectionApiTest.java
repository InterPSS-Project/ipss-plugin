package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static org.interpss.fadapter.psse.PsseGovernorBsgProcessor.Status.*;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.psse.*;
import com.interpss.dstab.engine.*;

/** Shared loader/factory selection contract, using existing imported fixture builders.
 * These short receiving checks are not an original-system trajectory qualification. */
class JavaFirstPhysicalSelectionApiTest {
    @TempDir Path temporary;
    static final double H=.005;
    static final NetworkIteration ITERATION=NetworkIteration.converged(80,1e-11).withStepRollback();
    JavaFirstFamilyGovernorPolicyIntegrationTest.Loaded load()throws Exception {
        var helper=new JavaFirstFamilyGovernorPolicyIntegrationTest();helper.temporary=temporary;
        return helper.load("WSHYGP","1, 'GEN', 16.5, '1', 2\n");
    }
    static EngineMeasurementSelection measurements() {
        return new EngineMeasurementSelection(List.of("Bus1"))
                .withCorrectorStageReactivePower(List.of("Bus1-mach1"));
    }
    static List<PsseGovernorBsgProcessor.Status> statuses(PsseFamilyDStabFactory.Prepared prepared) {
        return prepared.governorPolicyReport().stream().map(PsseGovernorBsgProcessor.Entry::status).toList();
    }
    @Test void oldAndExplicitNoneOverloadsPreserveReceivingAndPolicy()throws Exception {
        var a=load();var b=load();var c=load();
        var old=a.loader().prepareFamilyDStab(a.context(),NetworkSolver.Backend.SPARSE,H,ITERATION);
        var selected=b.loader().prepareFamilyDStab(b.context(),NetworkSolver.Backend.SPARSE,H,ITERATION,
                EngineMeasurementSelection.none(),EngineFaultSelection.none());
        var factory=PsseFamilyDStabFactory.prepare(c.context().getDStabilityNet(),NetworkSolver.Backend.SPARSE,
                H,ITERATION,c.loader().getLastGovernorBlockingEntries(),EngineMeasurementSelection.none(),
                EngineFaultSelection.none(),PhysicalModelPolicies.retained());
        assertEquals(List.of(APPLIED),statuses(old));assertEquals(statuses(old),statuses(selected));assertEquals(statuses(old),statuses(factory));
        assertEquals(old.engine().sample(),selected.engine().sample());assertEquals(old.engine().sample(),factory.engine().sample());
        assertFalse(old.engine().sample().containsKey("Bus1-mach1.qgenCorrectorStage"));
        assertEquals(selected.governorPolicyReport(),b.loader().getLastFamilyGovernorPolicyReport());
    }
    @Test void explicitMeasurementsReachCoreAndRegisteredPolicyStillApplies()throws Exception {
        var loaded=load();var source=loaded.context().getDStabilityNet().getMachine("Bus1-mach1");
        double[] before=JavaFirstFamilyGovernorPolicyIntegrationTest.nativePoint(source);
        var prepared=loaded.loader().prepareFamilyDStab(loaded.context(),NetworkSolver.Backend.SPARSE,H,ITERATION,
                measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained());
        assertEquals(List.of(APPLIED),statuses(prepared));assertTrue(prepared.unappliedGovernorPolicy().isEmpty());
        assertTrue(Double.isFinite(prepared.engine().sample().get("Bus1-mach1.qgenCorrectorStage")));
        prepared.engine().step(H);assertTrue(Double.isFinite(prepared.engine().sample().get("Bus1-mach1.qgenCorrectorStage")));
        assertArrayEquals(before,JavaFirstFamilyGovernorPolicyIntegrationTest.nativePoint(source));
        assertEquals(prepared.governorPolicyReport(),loaded.loader().getLastFamilyGovernorPolicyReport());
    }
    @Test void foreignAndObsoleteContextsRejectBeforeReplacingAReport()throws Exception {
        var own=load();var foreign=load();
        var accepted=own.loader().prepareFamilyDStab(own.context(),NetworkSolver.Backend.SPARSE,H,ITERATION,
                measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained());
        var report=accepted.governorPolicyReport();
        assertThrows(IllegalArgumentException.class,()->own.loader().prepareFamilyDStab(foreign.context(),
                NetworkSolver.Backend.SPARSE,H,ITERATION,measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained()));
        assertEquals(report,own.loader().getLastFamilyGovernorPolicyReport());
        own.loader().loadDStab(JavaFirstFamilyGovernorPolicyIntegrationTest.ROOT+"SMIB_v33.raw",
                JavaFirstFamilyGovernorPolicyIntegrationTest.ROOT+"SMIB_v33_genrou_tgov1.dyr");
        assertTrue(own.loader().getLastFamilyGovernorPolicyReport().isEmpty());
        assertThrows(IllegalArgumentException.class,()->own.loader().prepareFamilyDStab(own.context(),
                NetworkSolver.Backend.SPARSE,H,ITERATION,measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained()));
        assertTrue(own.loader().getLastFamilyGovernorPolicyReport().isEmpty());
    }
    @Test void selectedCoreAdmissionFailureClearsPriorReportAndDoesNotAdvanceNative()throws Exception {
        var loaded=load();var source=loaded.context().getDStabilityNet().getMachine("Bus1-mach1");
        loaded.loader().prepareFamilyDStab(loaded.context(),NetworkSolver.Backend.SPARSE,H,ITERATION);
        assertFalse(loaded.loader().getLastFamilyGovernorPolicyReport().isEmpty());
        double[] before=JavaFirstFamilyGovernorPolicyIntegrationTest.nativePoint(source);
        var invalid=new EngineMeasurementSelection(List.of()).withCorrectorStageReactivePower(List.of("missing-machine"));
        assertThrows(IllegalArgumentException.class,()->loaded.loader().prepareFamilyDStab(loaded.context(),
                NetworkSolver.Backend.SPARSE,H,ITERATION,invalid,EngineFaultSelection.none(),PhysicalModelPolicies.retained()));
        assertTrue(loaded.loader().getLastFamilyGovernorPolicyReport().isEmpty());
        assertArrayEquals(before,JavaFirstFamilyGovernorPolicyIntegrationTest.nativePoint(source));
        // A requested missing fault bus must reach Core rather than be silently discarded.
        assertThrows(IllegalArgumentException.class,()->loaded.loader().prepareFamilyDStab(loaded.context(),
                NetworkSolver.Backend.SPARSE,H,ITERATION,EngineMeasurementSelection.none(),
                new EngineFaultSelection(List.of("missing-bus")),PhysicalModelPolicies.retained()));
        assertTrue(loaded.loader().getLastFamilyGovernorPolicyReport().isEmpty());
    }
    @Test void explicitFiveMillisecondPolicyIsForwardedWithoutChangingTheDefault()throws Exception {
        var a=JavaFirstTransientMachinePhysicalIntegrationTest.load(
                JavaFirstTransientMachinePhysicalIntegrationTest.SMIB+"SMIB_v33.raw",
                JavaFirstTransientMachinePhysicalIntegrationTest.SMIB+"SMIB_v33_gensal.dyr");
        JavaFirstTransientMachinePhysicalIntegrationTest.loadflow(a);
        assertThrows(IllegalArgumentException.class,()->a.loader().prepareFamilyDStab(a.context(),
                NetworkSolver.Backend.SPARSE,H,ITERATION,EngineMeasurementSelection.none(),EngineFaultSelection.none()));
        var selected=a.loader().prepareFamilyDStab(a.context(),NetworkSolver.Backend.SPARSE,H,ITERATION,
                measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained().withIeeeVcSalientFiveMillisecondMe());
        assertTrue(Double.isFinite(selected.engine().sample().get("Bus1-mach1.qgenCorrectorStage")));
        assertTrue(a.loader().getLastFamilyGovernorPolicyReport().isEmpty());
        assertFalse(a.context().getDStabilityNet().isDStabNetInitialized());
    }
    @Test void explicitFactoryRetainsAtomicInvalidPolicyReports()throws Exception {
        var loaded=load();var entry=loaded.loader().getLastGovernorBlockingEntries().getFirst();
        var invalid=new PsseGovernorBsgProcessor.Entry(entry.source(),99,entry.generator(),entry.resolvedGeneratorId(),
                9,entry.fields(),REGISTERED,"",null,null,null,"invalid contract control");
        var failure=assertThrows(PsseFamilyDStabFactory.PolicyException.class,()->PsseFamilyDStabFactory.prepare(
                loaded.context().getDStabilityNet(),NetworkSolver.Backend.SPARSE,H,ITERATION,List.of(entry,invalid),
                measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained()));
        assertEquals(List.of(ERROR,ERROR),failure.report().stream().map(PsseGovernorBsgProcessor.Entry::status).toList());
        assertEquals(99,failure.report().get(1).line());
        assertThrows(UnsupportedOperationException.class,()->failure.report().clear());
        assertTrue(loaded.loader().getLastFamilyGovernorPolicyReport().isEmpty());
        assertFalse(loaded.context().getDStabilityNet().isDStabNetInitialized());
    }
    @Test void lccSelectionIsPerRequestAndPreservesGovernorReplay()throws Exception {
        var loaded=load();
        var selected=loaded.loader().prepareFamilyDStab(loaded.context(),NetworkSolver.Backend.SPARSE,H,ITERATION,
                measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained(),
                LccElectricalPolicy.CONSISTENT_HELD_GAMMA_CONDUCTING_RL);
        assertEquals(List.of(APPLIED),statuses(selected));
        assertThrows(NullPointerException.class,()->loaded.loader().prepareFamilyDStab(loaded.context(),
                NetworkSolver.Backend.SPARSE,H,ITERATION,measurements(),EngineFaultSelection.none(),
                PhysicalModelPolicies.retained(),null));
        assertTrue(loaded.loader().getLastFamilyGovernorPolicyReport().isEmpty());
        var again=loaded.loader().prepareFamilyDStab(loaded.context(),NetworkSolver.Backend.SPARSE,H,ITERATION,
                measurements(),EngineFaultSelection.none(),PhysicalModelPolicies.retained());
        assertEquals(selected.engine().sample(),again.engine().sample());
        assertEquals(statuses(selected),statuses(again));
    }
}
