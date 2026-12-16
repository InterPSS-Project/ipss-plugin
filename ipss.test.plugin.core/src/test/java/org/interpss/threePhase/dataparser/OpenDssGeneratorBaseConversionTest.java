package org.interpss.threePhase.dataparser;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.interpss.threePhase.dataParser.opendss.OpenDSSDataParser;
import org.interpss.numeric.datatype.Unit.UnitType;
import com.interpss.core.aclf.BaseAclfNetwork;
import com.interpss.core.threephase.AclfGen3Phase;

class OpenDssGeneratorBaseConversionTest {
    @TempDir Path directory;

    @ParameterizedTest @CsvSource({"false,1", "false,2", "false,100", "true,1", "true,2", "true,100"})
    void physicalGeneratorPowerSurvivesNetworkBaseConversion(boolean staticNetwork, double baseMva) throws Exception {
        var parser = parse(staticNetwork);
        assertTrue(parser.convertActualValuesToPU(baseMva));
        assertPhysicalPower(parser, staticNetwork, baseMva);
    }

    @Test void generatorInBothListsIsRebasedExactlyOnce() throws Exception {
        var parser = parse(false);
        var bus = parser.getDistNetwork().getBus("loadbus");
        var generator = bus.getContributeGenList().getFirst();
        bus.getThreePhaseGenList().add(generator);
        assertTrue(parser.convertActualValuesToPU(1));
        assertPhysicalPower(parser, false, 1);
    }

    private OpenDSSDataParser parse(boolean staticNetwork) throws Exception {
        org.interpss.IpssCorePlugin.init();
        Files.writeString(directory.resolve("Master.dss"), """
                Clear
                New Circuit.base phases=3 bus1=source basekv=12.47 pu=1
                New Line.feeder phases=3 bus1=source.1.2.3 bus2=loadbus.1.2.3 r1=0.01 x1=0.02 r0=0.03 x0=0.06 length=1
                New Load.load1 phases=3 bus1=loadbus.1.2.3 conn=wye kv=12.47 kw=900 kvar=300 model=1
                New Generator.gen1 phases=3 bus1=loadbus.1.2.3 conn=wye kv=12.47 kw=300 kvar=90 model=1
                """);
        var parser = staticNetwork ? OpenDSSDataParser.forStaticNetwork() : new OpenDSSDataParser();
        assertTrue(parser.parseFeederData(directory.toString(), "Master.dss"));
        assertTrue(parser.calcVoltageBases());
        return parser;
    }

    private static void assertPhysicalPower(OpenDSSDataParser parser, boolean staticNetwork, double baseMva) {
        BaseAclfNetwork<?, ?> network = staticNetwork ? parser.getStaticNetwork() : parser.getDistNetwork();
        var generator = network.getBus("loadbus").getContributeGenList().getFirst();
        double baseKw = baseMva * 1000;
        assertEquals(300, generator.getGen().getReal() * baseKw, 1e-8,
                "Network-base changes must preserve the declared generator kW");
        assertEquals(90, generator.getGen().getImaginary() * baseKw, 1e-8);
        var phases = ((AclfGen3Phase) generator).getPower3Phase(UnitType.PU);
        var total = phases.a_0.add(phases.b_1).add(phases.c_2);
        assertEquals(300, total.getReal() * baseKw, 1e-8);
        assertEquals(90, total.getImaginary() * baseKw, 1e-8);
    }
}
