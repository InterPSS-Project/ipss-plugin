package org.interpss.fadapter.psse;

import java.util.ArrayList;
import java.util.List;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.engine.FamilyDStab;
import com.interpss.dstab.engine.InitialGovernorTravelCaps;
import com.interpss.dstab.engine.NetworkIteration;
import com.interpss.dstab.engine.NetworkSolver;
import com.interpss.dstab.mach.Machine;
import static org.interpss.fadapter.psse.PsseGovernorBsgProcessor.*;

/** Explicit physical-engine preparation. Registered governor policy is replayed
 * after final family receiving, without retained-controller position or setters. */
public final class PsseFamilyDStabFactory {
    private PsseFamilyDStabFactory() { }
    public record Prepared(FamilyDStab engine,List<Entry> governorPolicyReport) {
        public Prepared { governorPolicyReport=List.copyOf(governorPolicyReport); }
        /** Non-applied targets remain visible; this is not whole-case qualification. */
        public List<Entry> unappliedGovernorPolicy() {
            return governorPolicyReport.stream().filter(e->switch(e.status()) {
                case MISSING_TARGET,INACTIVE_TARGET,UNSUPPORTED_MODEL,ERROR -> true;
                default -> false;
            }).toList();
        }
    }
    public static final class PolicyException extends IllegalStateException {
        private final List<Entry> report;
        private PolicyException(List<Entry> report) {
            super("Physical engine governor policy rejected; inspect source-located report");this.report=List.copyOf(report);
        }
        public List<Entry> report() { return report; }
    }

    public static Prepared prepare(BaseDStabNetwork<?,?> network,NetworkSolver.Backend backend,
            double step,NetworkIteration iteration,List<Entry> registered) {
        return prepare(network,backend,step,iteration,registered,
                com.interpss.dstab.engine.EngineMeasurementSelection.none(),
                com.interpss.dstab.engine.EngineFaultSelection.none());
    }
    /** Independent observation and fault capabilities; imported governor policy
     * follows the same post-receiving replay as the existing overload. */
    public static Prepared prepare(BaseDStabNetwork<?,?> network,NetworkSolver.Backend backend,
            double step,NetworkIteration iteration,List<Entry> registered,
            com.interpss.dstab.engine.EngineMeasurementSelection measurements,
            com.interpss.dstab.engine.EngineFaultSelection faults) {
        return prepare(network,backend,step,iteration,registered,measurements,faults,
                com.interpss.dstab.engine.PhysicalModelPolicies.retained());
    }
    /** Selected physical policies are explicit and retain registered-policy replay. */
    public static Prepared prepare(BaseDStabNetwork<?,?> network,NetworkSolver.Backend backend,
            double step,NetworkIteration iteration,List<Entry> registered,
            com.interpss.dstab.engine.EngineMeasurementSelection measurements,
            com.interpss.dstab.engine.EngineFaultSelection faults,
            com.interpss.dstab.engine.PhysicalModelPolicies physicalPolicies) {
        return prepare(network,backend,step,iteration,registered,measurements,faults,physicalPolicies,
                com.interpss.dstab.engine.LccElectricalPolicy.RETAIN_EXISTING_OWNERS);
    }

    /** Explicit LCC electrical ownership for this preparation only. The selected
     * Core model validates its own operating domain before time can advance. */
    public static Prepared prepare(BaseDStabNetwork<?,?> network,NetworkSolver.Backend backend,
            double step,NetworkIteration iteration,List<Entry> registered,
            com.interpss.dstab.engine.EngineMeasurementSelection measurements,
            com.interpss.dstab.engine.EngineFaultSelection faults,
            com.interpss.dstab.engine.PhysicalModelPolicies physicalPolicies,
            com.interpss.dstab.engine.LccElectricalPolicy lccPolicy) {
        var policy=List.copyOf(registered);
        var engine=new FamilyDStab(network,backend,step,iteration,16,
                com.interpss.dstab.controller.equation.FamilyNumerics.ordinary(),
                java.util.Objects.requireNonNull(lccPolicy,"lccPolicy"),
                physicalPolicies,com.interpss.dstab.engine.TerminalStatusSelection.none(),measurements,faults);
        if(policy.isEmpty())return new Prepared(engine,List.of());
        var plan=resolve(network,policy);
        var report=plan.report();var indices=plan.indices();var requests=plan.requests();
        List<InitialGovernorTravelCaps.Outcome> outcomes;
        try { outcomes=engine.applyInitialGovernorTravelPolicy(requests); }
        catch(RuntimeException failure) {throw rejected(report,indices,"Physical initial policy failed: "+failure.getMessage());}
        return new Prepared(engine,finish(plan,outcomes));
    }

    /** Receiving and policy replay only. No simulator or event authority escapes. */
    public record Checked(FamilyDStab.InitialPoint point,List<Entry> governorPolicyReport) {
        public Checked { governorPolicyReport=List.copyOf(governorPolicyReport); }
    }

    public static Checked checkInitialPoint(BaseDStabNetwork<?,?> network,NetworkSolver.Backend backend,
            double step,NetworkIteration iteration,List<Entry> registered,
            com.interpss.dstab.engine.PhysicalModelPolicies physicalPolicies,
            com.interpss.dstab.engine.LccElectricalPolicy lccPolicy) {
        var plan=resolve(network,List.copyOf(registered));
        var checked=FamilyDStab.checkInitialPoint(network,backend,step,iteration,lccPolicy,physicalPolicies,plan.requests());
        return new Checked(checked.point(),finish(plan,checked.outcomes()));
    }

    private record Resolution(ArrayList<Entry> report,List<InitialGovernorTravelCaps.Request> requests,
            List<Integer> indices) { }

    private static Resolution resolve(BaseDStabNetwork<?,?> network,List<Entry> policy) {
        var report=new ArrayList<Entry>();var requests=new ArrayList<InitialGovernorTravelCaps.Request>();var indices=new ArrayList<Integer>();
        for(var entry:policy) {
            var row=entry.resolvedTo(null);
            if(row.code()<0||row.code()>2) {report.add(row.outcome(Status.ERROR,"",null,null,null,"Invalid registered governor code"));continue;}
            if(row.code()==0) {report.add(row.outcome(Status.NORMAL,"",null,null,null,"Code 0: normal governor operation, no change"));continue;}
            var bus=network.getDStabBus(row.generator().busId());
            var gen=bus==null?null:bus.getContributeGen(row.generator().generatorId());
            // Match the retained resolver: exact IDs win. Case fallback counts
            // inactive/no-host candidates too, avoiding a different physical target.
            if(gen==null&&bus!=null) {
                String requested=row.generator().generatorId();var matches=bus.getContributeGenList().stream().filter(g->requested.equalsIgnoreCase(g.getId())).toList();
                if(matches.size()>1) {report.add(row.outcome(Status.ERROR,"",null,null,null,"Ambiguous case-insensitive generator ID '"+requested+"'; candidates="+matches.stream().map(g->g.getId()).sorted().toList()));continue;}
                if(matches.size()==1)gen=matches.getFirst();
            }
            if(gen==null) {report.add(row.outcome(Status.MISSING_TARGET,"",null,null,null,"Generator target absent"));continue;}
            row=row.resolvedTo(gen.getId());
            if(!bus.isActive()||!gen.isActive()) {report.add(row.outcome(Status.INACTIVE_TARGET,"",null,null,null,"Bus/generator inactive"));continue;}
            var device=((com.interpss.dstab.DStabGen)gen).getDynamicGenDevice();
            if(!(device instanceof Machine machine)||machine.getGovernor()==null) {report.add(row.outcome(Status.UNSUPPORTED_MODEL,"",null,null,null,"No synchronous machine/governor host"));continue;}
            var governor=machine.getGovernor();String model=governor.getName();
            if(!machine.isActive()||!governor.isActive()||governor.getMachine()==null
                    ||!governor.getMachine().isActive()||!governor.getMachine().getDStabBus().isActive()||!governor.getMachine().getParentGen().isActive()) {
                report.add(row.outcome(Status.INACTIVE_TARGET,model,null,null,null,"Machine/governor owner inactive"));continue;
            }
            indices.add(report.size());requests.add(new InitialGovernorTravelCaps.Request(machine.getId(),row.code()));
            report.add(row.outcome(Status.REGISTERED,model,null,null,null,"Physical target resolved; no retained state sampled"));
        }
        if(report.stream().anyMatch(e->e.status()==Status.ERROR))throw rejected(report,indices,"Batch not applied because an entry is invalid");
        return new Resolution(report,requests,indices);
    }

    private static List<Entry> finish(Resolution plan,List<InitialGovernorTravelCaps.Outcome> outcomes) {
        var report=plan.report();var indices=plan.indices();
        if(outcomes.size()!=indices.size())throw rejected(report,indices,"Physical initial policy result cardinality mismatch");
        for(int k=0;k<outcomes.size();k++) {
            int index=indices.get(k);var row=report.get(index);var result=outcomes.get(k);
            report.set(index,row.outcome(Status.valueOf(result.status().name()),row.model(),result.position(),result.previousMaximum(),result.maximum(),result.detail()));
        }
        if(report.stream().anyMatch(e->e.status()==Status.ERROR))throw new PolicyException(report);
        return report;
    }
    private static PolicyException rejected(ArrayList<Entry> report,List<Integer> candidates,String detail) {
        for(int index:candidates) {var row=report.get(index);report.set(index,row.outcome(Status.ERROR,row.model(),null,null,null,detail));}
        return new PolicyException(report);
    }
}
