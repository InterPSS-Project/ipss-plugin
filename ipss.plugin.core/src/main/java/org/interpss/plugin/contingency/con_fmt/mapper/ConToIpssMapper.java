package org.interpss.plugin.contingency.con_fmt.mapper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.interpss.plugin.contingency.con_fmt.ConContainer;
import org.interpss.plugin.contingency.con_fmt.bean.ConBranchAction;
import org.interpss.plugin.contingency.con_fmt.bean.ConBranchEvent;
import org.interpss.plugin.contingency.con_fmt.bean.ConBusEvent;
import org.interpss.plugin.contingency.con_fmt.bean.ConCase;
import org.interpss.plugin.contingency.con_fmt.bean.ConEquipAction;
import org.interpss.plugin.contingency.con_fmt.bean.ConEquipEvent;
import org.interpss.plugin.contingency.con_fmt.bean.ConEquipType;
import com.interpss.core.contingency.definition.ContingencyAction;
import com.interpss.core.contingency.definition.ContingencyActionType;
import com.interpss.core.contingency.definition.ContingencyDefinition;
import com.interpss.core.contingency.definition.ContingencyObjectType;
import org.interpss.plugin.contingency.util.ContingencyDefinitionAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.interpss.common.util.NetUtilFunc.ToBranchId;
import com.interpss.core.AclfContingencyObjectFactory;
import com.interpss.core.aclf.Aclf3WBranch;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.aclf.BaseAclfNetwork;
import com.interpss.core.contingency.ContingencyBranchOutageType;
import com.interpss.core.contingency.ContingencyBusDeviceType;
import com.interpss.core.contingency.aclf.AclfBranchOutage;
import com.interpss.core.contingency.aclf.AclfMultiOutage;
import com.interpss.core.contingency.aclf.AclfBusChange;
import com.interpss.core.aclf.hvdc.HvdcLine2T;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
import com.interpss.core.net.Branch;

/**
 * Maps a parsed {@link ConContainer} to a list of InterPSS
 * {@link AclfMultiOutage} objects, one per {@link ConCase}.
 *
 * <h3>Mapping rules</h3>
 * <ol>
 *   <li><b>{@code DISCONNECT BUS n}</b> — records a bus trip for the
 *       outage executor to apply to the bus and its incident branches.</li>
 *   <li><b>{@code DISCONNECT BRANCH FROM i TO j CKT c}</b> and
 *       <b>{@code OPEN / TRIP LINE}</b> — creates an
 *       {@link AclfContingencyObjectFactory#createAclfBranchOutage(AclfBranch, ContingencyBranchOutageType) AclfBranchOutage}
 *       with outage type {@code OPEN}.</li>
 *   <li><b>{@code CLOSE BRANCH FROM i TO j CKT c}</b> — creates an
 *       {@code AclfBranchOutage} with outage type {@code CLOSE}.</li>
 *   <li><b>{@code DISCONNECT/CLOSE BRANCH 3W}</b> and
 *       <b>{@code DISCONNECT THREEWINDING}</b> — looks up the matching
 *       {@link Aclf3WBranch} in {@code net.getSpecialBranchList()} by
 *       matching all three bus numbers, then creates an
 *       {@link AclfContingencyObjectFactory#createAclfXfr3WOutage(Aclf3WBranch) AclfXfr3WOutage}.</li>
 * </ol>
 *
 * <p>Cases where no network element can be resolved are skipped with a WARN
 * log message; they do not prevent other contingencies from being mapped.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * ConContainer con     = new ConFileParser().parse(Paths.get("input.con"));
 * ConToIpssMapper mapper = new ConToIpssMapper(net);
 * List<AclfMultiOutage> outages = mapper.map(con);
 * }</pre>
 */
public class ConToIpssMapper {

    private static final Logger log = LoggerFactory.getLogger(ConToIpssMapper.class);

    private final BaseAclfNetwork<?, ?> net;

    public ConToIpssMapper(BaseAclfNetwork<?, ?> net) {
        this.net = net;
    }

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Maps all cases in the container to {@link AclfMultiOutage} objects.
     *
     * @param container the parsed {@code .con} container
     * @return list of multi-outage objects in the same order as the source cases;
     *         cases with no resolved events are included as empty outages
     */
    public List<AclfMultiOutage> map(ConContainer container) {
        List<AclfMultiOutage> result = new ArrayList<>();
        for (ConCase cas : container.getCases()) {
            AclfMultiOutage outage = mapCase(cas);
            result.add(outage);
        }
        log.info("Mapped {} contingency cases to AclfMultiOutage objects", result.size());
        return result;
    }

    public List<ContingencyDefinition> mapDefinitions(ConContainer container) {
        List<ContingencyDefinition> result = new ArrayList<>();
        for (ConCase cas : container.getCases()) {
            result.add(mapCaseDefinition(cas));
        }
        log.info("Mapped {} contingency cases to grouped definitions", result.size());
        return result;
    }

    /**
     * Maps a single {@link ConCase} to an {@link AclfMultiOutage}.
     *
     * @param cas the contingency case to map
     * @return the corresponding multi-outage object (may have zero outage items
     *         if no network elements could be resolved)
     */
    public AclfMultiOutage mapCase(ConCase cas) {
        return mapCase(cas, false);
    }

    /** Require a complete outage and use the last operation on each physical branch. */
    public AclfMultiOutage mapCase(ConCase cas, boolean strict) {
        AclfMultiOutage multiOutage = AclfContingencyObjectFactory.createAclfMultiOutage(cas.getLabel());

        // A repeated trip after a CLOSE must take effect at its last position.
        record TopologyAction(int position, Runnable map) {}
        var actions = new java.util.LinkedHashMap<String, TopologyAction>();
        boolean hasClose = cas.getBranchEvents().stream().anyMatch(e -> e.getAction() == ConBranchAction.CLOSE);
        for (var event : cas.getBusEvents()) {
            actions.put("bus|" + event.getBusNum(), new TopologyAction(hasClose ? event.sourceOrder() : 0,
                    () -> mapBusDisconnect(event, multiOutage, cas.getLabel())));
        }
        for (var event : cas.getBranchEvents()) {
            String key = strict ? branchIdentity(event) : buildBranchEventKey(event);
            actions.put(key, new TopologyAction(event.sourceOrder(),
                    () -> mapBranchEvent(event, multiOutage, cas.getLabel())));
        }
        actions.values().stream().sorted(java.util.Comparator.comparingInt(TopologyAction::position))
                .forEachOrdered(action -> action.map().run());

        // ---- equipment events (machine/load/shunt outages) ----
        Set<String> mappedEquipEventKeys = new HashSet<>();
        for (ConEquipEvent ee : cas.getEquipEvents()) {
            String eventKey = buildEquipEventKey(ee);
            if (!mappedEquipEventKeys.add(eventKey)) {
                log.warn("Contingency '{}': duplicate equipment event skipped: {}", cas.getLabel(), eventKey);
                continue;
            }
            mapEquipEvent(ee, multiOutage, cas.getLabel());
        }

        for (var change : cas.getBusModEvents()) {
            var bus = requireBus(change.getBusNum(), cas.getLabel());
            multiOutage.getOutageEquips().add(new AclfBusChange(bus,
                    AclfBusChange.Quantity.valueOf(change.getAttribute()),
                    AclfBusChange.Operation.valueOf(change.getAction().name()),
                    change.getValue(), AclfBusChange.Unit.valueOf(change.getUnit())));
        }
        for (var move : cas.getEquipMoveEvents()) {
            if (!"PERCENT".equals(move.getUnit()) || !"LOAD".equals(move.getLoadType()))
                throw new IllegalArgumentException(cas.getLabel() + ": unsupported transfer " + move);
            var from = requireBus(move.getFromBusNum(), cas.getLabel());
            var to = requireBus(move.getToBusNum(), cas.getLabel());
            multiOutage.getOutageEquips().add(AclfBusChange.moveLoad(from, to.getId(), move.getValue()));
        }
        if (strict) {
            int expected = actions.size() + mappedEquipEventKeys.size()
                    + cas.getBusModEvents().size() + cas.getEquipMoveEvents().size();
            var items = multiOutage.getOutageEquips();
            if (expected == 0 || items.size() != expected || items.stream().anyMatch(item -> item.getOutageEquip() == null)) {
                throw new IllegalArgumentException(cas.getLabel() + " has empty or unresolved outage actions");
            }
        }
        return multiOutage;
    }

    public ContingencyDefinition mapCaseDefinition(ConCase cas) {
        ContingencyDefinition definition = new ContingencyDefinition(cas.getLabel());
        if (cas.getCategory() != null && !cas.getCategory().isBlank()) {
            definition.metadata.put("category", cas.getCategory());
        }
        if (cas.getComment() != null && !cas.getComment().isBlank()) {
            definition.metadata.put("comment", cas.getComment());
        }

        if (!cas.getBusEvents().isEmpty()
                || !cas.getEquipEvents().isEmpty()
                || !cas.getBusModEvents().isEmpty()
                || !cas.getEquipMoveEvents().isEmpty()) {
            log.warn("Contingency '{}': grouped definitions currently support branch-open actions only",
                    cas.getLabel());
        }

        Set<String> mappedBranchEventKeys = new HashSet<>();
        for (ConBranchEvent event : cas.getBranchEvents()) {
            String eventKey = buildBranchEventKey(event);
            if (!mappedBranchEventKeys.add(eventKey)) {
                log.warn("Contingency '{}': duplicate branch definition skipped: {}",
                        cas.getLabel(), eventKey);
                continue;
            }
            mapBranchEventDefinition(event, definition, cas.getLabel());
        }
        return definition;
    }

    private void mapBranchEventDefinition(
            ConBranchEvent event,
            ContingencyDefinition target,
            String caseLabel) {
        if (event.getAction() != ConBranchAction.DISCONNECT) {
            log.warn("Contingency '{}': grouped definition skipped unsupported branch action {}",
                    caseLabel, event.getAction());
            return;
        }
        if (event.isThreeWinding()) {
            log.warn("Contingency '{}': grouped definition skipped unsupported 3W branch event {}",
                    caseLabel, event);
            return;
        }

        AclfBranch branch = findBranchByBusNumbers(
                event.getFromBusNum(), event.getToBusNum(), event.getCkt());
        if (branch == null) {
            log.warn("Contingency '{}': branch FROM {} TO {} CKT {} not found",
                    caseLabel, event.getFromBusNum(), event.getToBusNum(), event.getCkt());
            return;
        }

        ContingencyAction action = new ContingencyAction(
                ContingencyObjectType.BRANCH,
                ContingencyActionType.OPEN,
                branch.getId());
        action.metadata.put(
                ContingencyDefinitionAdapter.METADATA_FROM_BUS,
                branch.getFromBus().getId());
        action.metadata.put(
                ContingencyDefinitionAdapter.METADATA_TO_BUS,
                branch.getToBus().getId());
        action.metadata.put(ContingencyDefinitionAdapter.METADATA_CIRCUIT, event.getCkt());
        target.addAction(action);
    }

    private String buildBranchEventKey(ConBranchEvent event) {
        return event.getAction() + "|" + branchIdentity(event);
    }

    private String branchIdentity(ConBranchEvent event) {
        if (event.isThreeWinding()) {
            int[] buses = new int[] { event.getFromBusNum(), event.getToBusNum(), event.getThirdBusNum() };
            java.util.Arrays.sort(buses);
            return "3W|" + buses[0] + "|" + buses[1] + "|" + buses[2] + "|" + event.getCkt();
        }

        int busA = event.getFromBusNum();
        int busB = event.getToBusNum();
        int from = Math.min(busA, busB);
        int to = Math.max(busA, busB);
        return "2T|" + from + "|" + to + "|" + event.getCkt();
    }

    private String buildEquipEventKey(ConEquipEvent event) {
        String equipId = event.getEquipId() != null ? event.getEquipId().trim() : "";
        if (event.getEquipType() == ConEquipType.SWSHUNT && equipId.isEmpty()) {
            equipId = "1";
        }
        return event.getAction() + "|" + event.getEquipType() + "|" + equipId + "|" + event.getBusNum();
    }

    // -----------------------------------------------------------------------
    // Bus disconnect
    // -----------------------------------------------------------------------

    private void mapBusDisconnect(ConBusEvent event, AclfMultiOutage target, String caseLabel) {
        AclfBus bus = findBusByNumber(event.getBusNum());
        if (bus == null) {
            log.warn("Contingency '{}': bus {} not found in network", caseLabel, event.getBusNum());
            return;
        }
        target.getOutageEquips().add(AclfContingencyObjectFactory.createBusOutage(bus));
    }

    // -----------------------------------------------------------------------
    // Branch / transformer events
    // -----------------------------------------------------------------------

    private void mapBranchEvent(ConBranchEvent event, AclfMultiOutage target, String caseLabel) {
        switch (event.getAction()) {
            case DISCONNECT -> {
                if (event.isThreeWinding())
                    map3WBranchOutage(event, target, caseLabel, ContingencyBranchOutageType.OPEN);
                else
                    mapTwoTerminalBranchOutage(event, target, caseLabel, ContingencyBranchOutageType.OPEN);
            }
            case CLOSE -> {
                if (event.isThreeWinding())
                    map3WBranchOutage(event, target, caseLabel, ContingencyBranchOutageType.CLOSE);
                else
                    mapTwoTerminalBranchOutage(event, target, caseLabel, ContingencyBranchOutageType.CLOSE);
            }
            case DISCONNECT_3W_WINDING ->
            		// TODO: this might be disconnecting a single winding instead of the whole 3W transformer; 
            		// future enhancement: support single-winding outages when the source data and contingency 
            		// object model support it
                    map3WBranchOutage(event, target, caseLabel, ContingencyBranchOutageType.OPEN);
            default ->
                    log.warn("Contingency '{}': unhandled branch action {}", caseLabel, event.getAction());
        }
    }

    private AclfBus requireBus(int number, String label) {
        var bus = findBusByNumber(number);
        if (bus == null) throw new IllegalArgumentException(label + ": missing bus " + number);
        return bus;
    }

    @SuppressWarnings("unchecked")
    private void blockDc(String id, AclfMultiOutage target, String label) {
        // Replay copies retain the circuit number even when the RAW name is absent.
        HvdcLine2TLCC<?> match = null;
        for (var branch : net.getSpecialBranchList()) {
            if (!(branch instanceof HvdcLine2TLCC<?> line)) continue;
            if (id.equals(line.getId()) || (line.getName() != null && id.equals(line.getName().trim()))) {
                match = line;
                break;
            }
            if (id.equals(line.getCircuitNumber())) {
                if (match != null) throw new IllegalArgumentException(label + ": ambiguous DC line " + id);
                match = line;
            }
        }
        if (match == null) throw new IllegalArgumentException(label + ": missing two-terminal DC line " + id);
        target.getOutageEquips().add(AclfContingencyObjectFactory.createAclfHvdc2TOutage(
                (HvdcLine2T<AclfBus>) match, ContingencyBranchOutageType.OPEN));
    }

    private void mapEquipEvent(ConEquipEvent event, AclfMultiOutage target, String caseLabel) {
        if (event.getAction() == ConEquipAction.BLOCK && event.getEquipType() == ConEquipType.DC_LINE) {
            blockDc(event.getEquipId(), target, caseLabel);
            return;
        }
        if (event.getAction() != ConEquipAction.REMOVE) {
            log.warn("Contingency '{}': equip action {} not mapped yet", caseLabel, event.getAction());
            return;
        }

        AclfBus bus = findBusByNumber(event.getBusNum());
        if (bus == null) {
            log.warn("Contingency '{}': equip event bus {} not found in network", caseLabel, event.getBusNum());
            return;
        }

        String equipId = event.getEquipId() != null ? event.getEquipId().trim() : "";
        if (event.getEquipType() == ConEquipType.SWSHUNT && equipId.isEmpty()) {
            equipId = "1";
        }

        if (equipId.isEmpty() && (event.getEquipType() == ConEquipType.MACHINE
            || event.getEquipType() == ConEquipType.LOAD)) {
            log.warn("Contingency '{}': equip type {} at bus {} has blank id; event skipped",
                caseLabel, event.getEquipType(), event.getBusNum());
            return;
        }

        switch (event.getEquipType()) {
            case MACHINE -> target.getOutageEquips().add(
                    AclfContingencyObjectFactory.createBusDeviceOutage(
                            bus, ContingencyBusDeviceType.GEN, equipId));
            case LOAD -> target.getOutageEquips().add(
                    AclfContingencyObjectFactory.createBusDeviceOutage(
                            bus, ContingencyBusDeviceType.LOAD, equipId));
            case SHUNT -> target.getOutageEquips().add(AclfBusChange.removeShunt(bus, equipId));
            case SWSHUNT -> target.getOutageEquips().add(
                    AclfContingencyObjectFactory.createBusDeviceOutage(
                            bus, ContingencyBusDeviceType.SWITCHED_SHUNT, equipId));
            default -> log.warn("Contingency '{}': equip type {} not mapped yet", caseLabel, event.getEquipType());
        }
    }

    // ---- two-terminal ----

    private void mapTwoTerminalBranchOutage(ConBranchEvent event, AclfMultiOutage target,
                                            String caseLabel, ContingencyBranchOutageType outageType) {
        AclfBranch branch = findBranchByBusNumbers(
                event.getFromBusNum(), event.getToBusNum(), event.getCkt());

        if (branch == null) {
            log.warn("Contingency '{}': branch FROM {} TO {} CKT {} not found",
                    caseLabel, event.getFromBusNum(), event.getToBusNum(), event.getCkt());
            return;
        }

        if (!addBranchOutageIfAbsent(branch, outageType, target, caseLabel)) {
            return;
        }

        log.debug("Contingency '{}': {} branch {} ({}->{})", caseLabel, outageType,
                branch.getId(), event.getFromBusNum(), event.getToBusNum());
    }

    private boolean addBranchOutageIfAbsent(AclfBranch branch, ContingencyBranchOutageType outageType,
                                            AclfMultiOutage target, String caseLabel) {
        for (Object outageEquip : target.getOutageEquips()) {
            if (!(outageEquip instanceof AclfBranchOutage)) {
                continue;
            }
            AclfBranchOutage existing = (AclfBranchOutage) outageEquip;
            if (existing.getOutageEquip() == null) {
                continue;
            }
            if (existing.getOutageType() == outageType
                    && branch.getId().equals(existing.getOutageEquip().getId())) {
                log.warn("Contingency '{}': duplicate mapped branch outage skipped: {} ({})",
                        caseLabel, branch.getId(), outageType);
                return false;
            }
        }

        target.getOutageEquips().add(
                AclfContingencyObjectFactory.createAclfBranchOutage(branch, outageType));
        return true;
    }

    // ---- three-winding ----

    private void map3WBranchOutage(ConBranchEvent event, AclfMultiOutage target,
                                   String caseLabel, ContingencyBranchOutageType outageType) {
        Aclf3WBranch xfr3W = find3WBranchByBusNumbers(
                event.getFromBusNum(), event.getToBusNum(), event.getThirdBusNum(), event.getCkt());

        if (xfr3W == null) {
            log.warn("Contingency '{}': 3W transformer BUS {} / {} / {} not found",
                    caseLabel, event.getFromBusNum(), event.getToBusNum(), event.getThirdBusNum());
            return;
        }

        var outageObj = AclfContingencyObjectFactory.createAclfXfr3WOutage(xfr3W, outageType);
        // this issue has been fixed.
        // AclfContingencyObjectFactory only creates an OPEN-type Xfr3WOutage;
        // for a CLOSE event we still use the same factory method but note the
        // desired type for awareness. Future enhancement: set CLOSE type when
        // the object supports it.
        /*
        if (outageType == ContingencyBranchOutageType.CLOSE) {
            outageObj.setOutageType(ContingencyBranchOutageType.CLOSE);
            log.debug("Contingency '{}': CLOSE 3W transformer {}", caseLabel, xfr3W.getId());
        } else {
            log.debug("Contingency '{}': DISCONNECT 3W transformer {}", caseLabel, xfr3W.getId());
        }
        */

        target.getOutageEquips().add(outageObj);
    }

    // -----------------------------------------------------------------------
    // Network lookup helpers
    // -----------------------------------------------------------------------

    /**
     * Looks up a bus by PSS/E integer bus number via a lookup ( instead of linear network scan).
     * Returns the bus object (whose {@link AclfBus#getId()} gives the
     * InterPSS String bus ID, e.g. {@code "Bus1001"} or {@code "1001"}
     * depending on how the network was loaded).
     *
     * @return the matching bus, or {@code null} if not found
     */
    private AclfBus findBusByNumber(int busNum) {
    	// PSS/E busid = "Bus"+busNum in InterPSS implementation.
		return net.getBus("Bus" + busNum) instanceof AclfBus bus ? bus : null;
    	/*
        for (AclfBus bus : net.getBusList()) {
            if ((int) bus.getNumber() == busNum) {
                return bus;
            }
        }
        return null;
        */
    }

    /**
     * Looks up a two-terminal branch using the InterPSS branch ID
     * ({@code "fromBusId->toBusId(ckt)"}) derived from the resolved bus objects.
     * Both orientations (A→B and B→A) are tried.
     *
     * @return the matching branch, or {@code null} if not found
     */
    private AclfBranch findBranchByBusNumbers(int fromNum, int toNum, String ckt) {
        AclfBus fromBus = findBusByNumber(fromNum);
        AclfBus toBus   = findBusByNumber(toNum);
        if (fromBus == null || toBus == null) return null;
        AclfBranch bra = net.getBranch(ToBranchId.f(fromBus.getId(), toBus.getId(), ckt));
        if (bra == null)
            bra = net.getBranch(ToBranchId.f(toBus.getId(), fromBus.getId(), ckt)); // reversed
        return bra;
    }

    /**
     * Finds a three-winding transformer by its three bus numbers in any order.
     *
     * <p>In InterPSS the 3W transformer is accessed via
     * {@link AclfNetwork#getSpecialBranchList()}. Each {@link Aclf3WBranch} has:
     * <ul>
     *   <li>{@code getFromBus()} → primary from-bus</li>
     *   <li>{@code getToBus()}   → primary to-bus</li>
     *   <li>{@code getFromAclfBranch().getFromBus()} → secondary from-bus</li>
     *   <li>{@code getTertAclfBranch().getFromBus()} → tertiary from-bus</li>
     * </ul>
     *
     * @param busA first bus number
     * @param busB second bus number
     * @param busC third bus number (0 if unknown — not matched against network)
     * @return the matching {@link Aclf3WBranch}, or {@code null} if not found
     */
    private Aclf3WBranch find3WBranchByBusNumbers(int busA, int busB, int busC, String circuit) {
        for (Branch bra : net.getSpecialBranchList()) {
            if (!(bra instanceof Aclf3WBranch)) continue;
            Aclf3WBranch w3 = (Aclf3WBranch) bra;
            if (!circuit.equals(w3.getCircuitNumber())) continue;

            String idA = (findBusByNumber(busA) != null) ? findBusByNumber(busA).getId() : null;
            String idB = (findBusByNumber(busB) != null) ? findBusByNumber(busB).getId() : null;
            AclfBus bc = busC != 0 ? findBusByNumber(busC) : null;
            String idC = bc != null ? bc.getId() : null;
            if (idA == null || idB == null) continue;

            // Build a set of the 3W bus IDs and check whether the event buses match
            java.util.Set<String> netBuses = new java.util.HashSet<>();
            netBuses.add(w3.getFromBus().getId());
            netBuses.add(w3.getToBus().getId());
            netBuses.add(w3.getTertiaryBus().getId());

            java.util.Set<String> evtBuses = new java.util.HashSet<>();
            evtBuses.add(idA);
            evtBuses.add(idB);
            if (idC != null) evtBuses.add(idC);

            if (netBuses.containsAll(evtBuses) && evtBuses.containsAll(netBuses)) {
                return w3;
            }
        }
        return null;
    }
}
