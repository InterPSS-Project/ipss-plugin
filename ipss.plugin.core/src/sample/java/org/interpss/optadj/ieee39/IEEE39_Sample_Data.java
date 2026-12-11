package org.interpss.optadj.ieee39;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.math3.complex.Complex;
import org.interpss.CorePluginFactory;
import org.interpss.fadapter.IpssFileAdapter.FileFormat;
import org.interpss.numeric.datatype.LimitType;

import com.interpss.common.exp.InterpssException;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfLoad;
import com.interpss.core.aclf.AclfNetwork;

public class IEEE39_Sample_Data {
	public static final String IEEE39_IEEE_PATH = "ipss.plugin.core/testData/ieee/ieee39.ieee";
	public static final String BUS_Q_CONFIG_PATH =
			"ipss.plugin.core/src/sample/java/org/interpss/optadj/ieee39/bus_q/ieee39_optadj_busq_config.txt";
	public static final String BUS_Q_DEVICE_SCRIPT_PATH =
			"ipss.plugin.core/src/sample/java/org/interpss/optadj/ieee39/bus_q/ieee39_optadj_busq_device.gvy";

	/**
	 * Resolve a path written relative to the plugin repo root, whether the process cwd is
	 * the repo root or a module directory such as {@code ipss.test.plugin.core}.
	 */
	public static Path resolveRepoPath(String repoRelativePath) {
		Path direct = Path.of(repoRelativePath);
		if (Files.exists(direct)) {
			return direct;
		}
		Path fromParent = Path.of("..").resolve(repoRelativePath).normalize();
		if (Files.exists(fromParent)) {
			return fromParent;
		}
		throw new IllegalStateException("Path not found from cwd or parent: " + repoRelativePath);
	}

	public static AclfNetwork createTestCaseNetwork() throws InterpssException {
		// Load network
		AclfNetwork net = CorePluginFactory.getFileAdapter(FileFormat.IEEECDF)
				.load(resolveRepoPath(IEEE39_IEEE_PATH).toString())
				.getAclfNet();

		return net;
	}

	public static AclfNetwork createBusQTestCaseNetwork() throws InterpssException {
		// Load network
		AclfNetwork net = createTestCaseNetwork();

		return net;
	}

	public static AclfNetwork createBusPTestCaseNetwork() throws InterpssException {
		// Load network
		AclfNetwork net = createTestCaseNetwork();

	    // Clear zero-generation contributions
	    net.getBusList().forEach(bus -> {
	        if (bus.getGenP() == 0)
	            bus.getContributeGenList().clear();
	    });
		
	    net.createAclfGenUIDLookupTable(true).values()
			.forEach(gen -> {
				if (gen.getName().equals("Bus39-G1")) {
					gen.setPGenLimit(new LimitType(10, 0));
				}
				else if (gen.getName().equals("Bus38-G1")) {
					gen.setPGenLimit(new LimitType(8.3, 0));
				}
				else
					gen.setPGenLimit(new LimitType(7, 0));
			});

		// set the branch rating.
		net.getBranchList().stream() 
			.forEach(branch -> {
				AclfBranch aclfBranch = (AclfBranch) branch;
				//aclfBranch.setName(aclfBranch.getId());
				// Mva1 is used for basecase loading limit
				aclfBranch.setRatingMva1(600.0);
			});

		return net;
	}

	public static BusQSampleConfig loadConfig(Path path) throws Exception {
		double vLo = Double.NaN;
		double vHi = Double.NaN;
		double monitorQScale = Double.NaN;
		List<String> monitorBusIds = null;

		for (String raw : Files.readAllLines(path, StandardCharsets.UTF_8)) {
			String line = raw.trim();
			if (line.isEmpty() || line.startsWith("#")) {
				continue;
			}
			int sep = line.indexOf(':');
			if (sep < 0) {
				throw new IllegalArgumentException("Invalid config line (missing ':'): " + line);
			}
			String key = line.substring(0, sep).trim();
			String value = line.substring(sep + 1).trim();
			switch (key) {
				case "V_LO" -> vLo = Double.parseDouble(value);
				case "V_HI" -> vHi = Double.parseDouble(value);
				case "MONITOR_Q_SCALE" -> monitorQScale = Double.parseDouble(value);
				case "MONITOR_BUS_IDS" -> monitorBusIds = parseQuotedCsv(value);
				default -> throw new IllegalArgumentException("Unknown config key: " + key);
			}
		}

		if (Double.isNaN(vLo) || Double.isNaN(vHi) || Double.isNaN(monitorQScale)
				|| monitorBusIds == null || monitorBusIds.isEmpty()) {
			throw new IllegalStateException(
					"Config incomplete: require V_LO, V_HI, MONITOR_Q_SCALE, and non-empty MONITOR_BUS_IDS in "
							+ path);
		}
		return new BusQSampleConfig(vLo, vHi, monitorQScale, monitorBusIds);
	}

	private static List<String> parseQuotedCsv(String value) {
		List<String> ids = new ArrayList<>();
		for (String token : value.split(",")) {
			String id = token.trim();
			if (id.startsWith("\"") && id.endsWith("\"") && id.length() >= 2) {
				id = id.substring(1, id.length() - 1);
			}
			if (!id.isEmpty()) {
				ids.add(id);
			}
		}
		return ids;
	}

	/**
	 * Raise reactive demand on monitored buses by {@code scale} (e.g. 1.40 = +40%).
	 * Scales contribute-load Q (CP/CI/CZ) and refreshes bus {@code loadQ}.
	 */
	public static void scaleMonitoredReactiveLoad(AclfNetwork net, List<String> monitorBusIds, double scale) {
		for (String id : monitorBusIds) {
			AclfBus bus = net.getBus(id);
			if (bus == null) {
				throw new IllegalStateException("Bus not found: " + id);
			}
			if (!bus.getContributeLoadList().isEmpty()) {
				for (AclfLoad load : bus.getContributeLoadList()) {
					scaleLoadQ(load, scale);
				}
				bus.initContributeLoad(false);
			} else {
				bus.setLoadQ(bus.getLoadQ() * scale);
			}
			System.out.printf("Scaled %s LoadQ -> %.4f pu%n", id, bus.getLoadQ());
		}
	}

	private static void scaleLoadQ(AclfLoad load, double scale) {
		load.setLoadCP(scaleImag(load.getLoadCP(), scale));
		load.setLoadCI(scaleImag(load.getLoadCI(), scale));
		load.setLoadCZ(scaleImag(load.getLoadCZ(), scale));
	}

	private static Complex scaleImag(Complex pq, double scale) {
		if (pq == null) {
			return null;
		}
		return new Complex(pq.getReal(), pq.getImaginary() * scale);
	}

	public static record BusQSampleConfig(double vLo, double vHi, double monitorQScale,
			List<String> monitorBusIds) {
	}
}
