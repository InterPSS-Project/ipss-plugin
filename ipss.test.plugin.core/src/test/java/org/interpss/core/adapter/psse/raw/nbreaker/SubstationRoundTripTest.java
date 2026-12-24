package org.interpss.core.adapter.psse.raw.nbreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.psse.PSSEDirectParser;
import org.interpss.fadapter.psse.PSSEJsonDirectParser;
import org.interpss.fadapter.psse.export.PSSEJsonExporter;
import org.interpss.fadapter.psse.export.PSSERawExporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.Gson;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.state.net.SubstationState;

class SubstationRoundTripTest extends CorePluginTestSetup {
	@TempDir Path directory;

	private static AclfNetwork sample() throws Exception {
		// Add an induction machine and a second switched shunt at the same bus.
		String raw = Files.readString(Path.of("testData/psse/nbreaker/twoSubstations_rev35.raw"))
				.replaceFirst("0 / END OF SWITCHED SHUNT DATA", "3,'2',0,0,1,1,1,3,0,100,'',0,1,1,4\n$0")
				.replaceFirst("0 / END OF INDUCTION MACHINE DATA", "3,'1',1,1,2,1,1,1,'',1,1,1,0,1,1\n$0")
				.replaceFirst("0 / END OF SUBSTATION TERMINAL DATA\\R0 / END OF SUBSTATION DATA",
						"3,13,'S','2'\n3,13,'I','1'\n$0");
		var net = new PSSEDirectParser(35).parseFromReader(new BufferedReader(new StringReader(raw)));
		assertEquals(2, net.getSubstationMap().size());
		assertEquals(12, net.getSubstation("2").getNbEquipConnectList().size());
		assertTrue(net.getSubstation("2").getNbEquipConnectList().stream().allMatch(c -> c.getEquip() != null));
		var station = net.getSubstation("1");
		station.setLatitude(31.905);
		station.setLongitude(-102.25);
		station.setGroundingResistance(0.17);
		var node = station.getNbNodeList().get(0);
		node.setStatus(false);
		node.setVoltageMag(1.023);
		node.setVoltageAng(-3.25);
		var sw = station.getNbSwitchList().get(0);
		sw.setName("Main, breaker");
		sw.setCurrentStatus(0);
		sw.setNormalStatus(1);
		sw.setNameRating("Summer");
		return net;
	}

	@ParameterizedTest
	@ValueSource(ints = {34, 35, 36})
	void rawPreservesNestedBlocks(int version) throws Exception {
		var net = sample();
		Path file = directory.resolve("stations.raw");
		new PSSERawExporter(net, version).export(file);
		assertStations(net, new PSSEDirectParser(version).parse(file.toString()));
	}

	@Test void rawxPreservesFlatTables() throws Exception {
		var net = sample();
		Path file = directory.resolve("stations.rawx");
		new PSSEJsonExporter(net).export(file);
		assertStations(net, new PSSEJsonDirectParser().parse(file.toString()));
	}

	private static void assertStations(AclfNetwork original, AclfNetwork copy) {
		assertEquals(original.getFrequency(), copy.getFrequency());
		assertTrue(copy.isNodeBreakerModel());
		assertEquals(original.getSubstationMap().keySet(), copy.getSubstationMap().keySet());
		assertEquals(1L, copy.getBus("Bus3").getContributeLoadList().stream()
				.filter(load -> "IM-1".equals(load.getId())).count());
		Gson gson = new Gson();
		original.getSubstationMap().forEach((id, station) -> {
			var restored = copy.getSubstation(id);
			assertEquals(gson.toJsonTree(new SubstationState(station)),
					gson.toJsonTree(new SubstationState(restored)), id);
			for (var bus : station.getBusList()) {
				assertEquals(id, copy.getBus(bus.getId()).getSubstation().getId());
			}
		});
	}
}
