package org.interpss.threePhase.dataparser;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.threePhase.dataParser.opendss.OpenDSSDataParser;
import org.junit.jupiter.api.Test;

class OpenDssGeometryCoreBoundaryTest {
    @Test
    void missingRadiusDoesNotNormalizeUnusedRadiusUnits() {
        IpssCorePlugin.init();
        var parser = OpenDSSDataParser.forStaticNetwork();
        assertTrue(parser.getWireDataParser().parseWireData(
                "new wiredata.phase rac=.306 rdc=.29 runits=mi gmrac=.0244 gmrunits=ft radunits=unused"));
        assertTrue(parser.getLineGeometryParser().parseLineGeometryBlock(List.of(
                "new linegeometry.one nconds=1 nphases=1 reduce=no",
                "~ cond=1 wire=phase x=0 h=30 units=ft")));
        var line = parser.getLineConfigTable().get("one");
        assertTrue(line.getZ3x3Matrix().aa.getReal() > 0);
        assertEquals(Complex.ZERO, line.getShuntY3x3Matrix().aa);
    }

    @Test
    void missingPhaseRadiusDoesNotNormalizeALaterConductorRadius() {
        IpssCorePlugin.init();
        var parser = OpenDSSDataParser.forStaticNetwork();
        assertTrue(parser.getWireDataParser().parseWireData(
                "new wiredata.phase rac=.306 rdc=.29 runits=mi gmrac=.0244 gmrunits=ft"));
        assertTrue(parser.getWireDataParser().parseWireData(
                "new wiredata.neutral rac=.6 rdc=.55 runits=mi gmrac=.015 gmrunits=ft radius=.03 radunits=unused"));
        assertTrue(parser.getLineGeometryParser().parseLineGeometryBlock(List.of(
                "new linegeometry.reduced nconds=2 nphases=1 reduce=yes",
                "~ cond=1 wire=phase x=-2 h=30 units=ft",
                "~ cond=2 wire=neutral x=2 h=25 units=ft")));
        var line = parser.getLineConfigTable().get("reduced");
        assertTrue(line.getZ3x3Matrix().aa.getReal() > 0);
        assertEquals(Complex.ZERO, line.getShuntY3x3Matrix().aa);
    }

    @Test
    void earlierRadiusErrorsAreNotHiddenByALaterMissingRadius() {
        IpssCorePlugin.init();
        var parser = OpenDSSDataParser.forStaticNetwork();
        assertTrue(parser.getWireDataParser().parseWireData(
                "new wiredata.phase rac=.306 rdc=.29 runits=mi gmrac=.0244 gmrunits=ft radius=.05 radunits=unused"));
        assertTrue(parser.getWireDataParser().parseWireData(
                "new wiredata.neutral rac=.6 rdc=.55 runits=mi gmrac=.015 gmrunits=ft"));
        assertFalse(parser.getLineGeometryParser().parseLineGeometryBlock(List.of(
                "new linegeometry.invalid nconds=2 nphases=1 reduce=yes",
                "~ cond=1 wire=phase x=-2 h=30 units=ft",
                "~ cond=2 wire=neutral x=2 h=25 units=ft")));
    }
}
