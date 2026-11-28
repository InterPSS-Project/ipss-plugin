package org.interpss.multiNet.trans_dist;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

import org.interpss.numeric.datatype.Complex3x1;
import org.interpss.numeric.datatype.Complex3x3;
import org.interpss.threePhase.basic.dstab.DStab3PBus;
import org.interpss.threePhase.dynamic.DStabNetwork3Phase;
import org.interpss.threePhase.dataParser.opendss.OpenDSSDataParser;

import com.interpss.core.aclf.BaseAclfNetwork;
import com.interpss.core.net.Branch;
import com.interpss.core.threephase.IBranch3Phase;
import com.interpss.core.threephase.IBus3Phase;

/** Native dynamic ABC network solves with an exact imposed source voltage.
 * Static-load Norton compensation preserves the supplied phase-load equations.
 * This fixture deliberately rejects unspecified differential feeder devices.
 */
final class Ieee8500DynamicNetworkSolver {
    private record LoadPort(DStab3PBus bus, Complex3x3 compensation) { }
    private record BoundaryPort(DStab3PBus bus, Complex3x3 coupling) { }
    private final DStabNetwork3Phase network;
    private final DStab3PBus source;
    private final List<LoadPort> loads = new ArrayList<>();
    private final List<BoundaryPort> boundary = new ArrayList<>();
    private final List<DStab3PBus> buses;
    private final Hashtable<String, Complex3x1> currents = new Hashtable<>();
    long linearSolves;
    int lastIterations;

    static DStabNetwork3Phase importOperatingPoint(BaseAclfNetwork<?, ?> original, String prefix) throws Exception {
        var parser = OpenDSSDataParser.forDynamicNetwork();
        parser.setBusIdPrefix(prefix);
        Ieee300Ieee8500DynamicFixture.require(parser.parseFeederData("testData/feeder/IEEE8500", "Master-InterPSS.dss")
                && parser.calcVoltageBases() && parser.convertActualValuesToPU(1.0), "Dynamic feeder import failed");
        var network = parser.getDistNetwork();
        network.setId(original.getId());
        network.setBaseKva(original.getBaseKva());
        for (var bus : network.getBusList()) {
            var old = original.getBus(bus.getId());
            bus.setStatus(old.isActive());
            bus.setGenCode(old.getGenCode());
            bus.setVoltage(old.getVoltage());
            var oldAbc = (IBus3Phase) old;
            var v = oldAbc.get3PhaseVotlages();
            bus.set3PhaseVotlages(new Complex3x1(v.a_0, v.b_1, v.c_2));
            for (var load : bus.getPhaseLoadList()) {
                var oldLoad = oldAbc.getPhaseLoadList().stream().filter(l -> l.getId().equals(load.getId()))
                        .findFirst().orElseThrow();
                var power = oldLoad.getInit3PhaseLoad();
                load.set3PhaseLoad(new Complex3x1(power.a_0, power.b_1, power.c_2));
                load.setLoadCP(oldLoad.getLoadCP());
                load.setLoadCI(oldLoad.getLoadCI());
                load.setLoadCZ(oldLoad.getLoadCZ());
            }
        }
        for (var branch : network.getBranchList()) {
            var old = original.getBranch(branch.getId());
            branch.setStatus(old.isActive());
            branch.setFromTurnRatio(old.getFromTurnRatio());
            branch.setToTurnRatio(old.getToTurnRatio());
            var oldAbc = (IBranch3Phase) old;
            if (oldAbc.hasPhaseTurnRatio()) {
                var from = oldAbc.getFromTurnRatioABC();
                var to = oldAbc.getToTurnRatioABC();
                branch.setFromTurnRatioABC(from[0], from[1], from[2]);
                branch.setToTurnRatioABC(to[0], to[1], to[2]);
            }
        }
        network.setLfConverged(true);
        return network;
    }

    Ieee8500DynamicNetworkSolver(DStabNetwork3Phase network, String sourceId) throws Exception {
        this.network = network;
        source = network.getBus(sourceId);
        buses = network.getBusList().stream().filter(b -> b.isActive()).toList();
        for (var bus : buses) {
            Ieee300Ieee8500DynamicFixture.require(bus.getDynamicBusDeviceList().isEmpty()
                    && (bus.getDynLoadModelList() == null || bus.getDynLoadModelList().isEmpty())
                    && bus.getPhaseADynLoadList().isEmpty()
                    && bus.getPhaseBDynLoadList().isEmpty() && bus.getPhaseCDynLoadList().isEmpty()
                    && bus.getThreePhaseDynLoadList().isEmpty()
                    && bus.getContributeGenList().stream().allMatch(g -> g.getDynamicGenDevice() == null),
                    "The supplied feeder comparison must not invent differential devices");
        }
        network.setStaticLoadIncludedInYMatrix(true);
        Ieee300Ieee8500DynamicFixture.require(network.initDStabNet(), "Dynamic feeder initialization failed");
        for (var bus : buses) {
            var extra = bus.getYiiAbc().subtract(bus.getYiiAbcForPowerflow());
            if (extra.abs() > 0 || !bus.getPhaseLoadList().isEmpty() || !bus.getPhaseGenList().isEmpty())
                loads.add(new LoadPort(bus, extra));
        }
        var matrix = network.getYMatrixABC();
        for (Branch branch : source.getBranchIterable()) {
            if (!branch.isActive()) continue;
            boolean from = branch.getFromBus() == source;
            var other = (DStab3PBus) (from ? branch.getToBus() : branch.getFromBus());
            if (!other.isActive()) continue;
            var abc = (IBranch3Phase) branch;
            boundary.add(new BoundaryPort(other, from ? abc.getYtfabc() : abc.getYftabc()));
            matrix.setA(new Complex3x3(), source.getSortNumber(), other.getSortNumber());
            matrix.setA(new Complex3x3(), other.getSortNumber(), source.getSortNumber());
        }
        matrix.setA(Complex3x3.createUnitMatrix(), source.getSortNumber(), source.getSortNumber());
        network.setYMatrixDirty(true);
        network.set3phaseCustomCurrInjTable(currents);
    }

    boolean solve() {
        Complex3x1[] previous = new Complex3x1[buses.size()];
        for (int iteration = 1; iteration <= 1000; iteration++) {
            currents.clear();
            for (var port : loads) currents.put(port.bus.getId(),
                    port.compensation.multiply(port.bus.get3PhaseVotlages()).add(port.bus.calc3PhEquivCurInj()));
            var voltage = source.get3PhaseVotlages();
            for (var port : boundary) currents.merge(port.bus.getId(),
                    port.coupling.multiply(voltage).multiply(-1), Complex3x1::add);
            currents.put(source.getId(), voltage.subtract(source.injCurDynamic3Phase()));
            for (int i = 0; i < buses.size(); i++) previous[i] = buses.get(i).get3PhaseVotlages();
            if (!network.solveNetEqn()) return false;
            linearSolves++;
            lastIterations = iteration;
            double maximum = 0;
            for (int i = 0; i < buses.size(); i++) {
                var v = buses.get(i).get3PhaseVotlages();
                if (!Ieee300Ieee8500DynamicFixture.FeederPort.finite(v.a_0)
                        || !Ieee300Ieee8500DynamicFixture.FeederPort.finite(v.b_1)
                        || !Ieee300Ieee8500DynamicFixture.FeederPort.finite(v.c_2)) return false;
                var delta = v.subtract(previous[i]);
                maximum = Math.max(maximum, Math.max(delta.a_0.abs(), Math.max(delta.b_1.abs(), delta.c_2.abs())));
            }
            if (maximum <= 1e-10) return true;
        }
        return false;
    }
}
