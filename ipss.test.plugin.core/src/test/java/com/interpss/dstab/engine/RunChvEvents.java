package com.interpss.dstab.engine;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.*;
import org.interpss.IpssCorePlugin;
import org.apache.commons.math3.complex.Complex;
import com.interpss.core.aclf.impl.func.bus.AclfBusYMatrixHelper;
import com.interpss.dstab.hvdc.model.*;
import com.interpss.dstab.controller.equation.*;
/** PRIVATE bounded conducting event, white-box late failure, public/source-poison replay. */
public final class RunChvEvents {
 interface Wrapper {PreparedNetworkEpochs.RowOperation wrap(PreparedNetworkEpochs.RowOperation original);}
 static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
 static void wrap(FamilyDStab engine,PreparedNetworkEpochs.Slot slot,Wrapper wrapper)throws Exception{
  Object roster=field(engine,"physicalEpochs");Object[] entries=((Object[][])field(roster,"operations"))[slot.ordinal()];if(entries.length!=1)throw new AssertionError("one physical row");Field f=entries[0].getClass().getDeclaredField("operation");f.setAccessible(true);f.set(entries[0],wrapper.wrap((PreparedNetworkEpochs.RowOperation)f.get(entries[0])));
 }
 public static void main(String[] args)throws Exception{
  if(Runtime.getRuntime().availableProcessors()!=2)throw new AssertionError("AP2");IpssCorePlugin.init();Path folder=Path.of(args[0]);var fixture=ChvOwnerFixture.load(folder,true);var net=fixture.context().getDStabilityNet();var link=fixture.link();
  var data=Chvdc2PhysicalSource.capture(net,fixture.source(),.0005,Chvdc2PhysicalSource.EnginePolicy.SIMULTANEOUS_ME_ONE_LOCAL);
  var terminals=new ArrayList<RunChvNominal.Terminal>();for(String id:List.of(data.rectifierBusId(),data.inverterBusId())){
   var bus=net.getDStabBus(id);Complex y=bus.getShuntY().add(new Complex(0,AclfBusYMatrixHelper.fixedCompensationB(bus)+AclfBusYMatrixHelper.controlledShuntB(bus))).add(new Complex(bus.getLoadP(),-bus.getLoadQ()).divide(bus.getVoltageMag()*bus.getVoltageMag()));var branches=new ArrayList<RunChvNominal.Branch>();
   for(var b:net.getBranchList())if(b.isActive()){if(b.getFromBus()==bus)branches.add(new RunChvNominal.Branch(b.getToBus().getId(),b.yff(),b.yft()));else if(b.getToBus()==bus)branches.add(new RunChvNominal.Branch(b.getFromBus().getId(),b.ytt(),b.ytf()));}terminals.add(new RunChvNominal.Terminal(id,y,List.copyOf(branches)));
  }
  var engine=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10),16,FamilyNumerics.ordinary(),LccElectricalPolicy.CONSISTENT_HELD_GAMMA_CONDUCTING_RL);var family=engine.family("CHVDC2_CONSISTENT_RL");
  engine.busFault("Bus7",new Complex(0,5),.001,.001).busFault("Bus7",new Complex(0,5),.001,.0015);var branch=net.getBranchList().get(0);engine.branchStatus(branch.getId(),branch.isActive(),.0005);
  int[] preparations={0};boolean[] fail={true};wrap(engine,PreparedNetworkEpochs.Slot.EVENT_PREPARE,original->(p,u,x,d,c,t)->{preparations[0]++;return original.apply(p,u,x,d,c,t);});
  wrap(engine,PreparedNetworkEpochs.Slot.EVENT_COMMIT,original->(p,u,x,d,c,t)->{int result=original.apply(p,u,x,d,c,t);if(fail[0]&&c.physicalTime()==.001){fail[0]=false;throw new IllegalStateException("injected late CHV event commit");}return result;});
  // Read-only observer at the actual final predictor field point. Scalar ME
  // corrector uses private rf, not FamilyStore.f (batch scratch).
  double[] observedRate=new double[16],observedPredictor=new double[1];int[] observations={0};
  var eq=(com.interpss.dstab.hvdc.model.family.Chvdc2ConsistentPhysicalEquations)family.equations();
  wrap(engine,PreparedNetworkEpochs.Slot.PREDICTOR_CONVERGED,original->(p,u,x,d,c,t)->{int effect=original.apply(p,u,x,d,c,t);eq.rhs(p,u,x,d,null,observedRate);observedPredictor[0]=x[15];observations[0]++;return effect;});
  engine.checkpoint();var saved=engine.sample();engine.step(.0005);if(preparations[0]!=0)throw new AssertionError("no-op branch froze history");var before=engine.sample();int cursor=(Integer)field(engine,"nextEvent");var network=(NetworkSolver)field(engine,"network");var shunts=network.eventShunts();
  boolean rejected=false;try{engine.step(.0005);}catch(IllegalStateException expected){if(!expected.getMessage().contains("injected late"))throw expected;rejected=true;}
  if(!rejected||!before.equals(engine.sample())||engine.time()!=.0005||cursor!=(Integer)field(engine,"nextEvent")||!Arrays.equals(shunts,network.eventShunts()))throw new AssertionError("Whole-step/operator/cursor rollback");
  engine.step(.0005);if(engine.time()!=.001||preparations[0]!=2)throw new AssertionError("original event retry");
  engine.restore();if(!saved.equals(engine.sample())||engine.time()!=0)throw new AssertionError("public frame independent");
  var trajectory=new ArrayList<Map<String,Double>>();double kcl=0,power=0,energy=0,discrete=0,staleDefect=0,predictorError=0,combineError=0,voltageChange=0,minCurrent=Double.POSITIVE_INFINITY;
  int materialBefore=preparations[0];
  for(int step=1;step<=10;step++){
   double old=family.state(0,15),L=family.store().p[155][0];int count=observations[0];engine.step(.0005);if(observations[0]<=count)throw new AssertionError("Missing predictor observation");double now=family.state(0,15),f0=family.store().f0[15][0],f1=observedRate[15],predictor=observedPredictor[0];
   predictorError=Math.max(predictorError,Math.abs(predictor-(old+.0005*f0)));combineError=Math.max(combineError,Math.abs(now-(old+.00025*(f0+f1))));
   if(Math.abs(predictor-(old+.0005*f0))>64*Math.ulp(predictor)||Math.abs(now-(old+.00025*(f0+f1)))>64*Math.ulp(now))throw new AssertionError("Actual ME field ordering");
   double delta=.5*L*(now-old)*(now+old),stage=.00025*L*(old*f0+predictor*f1),exact=.0005*.0005*L*(f0-f1)*(f0-f1)/8;discrete=Math.max(discrete,Math.abs(delta-stage-exact));
   double stale=family.store().f[15][0],wrongPredictor=old+.0005*f0,wrongStage=.00025*L*(old*f0+wrongPredictor*stale),wrongExact=.0005*.0005*L*(f0-stale)*(f0-stale)/8;staleDefect=Math.max(staleDefect,Math.abs(delta-wrongStage-wrongExact));
   var sample=engine.sample();trajectory.add(sample);minCurrent=Math.min(minCurrent,now);voltageChange=Math.max(voltageChange,Math.abs(sample.get(data.rectifierBusId()+".vmag")-saved.get(data.rectifierBusId()+".vmag")));
   double[] v=new double[4],current=new double[4];for(int t=0;t<2;t++){var z=RunChvNominal.voltage(sample,terminals.get(t).id());v[2*t]=z.getReal();v[2*t+1]=z.getImaginary();}family.injection(0,v,current);
   for(int t=0;t<2;t++){
    var terminal=terminals.get(t);Complex z=RunChvNominal.voltage(sample,terminal.id()),sum=terminal.passive().multiply(z);for(var b:terminal.branches())sum=sum.add(b.self().multiply(z)).add(b.peer().multiply(RunChvNominal.voltage(sample,b.other())));
    if(t==0&&engine.time()>=.001&&engine.time()<.002)sum=sum.add(z.divide(new Complex(0,5)));
    Complex inj=new Complex(current[2*t],current[2*t+1]);kcl=Math.max(kcl,sum.subtract(inj).abs());Complex into=z.multiply(inj.conjugate()).negate();int o=t==0?2:4;power=Math.max(power,Math.max(Math.abs(into.getReal()-family.output(0,o)),Math.abs(into.getImaginary()-family.output(0,o+1))));
   }
   double supplied=(family.output(0,2)+family.output(0,4))*data.baseVA(),accounted=family.output(0,9)+family.output(0,10)+family.output(0,12),residual=Math.abs(supplied-accounted);energy=Math.max(energy,residual);if(residual>128*Math.ulp((Math.abs(family.output(0,2))+Math.abs(family.output(0,4)))*data.baseVA()))throw new AssertionError("Energy gate");
   if(family.discrete(0,39)!=0||family.discrete(0,46)!=0||family.discrete(0,9)!=0)throw new AssertionError("unfinished/shorted policy");
  }
  if(preparations[0]-materialBefore!=2)throw new AssertionError("Duplicate start/absent clear changed history");
  engine.restore();if(!saved.equals(engine.sample()))throw new AssertionError("Public restore");
  link.getRectifier().setDcVoltage(1);link.getInverter().setCommutingZ(new Complex(99,99));net.setBaseKva(999);net.getDStabBus(data.rectifierBusId()).setVoltage(Complex.ZERO);
  for(var expected:trajectory){engine.step(.0005);if(!expected.equals(engine.sample()))throw new AssertionError("Source-poison public replay "+engine.time());}
  var result=new TreeMap<String,Object>();result.putAll(Map.of("KclPu",kcl,"powerPu",power,"energyW",energy,"MEdefectErrorJ",discrete,"voltageExcursionPu",voltageChange,"minimumCurrentA",minCurrent,"points",10,"replayExact",true,"lateRollback",true,"noops",true));result.put("staleStoreFcounterfactualJ",staleDefect);result.put("predictorCurrentErrorA",predictorError);result.put("correctorCombinationErrorA",combineError);
  Files.writeString(folder.resolve("event-result.json"),new com.google.gson.Gson().toJson(result));Files.writeString(folder.resolve("event-points.json"),new com.google.gson.Gson().toJson(trajectory));System.out.println("CHV_EVENT "+result);
  if(kcl>2e-9||power>1e-10||discrete>1e-5||staleDefect<=1e-5||voltageChange<1e-6||minCurrent<=0||fixture.source().hasPreparedTerminalRuntime())throw new AssertionError("Predeclared conducting-event gate");

 }
}
