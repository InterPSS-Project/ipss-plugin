package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.renewable.Regca1Model;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.interpss.core.dstab.RegcaAcceptedVoltageMemoryTest.*;

/** Live converter checks on a 100 MVA base with a lossless 0.1 pu branch. */
@Tag("extended")
public class RegcaReferenceHighVoltageCurrentTest {
    @Test void publishedCorrectionIsDistinctFromTheCurrentUsedForTheNetworkSolve() {
        for (var scheme : Regca1Model.IntegrationScheme.values()) {
            var f = fixture(scheme, .8);
            var model = f.model();
            model.prepareIntegrationStep(.1, .01);
            Complex v = new Complex(1.2, .9);
            f.bus().setVoltage(v);
            model.beginNetworkSolution(context("INITIAL", .1, true));
            model.beforeNetworkIteration(0);
            Complex trial = model.uncompensatedNetworkCurrent();
            Complex remote = v.subtract(trial.multiply(new Complex(0, .1)));
            // Recover branch power from the two phasors, independently of dq rotation.
            double p = 10 * (v.getImaginary()*remote.getReal() - v.getReal()*remote.getImaginary());
            double q = 10 * (v.abs()*v.abs() - v.getReal()*remote.getReal() - v.getImaginary()*remote.getImaginary());
            assertEquals(.2*v.abs(), p, 2e-6);
            assertEquals((.1-.14/1.4)*v.abs(), q, 2e-6);
            model.afterNetworkConvergence();
            model.endNetworkSolution(true);
            Complex published = model.uncompensatedNetworkCurrent();
            assertEquals(.28, model.getNetworkHighVoltageState().correction(), 1e-12);
            assertEquals(.1-.28/1.4, model.getIq(), 1e-7);
            assertEquals(model.getIq()*v.abs(), v.multiply(published.conjugate()).getImaginary(), 1e-7);
            assertEquals(.14/1.4, published.subtract(trial).abs(), 1e-7);
            model.acceptNetworkEventInput(.1);
            assertEquals(published, model.uncompensatedNetworkCurrent());
        }
    }

    @Test void retainedWeightingControlPreservesSavedInputAndOutputEquation() {
        for (var scheme : Regca1Model.IntegrationScheme.values()) {
            for (double acceleration : new double[]{.4, .8}) {
                var f = fixture(scheme, acceleration);
                var model = f.model();
                double saved = 1, previous = 1;
                int step = 0;
                for (double voltage : new double[]{1.6, 1.5, 1.35, 1.0, .95, 1.55}) {
                    double start = step++ * .01;
                    model.prepareIntegrationStep(start, .01);
                    assertTrue(model.nextStep(.01, DynamicSimuMethod.MODIFIED_EULER, 0));
                    f.bus().setVoltage(new Complex(voltage));
                    saved = (1-acceleration)*saved + acceleration*previous;
                    double weighted = (1-acceleration)*saved + acceleration*voltage;
                    double correction = 2*.7*Math.max(0, weighted-1.2);
                    for (int trial=0; trial<2; trial++) {
                        solve(model, "CORRECTOR", start, false);
                        var state = model.getNetworkHighVoltageState();
                        assertEquals(saved, state.savedVoltage(), 1e-11);
                        assertEquals(weighted, state.deceleratedVoltage(), 1e-11);
                        assertEquals(correction, state.correction(), 1e-11);
                        double expected = model.getIqRegulatorState()-correction/weighted;
                        assertEquals(expected, model.getIq(), 1e-7);
                        assertEquals(expected, -model.uncompensatedNetworkCurrent().getImaginary(), 1e-7);
                    }
                    assertTrue(model.afterStep(.01));
                    assertEquals(saved, model.getAcceptedVoltageMemoryState().savedVoltage(), 1e-11);
                    previous = voltage;
                }
            }
        }
    }
}
