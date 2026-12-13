package com.interpss.dstab.engine;
import java.nio.file.*;
import java.util.*;
import org.interpss.IpssCorePlugin;
import org.apache.commons.math3.complex.Complex;
import com.interpss.core.aclf.impl.func.bus.AclfBusYMatrixHelper;
/** Independent original AC branch/shunt/load KCL and dimensional DC loss checks. */
public final class RunCdcPhysics {
 record Branch(String other,Complex self,Complex peer){}
 record Terminal(String id,Complex passive,List<Branch> branches){}
 static Complex voltage(Map<String,Double> sample,String id){double v=sample.get(id+".vmag"),a=sample.get(id+".vang");return new Complex(v*Math.cos(a),v*Math.sin(a));}
 public static void main(String[] args)throws Exception{
  IpssCorePlugin.init();var fixture=CdcOwnerFixture.load(Path.of(args[0]),true);var net=fixture.context().getDStabilityNet();var terminals=new ArrayList<Terminal>();
  for(String id:List.of("Bus7","Bus9")){
   var bus=net.getDStabBus(id);Complex y=bus.getShuntY().add(new Complex(0,AclfBusYMatrixHelper.fixedCompensationB(bus)+AclfBusYMatrixHelper.controlledShuntB(bus)));
   y=y.add(new Complex(bus.getLoadP(),-bus.getLoadQ()).divide(bus.getVoltageMag()*bus.getVoltageMag()));var branches=new ArrayList<Branch>();
   for(var branch:net.getBranchList())if(branch.isActive()){
    if(branch.getFromBus()==bus)branches.add(new Branch(branch.getToBus().getId(),branch.yff(),branch.yft()));
    else if(branch.getToBus()==bus)branches.add(new Branch(branch.getFromBus().getId(),branch.ytt(),branch.ytf()));
   }
   terminals.add(new Terminal(id,y,List.copyOf(branches)));
  }
  var engine=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10));engine.busFault("Bus7",new Complex(0,.2),.05,.05);var family=engine.family("CDC6T");
  if(family.store().p[84][0]!=0||family.store().p[92][0]!=0)throw new AssertionError("fixture loss resistance");
  double worstKcl=0,worstPower=0,worstLoss=0,worstDrop=0;int points=0;
  for(int tick=0;tick<=204;tick++){
   if(tick>0)engine.step(.0005);var sample=engine.sample();
   for(int terminal=0;terminal<2;terminal++){
    var prepared=terminals.get(terminal);Complex v=voltage(sample,prepared.id()),sum=prepared.passive().multiply(v);
    for(var branch:prepared.branches())sum=sum.add(branch.self().multiply(v)).add(branch.peer().multiply(voltage(sample,branch.other())));
    if(terminal==0&&tick>=100&&tick<200)sum=sum.add(v.divide(new Complex(0,.2)));
    int offset=terminal==0?9:11;Complex current=new Complex(family.output(0,offset),family.output(0,offset+1));worstKcl=Math.max(worstKcl,sum.subtract(current).abs());
    Complex into=v.multiply(current.conjugate()).negate();int power=terminal==0?0:3;worstPower=Math.max(worstPower,Math.max(Math.abs(into.getReal()-family.output(0,power)),Math.abs(into.getImaginary()-family.output(0,power+1))));
   }
   double idc=family.output(0,8),lineR=fixture.link().getRdc(),baseVA=family.store().p[34][0];
   worstLoss=Math.max(worstLoss,Math.abs(family.output(0,0)+family.output(0,3)-lineR*idc*idc/baseVA));
   worstDrop=Math.max(worstDrop,Math.abs(family.output(0,6)-family.output(0,7)-lineR*idc));points++;
  }
  Files.writeString(Path.of(args[0]).resolve("physics-result.json"),new com.google.gson.Gson().toJson(Map.of("points",points,"kcl",worstKcl,"powerIdentity",worstPower,"systemPuLoss",worstLoss,"dcDropVolts",worstDrop)));
  System.out.println("PHYSICS points="+points+" KCL="+worstKcl+" power="+worstPower+" loss="+worstLoss+" DCdrop="+worstDrop);
  if(worstKcl>2e-9||worstPower>1e-10||worstLoss>1e-10||worstDrop>1e-7)throw new AssertionError("physical identity gate");
 }
}
