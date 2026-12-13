package com.interpss.dstab.engine;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.*;
import org.interpss.IpssCorePlugin;
import org.apache.commons.math3.complex.Complex;
/** White-box failure injection only. Production prepared metadata stays immutable. */
public final class RunCdcTransactions {
 interface Wrapper { PreparedNetworkEpochs.RowOperation wrap(PreparedNetworkEpochs.RowOperation original); }
 static void wrap(FamilyDStab engine,PreparedNetworkEpochs.Slot slot,Wrapper wrapper)throws Exception{
  Field roster=FamilyDStab.class.getDeclaredField("physicalEpochs");roster.setAccessible(true);Object value=roster.get(engine);Field ops=PreparedNetworkEpochs.class.getDeclaredField("operations");ops.setAccessible(true);
  Object[] entries=((Object[][])ops.get(value))[slot.ordinal()];if(entries.length!=1)throw new AssertionError("one prepared row");
  Field operation=entries[0].getClass().getDeclaredField("operation");operation.setAccessible(true);operation.set(entries[0],wrapper.wrap((PreparedNetworkEpochs.RowOperation)operation.get(entries[0])));
 }
 static Object field(Object object,String name)throws Exception{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
 public static void main(String[] args)throws Exception{
  IpssCorePlugin.init();var fixture=CdcOwnerFixture.load(Path.of(args[0]),true);var net=fixture.context().getDStabilityNet();
  var engine=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10));
  int[] preparations={0};boolean[] fail={true};
  wrap(engine,PreparedNetworkEpochs.Slot.EVENT_PREPARE,original->(p,u,x,d,c,t)->{preparations[0]++;return original.apply(p,u,x,d,c,t);});
  wrap(engine,PreparedNetworkEpochs.Slot.EVENT_COMMIT,original->(p,u,x,d,c,t)->{int result=original.apply(p,u,x,d,c,t);if(fail[0]&&c.physicalTime()==.05){fail[0]=false;throw new IllegalStateException("injected after genuine event commit");}return result;});
  // Two equal starts followed by separate clear requests expose both an
  // unchanged shunt application and removal of an already absent shunt.
  engine.busFault("Bus7",new Complex(0,.2),.05,.05).busFault("Bus7",new Complex(0,.2),.05,.051);
  var branch=net.getBranchList().get(0);engine.branchStatus(branch.getId(),branch.isActive(),.02);
  for(int k=0;k<20;k++)engine.step(.0005);engine.checkpoint();var publicSaved=engine.sample();
  for(int k=20;k<99;k++)engine.step(.0005);if(preparations[0]!=0)throw new AssertionError("unchanged branch froze CDC");
  var before=engine.sample();double time=engine.time();int cursor=(Integer)field(engine,"nextEvent");var network=(NetworkSolver)field(engine,"network");var shunts=network.eventShunts();
  boolean rejected=false;try{engine.step(.0005);}catch(IllegalStateException expected){if(!expected.getMessage().contains("injected"))throw expected;rejected=true;}
  if(!rejected||engine.time()!=time||!before.equals(engine.sample())||cursor!=(Integer)field(engine,"nextEvent")||!Arrays.equals(shunts,network.eventShunts()))throw new AssertionError("whole-step rollback");
  if(preparations[0]!=1)throw new AssertionError("duplicate equal start preparation");
  engine.step(.0005);var accepted=engine.sample();if(engine.time()!=.05||preparations[0]!=2||network.eventShunt(network.index("Bus7"))==null)throw new AssertionError("retry did not admit original event");
  engine.restore();if(!publicSaved.equals(engine.sample())||engine.time()!=.01)throw new AssertionError("private rollback replaced public frame");
  for(int k=20;k<100;k++)engine.step(.0005);if(!accepted.equals(engine.sample()))throw new AssertionError("public retry replay");
  int startCount=preparations[0];for(int k=100;k<204;k++)engine.step(.0005);
  if(preparations[0]!=startCount+1||network.eventShunt(network.index("Bus7"))!=null)throw new AssertionError("no-op zero-fault removal froze CDC");
  var family=engine.family("CDC6T");if(family.discrete(0,com.interpss.dstab.hvdc.model.family.Cdc6tPhysicalEquations.FROZEN)!=0||family.discrete(0,com.interpss.dstab.hvdc.model.family.Cdc6tPhysicalEquations.TRIAL_OPEN)!=0)throw new AssertionError("unfinished transaction");
  Files.writeString(Path.of(args[0]).resolve("transaction-result.json"),new com.google.gson.Gson().toJson(Map.of("lateFailureRestored",true,"retryAndPublicReplayExact",true,"noopBranchAndShuntRemoval",true,"preparations",preparations[0],"finalTime",engine.time())));
  System.out.println("TRANSACTIONS lateFailure/operator/cursor/allRows/publicFrame/retry/noops PASS");
 }
}
