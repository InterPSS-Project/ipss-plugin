package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.WtaraNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.renewable.family.*;

/** Selected strict imports, identical network trajectories and retained independent algebraic data. */
class JavaFirstWtara1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static void bits(double expected, double actual) {
        assertEquals(Double.doubleToRawLongBits(expected), Double.doubleToRawLongBits(actual));
    }
    com.interpss.simu.SimuContext load(WtaraNativeReference.Profile p, String selected, boolean alias) throws Exception {
        Path raw = Files.createTempFile(temporary, "aero-", ".raw"); Files.writeString(raw, p.network());
        Path dyr = Files.createTempFile(temporary, "aero-", ".dyr");
        String records = p.input().replace("WTARAU1", "WTARA1");
        if (alias) records = records.replace("WTARA1", "WTARAU1");
        assertTrue(records.contains(alias ? "WTARAU1" : "WTARA1"));
        Files.writeString(dyr, records);
        String prior = System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY, selected);
            var c = new PSSEMultiFileLoader().loadDStab(raw.toString());
            c.getDStabilityNet().setBypassDataCheck(true); c.getDStabilityNet().setAllowGenWithoutMach(true);
            var parser = new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);
            parser.parseDynFile(dyr.toString()); assertTrue(parser.getLastImportReport().isStrictlyComplete());
            assertEquals(7, parser.getLastImportReport().totalRecordCount());
            return c;
        } finally {
            if (prior == null) System.clearProperty(DynModelSelector.PROPERTY); else System.setProperty(DynModelSelector.PROPERTY, prior);
        }
    }
    static Object device(com.interpss.simu.SimuContext c) {
        return ((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();
    }
    static WindControlStack stack(com.interpss.simu.SimuContext c) {
        var d = device(c);
        return (d instanceof Regca1Model n ? n.getActiveElectricalController()
                : ((FamilyRegca1Converter)d).getActiveElectricalController()).getWindControlStack();
    }
    static void initialize(com.interpss.simu.SimuContext c, double step, int runtime, boolean fault) throws Exception {
        var a = c.getDynSimuAlgorithm(); assertTrue(a.getAclfAlgorithm().loadflow());
        a.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER); a.setSimuStepSec(step); a.setSimuOutputHandler(new StateMonitor());
        if (runtime == 1) a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));
        if (fault) c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent(
                "Bus2", c.getDStabilityNet(), com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,
                new org.apache.commons.math3.complex.Complex(0,1), null,.05,.05), "AerodynamicFault");
        assertTrue(a.initialization());
    }
    static void same(com.interpss.simu.SimuContext a, com.interpss.simu.SimuContext b) {
        var n = stack(a); var f = stack(b);
        bits(n.getAerodynamics().getInitialPower(), f.getAerodynamics().getInitialPower());
        bits(n.getAerodynamics().getPitch(), f.getAerodynamics().getPitch());
        bits(n.getAerodynamics().getMechanicalPower(), f.getAerodynamics().getMechanicalPower());
        bits(n.getGeneratorSpeed(), f.getGeneratorSpeed()); bits(n.getTurbineSpeed(), f.getTurbineSpeed()); bits(n.getPref(), f.getPref());
        for (String id : new String[] {"Bus1", "Bus2", "Bus3"}) {
            bits(a.getDStabilityNet().getBus(id).getVoltage().getReal(), b.getDStabilityNet().getBus(id).getVoltage().getReal());
            bits(a.getDStabilityNet().getBus(id).getVoltage().getImaginary(), b.getDStabilityNet().getBus(id).getVoltage().getImaginary());
        }
    }

    @Test void strictAliasAndRetainedHostsPreserveBothRuntimeTrajectories() throws Exception {
        var profiles = WtaraNativeReference.profiles();
        for (String name : new String[] {"fault-coarse", "nonzero-coarse", "negative-coarse"}) {
            var p = profiles.stream().filter(x -> x.name().equals(name)).findFirst().orElseThrow();
            for (int runtime = 0; runtime < 2; runtime++) {
                String upstream = "";
                var a = load(p, upstream, false); var b = load(p, upstream + ",WTARA1", true);
                assertEquals(Regca1Model.class, device(b).getClass());
                assertEquals(Reeca1Model.class, ((Regca1Model)device(b)).getActiveElectricalController().getClass());
                var f = assertInstanceOf(FamilyWtara1.class, stack(b).getAerodynamics());
                assertEquals(p.data(), f.getData());
                assertSame(f.getFamily(), FamilyRegistry.of(b.getDStabilityNet()).families().get("WTARA1"));
                assertFalse(FamilyRegistry.of(a.getDStabilityNet()).families().containsKey("WTARA1"));
                initialize(a, p.step(), runtime, p.hasFault()); initialize(b, p.step(), runtime, p.hasFault()); same(a,b);
                for (int tick = 0; tick < 800; tick++) {
                    if (p.hasPitchDriver() && (tick == 300 || tick == 500 || tick == 700)) {
                        double angle = p.pitchDriver()[(tick - 300) / 200];
                        for (var c : new com.interpss.simu.SimuContext[] {a,b})
                            stack(c).getPitchController().initialize(angle, stack(c).getDriveTrain().getInitialSpeed());
                    }
                    assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));
                    assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true)); same(a,b);
                }
            }
        }
    }

    @Test void explicitBuilderRemainsNativeAndSelectedRowsAreNetworkLocal() throws Exception {
        var p = WtaraNativeReference.profiles().getFirst();
        var a = load(p, "WTARA1", false); var b = load(p, "WTARA1", false);
        var x = assertInstanceOf(FamilyWtara1.class, stack(a).getAerodynamics());
        var y = assertInstanceOf(FamilyWtara1.class, stack(b).getAerodynamics());
        assertNotSame(x.getFamily(), y.getFamily()); assertEquals(1, x.getFamily().size());
        var builder = new DStabNetworkBuilder(a.getDStabilityNet());
        String prior = System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY, "WTARA1");
            var nativeModel = builder.addWtara1("Bus1", "1", p.data());
            assertEquals(Wtara1Model.class, nativeModel.getClass()); assertSame(nativeModel, stack(a).getAerodynamics());
            var selected = assertInstanceOf(FamilyWtara1.class, builder.addWtara1Source("Bus1", "1", p.data()));
            assertSame(selected, stack(a).getAerodynamics()); assertSame(x.getFamily(), selected.getFamily());
            assertEquals(2, x.getFamily().size());
            assertNull(builder.addWtara1Source("Bus999", "1", p.data())); assertEquals(2, x.getFamily().size());
        } finally { if (prior == null) System.clearProperty(DynModelSelector.PROPERTY); else System.setProperty(DynModelSelector.PROPERTY, prior); }
    }

    @Test void allRetainedAlgebraicReferenceRowsKeepTheirOriginalChannelBounds() throws Exception {
        for (var p : WtaraNativeReference.profiles()) {
            var rows = HplntdSwitchingNativeSmibTest.rows(p.body()); assertEquals(p.samples(), rows.size());
            var first = rows.getFirst(); double w0 = 1 + first.get("TURBINE_SPEED_DEV");
            var f = new FamilyWtara1(new ModelFamily<>("WTARA1", Wtara1Equations.INSTANCE), p.data());
            f.initialize(first.get("P_PU") + .1 * w0 * (w0 - 1));
            assertEquals(first.get("AERO_VAR0"), f.getInitialPower(), 2e-7);
            double bound = switch (p.name().substring(0,p.name().lastIndexOf('-'))) {
                case "flat", "zero-gain" -> 3e-10; case "fault" -> 2.6e-8; case "pitch" -> 2.3e-8;
                case "nonzero" -> 3.1e-8; case "gain" -> 1.9e-8; case "negative" -> 6.6e-8; case "nonunit" -> 4.6e-8;
                default -> throw new IllegalArgumentException(p.name());
            };
            double previous = Double.NaN, previousPitch = Double.NaN, previousTorque = Double.NaN; int cached = 0;
            for (var row : rows) {
                double time = row.get("time_s"), pitch = row.get("PITCH_DEG"), speed = 1 + row.get("TURBINE_SPEED_DEV");
                if (time == previous && pitch != previousPitch) { cached++; assertEquals(previousTorque,row.get("AERO_TORQUE"),0); }
                else f.step(pitch);
                assertTrue(Math.abs(f.getMechanicalPower() - row.get("AERO_TORQUE") * speed) < bound, p.name());
                assertTrue(Math.abs(f.getMechanicalPower() / speed - row.get("AERO_TORQUE")) < bound, p.name());
                previous = time; previousPitch = pitch; previousTorque = row.get("AERO_TORQUE");
            }
            assertEquals(p.hasPitchDriver() ? 3 : 0, cached);
        }
    }
}
