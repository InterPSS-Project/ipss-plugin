package org.interpss.core.adapter.psse.raw.nbreaker;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.interpss.fadapter.psse.PSSEDirectParser;
import com.interpss.core.LoadflowAlgoObjectFactory;
import com.interpss.core.aclf.hvdc.ConverterType;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
import com.interpss.core.aclf.hvdc.ThyConverter;

/** Two-bridge, 500 MW inverter order on the tracked two-area network. */
final class TwoAreaConverterCase {
    private TwoAreaConverterCase() {}

    static HvdcLine2TLCC<?> solve(Path directory, boolean inverterMeter, boolean taps, boolean stressed,
            double rectifierR, double inverterR) throws Exception {
        var source = Path.of("testData/adpter/psse/v33/Kundur_2area_LCC_HVDC_PsetOnInv.raw");
        var lines = Files.readAllLines(source);
        int header = java.util.stream.IntStream.range(0, lines.size())
                .filter(i -> lines.get(i).contains("BEGIN TWO-TERMINAL DC DATA")).findFirst().orElseThrow() + 1;
        lines.set(header, lines.get(header).replace("'R'", inverterMeter ? "'I'" : "'R'"));
        for (int i = 1; i <= 2; i++) {
            String[] fields = lines.get(header+i).split(",", -1);
            fields[4] = Double.toString(i==1 ? rectifierR : inverterR);
            if (stressed && i == 2) fields[8] = "1.05";
            lines.set(header+i, String.join(",", fields));
        }
        var file = Files.write(directory.resolve("two-area.raw"), lines);
        var net = new PSSEDirectParser().parse(file.toString());
        var algorithm = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net);
        algorithm.getLfAdjAlgo().getVoltAdjConfig().setHvdcTapControl(taps);
        algorithm.getLfAdjAlgo().getVoltAdjConfig().setXfrTapControl(false);
        algorithm.getLfAdjAlgo().getPowerAdjConfig().setPsXfrPControl(false);
        algorithm.getNetAdjAlgo().setAreaInterchangeControlEnabled(false);
        assertTrue(algorithm.loadflow());
        var line = (HvdcLine2TLCC<?>)net.getSpecialBranchList().get(0);
        assertEquals(inverterMeter ? ConverterType.INVERTER : ConverterType.RECTIFIER, line.getMeterEnd());
        var r = line.getRectifier();
        var i = line.getInverter();
        assertEquals(rectifierR, r.getCommutingZ().getReal(), 1e-12);
        assertEquals(inverterR, i.getCommutingZ().getReal(), 1e-12);
        assertEquals(r.getIdc(), i.getIdc(), .006);
        assertEquals(5*r.getIdc(), r.getDcVoltage()-i.getDcVoltage(), .25);
        assertEquals(500e6, i.getDcVoltage()*i.getIdc(), 2000);
        if (stressed) return line;
        checkBridge(r, 505000, .9375, .92630, 13.5939, rectifierR, 1);
        checkBridge(i, 500000, .94375, .90970, 13.3174, inverterR, -1);
        return line;
    }

    private static void checkBridge(ThyConverter<?> c, double dc, double tap,
            double ratio, double reactance, double resistance, int sign) {
        assertEquals(1000, c.getIdc(), .006);
        assertEquals(dc, c.getDcVoltage(), .25);
        assertEquals(tap, c.getXformerTapSetting(), 1e-6);
        double ac = 230000 * c.getAcVoltage() * ratio / tap;
        double ideal = 6 * Math.sqrt(2) * ac / Math.PI;
        double cos = (dc + 1000 * (6 * reactance / Math.PI + sign * 4 * resistance)) / ideal;
        double angle = Math.acos(cos);
        assertEquals(Math.toDegrees(angle), c.getFiringAng(), 2e-4);
        double end = Math.acos(cos - Math.sqrt(2) * 1000 * reactance / ac);
        double tan = (2*(end-angle) + Math.sin(2*angle) - Math.sin(2*end))
                / (Math.cos(2*angle) - Math.cos(2*end));
        double mw = sign * dc / 1000 + 4 * resistance;
        assertEquals(mw, c.powerIntoConverter().getReal()*100, .002);
        assertEquals(Math.abs(mw)*tan, c.powerIntoConverter().getImaginary()*100, .002);
    }
}
