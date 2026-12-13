package com.interpss.dstab.engine;
import java.nio.file.*;
import java.util.*;
import com.interpss.dstab.StaticLoadModel;
import com.interpss.dstab.hvdc.model.*;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.IpssCorePlugin;
/** Original retained Kundur equipment import; no native terminal/runtime preparation. */
public final class RunCdcOwner {
 public static void main(String[] args)throws Exception{
  if(Runtime.getRuntime().availableProcessors()!=2)throw new AssertionError("AP2");IpssCorePlugin.init();Path folder=Path.of(args[0]);Files.createDirectories(folder);
  var fixture=CdcOwnerFixture.load(folder,true);var context=fixture.context();var net=context.getDStabilityNet();var link=fixture.link();var source=fixture.source();
  double v7=net.getBus("Bus7").getVoltageMag(),v9=net.getBus("Bus9").getVoltageMag();
  var engine=new FamilyDStab(net,NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10));
  if(source.hasPreparedTerminalRuntime())throw new AssertionError("native attachment");
  var family=engine.family("CDC6T");if(family.layout().stateCount()!=3||family.layout().terminalCount()!=2)throw new AssertionError("genuine row");
  var initial=engine.sample();double worst=0;
  for(int k=0;k<20;k++){engine.step(.0005);var sample=engine.sample();worst=Math.max(worst,Math.max(Math.abs(sample.get("Bus7.vmag")-v7),Math.abs(sample.get("Bus9.vmag")-v9)));}
  System.out.println("MAX_FLAT_VOLTAGE_ERROR "+worst);
  if(worst>=1e-5)throw new AssertionError("flat drift "+worst);
  if(source.hasPreparedTerminalRuntime())throw new AssertionError("native runtime created");
  // Retain the original native protected-network event exactly: Bus7, j.2,
  // .05 start/.05 duration. No source constant or accuracy gate is changed.
  engine.busFault("Bus7",new org.apache.commons.math3.complex.Complex(0,.2),.05,.05);engine.checkpoint();var saved=engine.sample();
  var trajectory=new ArrayList<Map<String,Double>>();boolean protection=false;
  for(int k=20;k<300;k++){engine.step(.0005);var sample=engine.sample();trajectory.add(sample);protection|=sample.get(link.getId()+".MODE")!=0;}
  engine.restore();if(!saved.equals(engine.sample()))throw new AssertionError("public restore");
  // Poison original source/equipment after the cold capture: retained engine
  // rows must replay exactly without consulting native models or geometry.
  link.getRectifier().setDcVoltage(1);link.getInverter().setCommutingZ(new org.apache.commons.math3.complex.Complex(99,99));net.setBaseKva(999);net.getBus("Bus7").setVoltage(org.apache.commons.math3.complex.Complex.ZERO);
  for(var expected:trajectory){engine.step(.0005);if(!expected.equals(engine.sample()))throw new AssertionError("public replay/source poison at "+engine.time());}
  if(!protection)throw new AssertionError("fault did not exercise protection");
  System.out.println("FAULT_PUBLIC_REPLAY_POINTS "+trajectory.size()+" sourcePoison=true protection=true");
  Files.writeString(folder.resolve("result.json"),new com.google.gson.Gson().toJson(Map.of("flatPoints",21,"faultReplayPoints",trajectory.size(),"worstVoltage",worst,"initial",initial,"final",engine.sample(),"sourceNativeRuntime",false,"protection",protection)));
 }
}
