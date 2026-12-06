package org.interpss.threePhase.dataParser.opendss;

import com.interpss.core.threephase.line.OverheadLineConstants;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.interpss.core.threephase.line.LineConfiguration;

public class OpenDSSLineGeometryParser {
	private static final Logger logger = LoggerFactory.getLogger(OpenDSSLineGeometryParser.class);


	private final OpenDSSDataParser dataParser;

	public OpenDSSLineGeometryParser(OpenDSSDataParser parser) {
		this.dataParser = parser;
	}

	public boolean parseLineGeometryBlock(List<String> geometryLines) {
		try {
			String id = "";
			int nconds = 0;
			int nphases = 0;
			boolean reduce = false;
			ConductorPosition[] positions = new ConductorPosition[0];

			for (String rawLine : geometryLines) {
				String str = stripInlineComment(rawLine).trim();
				if (str.equals("")) {
					continue;
				}
				if (str.startsWith("~")) {
					str = str.substring(1).trim();
				}
				String lowerStr = str.toLowerCase();
				String[] tokens = str.split("\\s+");

				if (lowerStr.startsWith("new")) {
					for (String token : tokens) {
						String lowerToken = token.toLowerCase();
						if (lowerToken.contains("linegeometry.")) {
							id = token.substring(token.indexOf(".") + 1).toLowerCase();
						}
						else if (lowerToken.startsWith("nconds=")) {
							nconds = Integer.valueOf(token.substring(token.indexOf("=") + 1));
						}
						else if (lowerToken.startsWith("nphases=")) {
							nphases = Integer.valueOf(token.substring(token.indexOf("=") + 1));
						}
						else if (lowerToken.startsWith("reduce=")) {
							reduce = isYes(token.substring(token.indexOf("=") + 1));
						}
					}
					positions = new ConductorPosition[nconds];
				}
				else {
					int cond = getIntValue(tokens, "cond=", -1);
					if (cond > 0) {
						String wireId = getStringValue(tokens, "wire=", "").toLowerCase();
						String units = getStringValue(tokens, "units=", "ft");
						double xFeet = getDoubleValue(tokens, "x=", 0.0) * OpenDSSUnitConverter.lengthFactor(units, "ft");
						double hFeet = getDoubleValue(tokens, "h=", 0.0) * OpenDSSUnitConverter.lengthFactor(units, "ft");
						positions[cond - 1] = new ConductorPosition(wireId, xFeet, hFeet);
					}
					if (lowerStr.contains("reduce=")) {
						reduce = isYes(getStringValue(tokens, "reduce=", "no"));
					}
				}
			}

			if (id.equals("") || nconds <= 0 || nphases <= 0) {
				throw new Error("LineGeometry header is incomplete: " + geometryLines);
			}

            // Radius evaluation stops at the first missing radius in the legacy capacitance path.
            boolean normalizeRadius = true;
            OverheadLineConstants.Conductor[] conductors = new OverheadLineConstants.Conductor[nconds];
            for (int i = 0; i < nconds; i++) {
                OpenDSSWireData wire = dataParser.getWireDataTable().get(positions[i].wireId);
                if (wire == null) throw new Error("WireData definition not found: " + positions[i].wireId);
                normalizeRadius &= wire.hasRadius();
                conductors[i] = new OverheadLineConstants.Conductor(positions[i].xFeet, positions[i].hFeet,
                        wire.getRacOhmPerMile(), wire.getRdcOhmPerMile(), wire.getGmrFeet(),
                        normalizeRadius ? wire.getRadiusFeet() : 0.0);
            }
            OverheadLineConstants.Result constants = OverheadLineConstants.calculate(conductors,
                    nphases, reduce, dataParser.isGeometryUseSpecifiedAcResistance());

			LineConfiguration config = new LineConfiguration();
			config.setId(id);
			config.setNphases(nphases);
			config.setLengthUnit("mi");
			config.setZ3x3Matrix(constants.impedanceOhmPerMile());
			config.setShuntY3x3Matrix(constants.capacitanceNfPerMile());
			dataParser.getLineConfigTable().put(id, config);
			return true;
		} catch (Exception e) {
			logger.error(e.toString());
			e.printStackTrace();
			return false;
		}
	}

	private static String stripInlineComment(String value) {
		int commentIdx = value.indexOf("!");
		return commentIdx > 0 ? value.substring(0, commentIdx) : value;
	}

	private static boolean isYes(String value) {
		String lowerValue = value.toLowerCase();
		return lowerValue.equals("yes") || lowerValue.equals("y") || lowerValue.equals("true");
	}

	private static int getIntValue(String[] tokens, String key, int defaultValue) {
		String value = getTokenValue(tokens, key);
		return value == null ? defaultValue : Integer.valueOf(value);
	}

	private static double getDoubleValue(String[] tokens, String key, double defaultValue) {
		String value = getTokenValue(tokens, key);
		return value == null ? defaultValue : Double.valueOf(value);
	}

	private static String getStringValue(String[] tokens, String key, String defaultValue) {
		String value = getTokenValue(tokens, key);
		return value == null ? defaultValue : value;
	}

	private static String getTokenValue(String[] tokens, String key) {
		String normalizedKey = key.toLowerCase().replace("=", "");
		for (int i = 0; i < tokens.length; i++) {
			String token = tokens[i].trim();
			String lowerToken = token.toLowerCase();
			if (lowerToken.startsWith(normalizedKey + "=")) {
				return token.substring(token.indexOf("=") + 1);
			}
			if (lowerToken.equals(normalizedKey) && i + 1 < tokens.length) {
				String next = tokens[i + 1].trim();
				if (next.startsWith("=")) {
					return next.substring(1);
				}
			}
			if (lowerToken.equals(normalizedKey) && i + 2 < tokens.length && tokens[i + 1].trim().equals("=")) {
				return tokens[i + 2].trim();
			}
		}
		return null;
	}

	private static final class ConductorPosition {
		private final String wireId;
		private final double xFeet;
		private final double hFeet;

		private ConductorPosition(String wireId, double xFeet, double hFeet) {
			this.wireId = wireId;
			this.xFeet = xFeet;
			this.hFeet = hFeet;
		}
	}
}
