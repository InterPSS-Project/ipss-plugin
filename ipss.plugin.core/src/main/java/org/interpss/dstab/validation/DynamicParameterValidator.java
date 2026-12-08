package org.interpss.dstab.validation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToIntFunction;

import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.EConstMachine;
import com.interpss.dstab.mach.SalientPoleMachine;
import com.interpss.dstab.mach.RoundRotorMachine;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1Exciter;
import com.interpss.dstab.controller.exc.ieee1981st1.IEEE1981ST1ExciterData;
import com.interpss.dstab.controller.exc.ieee1981st1.Ieee1981St1Models;
import com.interpss.dstab.controller.pss.ieee1992pss2a.Ieee1992PSS2AStabilizer;
import com.interpss.dstab.controller.gov.tgov1.PsseTGov1SteamTurGovernor;
import com.interpss.dstab.controller.gov.tgov1.Tgov1Models;
import com.interpss.dstab.controller.gov.wesgov.WesgovdModels;
import com.interpss.dstab.controller.gov.hygov2.Hygov2dModels;
import com.interpss.dstab.controller.gov.hygov2.PsseHygov2dGovernor;
import com.interpss.dstab.controller.gov.wesgov.PsseWesgovdGovernor;
import com.interpss.dstab.controller.gov.hygov.PsseHygovGovernor;
import com.interpss.dstab.controller.gov.ggov1.PsseGgov1Governor;
import com.interpss.dstab.controller.exc.ieee2005st4b.IEEE2005ST4BExciter;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieee1968Type1Exciter;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.IeeeSteamTCDRGovernor;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.TcdrModels;
import com.interpss.dstab.controller.gov.ieesgo.IeesgoModels;
import com.interpss.dstab.controller.gov.ieesgo.PsseIEESGOSteamTurGovernor;
import com.interpss.dstab.renewable.Regca1Model;

/**
 * Non-mutating, pre-initialization checks for selected machine/controller families.
 * Time-step warnings screen individual poles; they do not certify coupled stability.
 * Uncovered devices remain explicit in the report and retain their own validation.
 */
public final class DynamicParameterValidator {
    private DynamicParameterValidator() { }
    public enum Severity { ERROR, WARNING, INFO }
    public record Issue(Severity severity, String owner, String model, String parameter,
            double value, double effectiveStepSeconds, boolean initiallyActive, String message) { }
    public record Report(List<Issue> issues, Map<String,Integer> checkedModels,
            Map<String,Integer> uncoveredModels) {
        public Report {
            issues=List.copyOf(issues);
            checkedModels=java.util.Collections.unmodifiableMap(new TreeMap<>(checkedModels));
            uncoveredModels=java.util.Collections.unmodifiableMap(new TreeMap<>(uncoveredModels));
        }
        public long count(Severity severity) {
            return issues.stream().filter(i->i.severity()==severity).count();
        }
        public void requireNoErrors() {
            if(count(Severity.ERROR)>0)
                throw new IllegalArgumentException("Dynamic parameter validation failed: "+count(Severity.ERROR)
                        +" error(s). "+issues.stream().filter(i->i.severity()==Severity.ERROR).limit(5).toList());
        }
    }

    /** Include attached inactive devices because they may be activated during a run. */
    public static Report validate(BaseDStabNetwork<?,?> network, double networkStep,
            double minimumTimeStepMultiple, ToIntFunction<Machine> st1Substeps) {
        if(!Double.isFinite(networkStep)||networkStep<=0
                ||!Double.isFinite(minimumTimeStepMultiple)||minimumTimeStepMultiple<=0)
            throw new IllegalArgumentException("Validation step and time-constant multiple must be finite and positive");
        java.util.Objects.requireNonNull(network);
        java.util.Objects.requireNonNull(st1Substeps);
        var issues=new ArrayList<Issue>();
        var checked=new TreeMap<String,Integer>();
        var uncovered=new TreeMap<String,Integer>();
        var seen=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Object,Boolean>());
        for(var bus:network.getBusList()) {
            if (bus.getInfoOnlyDynModel() instanceof com.interpss.dstab.dynLoad.impl.Cmldblu1Model composite
                    && seen.add(composite)) {
                var data=composite.getData();
                for (int motor=0; motor<3; motor++) {
                    double total=data.value(49+20*motor)+data.value(54+20*motor);
                    if (total>1) issues.add(new Issue(Severity.WARNING,bus.getId(),"CMLDBLU1",
                            "Motor"+(char)('A'+motor)+".Ftr1+Ftr2",total,networkStep,
                            bus.isActive()&&composite.isActive()&&data.value(18+motor)>0,
                            "Overlapping UV trip fractions exceed unity. Legacy reference behavior can retain a negative "
                            +"accumulator and a physical response different from full disconnection; this profile is "
                            +"not trajectory-qualified. Parameters and protection history are not adjusted."));
                    if(data.value(18+motor)>0)for(int offset=43;offset<=44;offset++) {
                        double seconds=data.value(offset+20*motor);
                        if(seconds>0&&seconds/networkStep<minimumTimeStepMultiple) {
                            String parameter="Motor"+(char)('A'+motor)+(offset==43?".Tpo":".Tppo");
                            issues.add(new Issue(Severity.WARNING,bus.getId(),"CMLDBLU1",
                                    parameter,seconds,networkStep,bus.isActive()&&composite.isActive(),
                                    "Motor time constant is below "+minimumTimeStepMultiple
                                    +" times the network step; review local substeps or a smaller step. "
                                    +"This screens numerical resolution without changing entered data."));
                        }
                    }
                }
                checked.merge("CMLDBLU1.UvOverlap",1,Integer::sum);
                checked.merge("CMLDBLU1.MotorTime",1,Integer::sum);
                uncovered.merge("CMLDBLU1.otherParameters",1,Integer::sum);
            }
            for(var gen:bus.getContributeGenList()) {
                Object device=gen.getDynamicGenDevice();
                if(device==null)continue; // Static/netted generation is handled by network preprocessing.
                seen.add(device);
                if(!(device instanceof Machine m)) {
                    if(device instanceof Regca1Model converter) {
                        checkConverter(converter, bus.isActive()&&gen.isActive()&&converter.isActive(),
                                networkStep, minimumTimeStepMultiple, issues, checked, uncovered);
                        continue;
                    }
                    uncovered.merge(device.getClass().getSimpleName(),1,Integer::sum);continue;
                }
                boolean active=bus.isActive()&&gen.isActive()&&m.isActive();
                var machineCheck=new Check(issues,m.getId(),m instanceof com.interpss.dstab.mach.family.FamilyWt2g1Machine?com.interpss.dstab.mach.model.Wt2g1Machine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyWt1g1Machine?com.interpss.dstab.mach.model.Wt1g1Machine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyCimtr4Machine?com.interpss.dstab.mach.model.Cimtr4Machine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyGentpj1Machine?com.interpss.dstab.mach.model.Gentpj1Machine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyGenqejMachine?com.interpss.dstab.mach.model.GenqejMachine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyGenqecMachine?com.interpss.dstab.mach.model.GenqecMachine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyGensaeMachine?com.interpss.dstab.mach.model.GensaeMachine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyIeeeVcGenrouMachine?com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyIeeeVcSalientMachine?com.interpss.dstab.mach.ieeevc.IeeeVcSalientPoleMachine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilySalientPoleMachine?com.interpss.dstab.mach.impl.SalientPoleMachineImpl.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyIeeeVcGenclsMachine?com.interpss.dstab.mach.ieeevc.IeeeVcEConstMachine.class.getSimpleName():m instanceof com.interpss.dstab.mach.family.FamilyGentraMachine?com.interpss.dstab.mach.model.GentraMachine.class.getSimpleName():m.getClass().getSimpleName(),networkStep,minimumTimeStepMultiple,active);
                if(m instanceof SalientPoleMachine || m instanceof EConstMachine) {
                    checked.merge(machineCheck.model,1,Integer::sum);
                    machineCheck.machine(m);
                } else uncovered.merge(machineCheck.model,1,Integer::sum);
                for(var controller:m.getControllerList()) {
                    boolean st1=isSt1(controller);
                    int count=st1 ? st1Substeps.applyAsInt(m) : 1;
                    if(count<1||count>128)throw new IllegalArgumentException("Local validation substeps must be between 1 and 128");
                    var model=controller instanceof Ieee1981St1Models.Controller?IEEE1981ST1Exciter.class.getSimpleName():controller instanceof TcdrModels.Controller?IeeeSteamTCDRGovernor.class.getSimpleName():controller instanceof IeesgoModels.Controller?PsseIEESGOSteamTurGovernor.class.getSimpleName():controller instanceof Tgov1Models.Controller?PsseTGov1SteamTurGovernor.class.getSimpleName():controller instanceof WesgovdModels.Controller?PsseWesgovdGovernor.class.getSimpleName():controller instanceof Hygov2dModels.Controller?PsseHygov2dGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.gast.GastModels.Controller?com.interpss.dstab.controller.gov.gast.PsseGASTGasTurGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.hygov.HygovModels.Controller?PsseHygovGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tModels.Controller?com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.tgov3.Tgov3dModels.Controller?com.interpss.dstab.controller.gov.tgov3.PsseTgov3dGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.wpidhy.WpidhydModels.Controller?com.interpss.dstab.controller.gov.wpidhy.PsseWpidhydGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.gast2a.Gast2adModels.Controller?com.interpss.dstab.controller.gov.gast2a.PsseGast2adGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.gastwd.GastwddModels.Controller?com.interpss.dstab.controller.gov.gastwd.PsseGastwddGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.weccwshydd.WshyddModels.Controller?com.interpss.dstab.controller.gov.weccwshydd.WshyddGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.weccwshygp.WshygpModels.Controller?com.interpss.dstab.controller.gov.weccwshygp.WshygpGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.hygovr.HygovrModels.Controller?com.interpss.dstab.controller.gov.hygovr.PsseHygovrGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Models.Controller?com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.pidgov.PidgovdModels.Controller?com.interpss.dstab.controller.gov.pidgov.PssePidgovdGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.ieeehydro1981type3.Ieeeg3Models.Controller?com.interpss.dstab.controller.gov.ieeehydro1981type3.Ieee1981Type3HydroGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.h6e.H6eModels.Controller?com.interpss.dstab.controller.gov.h6e.PsseH6eGovernor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.gov.hyg3.Hyg3Models.Controller?com.interpss.dstab.controller.gov.hyg3.PsseHyg3Governor.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee1992pss1a.Pss1aModels.Controller?com.interpss.dstab.controller.pss.ieee1992pss1a.Ieee1992PSS1AStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2016pss3c.Pss3cModels.Controller?com.interpss.dstab.controller.pss.ieee2016pss3c.Ieee2016PSS3CStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2005pss3b.Pss3bModels.Controller?com.interpss.dstab.controller.pss.ieee2005pss3b.Ieee2005PSS3BStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.psssb.PsssbPhysicalController?com.interpss.dstab.controller.pss.psssb.PsssbStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2016pss2c.Pss2cPhysicalController?com.interpss.dstab.controller.pss.ieee2016pss2c.Ieee2016PSS2CStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieeest.IeeestPhysicalController?com.interpss.dstab.controller.pss.ieeest.IeeestStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee1992pss2b.Pss2bPhysicalController?com.interpss.dstab.controller.pss.ieee1992pss2b.Ieee1992PSS2BStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.st2cut.St2cutPhysicalController?com.interpss.dstab.controller.pss.st2cut.St2cutStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.pss5c.Pss5cNativeModels.Controller?com.interpss.dstab.controller.pss.pss5c.Pss5cNativeStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2016pss7c.Pss7cModels.Controller?com.interpss.dstab.controller.pss.ieee2016pss7c.Ieee2016PSS7CStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2016pss6c.Pss6cModels.Controller?com.interpss.dstab.controller.pss.ieee2016pss6c.Ieee2016PSS6CStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2016pss5c.Pss5cTypedModels.Controller?com.interpss.dstab.controller.pss.ieee2016pss5c.Ieee2016PSS5CStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2016pss4c.Pss4cModels.Controller?com.interpss.dstab.controller.pss.ieee2016pss4c.Ieee2016PSS4CStabilizer.class.getSimpleName():controller instanceof com.interpss.dstab.controller.pss.ieee2005pss4b.Pss4bModels.Controller?com.interpss.dstab.controller.pss.ieee2005pss4b.Ieee2005PSS4BStabilizer.class.getSimpleName():controller.getClass().getSimpleName();
                    var c=new Check(issues,m.getId(),model,networkStep/count,minimumTimeStepMultiple,active&&controller.isActive());
                    boolean supported=c.controller(controller);
                    (supported?checked:uncovered).merge(c.model,1,Integer::sum);
                }
            }
            for(var device:bus.getDynamicBusDeviceList())
                if(seen.add(device)) {
                    if(device instanceof Regca1Model converter)
                        checkConverter(converter, bus.isActive()&&converter.isActive()
                                &&converter.getParentGen()!=null&&converter.getParentGen().isActive(),
                                networkStep, minimumTimeStepMultiple, issues, checked, uncovered);
                    else uncovered.merge(device.getClass().getSimpleName(),1,Integer::sum);
                }
        }
        for(var branch:network.getBranchList())
            for(var device:branch.getDynamicBranchDeviceList())
                if(seen.add(device))uncovered.merge(device.getClass().getSimpleName(),1,Integer::sum);
        return new Report(issues,checked,uncovered);
    }

    private static boolean isSt1(Object controller) {
        return controller instanceof IEEE1981ST1Exciter || controller instanceof Ieee1981St1Models.Controller;
    }

    /** Same entered ST1 data/policy for the retained implementation and explicit Core facade. */
    private static IEEE1981ST1ExciterData st1Data(Object controller) {
        if(controller instanceof IEEE1981ST1Exciter c)return c.getData();
        if(controller instanceof Ieee1981St1Models.Controller c)return c.getData();
        return null;
    }

    private static void checkConverter(Regca1Model converter, boolean active, double step,
            double multiple, List<Issue> issues, Map<String,Integer> checked, Map<String,Integer> uncovered) {
        var check=new Check(issues,converter.getExtendedDeviceId(),"Regca1Model",step,multiple,active);
        var data=converter.getData();
        // The converter advances at the network step. Its electrical controller's
        // internal subdivisions and ST1 subdivisions do not reduce this interval.
        for(var component:data.getClass().getRecordComponents()) {
            if(component.getType()!=double.class)continue;
            try {check.finite(component.getName(),(double)component.getAccessor().invoke(data));}
            catch(ReflectiveOperationException e) {throw new IllegalStateException("Cannot inspect converter data",e);}
        }
        check.time("Tg",data.tg(),true);
        check.time("Tfltr",data.tfltr(),true);
        if(data.lvplsw()!=0&&data.lvplsw()!=1)
            check.add(Severity.WARNING,"Lvplsw",data.lvplsw(),"Expected selector 0 or 1; review the imported low-voltage control setting");
        if(converter.getParentGen()==null)
            check.add(Severity.ERROR,"parent generator",0,"Converter initialization requires a parent generator");
        if(converter.getActiveElectricalController()==null)
            check.add(Severity.ERROR,"electrical controller",0,"Converter initialization requires an electrical controller");
        checked.merge("Regca1Model.converter",1,Integer::sum);
        var electrical=converter.getActiveElectricalController();
        var wind=electrical==null?null:electrical.getWindControlStack();
        var torque=wind==null?null:wind.getTorqueController();
        if(torque!=null) {
            var c=new Check(issues,converter.getExtendedDeviceId(),"Wttqa1Model",step,multiple,active);
            var d=torque.getData();c.time("Tp",d.tp(),true);c.time("Twref",d.twref(),true);
            c.limits("Torque",d.teMin(),d.teMax());
            if(!d.hasIncreasingPowerPoints())c.add(Severity.WARNING,"power-speed points",d.p1(),
                    "Nonincreasing power points retained in native interval order; review the source curve. Points are not sorted or adjusted.");
            if(d.tFlag()==2)c.add(Severity.WARNING,"Tflag",2,
                    "Native-compatible nonzero selector retained: the power-control branch is active.");
            checked.merge("Wttqa1Model",1,Integer::sum);
        }
        // Do not claim that checking the converter validates its composed controls.
        uncovered.merge("Regca1Model.bundleControllers",1,Integer::sum);
    }

    private static final class Check {
        final List<Issue> issues;
        final String owner,model;
        final double h,multiple;
        final boolean active;
        Check(List<Issue> issues,String owner,String model,double h,double multiple,boolean active) {
            this.issues=issues;this.owner=owner;this.model=model;this.h=h;this.multiple=multiple;this.active=active;
        }
        void add(Severity severity,String name,double value,String message) {
            issues.add(new Issue(severity,owner,model,name,value,h,active,message));
        }
        boolean finite(String name,double value) {
            if(Double.isFinite(value))return true;
            add(Severity.ERROR,name,value,"Parameter must be finite");return false;
        }
        void positive(String name,double value,boolean zeroAllowed) {
            if(finite(name,value)&&(value<0||(!zeroAllowed&&value==0)))
                add(Severity.ERROR,name,value,zeroAllowed?"Parameter must be nonnegative":"Parameter must be positive");
        }
        void time(String name,double value,boolean zeroAllowed) {
            positive(name,value,zeroAllowed);
            if(Double.isFinite(value)&&value>0&&value/h<multiple)
                add(Severity.WARNING,name,value,"Time constant is below "+multiple+" times the effective step ("
                        +(multiple*h)+" s); review local substeps or a smaller network step. This is a screening threshold, not a stability proof.");
        }
        void leadLag(String numerator,double lead,String denominator,double lag) {
            positive(numerator,lead,true);time(denominator,lag,true);
            if(Double.isFinite(lead)&&lag==0&&lead!=0)
                add(Severity.ERROR,numerator+"/"+denominator,lead,"Nonzero lead with zero lag is an improper transfer function");
        }
        void limits(String name,double low,double high) {
            boolean a=finite(name+".min",low),b=finite(name+".max",high);
            if(a&&b&&low>high)
                add(Severity.WARNING,name,low,"Reversed limits: min="+low+", max="+high+". Existing model initialization may reorder them; review the source data.");
        }
        void order(String name,double low,double high,boolean strict) {
            if(Double.isFinite(low)&&Double.isFinite(high)&&(strict?low>=high:low>high))
                add(Severity.ERROR,name,low,"Required reactance ordering: lower "+(strict?"<":"<=")+" upper ("+high+")");
        }
        // Only scalar data getters are read, once before initialization, never in the time loop.
        void finiteData(Object data, String... positiveInfinityAllowed) {
            var getters=java.util.Arrays.stream(data.getClass().getMethods())
                    .filter(m->m.getName().startsWith("get")&&m.getParameterCount()==0&&m.getReturnType()==double.class)
                    .sorted(java.util.Comparator.comparing(java.lang.reflect.Method::getName)).toList();
            for(var getter:getters)try {
                String name=getter.getName().substring(3);
                double value=(double)getter.invoke(data);
                // Some model dialects explicitly use +infinity for an absent upper limit.
                if(value==Double.POSITIVE_INFINITY&&java.util.Arrays.asList(positiveInfinityAllowed).contains(name))continue;
                finite(name,value);
            }
            catch(ReflectiveOperationException e) { throw new IllegalStateException("Cannot inspect "+model+"."+getter.getName(),e); }
        }
        void machine(Machine m) {
            positive("H",m.getH(),false);positive("rating",m.getRating(),false);
            finite("D",m.getD());positive("Ra",m.getRa(),true);
            if(m instanceof EConstMachine e)positive("Xd'",e.getXd1(),false);
            if(m instanceof SalientPoleMachine s) {
                double xd=m.getMachData().getXd();
                positive("Xd",xd,false);positive("Xq",s.getXq(),false);positive("Xl",s.getXl(),true);
                positive("Xd'",s.getXd1(),false);positive("Xd''",s.getXd11(),false);positive("Xq''",s.getXq11(),false);
                order("Xl < Xd'",s.getXl(),s.getXd1(),true); // Difference appears in the implemented machine equations.
                order("Xd'' <= Xd'",s.getXd11(),s.getXd1(),false);
                order("Xd' <= Xd",s.getXd1(),xd,false);
                order("Xl <= Xd''",s.getXl(),s.getXd11(),false);
                order("Xl <= Xq''",s.getXl(),s.getXq11(),false);
                time("Td0'",s.getTd01(),false);time("Td0''",s.getTd011(),false);time("Tq0''",s.getTq011(),false);
                if(s instanceof RoundRotorMachine q) {
                    positive("Xq'",q.getXq1(),false);order("Xl < Xq'",q.getXl(),q.getXq1(),true);
                    // Only the compound-circuit owner has those normalization
                    // semantics. Type-J validates its own retained native values;
                    // its legacy compatibility view is not authoritative data.
                    com.interpss.dstab.mach.model.GenqecData compoundData =
                            q instanceof com.interpss.dstab.mach.model.GenqecMachine compound ? compound.getGenqecData() :
                            q instanceof com.interpss.dstab.mach.family.FamilyGenqeMachine<?> compound ? compound.getGenqecData() : null;
                    boolean retainedCompoundOrder=compoundData!=null
                            &&compoundData.xqpp()>compoundData.xqp()
                            &&q.getXq11()==compoundData.xqpp()&&q.getXq1()==compoundData.xqp();
                    com.interpss.dstab.mach.model.Gentpj1Data typeJData=
                            q instanceof com.interpss.dstab.mach.model.Gentpj1Machine typeJ ? typeJ.getGentpj1Data() :
                            q instanceof com.interpss.dstab.mach.family.FamilyGentpj1Machine typeJ ? typeJ.getGentpj1Data() : null;
                    boolean retainedTypeJOrder=typeJData!=null
                            &&q.getXq11()>q.getXq1()
                            &&q.getXq11()==typeJData.xqpp()
                            &&q.getXq1()==typeJData.xqp();
                    if(retainedCompoundOrder)add(Severity.WARNING,"Xq'' <= Xq'",q.getXq11(),
                            "Compound-circuit data normalization retains this ordering after its subtransient lower bound; parameters remain finite and constructor-validated. Review before activating a dormant unit.");
                    else if(retainedTypeJOrder)add(Severity.WARNING,"Xq'' <= Xq'",q.getXq11(),
                            "Native Type-J retains this nonsingular source ordering. Independent initialization accepts it without changing the reactances; review the supplied data, which is preserved.");
                    else order("Xq'' <= Xq'",q.getXq11(),q.getXq1(),false);
                    order("Xq' <= Xq",q.getXq1(),q.getXq(),false);
                    // The documented salient branch removes the q-axis transient state.
                    boolean removedQTransient=(q instanceof com.interpss.dstab.mach.family.FamilyGenqeMachine<?>
                            || q instanceof com.interpss.dstab.mach.model.GenqecMachine
                            || q instanceof com.interpss.dstab.mach.model.Gentpj1Machine
                            || q instanceof com.interpss.dstab.mach.family.FamilyGentpj1Machine)
                            && q.getTq01()==0. && q.getXq1()==q.getXq();
                    time("Tq0'",q.getTq01(),removedQTransient);
                }
            }
        }
        boolean controller(Object controller) {
            if(controller instanceof com.interpss.dstab.controller.exc.expic1.Expic1Exciter c) {
                var d=c.getData();
                time("Tr",d.tr(),true);time("Ta2",d.ta2(),true);time("Ta4",d.ta4(),true);
                time("Tf1",d.tf1(),false);time("Tf2",d.tf2(),true);time("Te",d.te(),true);
                positive("Ka",d.ka(),true);positive("Ta1",d.ta1(),true);
                positive("Ta3",d.ta3(),true);positive("Kf",d.kf(),true);positive("Kc",d.kc(),true);
                limits("PI",d.vr2(),d.vr1());limits("VR",d.vrmin(),d.vrmax());limits("E0",d.efdmin(),d.efdmax());
                add(Severity.INFO,"initialization policy",h,"Effective limits include the solved initial operating point; imported constants are unchanged");
                return true;
            }
            if(controller instanceof IEEE2005ST4BExciter c) {
                var d=c.getData();finiteData(d,"Vgmax");
                time("Tr",d.getTr(),true);time("Ta",d.getTa(),true);
                limits("Vr",d.getVrmin(),d.getVrmax());limits("Vm",d.getVmmin(),d.getVmmax());
                if(Math.abs(d.getKpr())<=1e-9&&Math.abs(d.getKir())<=1e-9)
                    add(Severity.WARNING,"Kpr/Kir",d.getKpr(),"Inactive outer PI path: existing initialization substitutes Kpr=40; review source gains");
                if(Math.abs(d.getKpm())<=1e-9&&Math.abs(d.getKim())<=1e-9)
                    add(Severity.WARNING,"Kpm/Kim",d.getKpm(),"Inactive inner PI path: existing initialization substitutes Kpm=1; review source gains");
                add(Severity.INFO,"initialization policy",h,"Existing model may adjust time constants, gains and initial limits; this report does not change imported data");
                return true;
            }
            if(controller instanceof Ieee1968Type1Exciter c) {
                var d=c.getData();finiteData(d);
                time("Tr",d.getTr(),true);time("Ta",d.getTa(),true);time("Te",d.getTe(),false);
                if(d.getKf()!=0)time("Tf",d.getTf(),false);else positive("Tf",d.getTf(),true);
                limits("Vr",d.getVrmin(),d.getVrmax());
                add(Severity.INFO,"initialization policy",h,"Existing model may adjust time constants, field resistance and initial limits; this report does not change imported data");
                return true;
            }
            if(controller instanceof IeeeSteamTCDRGovernor || controller instanceof TcdrModels.Controller) {
                var d=controller instanceof IeeeSteamTCDRGovernor c?c.getData():((TcdrModels.Controller)controller).getData();finiteData(d);
                leadLag("T2",d.getT2(),"T1",d.getT1());time("T3",d.getT3(),false);
                time("T4",d.getTch(),true);time("T5",d.getTrh1(),true);
                time("T6",d.getTrh2(),true);time("T7",d.getTco(),true);
                limits("P",d.getPmin(),d.getPmax());limits("valve rate",d.getPdown(),d.getPup());
                if(d.getPup()<0||d.getPdown()>0)
                    add(Severity.WARNING,"valve rate sign",d.getPup(),"Opening rate should be nonnegative and closing rate nonpositive; existing initialization changes signs");
                double sum=d.getFvhp()+d.getFhp()+d.getFip()+d.getFlp();
                positive("shaft fraction sum",sum,false); // Initialization divides by this sum.
                if(Double.isFinite(sum)&&sum>1)
                    add(Severity.WARNING,"shaft fraction sum",sum,"Existing initialization normalizes shaft fractions whose sum exceeds one");
                add(Severity.INFO,"initialization policy",h,"Existing model may adjust time constants, fractions, rate limits and initial valve limits; this report does not change imported data");
                return true;
            }
            if(isSt1(controller)) {
                var d=st1Data(controller);finiteData(d);
                time("Tr",d.getTr(),true);time("Ta",d.getTa(),true);
                // These CML filters implement a zero denominator time as an
                // algebraic gain bypass, including a retained nonzero lead.
                // This is the native zero-lag branch, not an unbounded derivative.
                positive("Tc",d.getTc(),true);time("Tb",d.getTb(),true);
                positive("Tc1",d.getTc1(),true);time("Tb1",d.getTb1(),true);
                if(d.getTb1()==0&&d.getTc1()!=0)add(Severity.INFO,"Tc1/Tb1",d.getTc1(),
                        "Zero lag bypasses the compensator; entered lead is retained and not evaluated");
                if(d.getKf()!=0)time("Tf",d.getTf(),false);else positive("Tf",d.getTf(),true);
                limits("Vi",d.getVimin(),d.getVimax());limits("Va",d.getVamin(),d.getVamax());limits("Vr",d.getVrmin(),d.getVrmax());
                if(d.getKa()==0)add(Severity.WARNING,"Ka",0,"Review whether zero regulator gain can initialize the required field output");
                return true;
            }
            if(controller instanceof Ieee1992PSS2AStabilizer || controller instanceof com.interpss.dstab.controller.pss.psssb.PsssbPhysicalController) {
                var d=controller instanceof Ieee1992PSS2AStabilizer c?c.getData():((com.interpss.dstab.controller.pss.psssb.PsssbPhysicalController)controller).getData();finiteData(d);
                time("Tw1",d.getTw1(),true);time("Tw2",d.getTw2(),true);time("Tw3",d.getTw3(),true);time("Tw4",d.getTw4(),true);
                time("T6",d.getT6(),true);time("T7",d.getT7(),true);
                leadLag("T1",d.getT1(),"T2",d.getT2());leadLag("T3",d.getT3(),"T4",d.getT4());
                leadLag("Ta",d.getTa(),"Tb",d.getTb());
                if(d.getN()>0)leadLag("T8",d.getT8(),"T9",d.getT9());
                limits("Vst",d.getVstmin(),d.getVstmax());
                add(Severity.INFO,"initialization policy",h,"Existing model may adjust time constants and output limits during initialization; this report inspects imported values and makes no changes.");
                return true;
            }
            if(controller instanceof PsseTGov1SteamTurGovernor || controller instanceof Tgov1Models.Controller) {
                var d=controller instanceof PsseTGov1SteamTurGovernor c?c.getData():((Tgov1Models.Controller)controller).getData();finiteData(d);positive("R",d.getR(),false);
                time("T1",d.getT1(),true);leadLag("T2",d.getT2(),"T3",d.getT3());limits("V",d.getvMin(),d.getvMax());return true;
            }
            if(controller instanceof PsseHygovGovernor || controller instanceof com.interpss.dstab.controller.gov.hygov.HygovModels.Controller) {
                var d=controller instanceof PsseHygovGovernor c?c.getData():((com.interpss.dstab.controller.gov.hygov.HygovModels.Controller)controller).getData();finiteData(d);
                time("Tr",d.getTr(),false);time("Tf",d.getTf(),true);time("Tg",d.getTg(),false);time("Tw",d.getTw(),false);
                limits("G",d.getGmin(),d.getGmax());
                if(!(controller instanceof PsseHygovGovernor c?c.validateParameters():((com.interpss.dstab.controller.gov.hygov.HygovModels.Controller)controller).validateParameters()))add(Severity.ERROR,"model constraints",0,"Existing HYGOV parameter validation rejects this data");
                add(Severity.INFO,"initialization policy",h,"Existing governor may increase small time constants and expand initial limits; imported values are unchanged by this report.");return true;
            }
            if(controller instanceof com.interpss.dstab.controller.gov.hyg3.PsseHyg3Governor || controller instanceof com.interpss.dstab.controller.gov.hyg3.Hyg3Models.Controller) {
                var d=controller instanceof com.interpss.dstab.controller.gov.hyg3.PsseHyg3Governor c?c.getData():((com.interpss.dstab.controller.gov.hyg3.Hyg3Models.Controller)controller).getData();finiteData(d);
                time("Tt",d.getTt(),true);time("Td",d.getTd(),true);time("Tp",d.getTp(),true);
                time("Tw",d.getTw(),true);time("Tf",d.getTf(),true);
                limits("gate",d.getPmin(),d.getPmax());limits("valve",d.getVelclose(),d.getVelopen());
                if(!(controller instanceof com.interpss.dstab.controller.gov.hyg3.PsseHyg3Governor c?c.validateParameters():((com.interpss.dstab.controller.gov.hyg3.Hyg3Models.Controller)controller).validateParameters()))add(Severity.ERROR,"model constraints",0,"HYG3 parameter validation rejects this data, including selectors, gate curves or physical limits");
                double tf=d.getTf();
                if(tf==0.&&d.getZeroDerivativeFilterConvention()==com.interpss.dstab.controller.gov.hyg3.PsseHyg3GovernorData.ZeroDerivativeFilterConvention.FOUR_OUTER_INTERVALS) {
                    tf=4*h;
                    add(Severity.INFO,"Tf preparation",tf,"Zero imported Tf uses four outer integration intervals; entered data remain unchanged");
                    time("effective Tf",tf,false);
                }
                if(d.getTw()==0.)add(Severity.WARNING,"Tw",0.,"Zero water time selects an algebraic runtime extension; independent source-model trajectory acceptance is unavailable for this setting");
                if(d.getControlFlag()==com.interpss.dstab.controller.gov.hyg3.PsseHyg3GovernorData.PID_CONTROL&&d.getTd()<=1e-9) {
                    double denominator=1.+d.getRgate()*(d.getK2()+(tf>1e-9?d.getK1()/tf:0.));
                    if(!Double.isFinite(denominator)||denominator==0.)
                        add(Severity.ERROR,"PID algebraic feedback denominator",denominator,"Bypassed input filter requires a finite, nonzero algebraic-feedback denominator");
                }
                // A frozen-integral input/derivative subsystem can be faster than
                // either entered lag. This screen is not a complete coupled-stability proof.
                if(d.getControlFlag()==com.interpss.dstab.controller.gov.hyg3.PsseHyg3GovernorData.PID_CONTROL
                        &&d.getTd()>0.&&tf>0.&&d.getRgate()>=0.&&d.getK1()>=0.&&d.getK2()>=0.) {
                    double derivativeGain=d.getK1()/tf;
                    double a=(1.+d.getRgate()*(d.getK2()+derivativeGain))/d.getTd();
                    double b=d.getRgate()*derivativeGain/d.getTd(), inverseTf=1./tf;
                    double fastestTime=2./(a+inverseTf+Math.hypot(a-inverseTf,2.*Math.sqrt(b*inverseTf)));
                    if(Double.isFinite(fastestTime)&&fastestTime>0.&&fastestTime/h<multiple)
                        add(Severity.WARNING,"PID derivative/input screening time",fastestTime,
                                "Frozen-integral input/derivative feedback is faster than the configured step margin; review the integration interval and internal-state response. This is not a complete coupled-stability proof.");
                }
                add(Severity.INFO,"initialization policy",h,"HYG3 prepares water/turbine coefficients and initial limits separately; validation does not initialize states or change imported data");
                return true;
            }
            if(controller instanceof com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor || controller instanceof com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Models.Controller) {
                double[] d=controller instanceof com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor c?c.getConstants():((com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Models.Controller)controller).getConstants();
                for(int i=0;i<d.length;i++)finite(com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor.CONSTANT_NAMES.get(i),d[i]);
                for(int index:new int[]{1,8,11,14,17}) {
                    String name=com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor.CONSTANT_NAMES.get(index);
                    if(d[index]>0.&&d[index]<=2.*h)
                        add(Severity.INFO,name+" preparation",d[index],"Lag is bypassed at initialization when its entered time is at most two outer intervals; entered constants remain unchanged");
                    else time(name,d[index],true);
                }
                time("T3",d[3],false);
                positive("primary turbine fraction sum",d[9]+d[12]+d[15]+d[18],false);
                add(Severity.INFO,"initialization policy",h,"WSIEG1 prepares lag bypasses and Iblock-dependent bounds before either integrator; other bounds are retained and initial valve/turbine residuals remain observable. The rate-limited servo time is not bypassed or floored");
                return true;
            }
            if(controller instanceof com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tGovernor || controller instanceof com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tModels.Controller) {
                double[] d=controller instanceof com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tGovernor c?c.getConstants():((com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tModels.Controller)controller).getConstants();
                time("T1",d[1],false);time("B*T2",d[15]*d[2],false);time("Tltr",d[12],false);
                if(controller instanceof com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tGovernor c?c.getRuntimeConvention()==com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tGovernor.RuntimeConvention.PUBLISHED_DIAGRAM:((com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tModels.Controller)controller).getRuntimeConvention()==com.interpss.dstab.controller.gov.weccurgs3t.Urgs3tEquations.Convention.PUBLISHED_DIAGRAM)
                    time("T3",d[3],false);
                if(d[29]>0)time("T5",d[31],false);
                add(Severity.INFO,"preparation policy",h,"URGS3T prepares immutable lead-lag coefficients without changing entered constants or integration intervals; a source-record exhaust coordinate is held and the disabled governor lead-lag has no active pole");
                return true;
            }
            if(com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Governor.isSecondaryShaft(controller)||com.interpss.dstab.controller.gov.weccwsieg1.Wsieg1Models.isSecondaryShaft(controller)) {
                add(Severity.INFO,"shared turbine owner",h,"Passive secondary shaft has no independent states or time constants; its primary governor is validated separately");
                return true;
            }
            if(controller instanceof PsseGgov1Governor c) {
                var d=c.getData();finiteData(d);
                time("Tpelec",d.getTpelec(),true);time("Tact",d.getTact(),false);time("Tdgov",d.getTdgov(),true);
                // GGOV1 Tc is a signed numerator coefficient. Stability and
                // resolution are governed by the denominator pole Tb; a
                // negative lead is finite and proper when Tb is positive.
                finite("Tc",d.getTc());time("Tb",d.getTb(),true);
                if(d.getTb()==0&&d.getTc()!=0)add(Severity.ERROR,"Tc/Tb",d.getTc(),"Nonzero lead with zero lag is an improper transfer function");
                time("Ta",d.getTa(),true);time("Tsb",d.getTsb(),true);time("Tfload",d.getTfload(),true);
                limits("V",d.getVmin(),d.getVmax());limits("error",d.getMinerr(),d.getMaxerr());
                if(!c.validateParameters())add(Severity.ERROR,"model constraints",0,"Existing GGOV1 parameter validation rejects this data");
                add(Severity.INFO,"initialization policy",h,"Existing governor may adjust effective time constants, gains and limits; imported values are unchanged by this report.");return true;
            }
            return false;
        }
    }
}
