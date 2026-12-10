package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.CorePluginTestSetup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.controller.runtime.IntegrationStateMonitor;
import com.interpss.dstab.device.NetworkIterationAware.Context;
import com.interpss.dstab.hvdc.model.*;

/** Imported physical endpoints, complete numerical rows and prepared-link replay.
 * Reference capture qualification remains separate from exact legacy-port parity. */
@ResourceLock(DynModelSelector.PROPERTY)
public class JavaFirstCdc6tPortIntegrationTest extends CorePluginTestSetup {
    @TempDir Path folder;
    private long endpoints;
    record Fixture(com.interpss.simu.SimuContext context,Cdc6tNetworkPreparation.Binding binding,List<Cdc6tNetworkTransition> events){ }
    static Object invoke(String name,Class<?>[] types,Object... args)throws Exception{
        var m=Cdc6tDyrImportTest.class.getDeclaredMethod(name,types);m.setAccessible(true);try{return m.invoke(new Cdc6tDyrImportTest(),args);}catch(InvocationTargetException e){if(e.getCause() instanceof Exception x)throw x;throw e;}
    }
    static double[] source()throws Exception{return (double[])invoke("constants",new Class<?>[0]);}
    Fixture fixture(String tag,boolean selected,boolean shared,int profile,double h,boolean imported)throws Exception{
        String prior=System.getProperty(DynModelSelector.PROPERTY);System.setProperty(DynModelSelector.PROPERTY,selected?"CDC6T":"");
        try{
            Path dir=Files.createDirectories(folder.resolve(tag));var context=(com.interpss.simu.SimuContext)invoke("source",new Class<?>[]{Path.class},dir);var n=context.getDStabilityNet();var a=context.getDynSimuAlgorithm();var owner=(HvdcLine2TLCC<?>)n.getSpecialBranchList().getFirst();double[] data=source();
            data[4]=.9;data[5]=.94;data[24]=.002;data[25]=.9;data[26]=.002;data[29]=.002;
            if(profile==3){data[2]=.000999;data[3]=.001;data[31]=.001001;}
            String record=imported?(String)invoke("record",new Class<?>[]{String.class,double[].class},owner.getName(),data):"";
            invoke("parse",new Class<?>[]{com.interpss.simu.SimuContext.class,Path.class,String.class},context,dir,record);
            if(profile==4){
                owner.setDcLineControlMode(com.interpss.core.aclf.hvdc.HvdcControlMode.DC_CURRENT);owner.setCurrentDemand(1000);
                owner.setRectifierControlMode(com.interpss.core.aclf.hvdc.HvdcControlMode.DC_CURRENT);owner.setInverterControlMode(com.interpss.core.aclf.hvdc.HvdcControlMode.FIRING_ANGLE);
                owner.getInverter().setFiringAngLimit(new org.interpss.numeric.datatype.LimitType(15,15));
            }
            invoke("solve",new Class<?>[]{com.interpss.dstab.algo.DynamicSimuAlgorithm.class},a);
            Cdc6tNetworkPreparation.Binding direct=null;
            if(!imported){
                // Explicit selection must win even when the process property says the opposite.
                System.setProperty(DynModelSelector.PROPERTY,selected?"":"CDC6T");
                var selector=DynModelSelector.legacy().use("CDC6T",selected?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY);
                direct=Cdc6tModels.prepare(selector,n,new Cdc6tParameters(owner.getName(),data));direct.ports().attach();
            }
            a.setSimuStepSec(h);a.setTotalSimuTimeSec(.12);a.setSimuOutputHandler(new StateMonitor());
            if(shared)a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));
            if(profile!=0)n.addDynamicEvent(DStabObjectFactory.createBusFaultEvent(profile==2?"Bus9":"Bus7",n,SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.03,.02),"TerminalFault");
            assertTrue(a.initialization());var binding=imported?Cdc6tDyrModel.models(n).getFirst().getBinding():direct;assertNotNull(binding);
            assertEquals(selected,binding.runtime() instanceof FamilyCdc6tNormalRuntime);assertEquals(selected,binding.protection() instanceof FamilyCdc6tProtectionCoordinator);assertEquals(selected,binding.ports() instanceof FamilyCdc6tNormalTerminalPorts);
            assertArrayEquals(data,imported?Cdc6tDyrModel.models(n).getFirst().getParameters().copySourceConstants():new Cdc6tParameters(owner.getName(),data).copySourceConstants());
            var events=new ArrayList<Cdc6tNetworkTransition>();binding.ports().setTransitionObserver(events::add);return new Fixture(context,binding,events);
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static Object field(Object object,String name)throws Exception{
        for(Class<?> type=object.getClass();type!=null;type=type.getSuperclass())try{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(NoSuchFieldException absent){ }
        throw new NoSuchFieldException(name);
    }
    static void bits(double[] expected,double[] actual,String key){assertEquals(expected.length,actual.length,key);for(int i=0;i<expected.length;i++)assertEquals(Double.doubleToRawLongBits(expected[i]),Double.doubleToRawLongBits(actual[i]),key+"["+i+"]");}
    static double[] column(ModelFamily<?> f,int row,double[][] matrix){double[] out=new double[matrix.length];for(int i=0;i<out.length;i++)out[i]=matrix[i][row];return out;}
    static void addFamily(Map<String,double[]> out,String key,ModelFamily<?> f,int row){out.put(key+".p",column(f,row,f.store().p));out.put(key+".d",column(f,row,f.store().d));if(f.store().x.length>0)out.put(key+".x",column(f,row,f.store().x));if(f.layout().namedInputs())out.put(key+".u",column(f,row,f.store().u));else {assertEquals(0,f.layout().inputs().length,"No physical CDC6T inputs use framework slots");for(int i=0;i<f.store().u.length;i++)if(i==In.EFD0)assertEquals(0,f.store().u[i][row],0,"Reserved receiving slot remains unused");else assertNull(f.store().u[i]);}}
    static double number(Object x){return x instanceof Boolean b?b?1:0:x instanceof Long l?Double.longBitsToDouble(l):x instanceof Enum<?> e?e.ordinal():(Double)x;}
    static Map<String,double[]> snapshot(Cdc6tNetworkPreparation.Binding b)throws Exception{
        var out=new LinkedHashMap<String,double[]>();var runtime=b.runtime();var measurements=(Cdc6tMeasurements)field(runtime,"measurements");var link=(Cdc6tConductingLink)field(runtime,"link");
        if(runtime instanceof FamilyCdc6tNormalRuntime f)addFamily(out,"runtime",f.getFamily(),f.getRow());
        else{double[] d=new double[17];System.arraycopy(field(runtime,"states"),0,d,0,3);System.arraycopy(field(runtime,"boundary"),0,d,3,8);System.arraycopy(field(runtime,"currents"),0,d,11,4);d[15]=number(field(runtime,"boundaryAmperes"));d[16]=number(field(runtime,"boundaryReady"));out.put("runtime.p",new double[]{number(field(runtime,"minimumCurrentAmperes"))});out.put("runtime.d",d);}
        if(measurements instanceof FamilyCdc6tMeasurements f)addFamily(out,"measurements",f.getFamily(),f.getRow());
        else{
            double[] d=new double[29];boolean[] algebraic=(boolean[])field(measurements,"algebraic");for(int i=0;i<3;i++)d[i]=algebraic[i]?1:0;d[3]=number(field(measurements,"hasAlgebraic"));d[4]=number(field(measurements,"initialized"));d[5]=number(field(measurements,"pending"));d[6]=number(field(measurements,"pendingStep"));
            String[] banks={"origin","firstRate","rate","candidate","commandState"};for(int i=0;i<banks.length;i++)System.arraycopy(field(measurements,banks[i]),0,d,7+3*i,3);
            var monitor=((IntegrationStateMonitor)field(measurements,"monitor")).valueState();d[22]=IntegrationStateMonitor.Stage.valueOf(monitor.stage).ordinal();for(int i=0;i<3;i++){d[23+i]=Double.longBitsToDouble(monitor.states[i]);d[26+i]=Double.longBitsToDouble(monitor.rates[i]);}
            out.put("measurements.p",((double[])field(measurements,"time")).clone());out.put("measurements.d",d);out.put("measurements.x",((double[])field(measurements,"state")).clone());out.put("measurements.u",((double[])field(measurements,"input")).clone());
        }
        if(link instanceof FamilyCdc6tConductingLink f)addFamily(out,"link",f.getFamily(),f.getRow());
        else{out.put("link.d",((double[])field(link,"trial")).clone());String[] names={"resistance","alphaMinimum","gammaMinimum","inverterControl","currentMargin"};double[] p=new double[5];for(int i=0;i<5;i++)p[i]=number(field(link,names[i]));out.put("link.p",p);}
        if(b.protection() instanceof FamilyCdc6tProtectionCoordinator f)addFamily(out,"protection",f.getFamily(),f.getRow());
        else{double[] p=new double[25],d=new double[94];var method=Cdc6tProtectionCoordinator.class.getDeclaredMethod("copyFamilyPreparation",double[].class,double[].class);method.setAccessible(true);method.invoke(b.protection(),p,d);out.put("protection.p",p);out.put("protection.d",d);}
        var ports=b.ports();if(ports instanceof FamilyCdc6tNormalTerminalPorts f)addFamily(out,"ports",f.getFamily(),f.getRow());
        else{
            String[] names={"initialInjectionPending","initialNetworkPending","coordinatorTrial","networkTrial","commitNetworkTrial","staggeredEndpointPending","boundaryTrial","predictorNetworkTrial","externalEventPending","staggeredEndpoint","staggeredInterval","acceptedDcVoltage","trialDcVoltage","protectionTrialTime","inputDiscontinuityVersion","pendingLocalLeft","acceptedLocalLeft","actionInputDiscontinuity","acceptedMode"};double[] d=new double[40];for(int i=0;i<names.length;i++)d[i]=number(field(ports,names[i]));String[] banks={"currents","electrical","pendingLocalLeftRates","acceptedLocalLeftRates","transitionStates"};int[] offsets={19,23,31,34,37};for(int i=0;i<banks.length;i++){double[] values=(double[])field(ports,banks[i]);if(values!=null)System.arraycopy(values,0,d,offsets[i],values.length);}out.put("ports.d",d);out.put("ports.p",new double[]{number(field(ports,"initialVi")),number(field(ports,"initialCurrent")),number(field(ports,"initialVr"))});
        }
        return out;
    }
    void same(Fixture n,Fixture f)throws Exception{
        var a=n.context.getDynSimuAlgorithm();var b=f.context.getDynSimuAlgorithm();assertEquals(a.getSimuTime(),b.getSimuTime(),0);
        for(String id:List.of("Bus7","Bus9"))assertEquals(n.context.getDStabilityNet().getBus(id).getVoltage(),f.context.getDStabilityNet().getBus(id).getVoltage());
        assertEquals(n.binding.ports().rectifierPort().getOutputObject(),f.binding.ports().rectifierPort().getOutputObject());assertEquals(n.binding.ports().inverterPort().getOutputObject(),f.binding.ports().inverterPort().getOutputObject());
        var expected=snapshot(n.binding);var actual=snapshot(f.binding);assertEquals(expected.keySet(),actual.keySet());for(var key:expected.keySet())bits(expected.get(key),actual.get(key),key);
        assertEquals(n.binding.runtime().getIntegrationStates(),f.binding.runtime().getIntegrationStates());assertEquals(n.binding.runtime().getStateDerivativeSnapshot(),f.binding.runtime().getStateDerivativeSnapshot());assertEquals(n.events,f.events);endpoints++;
    }
    @Test void importedFlatFaultAndMaskTrajectoriesMatchEveryRowUnderBothSolvers()throws Exception{
        int pairs=0,actions=0;
        for(boolean shared:new boolean[]{false,true})for(double h:new double[]{.0005,.00025})for(int profile=0;profile<4;profile++){
            String tag="case-"+(pairs++);var n=fixture(tag+"-legacy",false,shared,profile,h,true);var f=fixture(tag+"-family",true,shared,profile,h,true);same(n,f);
            while(n.context.getDynSimuAlgorithm().getSimuTime()<.12-h/2){assertTrue(n.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context.getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);}actions+=f.events.size();
        }
        assertEquals(16,pairs);assertTrue(actions>0,"Require actual accepted internal switching");System.out.println("CDC6T paired imported endpoints="+endpoints+" actions="+actions);
    }
    @Test void importedCompositeCheckpointReplaysModelRowsBeforeContinuingTheSolver()throws Exception{
        for(boolean shared:new boolean[]{false,true}){
            var n=fixture("replay-"+shared+"-legacy",false,shared,1,.0005,true);var f=fixture("replay-"+shared+"-family",true,shared,1,.0005,true);for(int tick=0;tick<40;tick++){assertTrue(n.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context.getDynSimuAlgorithm().solveDEqnStep(true));}same(n,f);
            var ports=(FamilyCdc6tNormalTerminalPorts)f.binding.ports();var bus=f.context.getDStabilityNet().getBus("Bus7");Complex voltage=bus.getVoltage();ports.checkpoint();bus.setVoltage(new Complex(.005,0));
            var port=ports.rectifierPort();port.beginNetworkSolution(new Context("INITIAL",.03,.03,50,1e-6,true));port.beforeNetworkIteration(0);assertEquals(Cdc6tNormalRuntime.OperatingMode.BLOCKED,f.binding.protection().operatingMode());port.endNetworkSolution(false);f.binding.runtime().step(.0005,0);
            ports.restore();bus.setVoltage(voltage);same(n,f);assertTrue(n.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context.getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);
        }
    }
    @Test void explicitFactorySelectionOverridesOppositePropertyOnRealSolvedEquipment()throws Exception{
        for(boolean shared:new boolean[]{false,true}){
            var n=fixture("explicit-"+shared+"-legacy",false,shared,0,.0005,false);var f=fixture("explicit-"+shared+"-family",true,shared,0,.0005,false);same(n,f);
            for(int tick=0;tick<20;tick++){assertTrue(n.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context.getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);}
        }
    }
    @Test void importedConstantGammaCurrentControlRetainsStaticPreparationAndFaultParity()throws Exception{
        for(boolean shared:new boolean[]{false,true}){
            var n=fixture("gamma-"+shared+"-legacy",false,shared,4,.0005,true);var f=fixture("gamma-"+shared+"-family",true,shared,4,.0005,true);same(n,f);
            assertEquals(Cdc6tCurrentOrder.Mode.CURRENT,f.binding.operatingPoint().mode());double[] boundary=new double[8];f.binding.runtime().readBoundary(boundary,0);assertEquals(15,Math.toDegrees(boundary[5]),1e-9);
            assertEquals(20,Cdc6tDyrModel.models(f.context.getDStabilityNet()).getFirst().getParameters().copySourceConstants()[1],0,"Static gamma supersedes but cannot rewrite the entered dynamic constant");
            while(n.context.getDynSimuAlgorithm().getSimuTime()<.12-.00025){assertTrue(n.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(f.context.getDynSimuAlgorithm().solveDEqnStep(true));same(n,f);}assertFalse(f.events.isEmpty());
        }
        System.out.println("CDC6T paired constant-gamma endpoints="+endpoints);
    }

}
