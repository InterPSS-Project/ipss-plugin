package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;

/** Imported retained-output qualification; no engine tolerance or speed claim. */
class JavaFirstPreparedOutputTraversalTest {
    private record Result(StateMonitor monitor,List<double[]> states,long endpoints,long typedBuses,long typedBranches,long typedMachines) { }
    private static Result run(boolean compiled) throws Exception { return run(compiled,true); }
    private static Result run(boolean compiled,boolean typed) throws Exception {
        return run(compiled,typed,true);
    }
    private static Result run(boolean compiled,boolean typed,boolean typedBranch) throws Exception {
        return run(compiled,typed,typedBranch,true);
    }
    private static Result run(boolean compiled,boolean typed,boolean typedBranch,boolean typedMachine) throws Exception {
        IpssCorePlugin.init();
        var context=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}")
                .loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw","testData/java-first/genrou-sexs.dyr");
        var algo=context.getDynSimuAlgorithm();var net=context.getDStabilityNet();assertTrue(algo.getAclfAlgorithm().loadflow());
        var monitor=new StateMonitor();monitor.addBusStdMonitor("Bus1");monitor.addGeneratorStdMonitor("Bus1-mach1");
        monitor.addBranchStdMonitor(net.getBranchList().get(0).getId());monitor.prepareMonitoring(true);
        var solver=new DStabSolverImpl(algo);solver.setPreparedOutputTraversalEnabled(compiled);solver.setPreparedTypedBusOutputEnabled(typed);solver.setPreparedTypedBranchOutputEnabled(typedBranch);solver.setPreparedTypedMachineOutputEnabled(typedMachine);algo.setSolver(solver);
        algo.setSimuStepSec(.005);algo.setTotalSimuTimeSec(.2);algo.setOutputPerSteps(4);algo.setSimuOutputHandler(monitor);
        net.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",net,
                com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.0525,.05),"fault");
        assertTrue(algo.initialization());var states=new ArrayList<double[]>();
        for(int k=0;k<60;k++) {
            var m=net.getMachine("Bus1-mach1");
            states.add(new double[]{solver.getSimuTime(),m.getAngle(),m.getSpeed(),m.getEfd(),m.getPm(),m.getPe(),m.getQGen()});
            if(solver.getSimuTime()>=.2-1e-12)break;
            assertTrue(algo.solveDEqnStep(true));
        }
        assertEquals(.2,solver.getSimuTime(),1e-12);
        return new Result(monitor,states,solver.getPreparedOutputEndpointUses(),solver.getPreparedTypedBusSamples(),solver.getPreparedTypedBranchSamples(),solver.getPreparedTypedMachineSamples());
    }
    @Test void importedRetainedFaultOutputUsesCompiledTraversalAndKeepsAllSelectedBits() throws Exception {
        var baseline=run(false);var compiled=run(true);assertEquals(0,baseline.endpoints());assertTrue(compiled.endpoints()>0);
        assertEquals(0,baseline.typedBuses());assertTrue(compiled.typedBuses()>0);
        compare(baseline,compiled);
    }
    @Test void importedTypedBusSwitchBackKeepsAllSelectedBits() throws Exception {
        var baseline=run(true,false);var compiled=run(true,true);
        assertTrue(baseline.endpoints()>0);assertTrue(compiled.endpoints()>0);
        assertEquals(0,baseline.typedBuses());assertTrue(compiled.typedBuses()>0);compare(baseline,compiled);
    }
    @Test void importedTypedBranchSwitchBackKeepsAllSelectedBits() throws Exception {
        var baseline=run(true,true,false);var compiled=run(true,true,true);
        assertTrue(baseline.endpoints()>0);assertTrue(compiled.endpoints()>0);
        assertEquals(0,baseline.typedBranches());assertTrue(compiled.typedBranches()>0);compare(baseline,compiled);
    }
    @Test void importedTypedMachineSwitchBackKeepsAllSelectedBits() throws Exception {
        var baseline=run(true,true,true,false);var compiled=run(true,true,true,true);
        assertTrue(baseline.endpoints()>0);assertTrue(compiled.endpoints()>0);
        assertEquals(0,baseline.typedMachines());assertTrue(compiled.typedMachines()>0);compare(baseline,compiled);
    }
    private static void compare(Result baseline,Result compiled) {
        assertEquals(baseline.states().size(),compiled.states().size());
        for(int k=0;k<baseline.states().size();k++)for(int x=0;x<baseline.states().get(k).length;x++)
            assertEquals(Double.doubleToRawLongBits(baseline.states().get(k)[x]),Double.doubleToRawLongBits(compiled.states().get(k)[x]));
        var a=baseline.monitor();var b=compiled.monitor();
        var expected=List.of(a.getBusVoltTable(),a.getBusAngleTable(),a.getBusFreqTable(),a.getMachAngleTable(),a.getMachSpeedTable(),
                a.getMachEfdTable(),a.getMachIfdTable(),a.getMachPeTable(),a.getMachQgenTable(),a.getMachPmTable(),
                a.getBranchFlowPTable(),a.getBranchFlowQTable(),a.getBranchCurrentTable());
        var actual=List.of(b.getBusVoltTable(),b.getBusAngleTable(),b.getBusFreqTable(),b.getMachAngleTable(),b.getMachSpeedTable(),
                b.getMachEfdTable(),b.getMachIfdTable(),b.getMachPeTable(),b.getMachQgenTable(),b.getMachPmTable(),
                b.getBranchFlowPTable(),b.getBranchFlowQTable(),b.getBranchCurrentTable());
        for(int channel=0;channel<expected.size();channel++) {
            assertEquals(expected.get(channel).keySet(),actual.get(channel).keySet());
            for(var object:expected.get(channel).entrySet()) {
                var target=actual.get(channel).get(object.getKey());assertEquals(object.getValue().keySet(),target.keySet());
                for(var point:object.getValue().entrySet()) {
                    assertEquals(Double.doubleToRawLongBits(point.getValue().t),Double.doubleToRawLongBits(target.get(point.getKey()).t));
                    assertEquals(Double.doubleToRawLongBits(point.getValue().value),Double.doubleToRawLongBits(target.get(point.getKey()).value));
                }
            }
        }
        var voltage=b.getBusVoltTable().get("Bus1");
        for(double time:new double[]{.0525,.0525+.05})
            assertEquals(2,voltage.values().stream().filter(v->Math.abs(v.t-time)<1e-12).count(),"Both event sides retained");
        assertFalse(b.getBranchFlowPTable().values().iterator().next().isEmpty());
    }
}
