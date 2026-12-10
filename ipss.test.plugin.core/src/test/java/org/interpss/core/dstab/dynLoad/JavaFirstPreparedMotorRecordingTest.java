package org.interpss.core.dstab.dynLoad;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.interpss.CorePluginTestSetup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.device.PreparedDeviceState;

/** Imported typed/table motor observation parity; no equation or speed claim. */
class JavaFirstPreparedMotorRecordingTest extends CorePluginTestSetup {
    @TempDir Path temp;
    private record Result(StateMonitor monitor,List<Map<String,Long>> points,long samples){}
    private static Map<String,Long> physical(com.interpss.dstab.BaseDStabNetwork<?,?> net) {
        var out=new TreeMap<String,Long>();
        for(var raw:net.getBusList()) {
            var bus=(com.interpss.dstab.BaseDStabBus<?,?>)raw;String id=bus.getId();
            out.put(id+".v",Double.doubleToRawLongBits(bus.getVoltageMag()));out.put(id+".a",Double.doubleToRawLongBits(bus.getVoltageAng()));out.put(id+".f",Double.doubleToRawLongBits(bus.getFreq()));
            if(bus.getDynLoadModelList()!=null)for(var load:bus.getDynLoadModelList())if(load instanceof IntegrationStateAccess state) {
                String prefix=id+"."+load.getId();
                state.getIntegrationStates().forEach((key,value)->out.put(prefix+".x."+key,Double.doubleToRawLongBits(value)));
                state.getIntegrationHistories().forEach((key,value)->out.put(prefix+".h."+key,Double.doubleToRawLongBits(value)));
            }
            for(var gen:bus.getContributeGenList())if(((com.interpss.dstab.DStabGen)gen).getMach()!=null) {
                var m=((com.interpss.dstab.DStabGen)gen).getMach();out.put(m.getId()+".angle",Double.doubleToRawLongBits(m.getAngle()));out.put(m.getId()+".speed",Double.doubleToRawLongBits(m.getSpeed()));
                out.put(m.getId()+".efd",Double.doubleToRawLongBits(m.getEfd()));out.put(m.getId()+".pm",Double.doubleToRawLongBits(m.getPm()));
            }
        }
        return out;
    }
    private static void initialize(com.interpss.simu.SimuContext context,Runnable receivingPrerequisite)throws Exception {
        var a=context.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.001);a.setTotalSimuTimeSec(.1);
        var empty=new StateMonitor();empty.prepareMonitoring(true);a.setSimuOutputHandler(empty);a.setSolver(new DStabSolverImpl(a));
        var net=context.getDStabilityNet();net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus2",net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new org.apache.commons.math3.complex.Complex(0,.2),null,.03,.02),"typed-motor-fault");
        receivingPrerequisite.run();assertTrue(a.initialization());
    }
    private Result run(boolean family,boolean induction,boolean typed)throws Exception {
        com.interpss.simu.SimuContext context;List<? extends com.interpss.dstab.dynLoad.DynLoadModel> models;
        if(induction) {
            var h=new JavaFirstCompositeMotorIntegrationTest();h.temp=temp;var f=h.network(family?"COMPOSITE_MOTOR":null,true,false);
            context=f.context();initialize(context,()->{
                if(f.model().getData().value(8)==1){var bus=f.model().getDStabBus();bus.setInitLoad(new org.apache.commons.math3.complex.Complex(bus.getLoadP(),bus.getLoadQ()));}
            });
            models=JavaFirstCompositeMotorIntegrationTest.motors(f).stream().map(m->(com.interpss.dstab.dynLoad.DynLoadModel)m).toList();
        } else {
            var h=new JavaFirstLd1pacPortIntegrationTest();h.temp=temp;
            var f=h.load(family?"LD1PAC":null,Files.readString(JavaFirstLd1pacPortIntegrationTest.DYR),Files.readString(JavaFirstLd1pacPortIntegrationTest.CASE.resolve("load-network.raw")));
            context=f.context();initialize(context,()->{});models=List.of(f.motor());
        }
        var a=context.getDynSimuAlgorithm();var net=context.getDStabilityNet();var solver=(DStabSolverImpl)a.getSolver();
        var monitor=new StateMonitor();
        for(var model:models) {
            assertTrue(((PreparedDeviceState)model).isPreparedStateStorageOwned(),"Initialization with no requested outputs must keep table ownership");
            assertTrue(model.getDStabBus().getDynamicBusDeviceList().contains(model));
            monitor.addDynDeviceMonitor(induction?StateMonitor.DynDeviceType.InductionMotor:StateMonitor.DynDeviceType.ACMotor,model.getExtendedDeviceId());
        }
        monitor.prepareMonitoring(true,200);a.setSimuOutputHandler(monitor);a.setOutputPerSteps(4);solver.setPreparedTypedMotorOutputEnabled(typed);
        assertTrue(solver.procInitOutputEvent());var points=new ArrayList<Map<String,Long>>();points.add(physical(net));
        for(int k=0;k<100;k++) {
            if(k==20||k==70)for(var model:models)assertTrue(model.changeLoad(k==20?-.25:-.75));
            assertTrue(a.solveDEqnStep(true));points.add(physical(net));
        }
        assertEquals(.1,solver.getSimuTime(),1e-12);return new Result(monitor,points,solver.getPreparedTypedMotorSamples());
    }
    private static void compare(Result old,Result typed,boolean induction) {
        assertEquals(0,old.samples());assertTrue(typed.samples()>0,"Actual imported typed producer required");assertEquals(old.points(),typed.points());
        var a=old.monitor();var b=typed.monitor();
        var left=induction?List.of(a.getMotorPTable(),a.getMotorQTable(),a.getMotorSlipTable(),a.getMotorTeTable(),a.getMotorTmTable(),a.getMotorFuvTable()):List.of(a.getAcMotorPTable(),a.getAcMotorQTable(),a.getAcMotorStateTable(),a.getAcMotorRemainFractionTable());
        var right=induction?List.of(b.getMotorPTable(),b.getMotorQTable(),b.getMotorSlipTable(),b.getMotorTeTable(),b.getMotorTmTable(),b.getMotorFuvTable()):List.of(b.getAcMotorPTable(),b.getAcMotorQTable(),b.getAcMotorStateTable(),b.getAcMotorRemainFractionTable());
        int samples=0;
        for(int c=0;c<left.size();c++)for(var object:left.get(c).entrySet()) {
            var target=right.get(c).get(object.getKey());assertEquals(object.getValue().keySet(),target.keySet());
            for(var entry:object.getValue().entrySet()) {var other=target.get(entry.getKey());samples++;assertEquals(Double.doubleToRawLongBits(entry.getValue().t),Double.doubleToRawLongBits(other.t));assertEquals(Double.doubleToRawLongBits(entry.getValue().value),Double.doubleToRawLongBits(other.value));}
        }
        assertTrue(samples>20);
    }
    @Test void importedCompressorFaultAndLoadChangesKeepAllSelectedBits(){assertDoesNotThrow(()->{for(boolean family:new boolean[]{false,true})compare(run(family,false,false),run(family,false,true),false);});}
    @Test void importedInductionMotorFaultAndProtectionKeepAllSelectedBits(){assertDoesNotThrow(()->{for(boolean family:new boolean[]{false,true})compare(run(family,true,false),run(family,true,true),true);});}
}
