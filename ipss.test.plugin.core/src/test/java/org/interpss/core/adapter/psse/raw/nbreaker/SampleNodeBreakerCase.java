package org.interpss.core.adapter.psse.raw.nbreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import org.apache.commons.math3.complex.Complex;

import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfNetwork;

/** Add a small terminal overlay to the tracked bus-branch case without changing its dispatch. */
public final class SampleNodeBreakerCase {
    private SampleNodeBreakerCase() {}

    public static String write(Path directory) throws Exception {
        String raw = Files.readString(Path.of("testData/psse/v36/sample_v36.raw"));
        var isolated = Set.of(208,209,3012);
        int start = raw.indexOf("BEGIN BUS DATA");
        int end = raw.indexOf("END OF BUS DATA", start);
        var overlay = new StringBuilder();
        var groups = new TreeMap<Integer,List<Integer>>();
        for (String line : raw.substring(start, end).lines().toList()) {
            if (!line.stripLeading().matches("[1-9][0-9]*,.*")) continue;
            int bus = Integer.parseInt(line.split(",")[0].trim());
            int station = switch (bus) {
                case 301,401,402 -> 0;
                case 151,201 -> 1;
                case 153,155 -> 2;
                case 9204 -> 3;
                case 209,217,218 -> 6;
                case 3005 -> 4;
                case 205,215,208 -> 5;
                case 3008,3012,3010 -> 8;
                default -> 1000 + bus;
            };
            if (station != 0) groups.computeIfAbsent(station, k -> new ArrayList<>()).add(bus);
        }
        for (var group : groups.entrySet()) {
            int id = group.getKey();
            overlay.append(id).append(",'Station',0,0,0.1\n");
            for (int bus : group.getValue()) {
                int status = isolated.contains(bus) ? 0 : 1;
                overlay.append(bus).append(",'Node',").append(bus).append(",").append(status).append(",1,0\n");
            }
            overlay.append("0 / END OF SUBSTATION NODE DATA, BEGIN SUBSTATION SWITCHING DEVICE DATA\n");
            overlay.append("0 / END OF SUBSTATION SWITCHING DEVICE DATA, BEGIN SUBSTATION TERMINAL DATA\n");
            overlay.append(switch (id) {
                case 1 -> "151,151,'F','F1'\n151,151,'F','F2'\n151,151,'F','F3'\n151,151,'B',201,'*1'\n";
                case 2 -> "153,153,'A','FACTS_DVCE_1'\n153,153,'A','FACTS_DVCE_2'\n153,153,'B',3006,'@1'\n";
                case 3 -> "9204,9204,'I','1'\n";
                case 4 -> "3005,3005,'V','VDCLINE1'\n";
                case 5 -> "215,215,'3',208,205,'3'\n208,208,'3',205,215,'3'\n";
                case 8 -> "3008,3008,'V','VDCLINE1'\n3008,3008,'3',3012,3010,'2'\n";
                case 1212 -> "212,212,'N','MULTERM_DC_1'\n";
                default -> "";
            });
            overlay.append("0 / END OF SUBSTATION TERMINAL DATA\n");
        }
        String marker = "0 / END OF SUBSTATION DATA";
        if (!raw.contains(marker)) throw new IllegalStateException("Missing substation section");
        return Files.writeString(directory.resolve("overlay.raw"), raw.replace(marker, overlay + marker)).toString();
    }

    public static void assertSwingPowers(AclfNetwork net) {
        // Tracked v36 dispatch, 100 MVA base. The two DC orders at Bus301
        // are 1490.65 and 1500 MW. Only the main island changes on activation.
        assertSwingPower(net, "Bus301", 29.9065, 9.23249);
        assertSwingPower(net, "Bus401", 3.21, 1.4748);
        assertSwingPower(net, "Bus402", 3.21, 1.4748);
        if (net.getBus("Bus208").isActive())
            assertSwingPower(net, "Bus3011", 11.38895, 1.30205);
        else
            assertSwingPower(net, "Bus3011", 11.38988, 1.30194);
    }

    private static void assertSwingPower(AclfNetwork net, String busId, double p, double q) {
        AclfBus bus = net.getBus(busId);
        assertTrue(bus.isSwing(), busId);
        Complex pq = bus.powerIntoNet();
        assertEquals(p, pq.getReal(), 1.0e-3, busId + " P");
        assertEquals(q, pq.getImaginary(), 1.0e-3, busId + " Q");
    }
}
