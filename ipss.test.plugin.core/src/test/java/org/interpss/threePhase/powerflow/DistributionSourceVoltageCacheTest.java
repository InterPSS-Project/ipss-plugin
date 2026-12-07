package org.interpss.threePhase.powerflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.numeric.datatype.Complex3x1;
import org.interpss.numeric.datatype.Complex3x3;
import org.interpss.threePhase.util.ThreePhaseObjectFactory;
import com.interpss.core.threephase.powerflow.control.RegulatorControlData;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.interpss.core.aclf.AclfBranchCode;
import com.interpss.core.aclf.AclfGenCode;
import com.interpss.core.aclf.AclfLoadCode;
import com.interpss.core.acsc.PhaseCode;
import com.interpss.core.threephase.AclfLoad3Phase;

class DistributionSourceVoltageCacheTest {
    @ParameterizedTest
    @CsvSource({"false,true", "true,true", "false,false", "true,false"})
    void movingSourceMatchesRebuildInEitherBranchDirection(boolean reverse, boolean cache) throws Exception {
        IpssCorePlugin.init();
        IpssCorePlugin.configureSparseSolver("java-klu");
        var network = ThreePhaseObjectFactory.createStatic3PhaseNetwork();
        network.setBaseKva(1000);
        var source = ThreePhaseObjectFactory.createStatic3PBus("source", network);
        source.setGenCode(AclfGenCode.SWING);
        source.setBaseVoltage(12470);
        var junction = ThreePhaseObjectFactory.createStatic3PBus("junction", network);
        junction.setBaseVoltage(12470);
        var loadBus = ThreePhaseObjectFactory.createStatic3PBus("load", network);
        loadBus.setBaseVoltage(12470);
        loadBus.setLoadCode(AclfLoadCode.CONST_P);
        var load = ThreePhaseObjectFactory.createStatic3PLoad("load");
        load.setCode(AclfLoadCode.CONST_P);
        ((AclfLoad3Phase) load).set3PhaseLoad(new Complex3x1(
                new Complex(.3, .05), new Complex(.2, .04), new Complex(.25, .06)));
        loadBus.getContributeLoadList().add(load);
        var branch = ThreePhaseObjectFactory.createStatic3PBranch(reverse ? "junction" : "source",
                reverse ? "source" : "junction", "1", network);
        branch.setBranchCode(AclfBranchCode.LINE);
        branch.setPhaseCode(PhaseCode.ABC);
        branch.setZabc(new Complex3x3(new Complex(.01, .04), new Complex(.001, .004)));
        var downstream = ThreePhaseObjectFactory.createStatic3PBranch("junction", "load", "1", network);
        downstream.setBranchCode(AclfBranchCode.LINE);
        downstream.setPhaseCode(PhaseCode.ABC);
        downstream.setZabc(new Complex3x3(new Complex(.01, .04), new Complex(.001, .004)));
        var algorithm = ThreePhaseObjectFactory.createDistPowerFlowAlgorithm(network);
        algorithm.setFixedPointYMatrixCacheEnabled(cache);
        // Retain regulator metadata with controls frozen, as in a transient.
        // With caching off, this exercises numeric value reuse and its retained
        // eliminated source column rather than an unconditional fresh matrix.
        algorithm.setRegulatorControls(java.util.List.of(new RegulatorControlData("reg",
                downstream.getId(), 1, PhaseCode.ABC, 1, .02, .00625, -16, 16)));
        algorithm.setRegulatorControlEnabled(false);
        algorithm.setTolerance(1e-11);
        algorithm.setMaxIteration(100);
        source.setVoltage(Complex.ONE);
        assertThrows(IllegalStateException.class, () -> algorithm.calculateSourceNortonAdmittance("source"));
        assertTrue(algorithm.powerflow());
        assertThrows(IllegalArgumentException.class, () -> algorithm.calculateSourceNortonAdmittance("load"));
        assertThrows(IllegalArgumentException.class, () -> algorithm.calculateSourceNortonAdmittance("missing"));
        var originalVoltage = loadBus.get3PhaseVotlages();
        var norton = algorithm.calculateSourceNortonAdmittance(source.getId());
        var loadY = ((AclfLoad3Phase) load).getFixedPointNortonYabc();
        var expected = branch.getZabc().add(downstream.getZabc()).add(loadY.inv()).inv();
        assertTrue(norton.subtract(expected).absMax() < 1e-8,
                "Source Norton must be the reduced feeder matrix, not total load divided by voltage squared");
        assertTrue(originalVoltage.subtract(loadBus.get3PhaseVotlages()).absMax() == 0,
                "Norton reduction must not change physical bus voltages");
        algorithm.setInitBusVoltageEnabled(false);
        for (double angle : new double[] {.02, .020000001, -.03, 0}) {
            var positive = new Complex(.99 * Math.cos(angle), .99 * Math.sin(angle));
            var voltage = Complex3x1.z12_to_abc(new Complex3x1(new Complex(.001, 0), positive,
                    new Complex(.002, -.001)));
            source.set3PhaseVotlages(voltage);
            int factors = algorithm.getFixedPointYMatrixNumericFactorizationCount();
            assertTrue(algorithm.powerflow());
            var cachedVoltage = loadBus.get3PhaseVotlages();
            var cachedCurrent = reverse ? branch.getCurrentAbcAtToSide() : branch.getCurrentAbcAtFromSide();
            assertEquals(factors + (cache ? 0 : 1), algorithm.getFixedPointYMatrixNumericFactorizationCount(),
                    "A cached matrix needs only RHS refresh; uncached mode refactors values");
            algorithm.clearFixedPointYMatrixCache();
            assertTrue(algorithm.powerflow());
            assertTrue(cachedVoltage.subtract(loadBus.get3PhaseVotlages()).absMax() < 1e-9);
            var rebuiltCurrent = reverse ? branch.getCurrentAbcAtToSide() : branch.getCurrentAbcAtFromSide();
            assertTrue(cachedCurrent.subtract(rebuiltCurrent).absMax() < 1e-8);
        }
    }
}
