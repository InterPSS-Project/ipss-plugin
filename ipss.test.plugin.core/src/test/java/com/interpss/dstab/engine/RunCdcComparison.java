package com.interpss.dstab.engine;
import java.nio.file.*;
import java.util.*;
import com.interpss.dstab.hvdc.model.*;
import com.interpss.dstab.hvdc.model.family.Cdc6tAcceptedHistory;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.core.acsc.fault.SimpleFaultCode;
import org.interpss.IpssCorePlugin;
import org.apache.commons.math3.complex.Complex;
import org.interpss.dstab.algo.DefaultDynamicSimulationSolver;
/** Same-H original ordinary implementation is the independent implementation base. */
public final class RunCdcComparison {
 public static void main(String[] args)throws Exception{
  IpssCorePlugin.init();var folder=Path.of(args[0]);var n=CdcOwnerFixture.load(folder.resolve("native"),false);var f=CdcOwnerFixture.load(folder.resolve("physical"),true);
  var prepared=Cdc6tNetworkPreparation.prepare(n.context().getDStabilityNet(),n.parameters());prepared.ports().attach();
  var net=n.context().getDStabilityNet();var a=n.context().getDynSimuAlgorithm();a.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(.15);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());a.setSolver(new DefaultDynamicSimulationSolver(a));
  net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus7",net,SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"TerminalFault");
  if(!a.initialization())throw new AssertionError("native initialization");
  var engine=new FamilyDStab(f.context().getDStabilityNet(),NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10));engine.busFault("Bus7",new Complex(0,.2),.05,.05);
  var family=engine.family("CDC6T");double[] x=new double[3],nativeHistory=new double[23],finite=new double[116],raw=new double[94];int[] historyMap={88,76,77,78,79,80,0,1,2,3,4,11,12,13,14,15,22,23,24,25,26,33,34};double worstX=0,worstHistory=0,worstV=0;int sentinelMismatches=0;
  var rows=new ArrayList<double[]>();int points=args.length>1?Integer.parseInt(args[1]):300;
  for(int point=0;point<=points;point++){
   if(point>0){if(!a.solveDEqnStep(true))throw new AssertionError("native step "+point);engine.step(.0005);}
   prepared.runtime().readStaggeredState(x,0);prepared.protection().readAcceptedHistory(nativeHistory,0);for(int k=0;k<finite.length;k++)finite[k]=family.discrete(0,k);Cdc6tAcceptedHistory.decode(finite,0,raw);
   double[] row=new double[1+6+46+4];row[0]=engine.time();
   for(int k=0;k<3;k++){row[1+k]=family.state(0,k);row[4+k]=x[k];worstX=Math.max(worstX,Math.abs(family.state(0,k)-x[k]));}
   for(int k=0;k<23;k++){double value=raw[historyMap[k]];row[7+k]=value;row[30+k]=nativeHistory[k];if(Double.isNaN(value)!=Double.isNaN(nativeHistory[k])||Double.isInfinite(value)!=Double.isInfinite(nativeHistory[k]))sentinelMismatches++;if(Double.isFinite(value)&&Double.isFinite(nativeHistory[k]))worstHistory=Math.max(worstHistory,Math.abs(value-nativeHistory[k]));}
   var sample=engine.sample();for(int k=0;k<2;k++){String id=k==0?"Bus7":"Bus9";row[53+k]=sample.get(id+".vmag");row[55+k]=net.getBus(id).getVoltageMag();worstV=Math.max(worstV,Math.abs(row[53+k]-row[55+k]));}rows.add(row);
  }
  Files.writeString(folder.resolve("comparison.json"),new com.google.gson.GsonBuilder().serializeSpecialFloatingPointValues().create().toJson(Map.of("rows",rows,"worstState",worstX,"worstHistory",worstHistory,"worstVoltage",worstV,"sentinelMismatches",sentinelMismatches)));
  System.out.println("COMPARISON points="+(points+1)+" worstState="+worstX+" worstHistory="+worstHistory+" worstVoltage="+worstV+" sentinelMismatches="+sentinelMismatches);
  // Evidence is retained before any gate failure; no accuracy policy is tuned here.
  if(worstX>1e-4||worstHistory>1e-10||worstV>1e-5||sentinelMismatches!=0)throw new AssertionError("ordinary same-H comparison gate");
 }
}
