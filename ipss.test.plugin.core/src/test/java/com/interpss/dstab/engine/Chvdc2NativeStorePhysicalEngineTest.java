package com.interpss.dstab.engine;
import org.interpss.test.DynamicTestSettings;

import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.commons.math3.complex.Complex;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.hvdc.model.family.Chvdc2StorePhysicalEquations;
import static com.interpss.dstab.mach.family.GenclsEquations.*;

/** Genuine retained RAW donor with explicit native1/1/1 CHV cards attached
 * after LF. No claim of CHV DYR import or independently integrated native
 * whole-network trajectory equivalence. Map:
 * docs/dynamic-models/java-first-chvdc2-store-network.md. */
class Chvdc2NativeStorePhysicalEngineTest {
    static final double H=.0033333;static final Complex FAULT=new Complex(0,5);
    @TempDir Path temporary;
    record Circuit(List<String> ids,Map<String,Integer> at,Complex[][] passive,int machineRows){ }
    static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static int cursor(FamilyDStab e){try{return (Integer)field(e,"nextEvent");}catch(Exception failure){throw new IllegalStateException(failure);}}
    static Complex voltage(Map<String,Double> point,String id){double v=point.get(id+".vmag"),a=point.get(id+".vang");return new Complex(v*Math.cos(a),v*Math.sin(a));}
    static Complex polar(double m,double a){return new Complex(m*Math.cos(a),m*Math.sin(a));}
    /** Independent source primitive pi/tap/phase law; never calls source yff/yft,
     * adjusted-Z, engine stamp or solver-Y callbacks during capture/evaluation. */
    static Complex[] pi(com.interpss.dstab.DStabBranch b){
        assertTrue(b.isLine()||b.isXfr()||b.isPSXfr());var series=Complex.ONE.divide(b.getZ().multiply(b.getZMultiplyFactor()));
        if(b.isLine())return new Complex[]{series.add(b.getHShuntY()).add(b.getFromShuntY()),series.negate(),series.negate(),series.add(b.getHShuntY()).add(b.getToShuntY())};
        double f=b.getFromTurnRatio(),t=b.getToTurnRatio();assertTrue(f>0&&t>0);var a=polar(f,b.isPSXfr()?b.getFromPSXfrAngle():0);var z=polar(t,b.isPSXfr()?b.getToPSXfrAngle():0);
        var ff=b.isFromShuntOnBusSide()?series.divide(f*f).add(b.getFromShuntY()):series.add(b.getFromShuntY()).divide(f*f);
        return new Complex[]{ff,series.divide(z.multiply(a.conjugate()).negate()),series.divide(a.multiply(z.conjugate()).negate()),series.add(b.getToShuntY()).divide(t*t)};
    }
    static Circuit circuit(ChvStoreNetworkFixture.Fixture fixture){
        var net=fixture.context().getDStabilityNet();var ids=new ArrayList<String>();var at=new LinkedHashMap<String,Integer>();for(var b:net.getBusList())if(b.isActive()){at.put(b.getId(),ids.size());ids.add(b.getId());}
        Complex[][] y=new Complex[ids.size()][ids.size()];for(var row:y)Arrays.fill(row,Complex.ZERO);
        for(var b:net.getBusList())if(b.isActive()){
            int r=at.get(b.getId());var shunt=b.getShuntY()==null?Complex.ZERO:b.getShuntY();double fixed=0;if(!b.isConstZLoad())for(var bank:b.getCompensatorList())if(bank.isActive())fixed+=bank.getB();
            var demand=b.isLoad()?new Complex(b.getLoadP(),-b.getLoadQ()).divide(b.getVoltageMag()*b.getVoltageMag()):Complex.ZERO;
            // Source control locks do not disconnect physical shunt B. The
            // original RAW has active MODE0 banks; freeze their actual B once.
            double controlled=0;
            if(!b.isConstZLoad()&&b.isCapacitor()){
                for(var bank:b.getSwitchedShuntList())if(bank.isStatus())controlled+=bank.getBActual();
                for(var svc:b.getStaticVarCompensatorList())if(svc.isStatus()){
                    assertFalse(Double.isFinite(svc.getShuntCurrentLimitPu())||Double.isFinite(svc.getPendingShuntCurrentLimitPu()),"Current-actuated SVC needs its own numeric law");controlled+=svc.getBActual();
                }
            }
            assertTrue(Double.isFinite(controlled));y[r][r]=shunt.add(new Complex(0,fixed+controlled)).add(demand);
        }
        for(var b:net.getBranchList())if(b.isActive()){int f=at.get(b.getFromBus().getId()),t=at.get(b.getToBus().getId());var p=pi(b);y[f][f]=y[f][f].add(p[0]);y[f][t]=y[f][t].add(p[1]);y[t][f]=y[t][f].add(p[2]);y[t][t]=y[t][t].add(p[3]);}
        int machineRows=0;for(var bus:net.getBusList())if(bus.isActive())for(var gen:bus.getContributeGenList())if(gen.isActive()&&gen.getDynamicGenDevice() instanceof com.interpss.dstab.mach.Machine m&&m.isActive())machineRows++;
        assertEquals(4,machineRows,"Actual declared Kundur machine hosts");return new Circuit(List.copyOf(ids),Map.copyOf(at),y,machineRows);
    }
    static double physical(FamilyDStab engine,Circuit circuit,boolean fault)throws Exception{
        var point=engine.sample();int n=circuit.ids.size();Complex[] v=new Complex[n],supplied=new Complex[n];Arrays.fill(supplied,Complex.ZERO);for(int k=0;k<n;k++)v[k]=voltage(point,circuit.ids.get(k));
        var network=(NetworkSolver)field(engine,"network");assertEquals(n,network.size());
        @SuppressWarnings("unchecked") var families=(Map<String,ModelFamily<?>>)field(engine,"families");int actualRows=0;
        for(var machines:families.values()){
            var owner=machines.equations();
            if(!(owner instanceof com.interpss.dstab.mach.family.GenclsEngineEquations
                    ||owner instanceof com.interpss.dstab.mach.family.IeeeVcGenclsEngineEquations
                    ||owner instanceof com.interpss.dstab.mach.family.ClassicalTerminalPublicationEquations))continue;
            for(int row=0;row<machines.size();row++){
                int at=circuit.at.get(network.busId(machines.bus(row,0)));var p=machines.store().p;double angle=machines.state(row,ANGLE);var emf=polar(p[E][row]*p[VMULT][row],angle);
                var z=new Complex(p[RA][row]*p[ZMULT][row],p[XD1][row]*p[ZMULT][row]);supplied[at]=supplied[at].add(emf.subtract(v[at]).divide(z));actualRows++;
            }
        }
        assertEquals(circuit.machineRows,actualRows,"Every actual source machine row must contribute; no family-name assumption");
        var f=engine.family("CHVDC2_NATIVE_STORE_RL");double[] phasors=new double[4],current=new double[4];
        for(int t=0;t<2;t++){var z=v[circuit.at.get(network.busId(f.bus(0,t)))];phasors[2*t]=z.getReal();phasors[2*t+1]=z.getImaginary();}f.injection(0,phasors,current);
        for(int t=0;t<2;t++){
            int at=circuit.at.get(network.busId(f.bus(0,t)));var injection=new Complex(current[2*t],current[2*t+1]);supplied[at]=supplied[at].add(injection);
            var power=v[at].multiply(injection.conjugate()).negate();assertEquals(power.getReal(),f.output(0,t==0?4:6),1e-10);assertEquals(power.getImaginary(),f.output(0,t==0?5:7),1e-10);
        }
        double worst=0;for(int r=0;r<n;r++){var outward=Complex.ZERO;for(int c=0;c<n;c++)outward=outward.add(circuit.passive[r][c].multiply(v[c]));if(fault&&circuit.ids.get(r).equals("Bus7"))outward=outward.add(v[r].divide(FAULT));worst=Math.max(worst,outward.subtract(supplied[r]).abs());}assertTrue(worst<=1e-8,"All-node primitive KCL "+worst);return worst;
    }
    static double[] operator(FamilyDStab e)throws Exception{var n=(NetworkSolver)field(e,"network");int count=n.size();double[] values=new double[2*count*count];for(int c=0;c<count;c++){double[] v=new double[count],z=new double[count],r=new double[count],i=new double[count];v[c]=1;n.applyAdmittance(v,z,r,i);for(int k=0;k<count;k++){values[2*(c*count+k)]=r[k];values[2*(c*count+k)+1]=i[k];}}return values;}
    @SuppressWarnings("unchecked") static List<FamilyRowCheckpoint> frames(FamilyDStab e)throws Exception{var families=(Map<String,ModelFamily<?>>)field(e,"families");var result=new ArrayList<FamilyRowCheckpoint>();for(var f:families.values())for(int row=0;row<f.size();row++){var frame=new FamilyRowCheckpoint(f,row);frame.checkpoint();result.add(frame);}return result;}
    static FamilyDStab engine(ChvStoreNetworkFixture.Fixture fixture,NetworkSolver.Backend backend){return new FamilyDStab(fixture.context().getDStabilityNet(),backend,H,NetworkIteration.converged(80,1e-10).withStepRollback(),16,FamilyNumerics.ordinary(),LccElectricalPolicy.NATIVE_STORE_TEN_STAGE);}
    /** Convert only declared SI fields using actual frozen source ratings.
     * A/s becomes rated-current pu/s. Already-pu, angular, temporal and flag
     * fields retain the earlier absolute gate. Raw trace/replay is unchanged. */
    static Map<String,Double> siScales(ModelFamily<?> family,String id,double ratedVolts,double ratedAmperes){
        assertTrue(family.equations() instanceof Chvdc2StorePhysicalEquations);assertEquals(16,family.layout().stateCount());assertEquals(129,family.layout().discreteCount());assertEquals(19,family.layout().outputCount());
        assertTrue(Double.isFinite(ratedVolts)&&ratedVolts>0&&Double.isFinite(ratedAmperes)&&ratedAmperes>0);var scales=new LinkedHashMap<String,Double>();
        for(int column:new int[]{0,1,10,11})scales.put(id+"."+family.layout().outputName(column),ratedVolts);
        for(int column:new int[]{2,3,14,15,16})scales.put(id+"."+family.layout().outputName(column),ratedAmperes);
        scales.put(id+".state."+family.layout().stateName(15),ratedAmperes);
        for(int column:new int[]{15,31,47,49,50,58,59})scales.put(id+".history."+family.layout().discreteName(Chvdc2StorePhysicalEquations.FRAME+column),ratedAmperes);
        for(int column:new int[]{51,52})scales.put(id+".history."+family.layout().discreteName(Chvdc2StorePhysicalEquations.FRAME+column),ratedVolts*.001);
        scales.put(id+".history."+family.layout().discreteName(Chvdc2StorePhysicalEquations.BASE_STORE+15),ratedAmperes);assertEquals(20,scales.size());return Map.copyOf(scales);
    }
    static void same(Map<String,Double> a,Map<String,Double> b,Map<String,Double> scales){assertEquals(a.keySet(),b.keySet());for(var e:a.entrySet()){
        double actual=b.get(e.getKey()),scale=scales.getOrDefault(e.getKey(),1.0);assertTrue(Double.isFinite(e.getValue())&&Double.isFinite(actual));double error=Math.abs(e.getValue()-actual)/scale;
        assertTrue(error<=1e-10,e.getKey()+" raw="+e.getValue()+" vs "+actual+" frozenScale="+scale+" normalizedError="+error);
    }}
    @Test void siColumnsUseFrozenRatingsWithoutHidingWrongPuPowerOrWrongUnits(){
        var family=new ModelFamily<Integer>(new Chvdc2StorePhysicalEquations(List.of()));double volts=250000,amps=1000;String id="source";var scales=siScales(family,id,volts,amps);
        assertEquals(volts,scales.get(id+".RECT_DC_V"));assertEquals(amps,scales.get(id+".LINE_RATE_A_PER_S"));assertEquals(volts*.001,scales.get(id+".history.NATIVE_FRAME_51"));
        assertFalse(scales.containsKey(id+".RECT_P"));assertFalse(scales.containsKey(id+".MEASURED_RECT_AC"));assertFalse(scales.containsKey(id+".history.FROZEN_RECT_IR"));
        same(Map.of(id+".RECT_DC_V",volts),Map.of(id+".RECT_DC_V",volts+volts*5e-11),scales);
        assertThrows(AssertionError.class,()->same(Map.of(id+".RECT_DC_V",volts),Map.of(id+".RECT_DC_V",volts+volts*1e-8),scales));
        assertThrows(AssertionError.class,()->same(Map.of(id+".RECT_P",.5),Map.of(id+".RECT_P",.5+1e-8),scales));
        assertThrows(AssertionError.class,()->same(Map.of(id+".LINE_RATE_A_PER_S",amps),Map.of(id+".LINE_RATE_A_PER_S",amps+amps*1e-8),scales));
    }

    @Test void actualImportedSourceColdPowerNativeStoreFaultPrivateRetryAndPublicReplay()throws Throwable{
        String root=DynamicTestSettings.CONFIG.string("interpss.cdc6t.fixture.root");assumeTrue(root!=null,"Original public RAW import is opt-in");org.interpss.IpssCorePlugin.init();
        Path out=DynamicTestSettings.CONFIG.string("interpss.chvStoreNetwork.evidence")==null?temporary:Path.of(DynamicTestSettings.CONFIG.string("interpss.chvStoreNetwork.evidence"));Files.createDirectories(out);
        var evidence=new LinkedHashMap<String,Object>();var trace=new ArrayList<Map<String,Double>>();evidence.put("trace",trace);Throwable failure=null;
        try{
            var source=ChvStoreNetworkFixture.load(out.resolve("sparse-input"),true);var other=ChvStoreNetworkFixture.load(out.resolve("dense-input"),true);var frozen=circuit(source);var e=engine(source,NetworkSolver.Backend.SPARSE);var dense=engine(other,NetworkSolver.Backend.DENSE);
            assertTrue(e.initialNetworkBalance().powerChecked());assertTrue(e.initialNetworkBalance().balanced());assertTrue(e.settledInitialNetworkBalance().balanced());assertFalse(source.source().hasPreparedTerminalRuntime());
            var f=e.family("CHVDC2_NATIVE_STORE_RL");assertSame(TwoStageIntervalMapScheme.INSTANCE,f.scheme());assertEquals(16,f.layout().stateCount());assertEquals(129,f.layout().discreteCount());
            var unitScales=siScales(f,source.link().getId(),source.parameters().value(com.interpss.dstab.hvdc.model.Chvdc2Parameters.Constant.V_DC_RATED_KV)*1000,source.parameters().value(com.interpss.dstab.hvdc.model.Chvdc2Parameters.Constant.I_DC_RATED_A));evidence.put("frozenSiScales",unitScales);
            for(var engine:List.of(e,dense))engine.busFault("Bus7",FAULT,2*H,2*H);
            var roster=field(e,"physicalEpochs");Object[] entries=((Object[][])field(roster,"operations"))[PreparedNetworkEpochs.Slot.EVENT_COMMIT.ordinal()];assertEquals(1,entries.length);var op=entries[0].getClass().getDeclaredField("operation");op.setAccessible(true);var original=(PreparedNetworkEpochs.RowOperation)op.get(entries[0]);
            var unique=new IllegalStateException("late actual native STORE event commit");boolean[] fired={false};double initial=e.sample().get("Bus7.vmag");
            op.set(entries[0],(PreparedNetworkEpochs.RowOperation)(p,u,x,d,c,t)->{int effect=original.apply(p,u,x,d,c,t);if(!fired[0]&&Math.abs(c.physicalTime()-2*H)<=8*Math.ulp(2*H)){
                assertEquals(1,d[Chvdc2StorePhysicalEquations.FRAME+77],0,"real private future prepared");assertEquals(0,d[Chvdc2StorePhysicalEquations.EVENT_OPEN],0);assertTrue(Math.hypot(u[0],u[1])<initial-1e-5,"actual solved fault voltage");assertTrue(cursor(e)>0);fired[0]=true;throw unique;}return effect;});
            e.checkpoint();var savedFrames=new ArrayList<List<FamilyRowCheckpoint>>();double worst=physical(e,frozen,false),minimum=initial;boolean rolled=false;
            for(int tick=1;tick<=12;tick++){
                if(tick==2){var before=frames(e);var matrix=operator(e);Object cursor=field(e,"nextEvent");double time=e.time();double[] vr=((double[])field(e,"vr")).clone(),vi=((double[])field(e,"vi")).clone();
                    assertSame(unique,assertThrows(IllegalStateException.class,()->e.step(H)));assertTrue(fired[0]);for(var frame:before)frame.requireUnchanged();assertArrayEquals(matrix,operator(e),0);assertEquals(cursor,field(e,"nextEvent"));assertEquals(time,e.time(),0);assertArrayEquals(vr,(double[])field(e,"vr"),0);assertArrayEquals(vi,(double[])field(e,"vi"),0);rolled=true;
                }
                e.step(H);dense.step(H);var point=e.sample();same(point,dense.sample(),unitScales);worst=Math.max(worst,physical(e,frozen,tick>=2&&tick<4));minimum=Math.min(minimum,point.get("Bus7.vmag"));trace.add(point);savedFrames.add(frames(e));
                assertEquals(0,f.discrete(0,Chvdc2StorePhysicalEquations.OUTER_OPEN),0);assertEquals(0,f.discrete(0,Chvdc2StorePhysicalEquations.EVENT_OPEN),0);assertEquals(1,f.discrete(0,Chvdc2StorePhysicalEquations.FRAME+77),0);
            }
            assertTrue(rolled);assertTrue(initial-minimum>1e-4);op.set(entries[0],original);
            // Cold immutable geometry must survive explicit source poisoning.
            source.link().getRectifier().setDcVoltage(1);source.link().getInverter().setCommutingZ(new Complex(99,99));source.context().getDStabilityNet().setBaseKva(999);source.context().getDStabilityNet().getDStabBus("Bus7").setVoltage(Complex.NaN);
            e.restore();for(int tick=0;tick<trace.size();tick++){e.step(H);assertEquals(trace.get(tick),e.sample());for(var frame:savedFrames.get(tick))frame.requireUnchanged();}
            assertFalse(source.source().hasPreparedTerminalRuntime());evidence.put("worstPrimitiveKclPu",worst);evidence.put("faultVoltageExcursionPu",initial-minimum);evidence.put("points",12);evidence.put("privateRollback",true);evidence.put("publicReplay",true);
        }catch(Throwable problem){failure=problem;evidence.put("failure",problem.toString());throw problem;}finally{
            try{byte[] bytes=new com.google.gson.GsonBuilder().serializeSpecialFloatingPointValues().setPrettyPrinting().create().toJson(evidence).getBytes(java.nio.charset.StandardCharsets.UTF_8);if(bytes.length>16*1024*1024||Files.getFileStore(out).getUsableSpace()-bytes.length<2L*1024*1024*1024)throw new IllegalStateException("Bounded retained evidence required");Files.write(out.resolve("native-store-network.json"),bytes,StandardOpenOption.CREATE_NEW);}catch(Throwable export){if(failure!=null)failure.addSuppressed(export);else throw export;}
        }
    }
}
