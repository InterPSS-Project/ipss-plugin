package org.interpss.dstab.relay;

import com.interpss.dstab.BaseDStabBus;
import com.interpss.dstab.DStabGen;

/** PSS/E FRQTPAT under/over-frequency generator trip relay. */
public final class FrqtpatRelayModel extends AbstractGeneratorTripRelayModel {
    public FrqtpatRelayModel(int sourceBusNumber, BaseDStabBus<?, ?> monitoredBus,
            BaseDStabBus<?, ?> targetBus, DStabGen targetGenerator,
            GeneratorTripRelayData data) {
        super("FRQTPAT", sourceBusNumber, monitoredBus, targetBus, targetGenerator, data);
    }

    @Override
    public double getMonitoredValue() {
        return getMonitoredBus().getFreq() * getMonitoredBus().getNetwork().getFrequency();
    }
    @Override public com.interpss.dstab.relay.model.GeneratorTripSource coldConfiguration() {
        return new com.interpss.dstab.relay.model.GeneratorTripSource(getId(),
                com.interpss.dstab.relay.model.GeneratorTripSource.Metric.FREQUENCY_HZ,
                getMonitoredBus(),getTargetBus(),getTargetGenerator(),getData().toCoreData());
    }
}
