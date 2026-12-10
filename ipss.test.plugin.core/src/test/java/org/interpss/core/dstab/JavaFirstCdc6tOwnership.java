package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import com.interpss.dstab.hvdc.model.*;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.BaseDStabBus;
import com.interpss.dstab.BaseDStabNetwork;
/** Test construction/ownership observer only; all numerical laws remain in Core. */
public final class JavaFirstCdc6tOwnership {
    private JavaFirstCdc6tOwnership(){ }
    private static boolean selected(){return DynModelSelector.fromSystemProperty().family("CDC6T");}
    private static <T> T check(T value,Class<?> legacy,Class<?> family){if(selected())assertInstanceOf(family,value);else assertEquals(legacy,value.getClass());return value;}
    public static Cdc6tMeasurements measurements(double v,double i,double r){return check(selected()?new FamilyCdc6tMeasurements(v,i,r):new Cdc6tMeasurements(v,i,r),Cdc6tMeasurements.class,FamilyCdc6tMeasurements.class);}
    public static Cdc6tConductingLink link(Cdc6tConverterBoundary r,Cdc6tConverterBoundary i,double ohms,double alpha,double gamma){return link(r,i,ohms,alpha,gamma,Cdc6tConductingLink.InverterControl.SCHEDULED_VOLTAGE);}
    public static Cdc6tConductingLink link(Cdc6tConverterBoundary r,Cdc6tConverterBoundary i,double ohms,double alpha,double gamma,Cdc6tConductingLink.InverterControl mode){return link(r,i,ohms,alpha,gamma,mode,0);}
    public static Cdc6tConductingLink link(Cdc6tConverterBoundary r,Cdc6tConverterBoundary i,double ohms,double alpha,double gamma,Cdc6tConductingLink.InverterControl mode,double margin){return check(selected()?new FamilyCdc6tConductingLink(r,i,ohms,alpha,gamma,mode,margin):new Cdc6tConductingLink(r,i,ohms,alpha,gamma,mode,margin),Cdc6tConductingLink.class,FamilyCdc6tConductingLink.class);}
    public static Cdc6tNormalRuntime runtime(Cdc6tMeasurements m,Cdc6tCurrentOrder order,Cdc6tVoltageCurrentLimit limit,Cdc6tConductingLink link){return runtime(m,order,limit,link,0);}
    public static Cdc6tNormalRuntime runtime(Cdc6tMeasurements m,Cdc6tCurrentOrder order,Cdc6tVoltageCurrentLimit limit,Cdc6tConductingLink link,double minimum){return check(selected()?new FamilyCdc6tNormalRuntime((FamilyCdc6tMeasurements)m,order,limit,(FamilyCdc6tConductingLink)link,minimum):new Cdc6tNormalRuntime(m,order,limit,link,minimum),Cdc6tNormalRuntime.class,FamilyCdc6tNormalRuntime.class);}
    public static Cdc6tProtectionCoordinator protection(Cdc6tRectifierProtection r,Cdc6tInverterProtection i,Cdc6tBypassProtection b,Cdc6tModeSwitch mode,Cdc6tRecoveryRamp ramp){return protection(r,i,b,mode,ramp,Cdc6tProtectionCoordinator.TimerSampling.ENDPOINT);}
    public static Cdc6tProtectionCoordinator protection(Cdc6tRectifierProtection r,Cdc6tInverterProtection i,Cdc6tBypassProtection b,Cdc6tModeSwitch mode,Cdc6tRecoveryRamp ramp,Cdc6tProtectionCoordinator.TimerSampling sampling){return check(selected()?new FamilyCdc6tProtectionCoordinator(r,i,b,mode,ramp,sampling):new Cdc6tProtectionCoordinator(r,i,b,mode,ramp,sampling),Cdc6tProtectionCoordinator.class,FamilyCdc6tProtectionCoordinator.class);}
    public static Cdc6tNormalTerminalPorts ports(String id,BaseDStabBus<?,?> r,BaseDStabBus<?,?> i,Cdc6tNormalRuntime runtime,double vi,double current,double vr){return ports(id,r,i,runtime,vi,current,vr,null);}
    public static Cdc6tNormalTerminalPorts ports(String id,BaseDStabBus<?,?> r,BaseDStabBus<?,?> i,Cdc6tNormalRuntime runtime,double vi,double current,double vr,Cdc6tProtectionCoordinator protection){return check(selected()?new FamilyCdc6tNormalTerminalPorts(id,r,i,runtime,vi,current,vr,protection):new Cdc6tNormalTerminalPorts(id,r,i,runtime,vi,current,vr,protection),Cdc6tNormalTerminalPorts.class,FamilyCdc6tNormalTerminalPorts.class);}
    public static Cdc6tNetworkPreparation.Binding prepare(BaseDStabNetwork<?,?> network,Cdc6tParameters parameters){return checked(Cdc6tNetworkPreparation.prepare(network,parameters));}
    public static Cdc6tNetworkPreparation.Binding prepare(BaseDStabNetwork<?,?> network,Cdc6tParameters parameters,double threshold){return checked(Cdc6tNetworkPreparation.prepare(network,parameters,threshold));}
    public static Cdc6tNetworkPreparation.Binding checked(Cdc6tNetworkPreparation.Binding binding){if(binding!=null){check(binding.runtime(),Cdc6tNormalRuntime.class,FamilyCdc6tNormalRuntime.class);check(binding.protection(),Cdc6tProtectionCoordinator.class,FamilyCdc6tProtectionCoordinator.class);check(binding.ports(),Cdc6tNormalTerminalPorts.class,FamilyCdc6tNormalTerminalPorts.class);}return binding;}
}
