package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.interpss.CorePluginTestSetup;
import org.interpss.dstab.algo.DefaultDynamicSimulationSolver;
import org.interpss.dstab.algo.StaggeredEulerSolver;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.interpss.dstab.StaticLoadModel;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.svc.Svsmo3t2Model;

/** Production defaults, outer network ownership and local numerical refinement.
 * Retained coarse native trajectory acceptance is tested separately at its source resolution.
 */
class Svsmo3t2LocalSubstepsTest extends CorePluginTestSetup {
    private record Run(List<double[]> frames, int networkSolves) { }

    private static Run run(boolean staggered, int localSteps) throws Exception {
        Path root = Svsmo3t2DeadbandRelockTest.reference().resolve("disabled-a");
        var context = new PSSEMultiFileLoader().loadDStab(root.resolve("smib.raw").toString(),
                root.resolve("smib.dyr").toString());
        var algorithm = context.getDynSimuAlgorithm();
        var net = context.getDStabilityNet();
        net.setStaticLoadIncludedInYMatrix(true);
        net.setStaticLoadModel(StaticLoadModel.CONST_Z);
        net.setReactiveStaticLoadModel(StaticLoadModel.CONST_Z);
        algorithm.getAclfAlgorithm().setTolerance(1e-10);
        algorithm.getAclfAlgorithm().getLfAdjAlgo().setLocalContinuousSvcAsPv(true);
        algorithm.getAclfAlgorithm().getLfAdjAlgo().getVoltAdjConfig().setAdjTolerance(1e-9);
        assertTrue(algorithm.getAclfAlgorithm().loadflow());
        var model = (Svsmo3t2Model) net.getDStabBus("Bus3").getDynamicBusDeviceList().stream()
                .filter(Svsmo3t2Model.class::isInstance).map(org.interpss.core.dstab.JavaFirstSvsmo3t2Ownership::checked).findFirst().orElseThrow();
        if (localSteps > 0) model.setLocalStepCount(localSteps);
        algorithm.setSimuStepSec(.0005);
        algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);
        algorithm.setSimuOutputHandler(new StateMonitor());
        int[] solves = {0};
        var solver = staggered ? new StaggeredEulerSolver(algorithm) {
            @Override public boolean networkSolutionStep() throws com.interpss.dstab.common.DStabSimuException {
                solves[0]++;
                return super.networkSolutionStep();
            }
        } : new DefaultDynamicSimulationSolver(algorithm) {
            { converge_tol = 1e-9; }
            @Override public boolean networkSolutionStep() throws com.interpss.dstab.common.DStabSimuException {
                solves[0]++;
                return super.networkSolutionStep();
            }
        };
        if (staggered) ((StaggeredEulerSolver) solver).setNetworkSolutionTolerance(1e-9);
        algorithm.setSolver(solver);
        assertTrue(algorithm.initialization());
        assertEquals(localSteps == 0 ? Svsmo3t2Model.DEFAULT_LOCAL_STEPS : localSteps,
                model.staggeredLocalStepCount());
        solves[0] = 0;
        var frames = new ArrayList<double[]>();
        double schedule = model.getScheduledVoltage();
        for (int tick = 0; tick <= 400; tick++) {
            double[] frame = new double[10];
            int column = 0;
            for (double value : model.getIntegrationStates().values()) frame[column++] = value;
            frame[column++] = model.getCurrent();
            for (int bus = 1; bus <= 3; bus++) frame[column++] = net.getDStabBus("Bus" + bus).getVoltageMag();
            for (double value : frame) assertTrue(Double.isFinite(value));
            frames.add(frame);
            if (tick == 400) break;
            if (tick == 100 || tick == 200) {
                model.setScheduledVoltage(schedule + (tick == 100 ? .02 : 0));
                assertTrue(model.nextStep(0, DynamicSimuMethod.MODIFIED_EULER, 0));
                if (staggered) ((StaggeredEulerSolver) solver).notifyDiscontinuity();
                assertTrue(solver.networkSolutionStep());
            }
            assertTrue(algorithm.solveDEqnStep(true));
            assertEquals(algorithm.getSimuTime(), model.getIntegrationTime(), 1e-14);
        }
        assertFalse(model.isTripped());
        assertEquals(0, model.getMssController().completionCount());
        return new Run(frames, solves[0]);
    }

    private static double distance(Run actual, Run refined) {
        assertEquals(refined.frames.size(), actual.frames.size());
        double maximum = 0;
        for (int row = 0; row < actual.frames.size(); row++)
            for (int column = 0; column < actual.frames.get(row).length; column++)
                maximum = Math.max(maximum, Math.abs(actual.frames.get(row)[column] - refined.frames.get(row)[column]));
        return maximum;
    }

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void defaultResolutionRefinesControllerWithoutAddingNetworkSolves(boolean staggered) throws Exception {
        var coarse = run(staggered, 1);
        var production = run(staggered, 0);
        var doubled = run(staggered, 20);
        var refined = run(staggered, 80);
        assertEquals(coarse.networkSolves, production.networkSolves);
        assertEquals(production.networkSolves, doubled.networkSolves);
        double coarseError = distance(coarse, refined), defaultError = distance(production, refined);
        double doubledError = distance(doubled, refined);
        assertTrue(defaultError < coarseError, "Default substeps must improve the complete state/current/voltage response");
        assertTrue(doubledError < defaultError, "Further local refinement must reduce the error");
        System.out.println("SVS_LOCAL_REFINEMENT staggered=" + staggered + " coarse=" + coarseError
                + " default=" + defaultError + " doubled=" + doubledError + " solves=" + production.networkSolves);
    }
}
