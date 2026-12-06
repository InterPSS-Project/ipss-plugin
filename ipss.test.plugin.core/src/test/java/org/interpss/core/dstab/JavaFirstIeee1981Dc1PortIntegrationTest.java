package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.cml.field.adapt.CMLControlBlock1stOrderAdapter;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.exc.ieee1981dc1.IEEE1981DC1Exciter;
import com.interpss.dstab.controller.exc.ieee1981dc1.Ieee1981Dc1Models;
import com.interpss.dstab.controller.exc.ieeex1.Ieeex1Exciter;
import com.interpss.dstab.controller.runtime.IntegrationStepAware;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.RoundRotorMachine;

/** Typed fourteen-constant attachment and exact coupled port checks; no new native record alias or external oracle. */
class JavaFirstIeee1981Dc1PortIntegrationTest {
    private static final String RAW="testData/adpter/psse/v33/SMIB/SMIB_v33.raw";
    private static final String DYR="testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_ieeex1.dyr";
    private static final String[] BLOCKS={"trDelayBlock","filterBlock","kaDelayBlock","teIntBlock","washoutBlock"};
    private static double[] data(int profile) {
        // Typed API order: KA TA TC TB VRMAX VRMIN KE TE KF TF E1 SE1 E2 SE2.
        double[] p={2,.25,.125,.5,16,-16,1,.5,.125,.5,0,0,0,0};
        if(profile==1)p=new double[]{40,.05,.5,1,10,-10,1,.6,.03,1,3,.1,4,.2};
        if(profile==2||profile==3){p[1]=0;p[3]=0;}if(profile==3)p[9]=0;
        if(profile==4){p[10]=2;p[11]=.125;p[12]=3;p[13]=1./3;}
        if(profile==5){p[6]=0;p[8]=0;}
        if(profile==6){p[1]=p[3]=p[7]=p[9]=.0001;p[0]=.1;p[8]=0;}
        if(profile==7){p[4]=.1;p[5]=-.1;}return p;
    }
    private static List<Map<String,Double>> run(boolean family,boolean base,boolean fault,int profile)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader();loader.setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var context=loader.loadDStab(RAW,DYR);assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var net=context.getDStabilityNet();Machine m=net.getMachine("Bus1-mach1");
        // This record supplies the machine host. The typed API, not that native
        // IEEEX1 record, is the creation path for the five-block CML base class.
        var imported=assertInstanceOf(Ieeex1Exciter.class,m.getExciter());m.getControllerList().remove(imported);double[] p=data(profile);
        var builder=new DStabNetworkBuilder(net);var source=builder.addExcIeee1981Dc1("Bus1","1",p[0],p[1],p[2],p[3],p[4],p[5],p[6],p[7],p[8],p[9],p[10],p[11],p[12],p[13]);
        assertNotNull(source);assertEquals(IEEE1981DC1Exciter.class,source.getClass());assertEquals("ESDC1A",source.getName());assertSame(source,m.getExciter());var d=source.getData();
        String[] names={"Ka","Ta","Tc","Tb","Vrmax","Vrmin","Ke","Te","Kf","Tf","E1","Se_e1","E2","Se_e2"};for(int i=0;i<14;i++)assertEquals(p[i],((Number)d.getClass().getMethod("get"+names[i]).invoke(d)).doubleValue());
        if(family) {
            m.getControllerList().remove(source);var c=(Ieee1981Dc1Models.Controller)Ieee1981Dc1Models.install(DynModelSelector.legacy().use("IEEE1981DC1",DynModelSelector.Implementation.FAMILY),source.getId(),d,m);
            c.setName(source.getName());c.setCategory(source.getCategory());assertSame(d,c.getData());assertEquals(source.getDataClass(),c.getDataClass());assertEquals("IEEE1981DC1",c.getFamily().name());assertEquals(1,c.getFamily().size());
        }
        var c=m.getExciter();double tr=profile==2||profile==3?0:profile==6?.0001:profile==1?.02:.125;c.getClass().getMethod("setTransducerTimeConstant",double.class).invoke(c,tr);
        if(profile==6||profile==7)c.getClass().getMethod("configureAsPsseIeeex1").invoke(c);
        double step=.0005,total=.5;((IntegrationStepAware)c).configureIntegrationStep(step);
        var algo=context.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(step);algo.setTotalSimuTimeSec(total);algo.setOutPutPerSteps(1);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(base?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));
        if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.2,.05),"Fault");
        String at="IEEE1981DC1 profile="+profile+" family="+family+" base="+base+" fault="+fault;assertTrue(algo.initialization(),at);
        if(profile==6){assertEquals(.0001,d.getTe());assertEquals(step,c.getClass().getField("te").getDouble(c));assertEquals(0,c.getClass().getField("tr").getDouble(c));}
        if(profile==5)assertEquals(0,c.getClass().getField("ke").getDouble(c));
        double reference=((Number)c.getClass().getMethod("getRefPoint").invoke(c)).doubleValue();var rows=new ArrayList<Map<String,Double>>();rows.add(sample(m));
        for(int n=0;n<(int)Math.round(total/step);n++){if(profile==7&&(n==400||n==700))c.setRefPoint(reference+(n==400?-.5:.25));assertTrue(algo.solveDEqnStep(true),at+" step="+n);rows.add(sample(m));}return rows;
    }
    private static Map<String,Double> sample(Machine m)throws Exception {
        var values=new LinkedHashMap<String,Double>();var c=m.getExciter();var rotor=assertInstanceOf(RoundRotorMachine.class,m);Complex voltage=m.getDStabBus().getVoltage();Complex current=m.getIgen().subtract(voltage.multiply(m.getYgen()));Complex power=voltage.multiply(current.conjugate());
        var net=(BaseDStabNetwork<?,?>)m.getDStabBus().getNetwork();var reference=net.getMachine("Bus2-mach1");values.put("Bus2.angle",reference.getAngle());values.put("Bus2.speed",reference.getSpeed());values.put("Bus2.VT",net.getBus("Bus2").getVoltageMag());values.put("pMW",power.getReal()*100);values.put("qMvar",power.getImaginary()*100);
        values.put("eqp",rotor.getEq1());values.put("psiDp",rotor.getPsikd());values.put("psiQpp",rotor.getPsikq());values.put("edp",rotor.getEd1());values.put("angle",m.getAngle());values.put("speed",m.getSpeed());values.put("Efd",m.getEfd());values.put("VT",m.getDStabBus().getVoltageMag());
        c.getStates(m,null).forEach((key,value)->values.put("recorded."+key,((Number)value).doubleValue()));var named=((ICMLStateProvider)c).getNamedStates();assertEquals(5,named.size());named.forEach((key,value)->values.put("raw."+key,value));
        if(c instanceof Ieee1981Dc1Models.Controller f) {
            double[] y={f.getSensedVoltage(),f.getFilterOutput(),f.getRegulatorOutput(),f.getFieldVoltageState(),f.getRateFeedback()};
            for(int i=0;i<5;i++){values.put("output."+BLOCKS[i],y[i]);values.put("firstRate."+BLOCKS[i],f.getFamily().store().f0[i][f.getRow()]);values.put("input."+BLOCKS[i],f.getFamily().inputValue(f.getRow(),3+i));}
        } else {
            var nativeModel=(IEEE1981DC1Exciter)c;for(int i=0;i<5;i++){var b=(CMLControlBlock1stOrderAdapter)nativeModel.getNamedStateBlocks().get(BLOCKS[i]);values.put("output."+BLOCKS[i],b.getY());values.put("firstRate."+BLOCKS[i],b.getDX_dt());values.put("input."+BLOCKS[i],b.getU());}
        }
        values.put("reference",((Number)c.getClass().getMethod("getRefPoint").invoke(c)).doubleValue());for(String field:new String[]{"ke","tr","tc","tb","ka","ta","te","tf","kint","k","k1","vrmax","vrmin"})values.put("effective."+field,c.getClass().getField(field).getDouble(c));return Map.copyOf(values);
    }
    private static void same(List<Map<String,Double>> a,List<Map<String,Double>> b,String at) {
        assertEquals(a.size(),b.size(),at);for(int row=0;row<a.size();row++){assertEquals(a.get(row).keySet(),b.get(row).keySet(),at);for(String key:a.get(row).keySet()){double value=a.get(row).get(key);assertTrue(Double.isFinite(value),at+" finite "+key);assertEquals(value,b.get(row).get(key),at+" row="+row+" "+key);}}
    }
    @Test void eightTypedProfilesKeepBothSolversFaultCommandsRawStatesAndHeldInputs()throws Exception {
        for(int profile=0;profile<8;profile++)for(boolean base:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true}){var expected=run(false,base,fault,profile);same(expected,run(true,base,fault,profile),"IEEE1981DC1/"+profile+"/"+base+"/"+fault);if(fault){double initial=expected.get(0).get("Efd");assertTrue(expected.stream().mapToDouble(row->Math.abs(row.get("Efd")-initial)).max().orElseThrow()>1e-5,"fault or command moves field");}}
    }
    @Test void nativeCatalogKeepsArrayIeeex1AndDistinctEsdc1aSchemas() {
        var x=DynamicModelCatalog.find("IEEEX1").orElseThrow();var d=DynamicModelCatalog.find("ESDC1A").orElseThrow();assertEquals(16,x.parameterCount());assertEquals(16,d.parameterCount());assertTrue(DynamicModelCatalog.find("IEEE1981DC1").isEmpty());
    }
}
