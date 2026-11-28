package org.interpss.threePhase.dataParser.opendss;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.commons.math3.complex.Complex;
import org.interpss.numeric.datatype.Complex3x1;
import org.interpss.numeric.datatype.Unit.UnitType;
import com.interpss.dstab.threephase.DStab3PBus;
import com.interpss.dstab.threephase.DStab3PGen;
import org.interpss.threePhase.dataParser.opendss.timeseries.OpenDSSGeneratorModel;
import org.interpss.threePhase.dataParser.opendss.timeseries.OpenDSSProfileBinding;
import org.interpss.threePhase.dataParser.opendss.timeseries.OpenDSSProfileType;
import com.interpss.core.threephase.qsts.InverterCapabilityData;
import com.interpss.core.threephase.qsts.QstsControlCurve;
import com.interpss.core.threephase.qsts.QstsDeviceStatus;
import org.interpss.threePhase.util.ThreePhaseObjectFactory;

import com.interpss.core.aclf.AclfGenCode;
import com.interpss.core.acsc.PhaseCode;
import com.interpss.core.threephase.AclfGen3Phase;
import com.interpss.core.threephase.Static3PBus;
import com.interpss.core.threephase.Static3PGen;
import com.interpss.dstab.GeneratorType;

public class OpenDSSPVSystemParser {
	private final OpenDSSDataParser dataParser;

	public OpenDSSPVSystemParser(OpenDSSDataParser dataParser) {
		this.dataParser = dataParser;
	}

	public boolean parsePVSystemData(String pvSystemStr, String sourceFile, int sourceLine) {
		String[] tokens = splitDssTokens(pvSystemStr.toLowerCase(Locale.ROOT).trim().replaceAll("\\s*=\\s*", "="));
		Map<String, String> properties = propertyMap(tokens);
		String id = deviceId(tokens, "pvsystem");
		if(id == null || id.isEmpty()) {
			return true;
		}
		String busIdPhases = firstPresent(properties, "bus1", "bus");
		if(busIdPhases == null || busIdPhases.isEmpty()) {
			return true;
		}
		int phases = parseInt(properties.get("phases"), 3);
		String busId = dataParser.getBusIdPrefix() + baseBusId(busIdPhases);
		double nominalKV = parseDouble(properties.get("kv"), 0.0);
		String connection = stripDssValue(firstPresent(properties, "conn", "connection"));
		double kva = parseDouble(properties.get("kva"), 0.0);
		double pmpp = parseDouble(properties.get("pmpp"), 0.0);
		double irradiance = parseDouble(firstPresent(properties, "irradiance", "irrad"), 1.0);
		double powerFactor = parseDouble(properties.get("pf"), 0.0);
		double pctPmpp = parseDouble(properties.get("%pmpp"), parseDouble(properties.get("pctpmpp"), 100.0));
		double temperature = parseDouble(properties.get("temperature"), 25.0);
		double pctCutIn = parseDouble(properties.get("%cutin"), parseDouble(properties.get("pctcutin"), 0.0));
		double pctCutOut = parseDouble(properties.get("%cutout"), parseDouble(properties.get("pctcutout"), 0.0));
		double kvarMax = parseDouble(properties.get("kvarmax"), Double.NaN);
		double kvarMaxAbs = parseDouble(properties.get("kvarmaxabs"), Double.NaN);
		String efficiencyCurve = stripDssValue(firstPresent(properties, "effcurve", "efficiencycurve"));
		String pvsTCurve = stripDssValue(properties.get("p-tcurve"));
		if(pvsTCurve.isEmpty()) {
			pvsTCurve = stripDssValue(properties.get("ptcurve"));
		}
		String pctPmppCurve = stripDssValue(firstPresent(properties, "%pmppcurve", "pctpmppcurve"));
		String kvarLimitCurve = stripDssValue(firstPresent(properties, "kvarlimitcurve", "kvarmaxcurve"));
		String daily = stripDssValue(properties.get("daily"));
		String yearly = stripDssValue(properties.get("yearly"));
		String duty = stripDssValue(properties.get("duty"));
		String tdaily = stripDssValue(firstPresent(properties, "tdaily", "temperaturedaily"));
		String status = stripDssValue(properties.get("status"));
		double availableActivePowerKw = availableActivePowerKw(pmpp, irradiance, pctPmpp, temperature,
				kva, efficiencyCurve, pvsTCurve);
		double kw = parseDouble(properties.get("kw"), availableActivePowerKw > 0.0 ? availableActivePowerKw : kva);
		double kvar = parseKvar(properties, kw, kva);

		AclfGen3Phase generator;
		Complex genPu = new Complex(kw / dataParser.getNetworkBaseKva(),
				kvar / dataParser.getNetworkBaseKva());
		if(dataParser.isStaticNetworkMode()) {
			Static3PBus bus = dataParser.getOrCreateStaticBus(busId);
			Static3PGen staticGenerator = ThreePhaseObjectFactory.createStatic3PGenerator(id);
			staticGenerator.setMvaBase(dataParser.getNetworkBaseMva());
			staticGenerator.setGen(genPu);
			staticGenerator.setPower3Phase(generatorPhasePower(genPu, phases, phaseCode(busIdPhases)), UnitType.PU);
			bus.getContributeGenList().add(staticGenerator);
			if(bus.getGenCode() == AclfGenCode.NON_GEN) {
				bus.setGenCode(AclfGenCode.GEN_PQ);
			}
			generator = staticGenerator;
		}
		else {
			DStab3PBus bus = dataParser.getDistNetwork().getBus(busId);
			if(bus == null) {
				bus = ThreePhaseObjectFactory.create3PDStabBus(busId, dataParser.getDistNetwork());
			}
			DStab3PGen dstabGenerator = ThreePhaseObjectFactory.create3PGenerator(id);
			dstabGenerator.setGenType(GeneratorType.INVERTER_BASED);
			dstabGenerator.setMvaBase(dataParser.getNetworkBaseMva());
			dstabGenerator.setGen(genPu);
			dstabGenerator.setPower3Phase(generatorPhasePower(genPu, phases, phaseCode(busIdPhases)), UnitType.PU);
			bus.getContributeGenList().add(dstabGenerator);
			if(bus.getGenCode() == AclfGenCode.NON_GEN) {
				bus.setGenCode(AclfGenCode.GEN_PQ);
			}
			generator = dstabGenerator;
		}

		dataParser.getTimeSeriesData().getGeneratorStateStore().register(generator);
		dataParser.getTimeSeriesData().getInverterAdapterStore().register(generator)
				.setCapabilityData(inverterCapabilityData(kva, availableActivePowerKw, pctCutIn, pctCutOut,
						kvarMax, kvarMaxAbs));
		OpenDSSProfileBinding binding = dataParser.getTimeSeriesData().getOrCreateGeneratorBinding(id);
		binding.setShapeId(OpenDSSProfileType.DAILY, daily);
		binding.setShapeId(OpenDSSProfileType.YEARLY, yearly);
		binding.setShapeId(OpenDSSProfileType.DUTY, duty);
		binding.setStatus(parseStatus(status));
		dataParser.getTimeSeriesData().addGeneratorModel(new OpenDSSGeneratorModel(id, "pvsystem", busId, phases,
				kw, kvar, kva, nominalKV, connection, powerFactor, pmpp, irradiance, pctPmpp, temperature,
				pctCutIn, pctCutOut, efficiencyCurve, pvsTCurve, pctPmppCurve, kvarLimitCurve, "",
				0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
				daily, yearly, duty, tdaily, sourceFile, sourceLine));
		return true;
	}

	private InverterCapabilityData inverterCapabilityData(double kva, double availableActivePowerKw,
			double pctCutIn, double pctCutOut, double kvarMax, double kvarMaxAbs) {
		double maxQ = kvarMax;
		double minQ = Double.isFinite(kvarMaxAbs) ? -kvarMaxAbs : Double.NaN;
		double qLimit = Double.NaN;
		if(kva > 0.0 && Double.isFinite(availableActivePowerKw)) {
			qLimit = Math.sqrt(Math.max(0.0, kva * kva - availableActivePowerKw * availableActivePowerKw));
		}
		if(!Double.isFinite(maxQ)) {
			maxQ = qLimit;
		}
		if(!Double.isFinite(minQ)) {
			minQ = Double.isFinite(qLimit) ? -qLimit : Double.NaN;
		}
		return new InverterCapabilityData(kva, availableActivePowerKw,
				minQ, maxQ, kva * pctCutIn / 100.0, kva * pctCutOut / 100.0, true);
	}

	private double availableActivePowerKw(double pmpp, double irradiance, double pctPmpp,
			double temperature, double kva, String efficiencyCurve, String pvsTCurve) {
		if(pmpp <= 0.0) {
			return Double.NaN;
		}
		double panelPowerKw = pmpp * irradiance * pctPmpp / 100.0
				* curveValue(pvsTCurve, temperature, 1.0);
		double puPower = kva > 0.0 ? panelPowerKw / kva : panelPowerKw / pmpp;
		return panelPowerKw * curveValue(efficiencyCurve, puPower, 1.0);
	}

	private double curveValue(String curveId, double x, double defaultValue) {
		if(curveId == null || curveId.trim().isEmpty()) {
			return defaultValue;
		}
		QstsControlCurve curve = dataParser.getTimeSeriesData().getControlCurve(curveId);
		return curve == null ? defaultValue : curve.evaluate(x);
	}

	private static double parseKvar(Map<String, String> properties, double kw, double kva) {
		if(properties.containsKey("kvar")) {
			return parseDouble(properties.get("kvar"), 0.0);
		}
		double pf = parseDouble(properties.get("pf"), 0.0);
		if(pf != 0.0) {
			double q = kw * Math.tan(Math.acos(Math.min(1.0, Math.abs(pf))));
			return pf < 0.0 ? -q : q;
		}
		if(kva > 0.0 && kva >= Math.abs(kw)) {
			return Math.sqrt(Math.max(0.0, kva * kva - kw * kw));
		}
		return 0.0;
	}

	private static QstsDeviceStatus parseStatus(String status) {
		if(status == null || status.trim().isEmpty()) {
			return QstsDeviceStatus.DEFAULT;
		}
		String normalized = stripDssValue(status).toLowerCase(Locale.ROOT);
		if(normalized.equals("fixed")) {
			return QstsDeviceStatus.FIXED;
		}
		if(normalized.equals("variable")) {
			return QstsDeviceStatus.VARIABLE;
		}
		if(normalized.equals("exempt")) {
			return QstsDeviceStatus.EXEMPT;
		}
		return QstsDeviceStatus.DEFAULT;
	}

	private static String deviceId(String[] tokens, String deviceClass) {
		String prefix = deviceClass + ".";
		for(String token : tokens) {
			if(token.startsWith(prefix)) {
				return stripDssValue(token.substring(prefix.length()));
			}
		}
		return null;
	}

	private static String baseBusId(String busIdPhases) {
		String value = stripDssValue(busIdPhases);
		int dot = value.indexOf('.');
		return dot >= 0 ? value.substring(0, dot) : value;
	}

	private static PhaseCode phaseCode(String busIdPhases) {
		String value = stripDssValue(busIdPhases);
		String[] parts = value.split("\\.");
		if(parts.length < 2) {
			return PhaseCode.ABC;
		}
		if("2".equals(parts[1])) {
			return PhaseCode.B;
		}
		if("3".equals(parts[1])) {
			return PhaseCode.C;
		}
		return PhaseCode.A;
	}

	private static Complex3x1 generatorPhasePower(Complex genPu, int phases, PhaseCode phaseCode) {
		if(phases == 1) {
			if(phaseCode == PhaseCode.B) {
				return new Complex3x1(Complex.ZERO, genPu, Complex.ZERO);
			}
			if(phaseCode == PhaseCode.C) {
				return new Complex3x1(Complex.ZERO, Complex.ZERO, genPu);
			}
			return new Complex3x1(genPu, Complex.ZERO, Complex.ZERO);
		}
		Complex phasePower = genPu.divide(3.0);
		return new Complex3x1(phasePower, phasePower, phasePower);
	}

	private static String firstPresent(Map<String, String> properties, String first, String second) {
		String value = properties.get(first);
		return value == null || value.isEmpty() ? properties.get(second) : value;
	}

	private static Map<String, String> propertyMap(String[] tokens) {
		Map<String, String> properties = new LinkedHashMap<>();
		for(String token : tokens) {
			int eq = token.indexOf('=');
			if(eq > 0) {
				properties.put(token.substring(0, eq).trim().toLowerCase(Locale.ROOT),
						stripDssValue(token.substring(eq + 1)));
			}
		}
		return properties;
	}

	private static int parseInt(String value, int defaultValue) {
		if(value == null || value.trim().isEmpty()) {
			return defaultValue;
		}
		return Integer.valueOf(stripDssValue(value));
	}

	private static double parseDouble(String value, double defaultValue) {
		if(value == null || value.trim().isEmpty()) {
			return defaultValue;
		}
		return Double.valueOf(stripDssValue(value));
	}

	private static String stripDssValue(String value) {
		String normalized = value == null ? "" : value.trim();
		while(normalized.endsWith(",")) {
			normalized = normalized.substring(0, normalized.length() - 1).trim();
		}
		if((normalized.startsWith("\"") && normalized.endsWith("\""))
				|| (normalized.startsWith("'") && normalized.endsWith("'"))) {
			normalized = normalized.substring(1, normalized.length() - 1);
		}
		return normalized;
	}

	private static String[] splitDssTokens(String text) {
		List<String> tokens = new ArrayList<>();
		StringBuilder token = new StringBuilder();
		int bracketDepth = 0;
		for(int i = 0; i < text.length(); i++) {
			char ch = text.charAt(i);
			if(ch == '(' || ch == '[') {
				bracketDepth++;
			}
			else if(ch == ')' || ch == ']') {
				bracketDepth = Math.max(0, bracketDepth - 1);
			}
			if(Character.isWhitespace(ch) && bracketDepth == 0) {
				if(token.length() > 0) {
					tokens.add(token.toString());
					token.setLength(0);
				}
			}
			else {
				token.append(ch);
			}
		}
		if(token.length() > 0) {
			tokens.add(token.toString());
		}
		return tokens.toArray(new String[0]);
	}
}
