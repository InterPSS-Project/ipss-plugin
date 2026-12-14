package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.interpss.dstab.relay.*;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.relay.model.GeneratorTripTiming;
import com.interpss.dstab.relay.model.GeneratorTripSource;

/** Cold identity conversion and actual thin-owner timing/action integration, not a physical-engine owner. */
class GeneratorTripKernelPairTest {
    private AbstractGeneratorTripRelayModel relay(boolean frequency,double pickup,double breaker) throws Exception {
        var net=com.interpss.simu.util.sample.SampleDStabTestingCases.sample3BusDStab_StaticLoads();net.setFrequency(60);
        assertTrue(com.interpss.core.LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net).loadflow());
        net.setStaticLoadIncludedInYMatrix(true);net.formYMatrix4DStab();
        var bus=net.getDStabBus("Bus-1");var target=net.getDStabBus("Bus-3");var gen=(DStabGen)target.getContributeGen("G1");
        bus.setVoltageMag(1);bus.setFreq(1);
        var data=frequency?new GeneratorTripRelayData(59.9,60.1,pickup,breaker):new GeneratorTripRelayData(.9,1.1,pickup,breaker);
        AbstractGeneratorTripRelayModel relay=frequency?new FrqtpatRelayModel(904,bus,target,gen,data):new VtgtpatRelayModel(904,bus,target,gen,data);
        var cold=relay.coldConfiguration();assertSame(bus,cold.monitoredBus());assertSame(target,cold.targetBus());
        assertSame(gen,cold.targetGenerator());assertTrue(gen.isActive());assertEquals(0,relay.getTimerMemory());
        assertEquals(frequency?GeneratorTripSource.Metric.FREQUENCY_HZ:GeneratorTripSource.Metric.VOLTAGE_PU,cold.metric());
        assertEquals(data.toCoreData(),cold.data());assertTrue(relay.initStates(bus));return relay;
    }
    @Test void bothThinOwnersKeepIndependentRoundedStagesAndExactKernelCoordinates() throws Exception {
        for(boolean frequency:new boolean[]{false,true}){
            var relay=relay(frequency,.0204,.0204);var d=relay.getData().toCoreData();var memory=new GeneratorTripTiming.Memory();
            relay.getMonitoredBus().setVoltageMag(.7);relay.getMonitoredBus().setFreq(1.01);
            for(int tick=1;tick<=40;tick++){
                assertTrue(relay.nextStep(.001,DynamicSimuMethod.MODIFIED_EULER,0));
                GeneratorTripTiming.beginInterval(d,memory,relay.getMonitoredValue());
                assertTrue(relay.nextStep(.001,DynamicSimuMethod.MODIFIED_EULER,1));
                double before=relay.getTimerMemory();assertTrue(relay.afterStep(0));assertEquals(before,relay.getTimerMemory());
                boolean request=GeneratorTripTiming.advanceAccepted(d,memory,relay.getMonitoredValue(),.001);
                assertTrue(relay.afterStep(.001));assertEquals(tick==40,relay.isTripped());assertEquals(request,relay.isTripped());
                assertEquals(Double.doubleToRawLongBits(memory.timerMemory()),Double.doubleToRawLongBits(relay.getTimerMemory()));
                assertEquals(memory.pickedUp(),relay.isPickedUp());
            }
            assertFalse(relay.getTargetGenerator().isActive());assertTrue(relay.didDisconnectTarget());
            assertEquals(1,relay.getAcceptedNetworkActionVersion());assertEquals(.04,relay.getActionTime(),1e-12);
        }
    }
    @Test void zeroTimeEndpointCrossingAndRecoveryDoNotConsumeAnInterval() throws Exception {
        for(boolean frequency:new boolean[]{false,true}){
            var relay=relay(frequency,.002,.002);
            assertTrue(relay.nextStep(.001,DynamicSimuMethod.MODIFIED_EULER,0));
            relay.getMonitoredBus().setVoltageMag(.7);relay.getMonitoredBus().setFreq(1.01);
            assertTrue(relay.afterStep(0));assertFalse(relay.isPickedUp());
            assertTrue(relay.afterStep(.001));assertEquals(0,relay.getTimerMemory());
            assertTrue(relay.afterStep(.001));assertFalse(relay.isPickedUp());
            assertTrue(relay.afterStep(.001));assertTrue(relay.isPickedUp());
            relay.getMonitoredBus().setVoltageMag(1);relay.getMonitoredBus().setFreq(1);
            assertTrue(relay.afterStep(.001));assertFalse(relay.isTripped());
            assertTrue(relay.afterStep(.001));assertTrue(relay.isTripped());
            assertEquals(.005,relay.getActionTime(),1e-12);
            assertTrue(relay.reset());assertFalse(relay.isPickedUp());assertFalse(relay.isTripped());
            assertFalse(relay.didDisconnectTarget());assertTrue(Double.isNaN(relay.getActionTime()));
        }
    }
}
