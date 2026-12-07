package org.interpss.core.adapter.builder.dstab;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.interpss.CorePluginTestSetup;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import com.interpss.dstab.controller.gov.hygovr.PsseHygovrGovernorData;
import com.interpss.dstab.controller.gov.lcfb1.Lcfb1Data;
import com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController;
import com.interpss.dstab.mach.model.GenqecData;
import com.interpss.dstab.algo.DynamicSimuMethod;

/** Analytic unequal-base terminal-power and speed-reference checks for both HYGOVR selections. */
class JavaFirstHygovrLcfb1Test extends CorePluginTestSetup {
    private static final double TOL=1e-9;
    private static double reference(com.interpss.dstab.mach.MachineController c)throws Exception{return (double)c.getClass().getMethod("getRefPoint").invoke(c);}
    private static DStabNetworkBuilder classicalMachineBuilder()throws Exception{var b=DStabBuilderTestFixture.createBuilder();b.addGencls("Bus1","1",100,16.5,5,0,0,.25);return b;}
    private static void step(Lcfb1PrefController c,double dt){c.nextStep(dt,DynamicSimuMethod.MODIFIED_EULER,0);c.nextStep(dt,DynamicSimuMethod.MODIFIED_EULER,1);}
    @Test
    void genqecHydroTransducerMeasuresTerminalPowerOnTurbineBase() throws Exception {
        for(boolean family:new boolean[]{false,true}){
        var builder = DStabBuilderTestFixture.createBuilder();
        var network = builder.getDStabNetwork();
        var bus = network.getDStabBus("Bus1");
        var machine = builder.addGenqec("Bus1", "1", 100.0, 16.5,
                new GenqecData(3.17, 0.0, .025,
                        2.37, 1.87, .32, .52, .28, .20, .19,
                        6.81, .85, .02, .02, .233, .797,
                        0.0, 0.0, 0.0, .1, 1));
        machine.setRa(.025);
        var hydro = new PsseHygovrGovernorData();
        hydro.setR(.05);
        hydro.setAt(1.0);
        hydro.setTw(1.0);
        hydro.setTrate(80.0);
        var nativeGovernor = builder.addGovHygovr1("Bus1", "1", hydro);
        com.interpss.dstab.mach.MachineController governor=nativeGovernor;
        if(family){machine.getControllerList().remove(nativeGovernor);governor=(com.interpss.dstab.mach.MachineController)com.interpss.dstab.controller.gov.hygovr.HygovrModels.install(com.interpss.dstab.controller.equation.DynModelSelector.legacy().use("HYGOVR",com.interpss.dstab.controller.equation.DynModelSelector.Implementation.FAMILY),nativeGovernor.getId(),nativeGovernor.getName(),nativeGovernor.getData(),machine);}
        var controller = builder.addLcfb1("Bus1", "1",
                new Lcfb1Data(0, 1, 0, .1, 0, .1, 0, .1, .5));

        double scale = 100.0 / 80.0;
        double dispatch = machine.getParentGen().getGen().getReal();
        assertTrue(controller.initStates(bus));
        assertEquals(dispatch * scale, controller.getPowerSetpoint(), TOL);
        assertTrue(machine.initStates(bus));
        assertTrue(governor.initStates(bus, machine));
        machine.getIgen();
        assertEquals(dispatch, machine.getTerminalActivePower(), 1.0e-7);
        assertTrue(machine.getPe() - dispatch > .005);
        step(controller, .01);
        assertEquals(dispatch * scale, controller.getSensedPower(), 1.0e-7);

        bus.setVoltage(.98, .025);
        assertEquals(dispatch, machine.getTerminalActivePower(), 1.0e-7);
        var voltage = bus.getVoltage();
        var current = machine.getIgen().subtract(voltage.multiply(machine.getYgen()));
        double terminalPower = voltage.multiply(current.conjugate()).getReal() / machine.getRating();
        double swingInput = machine.getPe();
        assertTrue(Math.abs(terminalPower - dispatch) > 1.0e-4);
        assertEquals(terminalPower, machine.getTerminalActivePower(), TOL);
        step(controller, .01);
        assertEquals(scale * (dispatch + .095 * (terminalPower - dispatch)),
                controller.getSensedPower(), 1.0e-7);
        assertEquals(swingInput, machine.getPe(), 0.0);
    }
    }
    @Test
    void preservesHydroDigitalGovernorSpeedReference() throws Exception {
        for(boolean family:new boolean[]{false,true}){
        var builder = classicalMachineBuilder();
        var machine = builder.getDStabNetwork().getMachine("Bus1-mach1");
        machine.setPm(.4); machine.setPe(.4); machine.setSpeed(1);
        var data = new com.interpss.dstab.controller.gov.hygovr.PsseHygovrGovernorData();
        data.setR(.05); data.setAt(1); data.setTrate(0); data.setTw(1);
        var nativeGovernor = builder.addGovHygovr1("Bus1", "1", data);
        com.interpss.dstab.mach.MachineController governor=nativeGovernor;
        if(family){machine.getControllerList().remove(nativeGovernor);governor=(com.interpss.dstab.mach.MachineController)com.interpss.dstab.controller.gov.hygovr.HygovrModels.install(com.interpss.dstab.controller.equation.DynModelSelector.legacy().use("HYGOVR",com.interpss.dstab.controller.equation.DynModelSelector.Implementation.FAMILY),nativeGovernor.getId(),nativeGovernor.getName(),nativeGovernor.getData(),machine);}
        assertTrue(governor.initStates(machine.getDStabBus(), machine));
        double reference = reference(governor);
        assertEquals(.02, reference, TOL);
        var controller = builder.addLcfb1("Bus1", "1",
                new Lcfb1Data(0, 1, 0, 0, 0, 1, .1, 0, .025));
        assertTrue(controller.initStates(machine.getDStabBus()));
        step(controller, .001);
        assertEquals(reference, reference(governor), TOL);
        machine.setPe(.3);step(controller, .001);
        assertEquals(reference + .01, reference(governor), TOL);
    }
    }
}
