package com.interpss.dstab.engine;
import java.nio.file.*;
import org.interpss.IpssCorePlugin;
/** White-box generic publication discriminator, not a changed model/source profile. */
public final class RunCdcEntryEffects {
 public static void main(String[] args)throws Exception{
  IpssCorePlugin.init();var fixture=CdcOwnerFixture.load(Path.of(args[0]),true);
  var engine=new FamilyDStab(fixture.context().getDStabilityNet(),NetworkSolver.Backend.SPARSE,.0005,NetworkIteration.converged(80,1e-10));boolean[] observed={false};
  RunCdcTransactions.wrap(engine,PreparedNetworkEpochs.Slot.OUTER_ENTER,original->(p,u,x,d,c,t)->{original.apply(p,u,x,d,c,t);x[0]=450000;return PreparedNetworkEpochs.PUBLISH;});
  RunCdcTransactions.wrap(engine,PreparedNetworkEpochs.Slot.OUTER_OBSERVE,original->(p,u,x,d,c,t)->{if(c.physicalTime()==0){if(u[6]<1050)throw new AssertionError("declared entry state was not published and electrically measured before protection");observed[0]=true;}return original.apply(p,u,x,d,c,t);});
  engine.step(.0005);if(!observed[0])throw new AssertionError("outer action was not observed");System.out.println("ENTRY_EFFECT actual x/publication/network ordering PASS");
 }
}
