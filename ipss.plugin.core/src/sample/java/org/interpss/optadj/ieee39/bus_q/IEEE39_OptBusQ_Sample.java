package org.interpss.optadj.ieee39.bus_q;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.interpss.optadj.ieee39.IEEE39_Sample_Data;
import org.interpss.script.gvy.AclfNetGvyScriptProcessor;
import org.interpss.util.FileUtil;

import com.interpss.core.LoadflowAlgoObjectFactory;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.algo.LoadflowAlgorithm;
import com.interpss.optadj.bus_q.algo.VoltageSensitivityService;
import com.interpss.optadj.bus_q.data.ReactiveDevice;
import com.interpss.optadj.bus_q.filter.ReactiveDeviceFilter;
import com.interpss.optadj.bus_q.filter.VoltageControlFilterConfig;
import com.interpss.optadj.bus_q.optimizer.SensitivityOptimizerAdapter;
import com.interpss.optadj.bus_q.result.OptimizationResult;
import com.interpss.optadj.bus_q.result.SensitivityResult;

public class IEEE39_OptBusQ_Sample {

	private static final String CONFIG_PATH =
			"ipss.plugin.core/src/sample/java/org/interpss/optadj/ieee39/bus_q/ieee39_optadj_busq_config.txt";
	private static final String DEVICE_SCRIPT_PATH =
			"ipss.plugin.core/src/sample/java/org/interpss/optadj/ieee39/bus_q/ieee39_optadj_busq_device.gvy";

	public static void main(String args[]) throws Exception {
		IEEE39_Sample_Data.BusQSampleConfig config = IEEE39_Sample_Data.loadConfig(Path.of(CONFIG_PATH));
		double V_LO = config.vLo();
		double V_HI = config.vHi();
		double MONITOR_Q_SCALE = config.monitorQScale();
		List<String> MONITOR_BUS_IDS = config.monitorBusIds();

		System.out.printf("V_LO=%.3f  V_HI=%.3f  MONITOR_Q_SCALE=%.2f  monitorBuses=%s%n",
				V_LO, V_HI, MONITOR_Q_SCALE, MONITOR_BUS_IDS);

		// Load network
		AclfNetwork net = IEEE39_Sample_Data.createBusQTestCaseNetwork();
		IEEE39_Sample_Data.scaleMonitoredReactiveLoad(net, MONITOR_BUS_IDS, MONITOR_Q_SCALE);

		LoadflowAlgorithm lfAlgo = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net);
		if (!lfAlgo.loadflow()) {
			System.out.println("Base load flow did not converge");
			return;
		}

		System.out.println("---- Pre-opt monitored voltages ----");
		printMonitoredVoltages(net,	V_LO, V_HI, MONITOR_BUS_IDS);	
		
		String deviceScript = FileUtil.readFileAsString(DEVICE_SCRIPT_PATH);
		new AclfNetGvyScriptProcessor(net).evaluate(deviceScript);

		VoltageControlFilterConfig vCtrlConfig = VoltageControlFilterConfig.builder()
				.voltageLimits(V_LO, V_HI)
				.minAdmittance(0.01)
				.includeActiveDevices(true)
				.build();

		List<ReactiveDevice> devices = new ArrayList<>(
				new ReactiveDeviceFilter().filterReactiveDevices(net, vCtrlConfig));
		// the SVCs are detected by the filter, therefore we don't need to add them manually
		// like in IEEE39_ReactiveOpt_Sample.java
		System.out.println("Reactive devices (Pre-opt): \n" + devices.stream().map(ReactiveDevice::toString).collect(Collectors.joining("\n")));
		System.out.printf("Controllable reactive devices: %d%n", devices.size());

		List<AclfBus> reactiveBuses = new ReactiveDeviceFilter().getReactiveBuses(devices);
		List<AclfBus> monitoredBuses = resolveBuses(net, MONITOR_BUS_IDS);

		VoltageSensitivityService service = new VoltageSensitivityService(net);
		SensitivityResult sen = service.calculateSensitivity(reactiveBuses, monitoredBuses, devices);
		if (sen.isEmpty()) {
			System.out.println("Sensitivity result is empty, skip optimization");
			return;
		}

		OptimizationResult result = SensitivityOptimizerAdapter.optimizeBand(sen, V_LO, V_HI);
		System.out.printf("Band satisfied (sens estimate): %s, totalNodeQ=%.4f pu%n",
				result.isSatisfied(), result.getTotalNodeQ());

		System.out.println("Reactive devices (Post-opt): \n" + devices.stream().map(ReactiveDevice::toString).collect(Collectors.joining("\n")));

		lfAlgo = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net);
		if (!lfAlgo.loadflow()) {
			System.out.println("Post-opt load flow did not converge");
			return;
		}

		System.out.println("---- Post-opt monitored voltages ----");
		printMonitoredVoltages(net,	V_LO, V_HI, MONITOR_BUS_IDS);

	}

	private static List<AclfBus> resolveBuses(AclfNetwork net, List<String> busIds) {
		List<AclfBus> buses = new ArrayList<>();
		for (String id : busIds) {
			AclfBus bus = net.getBus(id);
			if (bus == null) {
				throw new IllegalStateException("Bus not found: " + id);
			}
			buses.add(bus);
		}
		return buses;
	}

	private static void printMonitoredVoltages(AclfNetwork net, double V_LO, double V_HI, List<String> MONITOR_BUS_IDS) {
		for (String id : MONITOR_BUS_IDS) {
			AclfBus bus = net.getBus(id);
			if (bus == null) {
				System.out.printf("%-8s  missing%n", id);
				continue;
			}
			double v = bus.getVoltageMag();
			double tolerance = 1e-3;
			String flag = (v < V_LO - tolerance || v > V_HI + tolerance) ? "OUT" : "in ";
			System.out.printf("%-8s  V=%.5f  [%s]  band=[%.2f, %.2f]%n", id, v, flag, V_LO, V_HI);
		}
	}
}
