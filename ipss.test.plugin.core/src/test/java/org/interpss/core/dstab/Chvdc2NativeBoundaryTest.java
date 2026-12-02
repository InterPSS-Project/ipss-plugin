package org.interpss.core.dstab;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;import java.util.*;import org.junit.jupiter.api.*;import org.junit.jupiter.api.io.TempDir;
import org.interpss.CorePluginTestSetup;import org.apache.commons.math3.complex.Complex;
import com.interpss.dstab.hvdc.model.*;import com.interpss.dstab.algo.DynamicSimuMethod;import com.interpss.dstab.device.NetworkIterationAware.Context;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
public class Chvdc2NativeBoundaryTest extends CorePluginTestSetup {
 @TempDir Path folder;
 record Fixture(Chvdc2NetworkPreparation.Binding binding,Chvdc2TerminalPorts ports){}
 Fixture fixture(boolean disableFailure)throws Exception {
  var f=Cdc6tCoupledNetworkTest.load(folder);var n=f.context().getDStabilityNet();f.ports().rectifierPort().setDStabBus(null);f.ports().inverterPort().setDStabBus(null);
  var link=(HvdcLine2TLCC<?>)n.getSpecialBranchList().getFirst();double[] c=Chvdc2ParametersTest.constants();if(disableFailure)c[30]=0;
  var p=new Chvdc2Parameters(link.getName(),Chvdc2Parameters.Dialect.CHVDC2U1,new int[]{disableFailure?1:0,disableFailure?1:0,1},c);var b=Chvdc2NetworkPreparation.prepare(n,p,.0005,0);var ports=new Chvdc2TerminalPorts(b,Chvdc2TerminalPorts.ProtectionClock.CALLER_TIME,4,Chvdc2TerminalPorts.IntegrationOwnership.NATIVE_MODEL);ports.attach();
  assertTrue(ports.rectifierPort().initStates(ports.rectifierPort().getDStabBus()));assertTrue(ports.inverterPort().initStates(ports.inverterPort().getDStabBus()));ports.rectifierPort().acceptInitialEndpoint();return new Fixture(b,ports);
 }
 static void accept(Fixture f,double time,boolean event){var p=f.ports().rectifierPort();p.beginNetworkSolution(new Context("INITIAL",time,time,50,1e-10,event));p.beforeNetworkIteration(0);p.applyConvergedNetworkAction();p.afterNetworkConvergence();p.endNetworkSolution(true);}
 @Test void pendingNativeCommandMustBeAcceptedBeforeAnyIntegration()throws Exception {
  var f=fixture(false);var p=f.ports().rectifierPort();var m=f.binding().runtime();var before=m.getIntegrationHistories();var states=m.getIntegrationStates();
  f.ports().queueAuxiliaryCurrent(0,50);assertThrows(IllegalStateException.class,()->p.nextStep(.0005,DynamicSimuMethod.MODIFIED_EULER,0));assertEquals(before,m.getIntegrationHistories());assertEquals(states,m.getIntegrationStates());assertTrue(f.ports().hasQueuedAuxiliaryCurrent());
 }
 @Test void opposedNativeRlCurrentCannotReboundFromProjectionMemory()throws Exception {
  var f=fixture(true);var p=f.ports().rectifierPort();var m=f.binding().runtime();p.getDStabBus().setVoltage(new Complex(.2,0));accept(f,0,true);
  int zero=0;double minimum=Double.POSITIVE_INFINITY;double[] boundary=new double[10];var observations=new ArrayList<Map<String,Double>>();
  for(int step=1;step<=100;step++){
   p.beginStaggeredLocalInterval(.0005);for(int i=0;i<4;i++){p.applyStaggeredState(new double[0],0,.000125);p.completeStaggeredLocalStep(.000125);}p.completeStaggeredStep(.0005,step*.0005);
   p.beginNetworkSolution(new Context("DIRECT",(step-1)*.0005,step*.0005,50,1e-10));p.beforeNetworkIteration(0);p.applyConvergedNetworkAction();p.afterNetworkConvergence();p.endNetworkSolution(true);
   var x=m.getIntegrationStates();var history=m.getIntegrationHistories();double current=x.get("Line current (A)");minimum=Math.min(minimum,current);m.readBoundary(boundary,0);
   observations.add(Map.of("time",step*.0005,"current",current,"privateCurrent",history.get("Native private coordinate Line current (A)"),"store",history.get("Native STORE Line current (A)"),"drivingVoltage",boundary[0]-boundary[1]));
   if(current==0&&boundary[0]<boundary[1])zero++;
  }
  var json=new com.google.gson.GsonBuilder().setPrettyPrinting().create();Files.writeString(folder.resolve("opposed-current.json"),json.toJson(observations));
  assertTrue(zero>5,"Excite and retain the opposed-current zero boundary, minimum="+minimum);
  for(var row:observations)if(row.get("current")==0&&row.get("drivingVoltage")<0){assertEquals(0,row.get("privateCurrent"),1e-8,"No private rebound at "+row.get("time"));assertEquals(0,row.get("store"),1e-8,"No hidden projection debt at "+row.get("time"));}
 }
}
