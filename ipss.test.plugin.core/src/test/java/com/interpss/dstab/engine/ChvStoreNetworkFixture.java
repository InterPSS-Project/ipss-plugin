package com.interpss.dstab.engine;
import org.interpss.test.DynamicTestSettings;
import java.nio.file.*;
import java.util.*;
import com.interpss.dstab.StaticLoadModel;
import com.interpss.dstab.hvdc.model.*;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.IpssCorePlugin;
/** Original Kundur import recipe; a new explicitly declared 1/1/1 source
 * variant uses the same public 48 source constants, not a fitted old case.
 * No private WECC coefficients or native runtime cache is copied. */
final class ChvStoreNetworkFixture {
 record Fixture(com.interpss.simu.SimuContext context,HvdcLine2TLCC<?> link,Chvdc2Parameters parameters,Chvdc2DyrModel source){}
 static Fixture load(Path folder,boolean attachMarker)throws Exception{
  Files.createDirectories(folder);Path raw=Path.of(DynamicTestSettings.CONFIG.string("interpss.cdc6t.fixture.root",""),"testData/adpter/psse/v33/Kundur_2area_LCC_HVDC_PsetOnInv.raw");
  var lines=Files.readAllLines(raw);for(int n=3;n<lines.size();n++){if(lines.get(n).strip().startsWith("0 /"))break;String[] fields=lines.get(n).split(",",-1);if(Integer.parseInt(fields[0].strip())==8){fields[3]="4";lines.set(n,String.join(",",fields));}}
  Files.write(folder.resolve("network.raw"),lines);Files.writeString(folder.resolve("dynamic.dyr"),"1 'GENCLS' '1' 99999 0 /\n2 'GENCLS' '1' 99999 0 /\n3 'GENCLS' '1' 99999 0 /\n4 'GENCLS' '1' 99999 0 /\n");
  var context=new PSSEMultiFileLoader().loadDStab(folder.resolve("network.raw").toString(),folder.resolve("dynamic.dyr").toString());var net=context.getDStabilityNet();var algorithm=context.getDynSimuAlgorithm();
  net.setStaticLoadIncludedInYMatrix(true);net.setStaticLoadModel(StaticLoadModel.CONST_Z);net.setReactiveStaticLoadModel(StaticLoadModel.CONST_Z);
  algorithm.getAclfAlgorithm().setTolerance(1e-10);algorithm.getAclfAlgorithm().setMaxIterations(80);algorithm.getAclfAlgorithm().getLfAdjAlgo().setApplyAdjustAlgo(false);algorithm.getAclfAlgorithm().getLfAdjAlgo().getVoltAdjConfig().setHvdcTapControl(false);
  if(!algorithm.getAclfAlgorithm().loadflow())throw new AssertionError("LF");
  var link=(HvdcLine2TLCC<?>)net.getSpecialBranchList().get(0);
  double[] constants={50,150,90,5,.0005,50,150,110,.0005,.01,5,.005,.01,.005,.02,-.05,.95,.01,10,-10,.3,1.1,.4,.8,.05,.02,.1,.01,3500,500,10,.9,.035,.5,-.5,1.05,.85,.25,90,10,.85,.1,.9,.1,1500,500,500,0};
  var parameters=new Chvdc2Parameters(link.getName(),Chvdc2Parameters.Dialect.CHVDC2U1,new int[]{1,1,1},constants);
  var source=attachMarker?Chvdc2DyrModel.attach(net,parameters):null;
  return new Fixture(context,link,parameters,source);

 }
}
