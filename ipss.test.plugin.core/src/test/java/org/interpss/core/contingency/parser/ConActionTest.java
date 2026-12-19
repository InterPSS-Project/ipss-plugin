package org.interpss.core.contingency.parser;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.commons.math3.complex.Complex;
import org.interpss.plugin.contingency.con_fmt.mapper.ConToIpssMapper;
import org.interpss.plugin.contingency.con_fmt.parser.ConFileParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.interpss.core.CoreObjectFactory;
import com.interpss.core.aclf.*;
import com.interpss.core.contingency.aclf.AclfMultiOutage;
import com.interpss.core.funcImpl.AclfContingencyUtilFunc;

class ConActionTest {
    @TempDir Path dir;

    private AclfMultiOutage map(AclfNetwork network, String lines) throws Exception {
        Path file = Files.writeString(dir.resolve("actions.con"), "CONTINGENCY 'test'\n" + lines + "END\nEND\n");
        var c = new ConFileParser().parse(file).getCases().getFirst();
        var outage = new ConToIpssMapper(network).mapCase(c);
        assertEquals(lines.lines().count(), c.eventCount());
        assertEquals(c.eventCount(), outage.getOutageEquips().size());
        return outage;
    }

    private static AclfNetwork network() {
        var net = CoreObjectFactory.createAclfNetwork();
        net.setBaseKva(50000);
        var bus = CoreObjectFactory.createAclfBus("Bus1", net).orElseThrow();
        CoreObjectFactory.createAclfBus("Bus2", net).orElseThrow();
        var bank = CoreObjectFactory.createShuntCompensator("A", ShuntCompensatorType.INDUCTOR);
        bank.setB(-0.5);
        bus.getCompensatorList().add(bank);
        for (String id : new String[]{"1", "2"}) {
            var load = CoreObjectFactory.createAclfLoad(id);
            load.setCode(AclfLoadCode.ZIP);
            load.setLoadCP(new Complex(.5, .2));
            load.setLoadCI(new Complex(.25, .1));
            load.setLoadCZ(new Complex(.25, .1));
            bus.getContributeLoadList().add(load);
        }
        return net;
    }

    @Test void repeatedBusTripAfterCloseOpensIncidentLine() throws Exception {
        var net = network();
        var line = CoreObjectFactory.createAclfBranch();
        line.setCircuitNumber("1");
        line.setStatus(true);
        net.addBranch(line, "Bus1", "Bus2");
        var file = Files.writeString(dir.resolve("sequence.con"), """
                CONTINGENCY 'trip'
                DISCONNECT BUS 1
                CLOSE LINE FROM BUS 1 TO BUS 2 CKT 1
                DISCONNECT BUS 1
                END
                END
                """);
        var c = new ConFileParser().parse(file).getCases().getFirst();
        var outage = new ConToIpssMapper(net).mapCase(c);
        assertEquals(2, outage.getOutageEquips().size());
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(outage, net));
        assertFalse(net.getBus("Bus1").isStatus());
        assertFalse(line.isStatus());
    }

    @Test void zeroShuntOnIndependentCopies() throws Exception {
        var base = network();
        var action = map(base, "SET BUS 1 SHUNT TO 0.00 MVAR\n");
        for (int i = 0; i < 2; i++) {
            var copy = network();
            assertTrue(AclfContingencyUtilFunc.applyMultiOutage(action, copy));
            assertEquals(0, copy.getBus("Bus1").getCompensator("A").getB());
            assertEquals(-.5, base.getBus("Bus1").getCompensator("A").getB());
        }
    }

    @Test void sameBusDeviceReferencesSurviveMapping() throws Exception {
        var base = network();
        var action = map(base, "REMOVE LOAD 1 FROM BUS 1\nREMOVE LOAD 2 FROM BUS 1\nREMOVE SHUNT A FROM BUS 1\n");
        var copy = network();
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(action, copy));
        var bus = copy.getBus("Bus1");
        assertFalse(bus.getCompensator("A").isActive());
        assertFalse(bus.getContributeLoad("1").isActive());
        assertFalse(bus.getContributeLoad("2").isActive());
    }

    @Test void loadMwAndPercentageRespectBaseAndZip() throws Exception {
        var net = network();
        var action = map(net, "SET BUS 1 LOAD TO 50 MW\nREDUCE BUS 1 LOAD BY 50 PERCENT\n");
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(action, net));
        var load = net.getBus("Bus1").getContributeLoad("1");
        assertEquals(new Complex(.125, .05), load.getLoadCP());
        assertEquals(new Complex(.0625, .025), load.getLoadCI());
        assertEquals(new Complex(.0625, .025), load.getLoadCZ());
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(map(net, "DECREASE BUS 1 LOAD BY 10 MW\n"), net));
        assertEquals(.075, load.getLoadCP().getReal(), 1e-12);
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(map(net, "SET BUS 1 LOAD TO 0 PERCENT\n"), net));
        assertEquals(0, load.getLoadCP().abs());
        var zip = net.getBus("Bus1").getFunctionLoad();
        assertTrue(Double.isFinite(zip.getP().getA()));
        assertTrue(Double.isFinite(zip.getQ().getB()));
    }

    @Test void moveConservesComplexZipAndDoesNotOverwriteAnExistingLoad() throws Exception {
        var net = network();
        var to = net.getBus("Bus2");
        var original = CoreObjectFactory.createAclfLoad("1");
        original.setLoadCP(Complex.ONE);
        to.getContributeLoadList().add(original);
        var action = map(net, "MOVE 25 PERCENT LOAD FROM BUS 1 TO BUS 2\n");
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(action, net));
        assertEquals(3, to.getContributeLoadList().size());
        assertEquals(Complex.ONE, original.getLoadCP());
        var moved = to.getContributeLoad("1_1");
        assertEquals(new Complex(.125, .05), moved.getLoadCP());
        assertEquals(new Complex(.0625, .025), moved.getLoadCI());
        assertEquals(new Complex(.0625, .025), moved.getLoadCZ());
        assertEquals(.375, net.getBus("Bus1").getContributeLoad("1").getLoadCP().getReal());
        assertSame(to, moved.getParentBus());
    }

    @Test void generationChangesOnlyActiveRealPower() throws Exception {
        var net = network();
        var bus = net.getBus("Bus1");
        for (int i = 1; i <= 3; i++) {
            var gen = CoreObjectFactory.createAclfGen(String.valueOf(i));
            gen.setStatus(i != 3);
            gen.setGen(new Complex(i, .1));
            bus.getContributeGenList().add(gen);
        }
        var action = map(net, "SET BUS 1 GENERATION TO 75 MW\nDECREASE BUS 1 GENERATION BY 15 MW\n"
                + "SET BUS 1 GENERATION TO 50 PERCENT\n");
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(action, net));
        assertEquals(.2, bus.getContributeGen("1").getGen().getReal(), 1e-12);
        assertEquals(.4, bus.getContributeGen("2").getGen().getReal(), 1e-12);
        assertEquals(.1, bus.getContributeGen("2").getGen().getImaginary());
        assertEquals(new Complex(3, .1), bus.getContributeGen("3").getGen());
    }

    @Test void switchedShuntScalesLimitsAndIndependentActualValue() throws Exception {
        var net = network();
        var shunt = com.interpss.core.AclfAdjustObjectFactory.createSwitchedShunt(net.getBus("Bus2"));
        shunt.setStatus(true);
        shunt.setBLimit(new org.interpss.numeric.datatype.LimitType(.8, -.4));
        shunt.setBInit(.4);
        shunt.setBActual(.2);
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(map(net, "DECREASE BUS 2 SHUNT BY 50 PERCENT\n"), net));
        assertEquals(.2, shunt.getBInit());
        assertEquals(.1, shunt.getBActual());
        assertEquals(.4, shunt.getBLimit().getMax());
        assertEquals(-.2, shunt.getBLimit().getMin());
        assertTrue(AclfContingencyUtilFunc.applyMultiOutage(map(net, "SET BUS 2 SHUNT TO 0 PERCENT\n"), net));
        assertFalse(shunt.isStatus());
    }

    @Test void inactiveTargetWarnsWithoutStartingOfflineUnits() throws Exception {
        var net = network();
        var gen = CoreObjectFactory.createAclfGen("G");
        gen.setStatus(false);
        net.getBus("Bus2").getContributeGenList().add(gen);
        net.getBus("Bus1").getCompensator("A").setStatus(false);
        var action = map(net, "DECREASE BUS 2 GENERATION BY 5.8 MW\nSET BUS 2 LOAD TO 80 PERCENT\n"
                + "SET BUS 1 SHUNT TO 0 MVAR\n");
        var result = AclfContingencyUtilFunc.applyMultiOutageChecked(action, net);
        assertTrue(result.applied());
        assertEquals(3, result.diagnostics().size());
        result.diagnostics().forEach(d -> assertEquals("NO_ACTIVE_TARGET", d.code()));
        assertFalse(gen.isStatus());
        assertTrue(net.getBus("Bus2").getContributeLoadList().isEmpty());
    }

    @Test void invalidMemberRejectsEntireOutageBeforeChanges() throws Exception {
        var net = network();
        var action = map(net, "REMOVE LOAD 1 FROM BUS 1\nREMOVE SHUNT UNKNOWN FROM BUS 1\n");
        var result = AclfContingencyUtilFunc.applyMultiOutageChecked(action, net);
        assertFalse(result.applied());
        assertEquals("INVALID_BUS_CHANGE", result.diagnostics().getFirst().code());
        assertTrue(net.getBus("Bus1").getContributeLoad("1").isActive());
    }
}
