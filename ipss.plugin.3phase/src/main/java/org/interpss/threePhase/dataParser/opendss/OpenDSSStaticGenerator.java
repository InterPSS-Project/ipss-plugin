package org.interpss.threePhase.dataParser.opendss;

import com.interpss.core.threephase.impl.VoltageLimited3PGenImpl;

/** OpenDSS model metadata and snapshot compatibility for the Core generator runtime. */
public class OpenDSSStaticGenerator extends VoltageLimited3PGenImpl {
    static {
        com.interpss.state.threephase.Static3PGenState.registerExtension(OpenDSSStaticGenerator.class,
            new com.interpss.state.threephase.Static3PGenState.Extension(OpenDSSStaticGenerator::new,
                source -> {
                    var model=(OpenDSSStaticGenerator)source;
                    return java.util.Map.of("model",(double)model.getOpenDssModel(),"minimumVoltage",model.getVminpu(),"maximumVoltage",model.getVmaxpu());
                },
                (target,state) -> {
                    var model=(OpenDSSStaticGenerator)target;
                    model.setOpenDssModel(state.get("model").intValue());
                    model.setVminpu(state.get("minimumVoltage"));model.setVmaxpu(state.get("maximumVoltage"));
                }));
    }


    private int openDssModel = 1;
    public int getOpenDssModel() { return openDssModel; }
    public void setOpenDssModel(int model) {
        openDssModel=model;
        setVoltageLimitFallbackEnabled(model==1);
    }
    public double getVminpu() { return getMinimumVoltagePu(); }
    public void setVminpu(double value) { setMinimumVoltagePu(value); }
    public double getVmaxpu() { return getMaximumVoltagePu(); }
    public void setVmaxpu(double value) { setMaximumVoltagePu(value); }
}
