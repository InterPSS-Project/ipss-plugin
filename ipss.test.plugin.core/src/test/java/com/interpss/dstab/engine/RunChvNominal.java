package com.interpss.dstab.engine;
import java.nio.file.*;
import java.util.*;
import org.interpss.IpssCorePlugin;
import org.apache.commons.math3.complex.Complex;
import com.interpss.core.aclf.impl.func.bus.AclfBusYMatrixHelper;
import com.interpss.dstab.controller.equation.*;
import com.interpss.dstab.hvdc.model.*;

/** PRIVATE original RAW import plus programmatic unchanged CHV constants.
 * No CHV DYR decode, native runtime or full physical qualification claim. */
public final class RunChvNominal {
 record Branch(String other,Complex self,Complex peer){}
 record Terminal(String id,Complex passive,List<Branch> branches){}
 static Complex voltage(Map<String,Double> s,String id){double v=s.get(id+".vmag"),a=s.get(id+".vang");return new Complex(v*Math.cos(a),v*Math.sin(a));}
 public static void main(String[] args)throws Exception{
  if(Runtime.getRuntime().availableProcessors()!=2)throw new AssertionError("AP2");IpssCorePlugin.init();Path folder=Path.of(args[0]);var fixture=ChvOwnerFixture.load(folder,true);var net=fixture.context().getDStabilityNet();var link=fixture.link();
  var data=Chvdc2PhysicalSource.capture(net,fixture.source(),.0005,Chvdc2PhysicalSource.EnginePolicy.SIMULTANEOUS_ME_ONE_LOCAL);
  Files.writeString(folder.resolve("cold-source.json"),new com.google.gson.Gson().toJson(Map.of("link",data.linkId(),"rBus",data.rectifierBusId(),"iBus",data.inverterBusId(),"point",data.point(),"externalR",data.rectifierExternal(),"externalI",data.inverterExternal(),"powerR",data.rectifierPower(),"powerI",data.inverterPower(),"baseVA",data.baseVA(),"sourceConstants",data.source().copySourceConstants())));
  var terminals=new ArrayList<Terminal>();
  for(String id:List.of(data.rectifierBusId(),data.inverterBusId())){
   var bus=net.getDStabBus(id);Complex y=bus.getShuntY().add(new Complex(0,AclfBusYMatrixHelper.fixedCompensationB(bus)+AclfBusYMatrixHelper.controlledShuntB(bus)));
   y=y.add(new Complex(bus.getLoadP(),-bus.getLoadQ()).divide(bus.getVoltageMag()*bus.getVoltageMag()));var branches=new ArrayList<Branch>();
   for(var b:net.getBranchList())if(b.isActive()){if(b.getFromBus()==bus)branches.add(new Branch(b.getToBus().getId(),b.yff(),b.yft()));else if(b.getToBus()==bus)branches.add(new Branch(b.getFromBus().getId(),b.ytt(),b.ytf()));}
   terminals.add(new Terminal(id,y,List.copyOf(branches)));
  }
  boolean omittedRejected=false;try{new FamilyDStab(net,NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10));}catch(IllegalArgumentException expected){omittedRejected=true;}if(!omittedRejected)throw new AssertionError("CHV admitted without explicit policy");
  var engine=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10),16,FamilyNumerics.ordinary(),LccElectricalPolicy.CONSISTENT_HELD_GAMMA_CONDUCTING_RL);
  if(fixture.source().hasPreparedTerminalRuntime())throw new AssertionError("Native runtime created");var family=engine.family("CHVDC2_CONSISTENT_RL");if(family.layout().stateCount()!=16||family.layout().discreteCount()!=49||family.layout().terminalCount()!=2)throw new AssertionError("Genuine layout");
  // Test-only read-only final-predictor derivative observer; store.f is NOT scalar history.
  double[] observedRate=new double[16],observedPredictor=new double[1];
  var eq=(com.interpss.dstab.hvdc.model.family.Chvdc2ConsistentPhysicalEquations)family.equations();
  RunChvEvents.wrap(engine,PreparedNetworkEpochs.Slot.PREDICTOR_CONVERGED,original->(p,u,x,d,c,t)->{int effect=original.apply(p,u,x,d,c,t);eq.rhs(p,u,x,d,null,observedRate);observedPredictor[0]=x[15];return effect;});
  double worstKcl=0,worstPower=0,worstEnergy=0,worstDrift=0,worstDiscrete=0,coldPq=0;var trajectory=new ArrayList<Map<String,Double>>();
  double rV=net.getDStabBus(data.rectifierBusId()).getVoltageMag(),iV=net.getDStabBus(data.inverterBusId()).getVoltageMag();
  for(int step=0;step<=20;step++){
   if(step>0){double old=family.state(0,15),L=family.store().p[155][0];engine.step(.0005);double now=family.state(0,15),f0=family.store().f0[15][0],f1=observedRate[15],predictor=observedPredictor[0];
    double delta=.5*L*(now-old)*(now+old),stage=.00025*L*(old*f0+predictor*f1),exact=.0005*.0005*L*(f0-f1)*(f0-f1)/8;
    worstDiscrete=Math.max(worstDiscrete,Math.abs(delta-stage-exact));
   }
   var sample=engine.sample();trajectory.add(sample);double[] v=new double[4],current=new double[4];for(int terminal=0;terminal<2;terminal++){var z=voltage(sample,terminals.get(terminal).id());v[2*terminal]=z.getReal();v[2*terminal+1]=z.getImaginary();}family.injection(0,v,current);
   for(int terminal=0;terminal<2;terminal++){
    var t=terminals.get(terminal);Complex z=voltage(sample,t.id()),sum=t.passive().multiply(z);for(var b:t.branches())sum=sum.add(b.self().multiply(z)).add(b.peer().multiply(voltage(sample,b.other())));
    Complex inj=new Complex(current[2*terminal],current[2*terminal+1]);worstKcl=Math.max(worstKcl,sum.subtract(inj).abs());Complex into=z.multiply(inj.conjugate()).negate();int o=terminal==0?2:4;
    worstPower=Math.max(worstPower,Math.max(Math.abs(into.getReal()-family.output(0,o)),Math.abs(into.getImaginary()-family.output(0,o+1))));
    if(step==0){Complex old=terminal==0?data.rectifierPower():data.inverterPower();coldPq=Math.max(coldPq,Math.max(Math.abs(old.getReal()-into.getReal()),Math.abs(old.getImaginary()-into.getImaginary())));}
   }
   double supplied=(family.output(0,2)+family.output(0,4))*data.baseVA(),accounted=family.output(0,9)+family.output(0,10)+family.output(0,12),residual=Math.abs(supplied-accounted);worstEnergy=Math.max(worstEnergy,residual);
   double bound=128*Math.ulp((Math.abs(family.output(0,2))+Math.abs(family.output(0,4)))*data.baseVA());if(residual>bound)throw new AssertionError("Instantaneous energy "+residual+" > "+bound);
   worstDrift=Math.max(worstDrift,Math.max(Math.abs(sample.get(data.rectifierBusId()+".vmag")-rV),Math.abs(sample.get(data.inverterBusId()+".vmag")-iV)));
  }
  var result=Map.of("points",21,"coldPqPu",coldPq,"KclPu",worstKcl,"powerIdentityPu",worstPower,"energyResidualW",worstEnergy,"MEdefectErrorJ",worstDiscrete,"maxNominalVoltageDrift",worstDrift,"sourceNativeRuntime",fixture.source().hasPreparedTerminalRuntime());
  Files.writeString(folder.resolve("nominal-result.json"),new com.google.gson.Gson().toJson(result));Files.writeString(folder.resolve("nominal-points.json"),new com.google.gson.Gson().toJson(trajectory));System.out.println("CHV_NOMINAL "+result);
  if(coldPq>1e-8||worstKcl>2e-9||worstPower>1e-10||worstDrift>1e-5||worstDiscrete>1e-5)throw new AssertionError("Predeclared nominal gate");
 }
}
