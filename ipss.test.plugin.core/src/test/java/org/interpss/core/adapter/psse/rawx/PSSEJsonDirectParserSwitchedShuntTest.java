package org.interpss.core.adapter.psse.rawx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.psse.PSSEJsonDirectParser;
import org.interpss.fadapter.psse.PSSEDirectParser;
import org.interpss.fadapter.psse.export.PSSEJsonExporter;
import org.interpss.fadapter.psse.export.PSSERawExporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.aclf.adj.SwitchedShunt;

public class PSSEJsonDirectParserSwitchedShuntTest extends CorePluginTestSetup {

	@TempDir
	Path tempDir;

	@Test
	public void inactiveSwitchedShuntKeepsSavedBinitWithoutApplyingIt() throws Exception {
		Path rawx = tempDir.resolve("inactive-swshunt.rawx");
		Files.writeString(rawx, """
				{
				  "network": {
				    "caseid": {
				      "fields": ["ic", "sbase", "rev"],
				      "data": [[0, 100.0, 35]]
				    },
				    "bus": {
				      "fields": ["ibus", "name", "baskv", "ide", "area", "zone", "owner", "vm", "va"],
				      "data": [[1, "BUS-1", 230.0, 1, 1, 1, 1, 1.0, 0.0]]
				    },
				    "swshunt": {
				      "fields": ["ibus", "shntid", "modsw", "adjm", "stat", "vswhi", "vswlo", "swreg", "nreg", "rmpct", "rmidnt", "binit", "s1", "n1", "b1"],
				      "data": [[1, "1", 1, 0, 0, 1.05, 0.95, 0, 0, 50.0, "", 25.0, 1, 1, 25.0]]
				    }
				  }
				}
				""");

		AclfNetwork net = new PSSEJsonDirectParser().parse(rawx.toString());
		AclfBus bus = net.getBus("Bus1");
		assertNotNull(bus);
		assertTrue(bus.isSwitchedShunt());

		SwitchedShunt shunt = bus.getFirstSwitchedShunt(false);
		assertNotNull(shunt);
		assertFalse(shunt.isActive());
		assertEquals(0.25, shunt.getBInit(), 1.0E-10);
		assertEquals(0.0, shunt.getBActual(), 1.0E-10);
		assertEquals(50.0, shunt.getRemoteControlPercentage(), 1.0E-10);
	}
    @ParameterizedTest
    @CsvSource({"34,false", "35,false", "36,false", "34,true", "35,true", "36,true"})
    void supervisoryGroupSurvivesBothExportFormats(int version, boolean solved) throws Exception {
        Path source = tempDir.resolve("supervisory.rawx");
        Files.writeString(source, """
                {"network": {
                  "caseid": {"fields":["ic","sbase","rev"],"data":[[0,100.0,35]]},
                  "bus": {"fields":["ibus","name","baskv","ide","area","zone","owner","vm","va"],
                          "data":[[1,"BUS-1",230.0,1,1,1,1,1.0,0.0]]},
                  "swshunt": {"fields":["ibus","shntid","modsw","adjm","stat","vswhi","vswlo","swreg","nreg","rmpct","rmidnt","binit","s1","n1","b1"],
                              "data":[[1,"1",6,0,1,0.8,0.2,0,0,100.0,"CTRL_A",25.0,1,1,25.0]]}
                }}
                """);
        AclfNetwork network = new PSSEJsonDirectParser().parse(source.toString());
        assertSupervisoryShunt(network);
        Path rawx = tempDir.resolve("supervisory-export.rawx");
        new PSSEJsonExporter(network, solved).export(rawx);
        assertSupervisoryShunt(new PSSEJsonDirectParser().parse(rawx.toString()));
        Path raw = tempDir.resolve("supervisory-export.raw");
        new PSSERawExporter(network, version, solved).export(raw);
        assertSupervisoryShunt(new PSSEDirectParser(version).parse(raw.toString()));
    }

    private static void assertSupervisoryShunt(AclfNetwork network) {
        SwitchedShunt shunt = network.getBus("Bus1").getFirstSwitchedShunt(false);
        assertNotNull(shunt);
        assertTrue(shunt.isActive());
        assertEquals("CTRL_A", shunt.getRemoteControlGroupId());
        assertEquals(0.25, shunt.getBInit(), 1e-10);
        assertEquals(0.8, shunt.getDesiredControlRange().getMax(), 1e-10);
        assertEquals(0.2, shunt.getDesiredControlRange().getMin(), 1e-10);
    }

}
