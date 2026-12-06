package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.algo.defaultImpl.AbstractDStabSolver;
import org.interpss.dstab.algo.DefaultDynamicSimulationSolver;
import org.interpss.dstab.algo.StaggeredEulerSolver;
import com.interpss.dstab.cache.StateMonitor;
import org.interpss.CorePluginTestSetup;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
import com.interpss.dstab.hvdc.model.*;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.device.NetworkIterationAware.Context;
public class Chvdc2NativeIntervalTest extends CorePluginTestSetup {
 @TempDir Path folder;
 record Fixture(com.interpss.simu.SimuContext context,Chvdc2NetworkPreparation.Binding binding,Chvdc2TerminalPorts ports){}
 Fixture fixture(boolean nativeOwner)throws Exception {return fixture(nativeOwner,.0005);}
 Fixture fixture(boolean nativeOwner,double nominal)throws Exception {
  var f=Cdc6tCoupledNetworkTest.load(folder);var n=f.context().getDStabilityNet();f.ports().rectifierPort().setDStabBus(null);f.ports().inverterPort().setDStabBus(null);
  var link=(HvdcLine2TLCC<?>)n.getSpecialBranchList().getFirst();var parameters=new Chvdc2Parameters(link.getName(),Chvdc2Parameters.Dialect.CHVDC2U1,new int[]{0,0,1},Chvdc2ParametersTest.constants());var b=Chvdc2NetworkPreparation.prepare(n,parameters,nominal,0);
  var ownership=nativeOwner?Chvdc2TerminalPorts.IntegrationOwnership.NATIVE_MODEL:Chvdc2TerminalPorts.IntegrationOwnership.SHARED_DIAGNOSTIC;
  var ports=new Chvdc2TerminalPorts(b,Chvdc2TerminalPorts.ProtectionClock.CALLER_TIME,4,ownership);ports.attach();assertTrue(ports.rectifierPort().initStates(ports.rectifierPort().getDStabBus()));assertTrue(ports.inverterPort().initStates(ports.inverterPort().getDStabBus()));ports.rectifierPort().acceptInitialEndpoint();return new Fixture(f.context(),b,ports);
 }
 static void network(Fixture f,String stage,double start,double time,boolean success,boolean event){var p=f.ports().rectifierPort();p.beginNetworkSolution(new Context(stage,start,time,50,1e-10,event));p.beforeNetworkIteration(0);p.applyConvergedNetworkAction();if(success)p.afterNetworkConvergence();p.endNetworkSolution(success);}
 static void propose(Fixture f,double h,double start,boolean shared){
  var p=f.ports().rectifierPort();double end=start+h;
  if(shared){int partitions=p.staggeredLocalStepCount();if(partitions>1)p.beginStaggeredLocalInterval(h);double[] x=new double[p.staggeredStateCount()],r=new double[x.length];for(int i=0;i<partitions;i++){p.readStaggeredState(x,0);p.evaluateStaggered(h/partitions,r,0);for(int j=0;j<x.length;j++)x[j]+=h/partitions*r[j];p.applyStaggeredState(x,0,h/partitions);if(partitions>1)p.completeStaggeredLocalStep(h/partitions);}p.completeStaggeredStep(h,end);}
  else{p.nextStep(h,DynamicSimuMethod.MODIFIED_EULER,0);network(f,"PREDICTOR",start,end,true,false);p.nextStep(h,DynamicSimuMethod.MODIFIED_EULER,1);}
 }
 static void advance(Fixture f,double h,double start,boolean shared){propose(f,h,start,shared);network(f,shared?"DIRECT":"CORRECTOR",start,start+h,true,false);}
 void clippedInterval(boolean nativeOwner,boolean shared)throws Exception {
  var f=fixture(nativeOwner);double h=.00025;advance(f,h,0,shared);
  assertEquals(h,f.binding().runtime().getIntegrationHistories().get("Accepted time (s)"),0);assertTrue(f.binding().runtime().getIntegrationStates().values().stream().allMatch(Double::isFinite));
 }
 @ParameterizedTest @ValueSource(booleans={false,true}) void nativeOwnerSupportsClippedEventOrStopInterval(boolean shared)throws Exception{clippedInterval(true,shared);}
 @ParameterizedTest @ValueSource(booleans={false,true}) void diagnosticOwnerRetainsClippedEventOrStopInterval(boolean shared)throws Exception{clippedInterval(false,shared);}

 @ParameterizedTest @ValueSource(booleans={false,true}) void rejectedVariableIntervalsRestoreBoundaryHistoryAndRetry(boolean shared)throws Exception{
  var f=fixture(true);var control=fixture(true);double time=0;
  for(double h:new double[]{.00017,.00033,.0005,.00011,.00039}){
   var m=f.binding().runtime();var state=m.getIntegrationStates();var history=m.getIntegrationHistories();var observation=m.getStateDerivativeSnapshot();Object output=f.ports().rectifierPort().getOutputObject();
   propose(f,h,time,shared);network(f,shared?"DIRECT":"CORRECTOR",time,time+h,false,false);
   assertEquals(state,m.getIntegrationStates());assertEquals(history,m.getIntegrationHistories());assertEquals(observation,m.getStateDerivativeSnapshot());assertSame(output,f.ports().rectifierPort().getOutputObject());
   advance(f,h,time,shared);advance(control,h,time,shared);time+=h;
   assertEquals(control.binding().runtime().getIntegrationStates(),m.getIntegrationStates());assertEquals(control.binding().runtime().getIntegrationHistories(),m.getIntegrationHistories());
  }
 }
 @ParameterizedTest @ValueSource(booleans={false,true}) void unappliedScheduledPauseMatchesNoEventCalendar(boolean shared)throws Exception{
  var f=fixture(true);var control=fixture(true);var n=f.context().getDStabilityNet();
  n.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus7",n,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.0005,.0005),"unapplied-event");
  for(var x:List.of(f,control)){x.ports().rectifierPort().getDStabBus().setVoltage(new Complex(1.02,0));network(x,"INITIAL",0,0,true,true);}
  double time=0;
  for(int i=0;i<4;i++){advance(f,.0005,time,shared);advance(control,.0005,time,shared);time+=.0005;assertEquals(control.binding().runtime().getIntegrationStates(),f.binding().runtime().getIntegrationStates(),"An unapplied event must not change a state");}
 }
 private double acMeasurementError(double nominal)throws Exception{
  var f=fixture(true,nominal);f.ports().rectifierPort().getDStabBus().setVoltage(new Complex(1.02,0));network(f,"INITIAL",0,0,true,true);advance(f,nominal,0,true);advance(f,nominal,nominal,true);
  // Anchor after an ordinary accepted interval: both derivative samples then belong to the constant input.
  String name="Measured rectifier AC voltage (pu)";double initial=f.binding().runtime().getIntegrationStates().get(name),time=2*nominal,elapsed=0;
  int cycles=(int)Math.round(.004/(2*nominal));
  for(int i=0;i<cycles;i++)for(double h:new double[]{.3*nominal,.7*nominal,nominal}){advance(f,h,time,true);time+=h;elapsed+=h;}
  double exact=1.02+(initial-1.02)*Math.exp(-elapsed/.01);return Math.abs(exact-f.binding().runtime().getIntegrationStates().get(name));
 }
 @Test void clippedIntervalAcMeasurementConvergesToIndependentAnalyticSolution()throws Exception{
  double coarse=acMeasurementError(.0005),fine=acMeasurementError(.00025),finer=acMeasurementError(.000125);System.out.println("VARIABLE_AC_FILTER_ERROR "+coarse+" "+fine+" "+finer);
  assertTrue(coarse<1e-5);assertTrue(coarse/fine>3,"Halving intervals must show second-order convergence");assertTrue(fine/finer>3,"Second refinement must preserve convergence order");
 }
 @ParameterizedTest @ValueSource(booleans={false,true}) void fullSolverRetainsItsEventAndRequestedStopContract(boolean shared)throws Exception{
  var f=fixture(true);var a=f.context().getDynSimuAlgorithm();var n=a.getNetwork();a.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(.0013);a.setSimuOutputHandler(new StateMonitor());a.setSolver(shared?new StaggeredEulerSolver(a):new DefaultDynamicSimulationSolver(a));
  n.addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus5",n,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,10),null,.00023,.00011),"clipped-event");
  assertTrue(a.initialization());var solver=(AbstractDStabSolver)a.getSolver();var sides=new ArrayList<String>();solver.setEventBoundaryObserver((time,left)->sides.add(String.format(java.util.Locale.ROOT,"%.8f:%s",time,left)));
  assertTrue(solver.solveDEqnStepUntil(.00017));assertEquals(shared?.0005:.00017,a.getSimuTime(),1e-15);
  while(a.getSimuTime()<.0013-1e-14)assertTrue(a.solveDEqnStep(true));
  assertEquals(shared?.0015:.0013,a.getSimuTime(),1e-15);assertEquals(.0005,a.getSimuStepSec(),0);if(shared)assertTrue(sides.isEmpty(),"The shared solver retains its nominal driver");else assertTrue(sides.containsAll(List.of("0.00023000:true","0.00023000:false","0.00034000:true","0.00034000:false")),sides.toString());
 }

 @ParameterizedTest @ValueSource(booleans={false,true}) void defaultNativeOwnerRetainsBinaryClockAcrossClippedIntervals(boolean shared)throws Exception{
  var old=fixture(true);old.ports().rectifierPort().setDStabBus(null);old.ports().inverterPort().setDStabBus(null);var ports=new Chvdc2TerminalPorts(old.binding());ports.attach();assertTrue(ports.rectifierPort().initStates(ports.rectifierPort().getDStabBus()));assertTrue(ports.inverterPort().initStates(ports.inverterPort().getDStabBus()));ports.rectifierPort().acceptInitialEndpoint();var f=new Fixture(old.context(),old.binding(),ports);double time=0;float clock=0;
  assertEquals(Chvdc2TerminalPorts.ProtectionClock.BINARY32,ports.protectionClock());
  for(double h:new double[]{.00017,.00033,.0005}){advance(f,h,time,shared);time+=h;clock+=(float)h;assertEquals((double)clock,f.binding().runtime().getIntegrationHistories().get("Accepted time (s)"),0);}
 }
}
