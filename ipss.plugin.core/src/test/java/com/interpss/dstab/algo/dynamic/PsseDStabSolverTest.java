package com.interpss.dstab.algo.dynamic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.controller.gov.ggov1.PsseGgov1GovernorData;
import org.interpss.fadapter.builder.AclfNetworkBuilder;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.junit.jupiter.api.Test;

import com.interpss.core.net.OriginalDataFormat;
import com.interpss.dstab.DStabObjectFactory;
import org.interpss.fadapter.psse.PsseDStabSolver;

class PsseDStabSolverTest {
    @Test
    void preparesBusMotorOnceAcrossItsTwoMembershipLists() {
        var network = DStabObjectFactory.createDStabilityNetwork();
        var bus = DStabObjectFactory.createDStabBus("Bus1", network).get();
        bus.setLoadCode(com.interpss.core.aclf.AclfLoadCode.CONST_P);
        class Motor extends com.interpss.dstab.dynLoad.impl.LD1PACImpl {
            int preparations;
            @Override public void configureIntegrationStep(double interval) {
                preparations++;
                super.configureIntegrationStep(interval);
            }
        }
        var motor = new Motor();
        motor.setDStabBus(bus);
        motor.setCharacteristicPolicy(com.interpss.dstab.dynLoad.impl.LD1PACImpl.CharacteristicPolicy.LEGACY_COMPOSITE);
        motor.setTv(.004); motor.setTf(.004); motor.setTth(.004);
        bus.addDynamicLoadModel(motor);
        if (!bus.getDynamicBusDeviceList().contains(motor)) bus.getDynamicBusDeviceList().add(motor);
        DynamicSimulationSolverBase.configureIntegrationStepAwareModels(network, 1.0 / 240);
        assertEquals(1, motor.preparations);
        assertEquals(0, motor.getEffectiveTv()); assertEquals(0, motor.getEffectiveTf()); assertEquals(0, motor.getEffectiveTth());
        assertEquals(.004, motor.getTv()); assertEquals(.004, motor.getTf()); assertEquals(.004, motor.getTth());
        DynamicSimulationSolverBase.configureIntegrationStepAwareModels(network, .0005);
        assertEquals(2, motor.preparations);
        assertEquals(.004, motor.getEffectiveTv()); assertEquals(.004, motor.getEffectiveTf()); assertEquals(.004, motor.getEffectiveTth());
    }

    @Test
    void usesLoadFlowPowerToleranceWithoutCreatingStartupCompensation() throws Exception {
        for (double tolerance : new double[] {1e-4, 1e-7}) {
            var network = com.interpss.simu.util.sample.SampleDStabTestingCases.sample3BusDStab_StaticLoads();
            network.setStaticLoadIncludedInYMatrix(true);
            network.setStaticLoadModel(com.interpss.dstab.StaticLoadModel.CONST_Z);
            network.setReactiveStaticLoadModel(com.interpss.dstab.StaticLoadModel.CONST_Z);
            var loadflow = com.interpss.core.LoadflowAlgoObjectFactory.createLoadflowAlgorithm(network);
            loadflow.setTolerance(tolerance);
            assertTrue(loadflow.loadflow());
            var machine = network.getBusList().stream()
                    .flatMap(bus -> bus.getContributeGenList().stream()).map(gen -> gen.getMach())
                    .filter(java.util.Objects::nonNull).findFirst().orElseThrow();
            // Deliberately inconsistent data distinguish the two unchanged LF
            // power rails; no current source may conceal the mismatch.
            var generator = machine.getParentGen();
            generator.setGen(generator.getGen().subtract(new Complex(2.5e-5, 0)));
            var algorithm = DStabObjectFactory.createDynamicSimuAlgorithm(network);
            algorithm.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);
            algorithm.setSimuStepSec(.001); algorithm.setTotalSimuTimeSec(.01);
            var monitor = new com.interpss.dstab.cache.StateMonitor();
            monitor.prepareMonitoring(); algorithm.setSimuOutputHandler(monitor);
            var solver = new PsseDStabSolver(algorithm); algorithm.setSolver(solver);
            boolean accepted = tolerance == 1e-4;
            assertEquals(accepted, algorithm.initialization());
            assertEquals(0, algorithm.getSimuTime(), 0);
            var diagnostics = solver.getInitialNetworkBalanceDiagnostics();
            org.junit.jupiter.api.Assertions.assertNotNull(diagnostics);
            assertTrue(diagnostics.checked().powerChecked());
            assertEquals(tolerance, diagnostics.checked().powerTolerancePu(), 0);
            assertEquals("SUCCESSFUL_LOAD_FLOW", diagnostics.powerToleranceProvenance());
            org.junit.jupiter.api.Assertions.assertNull(network.getCustomBusCurrInjHashtable());
            if (!accepted) {
                org.junit.jupiter.api.Assertions.assertFalse(algorithm.solveDEqnStep(true));
                assertEquals(0, algorithm.getSimuTime(), 0);
            }
        }
    }

    @Test
    void suppliesIntegrationStepBeforeGgov1Initialization() throws Exception {
        var network = DStabObjectFactory.createDStabilityNetwork();
        AclfNetworkBuilder topology = new AclfNetworkBuilder(network);
        topology.setNetworkInfo("step-aware", "step-aware", 100000.0,
                OriginalDataFormat.PSSE);
        topology.addBus("Bus1", "Generator", 1L, 16500.0,
                1.0, 0.0, null, null, null);
        topology.setSwingBus("Bus1", 1.0, 0.0);
        topology.addContributeGen("Bus1", "1", true, 0.4, 0.0, 100.0, 1.0,
                1.0, -1.0, 1.0, 0.0, new Complex(0.0, 0.2), null,
                0.0, null, 0.0, 0.0);
        DStabNetworkBuilder builder = new DStabNetworkBuilder(network);
        var machine = builder.addGenrou("Bus1", "1", 100.0, 16.5,
                5.0, 0.0, 0.4, 0.05, 5.0, 0.0,
                1.8, 1.7, 0.3, 0.55, 0.25, 0.15, 0.0, 0.0);
        machine.setPm(0.4);
        machine.setPe(0.4);
        PsseGgov1GovernorData data = new PsseGgov1GovernorData();
        data.setTpelec(0.004);
        var governor = builder.addGovGgov1("Bus1", "1", data);

        DynamicSimulationSolverBase.configureIntegrationStepAwareModels(network, 0.01);
        assertTrue(governor.initStates(network.getDStabBus("Bus1"), machine));
        assertEquals(0.0, governor.getEffectiveTpelec(), 1.0e-12);
        assertEquals(0.004, governor.getData().getTpelec(), 1.0e-12);
    }

	@Test
	void suppliesIntegrationStepBeforePss2aInitialization() throws Exception {
		var network = DStabObjectFactory.createDStabilityNetwork();
		AclfNetworkBuilder topology = new AclfNetworkBuilder(network);
		topology.setNetworkInfo("step-aware", "step-aware", 100000.0,
				OriginalDataFormat.PSSE);
		topology.addBus("Bus1", "Generator", 1L, 16500.0,
				1.0, 0.0, null, null, null);
		topology.setSwingBus("Bus1", 1.0, 0.0);
		topology.addContributeGen("Bus1", "1", true, 0.4, 0.0, 100.0, 1.0,
				1.0, -1.0, 1.0, 0.0, new Complex(0.0, 0.2), null,
				0.0, null, 0.0, 0.0);
		DStabNetworkBuilder builder = new DStabNetworkBuilder(network);
		var machine = builder.addGenrou("Bus1", "1", 100.0, 16.5,
				5.0, 0.0, 0.4, 0.05, 5.0, 0.0,
				1.8, 1.7, 0.3, 0.55, 0.25, 0.15, 0.0, 0.0);
		machine.setPm(0.4);
		machine.setPe(0.4);
		var stabilizer = builder.addPss2a("Bus1", "1", 1, 0, 3, 0, 0, 0,
				0.004, 0.0, 0.0, 0.2, 0.0, 0.0,
				1.0, 1.0, 0.0, 0.0, 1.0,
				0.0, 0.0, 0.0, 0.0, 0.1, -0.1);

		DynamicSimulationSolverBase.configureIntegrationStepAwareModels(network, 0.01);
		assertTrue(stabilizer.initStates(network.getDStabBus("Bus1"), machine));
		assertEquals(0.01, stabilizer.tw1, 1.0e-12);
		assertEquals(0.004, stabilizer.getData().getTw1(), 1.0e-12);
	}
}
