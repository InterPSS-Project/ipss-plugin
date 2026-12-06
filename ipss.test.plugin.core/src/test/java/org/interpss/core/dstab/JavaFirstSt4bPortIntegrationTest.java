package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.dstab.algo.DefaultDynamicSimulationSolver;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.cml.field.adapt.CMLControlBlock1stOrderAdapter;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.exc.ieee2005st4b.IEEE2005ST4BExciter;
import com.interpss.dstab.controller.exc.ieee2005st4b.St4bModels;
import com.interpss.dstab.controller.runtime.Esst4bLocalIntegration;
import com.interpss.dstab.mach.Machine;

/** Unchanged native attachment followed by explicit family selection; exact port checks, not an external oracle. */
class JavaFirstSt4bPortIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final String[] BLOCKS={"trDelayBlock","vrPIBlock","taDelayBlock","vmPIBlock"};
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile,boolean local)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();
        loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_esst4b.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");
        var source=assertInstanceOf(IEEE2005ST4BExciter.class,m.getExciter());var d=source.getData();
        assertTrue(d.isIntegralStateLimits());assertEquals(0,d.getTr());assertEquals(6.46,d.getKpr());assertEquals(6.46,d.getKir());assertEquals(1,d.getVrmax());assertEquals(-.87,d.getVrmin());assertEquals(.01667,d.getTa());assertEquals(1,d.getKpm());assertEquals(0,d.getKim());assertEquals(99,d.getVmmax());assertEquals(-99,d.getVmmin());assertEquals(0,d.getKg());assertEquals(5.47,d.getKp());assertEquals(0,d.getKi());assertEquals(11.63,d.getVbmax());assertEquals(.12,d.getKc());assertEquals(0,d.getXl());assertEquals(0,d.getAngKp());
        if(local){d.setKim(profile==0?0:.5);}else {
            if(profile==1)d.setIntegralStateLimits(false);
            if(profile==2){d.setTr(.02);d.setKg(.2);d.setKim(.5);}
            if(profile==3){d.setTa(0);d.setKg(.2);}
            if(profile==4){d.setKir(0);d.setKim(0);d.setKg(.2);}
            if(profile==5){d.setTr(.0001);d.setTa(.0001);}
        }
        if(family){m.getControllerList().remove(source);var c=assertInstanceOf(St4bModels.Controller.class,St4bModels.install(DynModelSelector.legacy().use("ESST4B",DynModelSelector.Implementation.FAMILY),source.getId(),d,m));c.setName(source.getName());c.setCategory(source.getCategory());assertSame(d,c.getData());assertSame(c,m.getExciter());assertEquals(1,c.getFamily().size());
            double[] scratch=new double[4];assertThrows(UnsupportedOperationException.class,c::staggeredStateCount);assertThrows(UnsupportedOperationException.class,()->c.readStaggeredState(scratch,0));assertThrows(UnsupportedOperationException.class,()->c.evaluateStaggered(.001,scratch,0));assertThrows(UnsupportedOperationException.class,()->c.applyStaggeredState(scratch,0,.001));}
        double step=local?1./300:.001,total=local?.2:.12;var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(total);algo.setOutPutPerSteps(1);algo.setSimuOutputHandler(new StateMonitor());
        if(base)algo.setSolver(new DStabSolverImpl(algo));
        if(local)assertInstanceOf(DefaultDynamicSimulationSolver.class,algo.getSolver()).setEsst4bLocalStaggeredMachineIds(Set.of(m.getId()));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.051,.023),"Fault");
        String at="ESST4B/"+family+"/"+base+"/"+fault+"/"+profile+"/"+local;assertTrue(algo.initialization(),at);
        assertEquals(local,((Esst4bLocalIntegration)m.getExciter()).requiresPhysicalStepTrial());
        double reference=(double)m.getExciter().getClass().getMethod("getRefPoint").invoke(m.getExciter());var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<(int)Math.round(total/step);n++){if(n==20||n==50)m.getExciter().setRefPoint(reference+(n==20?.02:-.01));assertTrue(algo.solveDEqnStep(true),at+" step="+n);rows.add(sample(m));}return rows;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getExciter();Complex voltage=m.getDStabBus().getVoltage(),current=m.getIgen().subtract(voltage.multiply(m.getYgen())),power=voltage.multiply(current.conjugate());
        values.put("pMW",power.getReal()*100);values.put("qMvar",power.getImaginary()*100);values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT.re",voltage.getReal());values.put("VT.im",voltage.getImaginary());
        c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));var named=((ICMLStateProvider)c).getNamedStates();assertEquals(4,named.size());named.forEach((key,value)->values.put("raw."+key,value));
        String[] diagnostics={"getSensedVoltage","getVoltageRegulatorOutput","getRegulatorDelayOutput","getFieldVoltageRegulatorOutput","getExcitationFeedback"};for(String name:diagnostics)values.put(name,(double)c.getClass().getMethod(name).invoke(c));
        if(c instanceof St4bModels.Controller f){int[] inputs={6,7,8,9};for(int i=0;i<4;i++){values.put("firstRate."+BLOCKS[i],f.getFamily().store().f0[i][f.getRow()]);values.put("input."+BLOCKS[i],f.getFamily().inputValue(f.getRow(),inputs[i]));}}
        else {var nativeModel=(IEEE2005ST4BExciter)c;for(int i=0;i<4;i++){var b=(CMLControlBlock1stOrderAdapter)nativeModel.getNamedStateBlocks().get(BLOCKS[i]);values.put("firstRate."+BLOCKS[i],b.getDX_dt());values.put("input."+BLOCKS[i],b.getU());}}
        values.put("reference",(double)c.getClass().getMethod("getRefPoint").invoke(c));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b,String at) {
        assertEquals(a.size(),b.size(),at);for(int row=0;row<a.size();row++){assertEquals(a.get(row).keySet(),b.get(row).keySet(),at);for(String key:a.get(row).keySet()){double value=a.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,b.get(row).get(key),at+" row="+row+" "+key);}}
        double initial=a.get(0).get("Efd");assertTrue(a.stream().mapToDouble(point->Math.abs(point.get("Efd")-initial)).max().orElseThrow()>1e-5,at+" responds to commands/fault");
    }
    @Test void importedNativeConventionKeepsBothModifiedEulerSolversAndFaults()throws Exception{for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})same(run(false,base,fault,0,false),run(true,base,fault,0,false),"imported/"+base+"/"+fault);}
    @Test void fiveTypedVariantsKeepNativeReceivingAndCoupledHistories()throws Exception{for(int p=1;p<=5;p++)for(boolean base:new boolean[]{false,true})same(run(false,base,true,p,false),run(true,base,true,p,false),"typed/"+p+"/"+base);}
    @Test void selectedLocalOwnersKeepFaultFragmentsAndAcceptedRates()throws Exception{for(int p=0;p<2;p++)same(run(false,false,true,p,true),run(true,false,true,p,true),"local/"+p);}
    @Test void catalogStillDeclaresSeventeenConstantsAndNoNewAlias(){assertEquals(17,DynamicModelCatalog.find("ESST4B").orElseThrow().parameterCount());assertTrue(DynamicModelCatalog.find("IEEE2005ST4B").isEmpty());}
}
