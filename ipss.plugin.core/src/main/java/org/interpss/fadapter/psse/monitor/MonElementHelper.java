package org.interpss.fadapter.psse.monitor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.interpss.fadapter.psse.subsystem.SubsystemFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.interpss.core.aclf.Aclf3WBranch;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfBranchCode;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.algo.contingency.aclf.AcMonitoring;

/**
 * Resolves a {@link MonElementContainer} against a live {@link AclfNetwork},
 * producing a {@link MonitoredElements} result that contains actual network
 * branch/bus IDs.
 *
 * <h3>Resolution rules</h3>
 * <ol>
 *   <li><b>BRANCHES / BREAKERS directive</b> — both terminals must belong to the named
 *       subsystem (internal branches).</li>
 *   <li><b>TIES directive</b> — exactly one terminal belongs to the named subsystem
 *       (cross-boundary branches).</li>
 *   <li><b>Voltage directive (SYSTEM scope)</b> — every active bus inside the named
 *       subsystem is added to the voltage-monitoring set.</li>
 *   <li><b>Voltage directive (BUS scope)</b> — the single bus with the specified number
 *       is added to the voltage-monitoring set.</li>
 *   <li><b>Interface branches</b> — each {@code MONITOR BRANCH FROM BUS n TO BUS m CKT c}
 *       entry is looked up by bus numbers and circuit ID; the resolved network branch ID
 *       is stored under the interface name.</li>
 * </ol>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * SubsystemFilter subFilter = new SubsystemFilter(
 *         new SubFileParser().parse(Paths.get("private_data/hal/sub_input.sub")));
 *
 * MonElementContainer mon = new MonFileParser()
 *         .parse(Paths.get("private_data/hal/mon_input.mon"));
 *
 * MonitoredElements result = new MonElementHelper(subFilter, net).resolve(mon);
 *
 * Set<String> thermalBranches = result.getThermalBranchIds();
 * Set<String> tieBranches     = result.getTieBranchIds();
 * Set<String> voltageBuses    = result.getVoltageBusIds();
 * Map<String,Set<String>> ifaces = result.getInterfaceBranchIds();
 * }</pre>
 */
public class MonElementHelper {

    private static final Logger log = LoggerFactory.getLogger(MonElementHelper.class);

    private final SubsystemFilter subFilter;
    private final AclfNetwork     net;

    public MonElementHelper(SubsystemFilter subFilter, AclfNetwork net) {
        this.subFilter = subFilter;
        this.net       = net;
    }

    // -----------------------------------------------------------------------
    // Main entry point
    // -----------------------------------------------------------------------

    public MonitoredElements resolve(MonElementContainer mon) {
        MonitoredElements result = new MonitoredElements();

        for (var entry : mon.getBranches()) {
            var branch = resolveBranch(entry);
            if (branch == null) throw new IllegalArgumentException("Unknown monitored branch " + describe(entry));
            result.thermalBranchIds().add(branch.getId());
        }
        resolveFlowDirectives(mon.getMonitoredFlowDirectives(), result);
        resolveVoltageDirectives(mon.getMonitoredBusVoltageDirectives(), result);
        resolveInterfaces(mon.getInterfaces(), result);

        return result;
    }

    /** Resolve file selections once, before any network snapshots are created. */
    public AcMonitoring resolveForStudy(MonElementContainer mon) {
        for (var directive : mon.getMonitoredFlowDirectives()) requireSystem(directive.getSystem());
        for (var directive : mon.getMonitoredBusVoltageDirectives()) {
            if (directive.getSystem() != null) {
                requireSystem(directive.getSystem());
            } else if (findBus(directive.getBusNum()) == null) {
                throw new IllegalArgumentException("Unknown monitored bus " + directive.getBusNum());
            }
        }
        var resolved = resolve(mon);
        var starBuses = new LinkedHashSet<String>();
        for (var special : net.getSpecialBranchList()) {
            if (special instanceof Aclf3WBranch transformer && transformer.getStarBus() != null) {
                starBuses.add(transformer.getStarBus().getId());
            }
        }
        var buses = new ArrayList<AcMonitoring.Bus>();
        for (String id : resolved.getVoltageBusIds()) {
            if (starBuses.contains(id)) continue;
            double min = 0, max = Double.POSITIVE_INFINITY;
            for (var range : resolved.getVoltageRanges(id)) {
                min = Math.max(min, range.minimumPu());
                max = Math.min(max, range.maximumPu());
            }
            buses.add(new AcMonitoring.Bus(id, min, max));
        }
        var ids = new LinkedHashSet<>(resolved.getThermalBranchIds());
        ids.addAll(resolved.getTieBranchIds());
        var branches = new ArrayList<AcMonitoring.Branch>();
        for (String id : ids) {
            var branch = net.getBranch(id);
            double normal = branch.getRatingMva1() > 0 ? branch.getRatingMva1() : Double.NaN;
            double emergency = branch.getRatingMva2();
            var basis = branch.isXfr() || branch.isPSXfr() ? AcMonitoring.Basis.MVA : AcMonitoring.Basis.CURRENT;
            branches.add(new AcMonitoring.Branch(id, normal, emergency > 0 ? emergency : normal, basis));
        }
        var interfaces = new ArrayList<AcMonitoring.Interface>();
        resolved.getInterfaceDefinitions().forEach((id, def) -> {
            var members = def.members().stream()
                    .map(member -> new AcMonitoring.Member(member.branchId(), member.fromTerminal())).toList();
            interfaces.add(new AcMonitoring.Interface(id, def.ratingMw(), members, def.unresolvedMembers()));
        });
        if (buses.isEmpty() && branches.isEmpty() && interfaces.isEmpty()) {
            throw new IllegalArgumentException("No monitors resolved from " + mon.getSourceFile());
        }
        return new AcMonitoring(buses, branches, interfaces);
    }

    private void requireSystem(String label) {
        if (subFilter == null) throw new IllegalArgumentException("Use loadSubFile for monitored system " + label);
        if (!subFilter.getSubsystemLabels().contains(label)) {
            throw new IllegalArgumentException("Unknown monitored system " + label);
        }
    }

    private AclfBus findBus(int number) {
        var bus = net.getBus("Bus" + number);
        if (bus != null && (bus.getNumber() == number || bus.getNumber() == 0)) return bus;
        for (var candidate : net.getBusList()) {
            if (candidate.getNumber() == number) return candidate;
        }
        return null;
    }

    private AclfBranch resolveBranch(MonBranchEntry entry) {
        return entry.getThirdBusNum() == null
                ? findBranch(entry.getFromBusNum(), entry.getToBusNum(), entry.getCkt())
                : findThreeWindingMember(entry);
    }

    private static String describe(MonBranchEntry entry) {
        return entry.getFromBusNum() + " to " + entry.getToBusNum()
                + (entry.getThirdBusNum() == null ? "" : " to " + entry.getThirdBusNum())
                + " circuit " + entry.getCkt();
    }

    // -----------------------------------------------------------------------
    // Flow directives (BRANCHES, BREAKERS, TIES)
    // -----------------------------------------------------------------------

    private void resolveFlowDirectives(List<MonFlowDirective> directives,
                                       MonitoredElements result) {
        for (MonFlowDirective d : directives) {
            Set<String> sysbusBusIds = subFilter.getBusIds(net, d.getSystem());
            if (sysbusBusIds.isEmpty()) {
                log.warn("Subsystem '{}' resolved to 0 buses", d.getSystem());
                continue;
            }

            String type = d.getType().toUpperCase();
            switch (type) {
                case "BRANCHES", "BREAKERS" ->
                    // internal branches: both terminals inside the system
                    collectInternalBranches(sysbusBusIds, result.thermalBranchIds(), type.equals("BREAKERS"));

                case "TIES" ->
                    // tie branches: exactly one terminal inside the system
                    collectTieBranches(sysbusBusIds, result.tieBranchIds());

                default ->
                    log.warn("Unknown flow directive type: {}", type);
            }
        }
    }

    /** Both from-bus AND to-bus must be inside {@code sysIds}. */
    private void collectInternalBranches(Set<String> sysIds, Set<String> out, boolean breakersOnly) {
        for (AclfBranch bra : net.getBranchList()) {
            if (!bra.isActive()) continue;
            if (breakersOnly && bra.getBranchCode() != AclfBranchCode.BREAKER) continue;
            if (sysIds.contains(bra.getFromBus().getId())
                    && sysIds.contains(bra.getToBus().getId())) {
                out.add(bra.getId());
            }
        }
    }

    /** Exactly one of from-bus / to-bus is inside {@code sysIds}. */
    private void collectTieBranches(Set<String> sysIds, Set<String> out) {
        for (AclfBranch bra : net.getBranchList()) {
            if (!bra.isActive()) continue;
            boolean fromIn = sysIds.contains(bra.getFromBus().getId());
            boolean toIn   = sysIds.contains(bra.getToBus().getId());
            if (fromIn ^ toIn) {          // XOR: exactly one end inside
                out.add(bra.getId());
            }
        }
    }

    // -----------------------------------------------------------------------
    // Voltage directives
    // -----------------------------------------------------------------------

    private void resolveVoltageDirectives(List<MonVoltageDirective> directives,
                                          MonitoredElements result) {
        for (MonVoltageDirective d : directives) {
            if ("SYSTEM".equalsIgnoreCase(d.getScope())) {
                // add every bus that belongs to this subsystem
                Set<String> busIds = subFilter.getBusIds(net, d.getSystem());
                busIds.forEach(busId -> result.addVoltageRange(busId, d));

            } else if ("BUS".equalsIgnoreCase(d.getScope())) {
                var bus = findBus(d.getBusNum());
                if (bus != null && bus.isActive()) result.addVoltageRange(bus.getId(), d);
            }
        }
    }

    // -----------------------------------------------------------------------
    // Interface branch resolution
    // -----------------------------------------------------------------------

    private void resolveInterfaces(List<MonInterface> interfaces,
                                   MonitoredElements result) {
        for (MonInterface iface : interfaces) {
            Set<String> resolved = new LinkedHashSet<>();
            var members = new LinkedHashSet<MonitoredElements.InterfaceMember>();
            var unresolved = new ArrayList<String>();

            for (MonBranchEntry entry : iface.getBranches()) {
                AclfBranch branch = resolveBranch(entry);
                if (branch != null) {
                    resolved.add(branch.getId());
                    members.add(new MonitoredElements.InterfaceMember(branch.getId(),
                            branch.getFromBus() == findBus(entry.getFromBusNum())));
                } else {
                    String member = describe(entry);
                    unresolved.add(member);
                    log.warn("Interface '{}': branch {} not found", iface.getId(), member);
                }
            }
            result.interfaceBranchIds().put(iface.getId(), resolved);
            result.addInterface(iface.getId(), new MonitoredElements.InterfaceDefinition(
                    iface.getRatingMW(), List.copyOf(members), unresolved.isEmpty() && !members.isEmpty(), unresolved));
        }
    }

    private AclfBranch findThreeWindingMember(MonBranchEntry entry) {
        Set<Long> terminals = new LinkedHashSet<>();
        terminals.add((long) entry.getFromBusNum());
        terminals.add((long) entry.getToBusNum());
        terminals.add(entry.getThirdBusNum().longValue());
        if (terminals.size() != 3) return null;
        for (var branch : net.getSpecialBranchList()) {
            if (!(branch instanceof Aclf3WBranch transformer)
                    || !entry.getCkt().equals(transformer.getCircuitNumber())) continue;
            long from = transformer.getFromBus().getNumber();
            long to = transformer.getToBus().getNumber();
            long third = transformer.getTertiaryBus().getNumber();
            if (!terminals.containsAll(List.of(from, to, third))) continue;
            if (from == entry.getFromBusNum()) return transformer.getFromAclfBranch();
            if (to == entry.getFromBusNum()) return transformer.getToAclfBranch();
            return transformer.getTertAclfBranch();
        }
        return null;
    }

    /**
     * Looks up a network branch by from/to bus number and circuit ID.
     * Checks both orientations (from->to and to->from) because PSS/E may store
     * the branch in either direction.
     *
     * @return the network branch, or {@code null} if not found
     */
    private AclfBranch findBranch(int fromNum, int toNum, String ckt) {
        var from = findBus(fromNum);
        var to = findBus(toNum);
        if (from == null || to == null) return null;
        var branch = net.getBranch(from.getId(), to.getId(), ckt);
        if (branch == null) branch = net.getBranch(to.getId(), from.getId(), ckt);
        return branch;
    }
}
