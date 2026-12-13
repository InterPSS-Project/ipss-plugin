package org.interpss.core.dstab;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.engine.FamilyDStab;
import com.interpss.dstab.engine.EngineRecording;
import com.interpss.dstab.engine.NetworkSolver;
import com.interpss.dstab.engine.PhysicalMachinePorts;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.FamilyRecorder;
import com.interpss.dstab.engine.PhysicalMachinePorts.Command;
import com.interpss.dstab.engine.PhysicalMachinePorts.Signal;

/** Test-only adapter: cold reflection resolves ownership, then observations
 * read published numeric banks only. It never evaluates model callbacks or
 * reads a source machine after construction. Not a production recording API. */
final class OriginalIeee9PhysicalChannels {
    private static final List<String> MACHINES=List.of("Bus1-mach1","Bus2-mach1","Bus3-mach1");
    private static final List<String> BUSES=List.of("Bus5","Bus4","Bus1");
    private record MachineRow(String id,ModelFamily<?> family,int row,
            PhysicalMachinePorts ports,double vMult,double xad,double rating) { }
    private final List<MachineRow> machines=new ArrayList<>();
    private final FamilyDStab engine;
    private final ModelFamily<?> frequencies;
    private final Map<String,Integer> frequencyRows;
    private final NetworkSolver network;
    private final double[] vr,vi;
    private final ModelFamily<?> stageQ;
    private final Map<String,Integer> captured=new TreeMap<>();

    @SuppressWarnings("unchecked")
    OriginalIeee9PhysicalChannels(FamilyDStab engine) throws ReflectiveOperationException {
        this.engine=engine;
        Object owners=field(engine,"machines");
        Method declaration=owners.getClass().getDeclaredMethod("machinePorts",ModelFamily.class);
        declaration.setAccessible(true);
        for(Object entry:(List<?>)field(owners,"rows")) {
            String id=(String)access(entry,"id");if(!MACHINES.contains(id))continue;
            ModelFamily<?> family=(ModelFamily<?>)access(entry,"family");int row=(int)access(entry,"row");
            PhysicalMachinePorts ports=(PhysicalMachinePorts)declaration.invoke(owners,family);
            DStabGen generator=(DStabGen)access(entry,"generator");
            var source=(com.interpss.dstab.mach.DynamicMachine)generator.getDynamicGenDevice();
            // Original three records are unsaturated. Reject, rather than freeze
            // a voltage-dependent adjusted-Xd denominator for another profile.
            if(source.getSe100()!=0||source.getSe120()!=0||((com.interpss.dstab.BaseDStabNetwork<?,?>)source.getDStabBus().getNetwork()).isSaturatedMachineParameter())
                throw new IllegalArgumentException("Original unsaturated Ifd conversion required: "+id);
            double xad=source.getMachData().getXd()-source.getXl();
            double vMult=parameter(family,row,"VMULT");
            if(!(xad>0)||!Double.isFinite(xad)||!(vMult>0)||!Double.isFinite(vMult))
                throw new IllegalArgumentException("Invalid frozen machine bases: "+id);
            for(Signal role:List.of(Signal.ANGLE,Signal.SPEED,Signal.CONTROLLER_OBSERVATION_POWER,
                    Signal.FIELD_CURRENT_EXCITER,Signal.VOLTAGE_REAL,Signal.VOLTAGE_IMAG,
                    Signal.CURRENT_REAL,Signal.CURRENT_IMAG))ports.require(role);
            ports.require(Command.FIELD_VOLTAGE);ports.require(Command.MECHANICAL_POWER);
            double rating=parameter(family,row,"RATING");
            if(!(rating>0)||!Double.isFinite(rating))throw new IllegalArgumentException("Invalid frozen rating "+id);
            machines.add(new MachineRow(id,family,row,ports,vMult,xad,rating));
        }
        if(machines.size()!=3||!machines.stream().map(MachineRow::id).sorted().toList().equals(MACHINES))
            throw new IllegalArgumentException("Exact three original physical owners required");
        Object busFrequencies=field(owners,"busFrequencies");
        frequencies=(ModelFamily<?>)field(busFrequencies,"family");
        frequencyRows=Map.copyOf((Map<String,Integer>)field(busFrequencies,"byBus"));
        if(!frequencyRows.keySet().containsAll(BUSES))throw new IllegalArgumentException("Missing original frequency selections");
        network=(NetworkSolver)field(engine,"network");vr=(double[])field(engine,"vr");vi=(double[])field(engine,"vi");
        stageQ=engine.family("MACHINE_STAGE_Q_OBSERVATION");
        if(stageQ.size()!=3)throw new IllegalArgumentException("Explicit three-row native-stage Q observation required");
        if(stageQ.layout().discreteCount()!=1||!stageQ.layout().discreteName(0).equals("HELD_CORRECTOR_STAGE_Q"))
            throw new IllegalArgumentException("Explicit native-stage Q layout required");
    }

    /** Exactly 30 values, angles in radians. Native monitor degrees must be
     * converted before comparison, with no fitted offsets or alignment. */
    Map<String,Double> read() {
        var out=new TreeMap<String,Double>();
        double reference=signal(machines.stream().filter(r->r.id.equals("Bus2-mach1")).findFirst().orElseThrow(),Signal.ANGLE);
        for(var r:machines) {
            out.put(r.id+".angle",signal(r,Signal.ANGLE)-reference);
            out.put(r.id+".speed",signal(r,Signal.SPEED));
            out.put(r.id+".efd",input(r,Command.FIELD_VOLTAGE));
            out.put(r.id+".pm",input(r,Command.MECHANICAL_POWER));
            out.put(r.id+".pe",signal(r,Signal.CONTROLLER_OBSERVATION_POWER));
            out.put(r.id+".ifd",signal(r,Signal.FIELD_CURRENT_EXCITER)/r.xad);
            // Original monitor role is explicitly selected source-compatible
            // corrector-stage history, distinct from settled physical VI.
            out.put(r.id+".qgen",stageQ.store().d[0][MACHINES.indexOf(r.id)]);
        }
        for(String id:BUSES) {
            int k=network.index(id);out.put(id+".vmag",Math.hypot(vr[k],vi[k]));
            out.put(id+".absoluteAngle",Math.atan2(vi[k],vr[k]));
            out.put(id+".frequency",frequencies.store().y[frequencies.layout().outputIndex("FREQ")][frequencyRows.get(id)]);
        }
        if(out.size()!=30||out.values().stream().anyMatch(v->!Double.isFinite(v)))
            throw new IllegalStateException("Incomplete/nonfinite physical observation");
        return Map.copyOf(out);
    }
    /** Primitive capture shares the existing automatic recorder implementation.
     * Nine passive frequency rows expose all nine terminal VR/VI pairs; these
     * extra observations are not connected to a controller. */
    EngineRecording prepareRecording() {
        if(!captured.isEmpty())throw new IllegalStateException("Recorder already prepared");
        var selections=new ArrayList<FamilyDStab.RecordChannel>();
        for(var r:machines) {
            for(Signal s:List.of(Signal.ANGLE,Signal.SPEED,Signal.CONTROLLER_OBSERVATION_POWER,
                    Signal.FIELD_CURRENT_EXCITER,Signal.VOLTAGE_REAL,Signal.VOLTAGE_IMAG,
                    Signal.CURRENT_REAL,Signal.CURRENT_IMAG)) {
                var source=r.ports.require(s);
                add(selections,r.id+"/"+s,r.family,r.row,source.bank()==PhysicalMachinePorts.Bank.STATE?
                        FamilyRecorder.Kind.STATE:FamilyRecorder.Kind.OUTPUT,source.coordinate());
            }
            for(Command c:List.of(Command.FIELD_VOLTAGE,Command.MECHANICAL_POWER))
                add(selections,r.id+"/"+c,r.family,r.row,FamilyRecorder.Kind.INPUT,r.ports.require(c));
        }
        for(int k=0;k<MACHINES.size();k++)add(selections,MACHINES.get(k)+"/Q_CORRECTOR_STAGE_MACHINE_PU",
                stageQ,k,FamilyRecorder.Kind.DISCRETE,"HELD_CORRECTOR_STAGE_Q");
        for(int k=1;k<=9;k++) {
            String id="Bus"+k;Integer row=frequencyRows.get(id);
            if(row==null)throw new IllegalArgumentException("Nine cold diagnostic frequency rows required: "+id);
            for(String name:List.of("VR","VI"))add(selections,id+"/"+name,frequencies,row,FamilyRecorder.Kind.INPUT,name);
            if(BUSES.contains(id))add(selections,id+"/FREQ",frequencies,row,FamilyRecorder.Kind.OUTPUT,"FREQ");
        }
        return engine.prepareRecording(640,selections.toArray(FamilyDStab.RecordChannel[]::new));
    }
    private void add(List<FamilyDStab.RecordChannel> selections,String key,ModelFamily<?> f,int row,FamilyRecorder.Kind kind,String name) {
        captured.put(key,selections.size());selections.add(new FamilyDStab.RecordChannel(f.name(),row,kind,name));
    }
    double raw(EngineRecording recorder,int point,String key){return recorder.value(captured.get(key),point);}
    Map<String,Double> decoded(EngineRecording recorder,int point) {
        var out=new TreeMap<String,Double>();double reference=raw(recorder,point,"Bus2-mach1/ANGLE");
        for(var r:machines) {
            out.put(r.id+".angle",raw(recorder,point,r.id+"/ANGLE")-reference);
            out.put(r.id+".speed",raw(recorder,point,r.id+"/SPEED"));
            out.put(r.id+".efd",raw(recorder,point,r.id+"/FIELD_VOLTAGE"));
            out.put(r.id+".pm",raw(recorder,point,r.id+"/MECHANICAL_POWER"));
            out.put(r.id+".pe",raw(recorder,point,r.id+"/CONTROLLER_OBSERVATION_POWER"));
            out.put(r.id+".ifd",raw(recorder,point,r.id+"/FIELD_CURRENT_EXCITER")/r.xad);
            out.put(r.id+".qgen",raw(recorder,point,r.id+"/Q_CORRECTOR_STAGE_MACHINE_PU"));
        }
        for(String id:BUSES){double r=raw(recorder,point,id+"/VR"),i=raw(recorder,point,id+"/VI");
            out.put(id+".vmag",Math.hypot(r,i));out.put(id+".absoluteAngle",Math.atan2(i,r));out.put(id+".frequency",raw(recorder,point,id+"/FREQ"));}
        if(out.size()!=30||out.values().stream().anyMatch(v->!Double.isFinite(v)))throw new IllegalStateException("Incomplete/nonfinite physical capture");
        return Map.copyOf(out);
    }
    double ifdRail(String id){return .03/machines.stream().filter(r->r.id.equals(id)).findFirst().orElseThrow().xad;}
    /** Separate accepted settled-terminal physics, never substituted by the
     * source-compatible stage observation selected for original.qgen. */
    Map<String,Double> freshTerminalQ(EngineRecording recorder,int point) {
        var out=new TreeMap<String,Double>();for(var r:machines)
            out.put(r.id,(raw(recorder,point,r.id+"/VOLTAGE_IMAG")*raw(recorder,point,r.id+"/CURRENT_REAL")
                    -raw(recorder,point,r.id+"/VOLTAGE_REAL")*raw(recorder,point,r.id+"/CURRENT_IMAG"))/r.vMult);
        return Map.copyOf(out);
    }
    double machineRating(String id){return machines.stream().filter(r->r.id.equals(id)).findFirst().orElseThrow().rating;}
    private static double input(MachineRow r,Command c){return r.family.store().u[r.family.layout().inputIndex(r.ports.require(c))][r.row];}
    private static double signal(MachineRow r,Signal s){var p=r.ports.require(s);int n;
        if(p.bank()==PhysicalMachinePorts.Bank.OUTPUT)return r.family.store().y[r.family.layout().outputIndex(p.coordinate())][r.row];
        for(n=0;n<r.family.layout().stateCount();n++)if(r.family.layout().stateName(n).equals(p.coordinate()))return r.family.store().x[n][r.row];
        throw new IllegalStateException("Missing declared state "+p.coordinate());}
    private static double parameter(ModelFamily<?> f,int row,String name){for(int n=0;n<f.layout().paramCount();n++)if(f.layout().paramName(n).equals(name))return f.store().p[n][row];throw new IllegalArgumentException(name);}
    private static Object field(Object owner,String name)throws ReflectiveOperationException {Field f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
    private static Object access(Object owner,String name)throws ReflectiveOperationException {Method m=owner.getClass().getDeclaredMethod(name);m.setAccessible(true);return m.invoke(owner);}
}
