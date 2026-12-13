package com.interpss.dstab.engine;
import java.nio.file.*;
import org.interpss.IpssCorePlugin;
import com.interpss.dstab.dynLoad.Cmldznu2Data;
import com.interpss.dstab.dynLoad.family.*;
/** Explicit negative domain proof; never silently commits hybrid histories at frozen V. */
public final class RunCdcMixedAdmission {
 public static void main(String[] args)throws Exception{
  IpssCorePlugin.init();var fixture=CdcOwnerFixture.load(Path.of(args[0]),true);var net=fixture.context().getDStabilityNet();var bus=net.getDStabBus("Bus7");
  double[] coefficients=new double[133];coefficients[23]=.96;coefficients[24]=.9;coefficients[25]=.55;coefficients[132]=1;
  var leaf=new FamilyCompositeAlgebraicLoad(new CompositeAlgebraicEquations.Data(new Cmldznu2Data(coefficients),true,false,.01,Double.NaN),bus,"MIXED_E");
  boolean rejected=false;try{new FamilyDStab(net,NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10));}catch(IllegalArgumentException expected){if(!expected.getMessage().contains("independent accepted-observation"))throw expected;rejected=true;}
  if(!rejected||fixture.source().hasPreparedTerminalRuntime()||leaf.getInitLoadPQ()!=null)throw new AssertionError("mixed observation admission");
  System.out.println("MIXED_ACCEPTED_OBSERVERS correctly rejected without native source receiving");
 }
}
