package org.interpss.plugin.optadj.ieee39.bus_q;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.interpss.CorePluginTestSetup;
import org.interpss.optadj.ieee39.IEEE39_Sample_Data;
import org.interpss.script.gvy.AclfNetGvyScriptProcessor;
import org.interpss.util.FileUtil;
import org.junit.jupiter.api.Test;

import com.interpss.core.LoadflowAlgoObjectFactory;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.algo.LoadflowAlgorithm;
import com.interpss.optadj.bus_q.algo.VoltageSensitivityService;
import com.interpss.optadj.bus_q.data.ReactiveDevice;
import com.interpss.optadj.bus_q.data.ReactiveDevice.DeviceType;
import com.interpss.optadj.bus_q.filter.ReactiveDeviceFilter;
import com.interpss.optadj.bus_q.filter.VoltageControlFilterConfig;
import com.interpss.optadj.bus_q.optimizer.SensitivityOptimizerAdapter;
import com.interpss.optadj.bus_q.result.OptimizationResult;
import com.interpss.optadj.bus_q.result.SensitivityResult;

/**
 * Regression mirror of {@link org.interpss.optadj.ieee39.bus_q.IEEE39_OptBusQ_Sample}:
 * config-driven stressed Q, Groovy switched-shunt/SVC injection, band reactive opt.
 */
public class IEEE39_OptBusQ_Test extends CorePluginTestSetup {

	/**
	 * Slack for sensitivity linearization vs post-opt NR (stressed Bus25 can sit near
	 * the high band edge).
	 */
	private static final double BAND_TOL = 5e-4;

	@Test
	void reactiveOpt_configAndGroovyDevices_bringsMonitoredBusesIntoBand() throws Exception {
		IEEE39_Sample_Data.BusQSampleConfig config = IEEE39_Sample_Data.loadConfig(
				IEEE39_Sample_Data.resolveRepoPath(IEEE39_Sample_Data.BUS_Q_CONFIG_PATH));
		double vLo = config.vLo();
		double vHi = config.vHi();
		double monitorQScale = config.monitorQScale();
		List<String> monitorBusIds = config.monitorBusIds();

		assertEquals(0.99, vLo, 1e-9);
		assertEquals(1.05, vHi, 1e-9);
		assertEquals(1.40, monitorQScale, 1e-9);
		assertEquals(10, monitorBusIds.size());

		AclfNetwork net = IEEE39_Sample_Data.createBusQTestCaseNetwork();
		IEEE39_Sample_Data.scaleMonitoredReactiveLoad(net, monitorBusIds, monitorQScale);

		LoadflowAlgorithm lfAlgo = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net);
		assertTrue(lfAlgo.loadflow(), "stressed base load flow should converge");
		assertTrue(net.isLfConverged());
		assertFalse(allMonitoredInBand(net, monitorBusIds, vLo, vHi),
				"Q-scaled IEEE39 should leave at least one monitored bus outside the band");

		String deviceScript = FileUtil.readFileAsString(
				IEEE39_Sample_Data.resolveRepoPath(IEEE39_Sample_Data.BUS_Q_DEVICE_SCRIPT_PATH).toString());
		new AclfNetGvyScriptProcessor(net).evaluate(deviceScript);

		List<ReactiveDevice> devices = collectSwitchedAndSvcDevices(net, vLo, vHi);
		OptimizationResult result = assertBandAfterOpt(net, devices, monitorBusIds, vLo, vHi);
		assertSwitchedShuntStepsArePartialOrExact(result);
		assertSvcUsesContinuousPartial(result);
	}

	private static List<ReactiveDevice> collectSwitchedAndSvcDevices(AclfNetwork net, double vLo,
			double vHi) {
		List<ReactiveDevice> devices = new ArrayList<>(
				new ReactiveDeviceFilter().filterReactiveDevices(net, voltageControlConfig(vLo, vHi)));
		assertEquals(10, devices.size(),
				"Groovy script should yield 8 switched banks + 2 SVCs for the filter");
		long switched = devices.stream().filter(d -> d.getType() == DeviceType.SWITCHED_SHUNT).count();
		long svc = devices.stream().filter(d -> d.getType() == DeviceType.STATIC_VAR_COMPENSATOR).count();
		assertEquals(8, switched, "expected 8 SWITCHED_SHUNT devices");
		assertEquals(2, svc, "expected SVC-12 and SVC-25");
		assertTrue(devices.stream().anyMatch(d -> "SVC-25".equals(d.getName())
				&& d.getType() == DeviceType.STATIC_VAR_COMPENSATOR
				&& d.getIndCapacity() < 0.0),
				"SVC-25 should expose inductive capacity on Bus25");
		return devices;
	}

	private static VoltageControlFilterConfig voltageControlConfig(double vLo, double vHi) {
		return VoltageControlFilterConfig.builder()
				.voltageLimits(vLo, vHi)
				.minAdmittance(0.01)
				.includeActiveDevices(true)
				.build();
	}

	private static OptimizationResult assertBandAfterOpt(AclfNetwork net, List<ReactiveDevice> devices,
			List<String> monitorBusIds, double vLo, double vHi) throws Exception {
		List<AclfBus> reactiveBuses = new ReactiveDeviceFilter().getReactiveBuses(devices);
		List<AclfBus> monitoredBuses = resolveBuses(net, monitorBusIds);

		VoltageSensitivityService service = new VoltageSensitivityService(net);
		SensitivityResult sen = service.calculateSensitivity(reactiveBuses, monitoredBuses, devices);
		assertFalse(sen.isEmpty(), "sensitivity result should not be empty");

		OptimizationResult result = SensitivityOptimizerAdapter.optimizeBand(sen, vLo, vHi);
		assertNotNull(result.getDevices(), "optimizer should return planned devices");
		assertTrue(hasPlannedSwitch(result),
				"band plan should change at least one device state on this case");

		LoadflowAlgorithm lfAlgo = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net);
		assertTrue(lfAlgo.loadflow(), "post-opt load flow should converge");
		assertTrue(net.isLfConverged());
		assertTrue(allMonitoredInBand(net, monitorBusIds, vLo, vHi),
				"monitored buses should be inside [" + vLo + ", " + vHi + "] after reactive opt; first out: "
						+ firstOutOfBand(net, monitorBusIds, vLo, vHi));
		return result;
	}

	private static void assertSwitchedShuntStepsArePartialOrExact(OptimizationResult result) {
		int energized = 0;
		int partial = 0;
		for (ReactiveDevice d : result.getDevices()) {
			if (d.getType() != DeviceType.SWITCHED_SHUNT) {
				continue;
			}
			double planned = d.getPlannedB();
			double room = directionalNameplate(d, planned);
			assertTrue(Math.abs(planned) <= room + 1e-9,
					d.getName() + " plannedB exceeds nameplate");
			if (Math.abs(planned) <= 1e-9) {
				continue;
			}
			energized++;
			assertTrue(Math.abs(planned) < room - 1e-6
					|| Math.abs(Math.abs(planned) - room) <= 1e-9,
					d.getName() + " plannedB should be within nameplate");
			if (Math.abs(planned) < room - 1e-6) {
				partial++;
			}
			double step = room / 4.0;
			double stepsUsed = Math.abs(planned) / step;
			assertEquals(Math.rint(stepsUsed), stepsUsed, 1e-6,
					d.getName() + " plannedB should be an integer number of bank steps");
		}
		assertTrue(energized > 0, "expected at least one SWITCHED_SHUNT energized");
		assertTrue(partial > 0,
				"expected at least one SWITCHED_SHUNT at a partial step (not all at full nameplate)");
	}

	private static void assertSvcUsesContinuousPartial(OptimizationResult result) {
		boolean anyEnergized = false;
		boolean anyPartial = false;
		for (ReactiveDevice d : result.getDevices()) {
			if (d.getType() != DeviceType.STATIC_VAR_COMPENSATOR) {
				continue;
			}
			double planned = d.getPlannedB();
			double room = directionalNameplate(d, planned);
			assertTrue(Math.abs(planned) <= room + 1e-9,
					d.getName() + " plannedB exceeds SVC nameplate");
			if (Math.abs(planned) <= 1e-9) {
				continue;
			}
			anyEnergized = true;
			if (Math.abs(planned) < room - 1e-4) {
				anyPartial = true;
			}
		}
		assertTrue(anyEnergized, "expected at least one SVC energized");
		assertTrue(anyPartial, "expected energized SVC at partial continuous B, not full nameplate");
	}

	private static double directionalNameplate(ReactiveDevice d, double planned) {
		if (planned > 0.0) {
			return d.getCapCapacity();
		}
		if (planned < 0.0) {
			return -d.getIndCapacity();
		}
		return Math.max(d.getCapCapacity(), -d.getIndCapacity());
	}

	private static List<AclfBus> resolveBuses(AclfNetwork net, List<String> busIds) {
		List<AclfBus> buses = new ArrayList<>();
		for (String id : busIds) {
			AclfBus bus = net.getBus(id);
			assertNotNull(bus, "bus not found: " + id);
			buses.add(bus);
		}
		return buses;
	}

	private static boolean allMonitoredInBand(AclfNetwork net, List<String> monitorBusIds,
			double vLo, double vHi) {
		for (String id : monitorBusIds) {
			AclfBus bus = net.getBus(id);
			if (bus == null) {
				return false;
			}
			double v = bus.getVoltageMag();
			if (v < vLo - BAND_TOL || v > vHi + BAND_TOL) {
				return false;
			}
		}
		return true;
	}

	private static String firstOutOfBand(AclfNetwork net, List<String> monitorBusIds,
			double vLo, double vHi) {
		for (String id : monitorBusIds) {
			AclfBus bus = net.getBus(id);
			if (bus == null) {
				return id + " missing";
			}
			double v = bus.getVoltageMag();
			if (v < vLo - BAND_TOL || v > vHi + BAND_TOL) {
				return String.format("%s V=%.5f band=[%.2f, %.2f]", id, v, vLo, vHi);
			}
		}
		return "none";
	}

	private static boolean hasPlannedSwitch(OptimizationResult result) {
		if (result.getDevices() == null) {
			return false;
		}
		for (ReactiveDevice d : result.getDevices()) {
			if (d.isActive() != d.isPlannedActive()) {
				return true;
			}
		}
		return false;
	}
}
