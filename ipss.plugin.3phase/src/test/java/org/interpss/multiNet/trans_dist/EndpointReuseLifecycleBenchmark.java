package org.interpss.multiNet.trans_dist;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl.VoltageConvergenceNorm;
import com.interpss.dstab.common.DStabSimuException;
import com.interpss.dstab.devent.DynamicSimuEventType;

/** Stage, invalidation and failure checks for the shared stepping implementation. */
class EndpointReuseLifecycleBenchmark {
    private static final class Probe extends DStabSolverImpl {
        final List<String> stages = new ArrayList<>();
        int inputs, integrations, state, afterCalls;
        boolean unsupported;
        String failStage;
        Probe() {
            super(DStabObjectFactory.createDynamicSimuAlgorithm(DStabObjectFactory.createDStabilityNetwork()));
            dstabAlgo.setSimuStepSec(.005); dstabAlgo.setTotalSimuTimeSec(.5);
        }
        com.interpss.dstab.BaseDStabNetwork<?, ?> network() { return dstabAlgo.getNetwork(); }
        // A deterministic backend certifies its complete equation inputs.
        protected Object captureCorrectedEndpointState() {
            return unsupported ? null : List.of(inputs, state, getVoltageTolerance(), getVoltageConvergenceNorm(),
                    getMinimumNetworkIterations(), getMaxIterationTimes());
        }
        @Override public boolean networkSolutionStep() {
            stages.add(networkSolutionStage + "@" + networkEvaluationTime);
            return !networkSolutionStage.equals(failStage);
        }
        @Override public void diffEqnIntegrationStep(double time, double dt, DynamicSimuMethod method, int flag) {
            integrations++;
            if (flag == 1) state++;
        }
        @Override public void beforeStep(double time) {
            if (!dstabAlgo.isDisableDynamicEvent() && time != processedEventTime)
                for (var event : dstabAlgo.getNetwork().getDynamicEventList())
                    if (event.hasEventAt(time)) inputs++;
        }
        @Override public void afterStep(double time) { afterCalls++; }
        @Override public boolean procInitOutputEvent() { return true; }
    }
    private static void enable(Probe p, boolean enabled) throws Exception {
        DStabSolverImpl.class.getMethod("setReuseCorrectedEndpoint", boolean.class).invoke(p, enabled);
    }
    private static long reused(Probe p) throws Exception {
        return (long)DStabSolverImpl.class.getMethod("getReusedCorrectedEndpoints").invoke(p);
    }
    private static void advance(Probe p, double time) throws Exception {
        p.nextStep(time, .005, DynamicSimuMethod.MODIFIED_EULER);
    }
    @Test void supportedEndpointsAreReusedByDefault() throws Exception {
        var p = new Probe(); advance(p, 0); advance(p, .005);
        assertEquals(1, reused(p)); assertEquals(5, p.stages.size());
    }
    @Test void ordinaryStepsHaveOneStartingSolveAndTwoIntegrationsPerStep() throws Exception {
        var p = new Probe(); enable(p, true);
        advance(p, 0); advance(p, .005); advance(p, .01);
        assertEquals(List.of("INITIAL@0.0", "PREDICTOR@0.005", "CORRECTOR@0.005",
                "PREDICTOR@0.01", "CORRECTOR@0.01", "PREDICTOR@0.015", "CORRECTOR@0.015"), p.stages);
        assertEquals(6, p.integrations); assertEquals(3, p.state); assertEquals(2, reused(p));
    }
    @Test void changedElectricalInputsRequireAFreshStartingSolution() throws Exception {
        var p = new Probe(); enable(p, true); advance(p, 0); p.inputs++;
        advance(p, .005);
        assertEquals("INITIAL@0.005", p.stages.get(3)); assertEquals(0, reused(p));
    }
    @Test void explicitInvalidationAndClockChangesRejectTheRetainedEndpoint() throws Exception {
        var p = new Probe(); enable(p, true); advance(p, 0);
        DStabSolverImpl.class.getMethod("invalidateCorrectedEndpoint").invoke(p);
        advance(p, .005); assertEquals("INITIAL@0.005", p.stages.get(3));
        p.setSimuTime(.01); advance(p, .01); assertEquals("INITIAL@0.01", p.stages.get(6));
        assertEquals(0, reused(p));
    }
    @Test void changedNormToleranceOrIterationContractRequiresFreshSolution() throws Exception {
        var p = new Probe(); enable(p, true); advance(p, 0);
        p.setVoltageTolerance(1e-8); advance(p, .005);
        p.setVoltageConvergenceNorm(VoltageConvergenceNorm.COMPLEX_MAGNITUDE); advance(p, .01);
        p.setMinimumNetworkIterations(1); advance(p, .015);
        p.setMaxIterationTimes(30); advance(p, .02);
        assertEquals(0, reused(p)); assertEquals(15, p.stages.size());
    }
    @Test void unsupportedBackendRetainsTheCheckedLegacyPath() throws Exception {
        var p = new Probe(); enable(p, true); p.unsupported = true;
        advance(p, 0); advance(p, .005);
        assertEquals(6, p.stages.size()); assertEquals(0, reused(p));
    }
    @Test void failedPredictorCannotAcceptAnEndpointOrAdvanceTime() throws Exception {
        var p = new Probe(); enable(p, true);
        assertTrue(p.solveDEqnStep(true));
        p.failStage = "PREDICTOR";
        assertFalse(p.solveDEqnStep(true));
        assertEquals(.005, p.getSimuTime(), 0); assertEquals(1, p.afterCalls);
        assertEquals(1, p.state); assertFalse(p.solveDEqnStep(true));
        assertTrue(p.stages.get(p.stages.size()-1).startsWith("PREDICTOR@"));
    }
    @Test void eventSidesRemainAtTheSameTimeWithoutAdditionalIntegration() throws Exception {
        var p = new Probe(); enable(p, true);
        var event = DStabObjectFactory.createDEvent("pulse", "pulse", DynamicSimuEventType.BRANCH_OUTAGE,
                p.network());
        event.setStartTimeSec(.007); event.setDurationSec(.002);
        List<String> sides = new ArrayList<>();
        p.setEventBoundaryObserver((time, left) -> sides.add(time + ":" + left + ":" + p.state));
        while (p.getSimuTime() < .015) assertTrue(p.solveDEqnStep(true));
        assertEquals(List.of("0.007:true:2", "0.007:false:2", "0.009000000000000001:true:3",
                "0.009000000000000001:false:3"), sides);
        assertEquals(5, p.state); assertEquals(10, p.integrations);
    }
    @Test void legacyComparisonModeKeepsEveryStartingSolve() throws Exception {
        var p = new Probe(); enable(p, false); advance(p, 0); advance(p, .005);
        assertEquals(6, p.stages.size()); assertEquals(0, reused(p));
    }
}
