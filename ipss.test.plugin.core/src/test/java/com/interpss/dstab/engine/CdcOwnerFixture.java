package com.interpss.dstab.engine;
import org.interpss.test.DynamicTestSettings;
import java.nio.file.*;
import java.util.*;
import com.interpss.dstab.StaticLoadModel;
import com.interpss.dstab.hvdc.model.*;
import com.interpss.core.aclf.hvdc.HvdcLine2TLCC;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.IpssCorePlugin;
final class CdcOwnerFixture {
 record Fixture(com.interpss.simu.SimuContext context,HvdcLine2TLCC<?> link,Cdc6tParameters parameters,Cdc6tDyrModel source){}
 static Fixture load(Path folder,boolean attachMarker)throws Exception{
  Files.createDirectories(folder);Path raw=Path.of(DynamicTestSettings.CONFIG.string("interpss.cdc6t.fixture.root",""),"testData/adpter/psse/v33/Kundur_2area_LCC_HVDC_PsetOnInv.raw");
  var lines=Files.readAllLines(raw);for(int n=3;n<lines.size();n++){if(lines.get(n).strip().startsWith("0 /"))break;String[] fields=lines.get(n).split(",",-1);if(Integer.parseInt(fields[0].strip())==8){fields[3]="4";lines.set(n,String.join(",",fields));}}
  Files.write(folder.resolve("network.raw"),lines);Files.writeString(folder.resolve("dynamic.dyr"),"1 'GENCLS' '1' 99999 0 /\n2 'GENCLS' '1' 99999 0 /\n3 'GENCLS' '1' 99999 0 /\n4 'GENCLS' '1' 99999 0 /\n");
  var context=new PSSEMultiFileLoader().loadDStab(folder.resolve("network.raw").toString(),folder.resolve("dynamic.dyr").toString());var net=context.getDStabilityNet();var algorithm=context.getDynSimuAlgorithm();
  net.setStaticLoadIncludedInYMatrix(true);net.setStaticLoadModel(StaticLoadModel.CONST_Z);net.setReactiveStaticLoadModel(StaticLoadModel.CONST_Z);
  algorithm.getAclfAlgorithm().setTolerance(1e-10);algorithm.getAclfAlgorithm().setMaxIterations(80);algorithm.getAclfAlgorithm().getLfAdjAlgo().setApplyAdjustAlgo(false);algorithm.getAclfAlgorithm().getLfAdjAlgo().getVoltAdjConfig().setHvdcTapControl(false);
  if(!algorithm.getAclfAlgorithm().loadflow())throw new AssertionError("LF");
  var link=(HvdcLine2TLCC<?>)net.getSpecialBranchList().get(0);
  double[] constants={5,20,.05,.05,.9,1.05,.02,.2,.3,.02,250,100,3,4,200,250,450,500,2000,425,2000,.02,-999,999,-999,0,0,999,999,0,999,.05};
  var parameters=new Cdc6tParameters(link.getName(),constants);
  var source=attachMarker?Cdc6tDyrModel.attach(net,parameters):null;
  return new Fixture(context,link,parameters,source);

 }
}
