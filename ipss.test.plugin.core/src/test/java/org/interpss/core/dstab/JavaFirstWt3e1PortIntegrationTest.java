package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.device.DynamicGenDevice;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.family.*;

/** Strict selected electrical imports, actual Type-3 feedback graphs and unchanged independent WT3G1 ceilings. */
class JavaFirstWt3e1PortIntegrationTest {
    static final Path ROOT=Path.of("testData","adpter","psse","v33","SMIB");
    @TempDir Path temporary;
    static DynamicGenDevice device(com.interpss.simu.SimuContext c){return (DynamicGenDevice)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static Wt3GeneratorModel host(com.interpss.simu.SimuContext c){return (Wt3GeneratorModel)device(c);}
    static String electrical(int mode)throws Exception {
        String original=Files.readString(ROOT.resolve("SMIB_v33_wt3e1.dyr")).lines().filter(s->s.contains("'WT3E1'")).findFirst().orElseThrow();String[] f=original.split("\\s+");
        if(mode>=0&&mode<9){f[4]=Integer.toString(mode%3-1);f[5]=Integer.toString(mode/3);}
        if(mode==9||mode==10)for(int i:new int[]{9,13,21,24,31,32})f[i]=mode==9?"0":"1e-10";
        if(mode==11)for(int i:new int[]{10,11,14,15,25,28})f[i]="-"+f[i];if(mode==12)f[3]="2";
        return String.join(" ",f)+"\n";
    }
    void parse(com.interpss.simu.SimuContext c,String text,boolean selected)throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);try {
            if(selected)System.setProperty(DynModelSelector.PROPERTY,"WT3E1");else System.clearProperty(DynModelSelector.PROPERTY);
            Path file=Files.createTempFile(temporary,"wt3e1-",".dyr");Files.writeString(file,text);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    com.interpss.simu.SimuContext load(boolean selected,int kind,int mode,boolean children,boolean selectedChildren)throws Exception {
        org.interpss.IpssCorePlugin.init();String prior=System.getProperty(DynModelSelector.PROPERTY);com.interpss.simu.SimuContext c;
        try{System.clearProperty(DynModelSelector.PROPERTY);c=new PSSEMultiFileLoader().loadDStab(ROOT.resolve("SMIB_v33_wt2g1.raw").toString(),ROOT.resolve(kind==2?"SMIB_v33_wt3g2.dyr":"SMIB_v33_wt3e1.dyr").toString());}
        finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
        if(kind==1)JavaFirstWt3g1PortIntegrationTest.select(c);parse(c,electrical(mode),selected);
        if(children)parse(c,JavaFirstWt3g1PortIntegrationTest.SHAFT+JavaFirstWt3g1PortIntegrationTest.PITCH,selected);
        if(selectedChildren){var h=host(c);var old=h.getShaftModel();var selector=DynModelSelector.legacy().use("WT3T1",DynModelSelector.Implementation.FAMILY).use("WT3P1",DynModelSelector.Implementation.FAMILY);var shaft=Wt3t1Models.install(selector,c.getDStabilityNet(),h,old.getData());shaft.setPitchSources(Wt3p1Models.create(selector,c.getDStabilityNet(),old.getPitchControl().getData()),h.getElectricalSource());}
        return c;
    }
    static void initialize(com.interpss.simu.SimuContext c,int runtime,boolean fault,double duration)throws Exception {
        var a=c.getDynSimuAlgorithm();a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(duration);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(runtime==1)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));if(runtime==2)a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));
        if(fault)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.1),null,.05,.05),"WindFault");assertTrue(a.initialization());
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c) {
        var values=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        var d=device(c);var h=host(c);var e=h.getElectricalSource();values.put("output",d.getOutputObject());values.put("recorder",Map.copyOf(d.getStates(null)));values.put("converter",((ICMLStateProvider)d).getNamedStates());values.put("P",h.getP());values.put("Q",h.getQ());values.put("control",e.getNamedStates());values.put("monitor",e.getStateDerivativeSnapshot());values.put("powerOrder",e.getPowerOrder());values.put("speed",e.getSpeedDeviation());values.put("speedReference",e.getSpeedReferenceState());
        var shaft=h.getShaftModel();if(shaft!=null){values.put("shaft",shaft.getNamedStates());values.put("aero",shaft.getAerodynamicPower());values.put("pitch",shaft.getPitch());if(shaft.getPitchControl()!=null)values.put("pitchController",shaft.getPitchControl().getNamedStates());}return values;
    }
    void run(int kind,int runtime,boolean fault,int mode,boolean selectedChildren)throws Exception {
        var a=load(false,kind,mode,true,selectedChildren);var b=load(true,kind,mode,true,selectedChildren);assertInstanceOf(FamilyWt3e1.class,host(b).getElectricalSource());initialize(a,runtime,fault,.125);initialize(b,runtime,fault,.125);assertEquals(sample(a),sample(b));double initial=host(a).getP(),movement=0;
        for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"electrical endpoint "+k);movement=Math.max(movement,Math.abs(host(a).getP()-initial));}if(fault)assertTrue(movement>1e-5);
    }
    @Test void exactRecordSelectsCanonicalSourceAndTypedBuilderRemainsNative()throws Exception {
        var a=load(false,0,-1,true,false);var b=load(true,0,-1,true,false);var source=assertInstanceOf(FamilyWt3e1.class,host(b).getElectricalSource());assertEquals(host(a).getElectricalSource().getData(),source.getData());assertEquals(37,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT3E1").orElseThrow().parameterCount());assertSame(source,host(b).getShaftModel().getElectricalSource());assertThrows(UnsupportedOperationException.class,()->host(b).getElectricalController());
        String prior=System.getProperty(DynModelSelector.PROPERTY);try{System.setProperty(DynModelSelector.PROPERTY,"WT3E1");var nativeOwner=new DStabNetworkBuilder(b.getDStabilityNet()).addWt3e1("Bus1","1",source.getData());assertInstanceOf(Wt3e1Model.class,nativeOwner);assertSame(nativeOwner,host(b).getElectricalController());}finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void strictShortAndLongRecordsPreserveTheExistingSelectedRow()throws Exception {
        var c=load(true,0,-1,false,false);var e=(FamilyWt3e1)host(c).getElectricalSource();int rows=e.getFamily().size();String original=electrical(-1);
        for(String bad:new String[]{original.replace(" 1.20 /"," /"),original.replace(" /"," 3.0 /")}){assertNotEquals(original,bad);Path file=Files.createTempFile(temporary,"bad-",".dyr");Files.writeString(file,bad);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);assertThrows(Exception.class,()->parser.parseDynFile(file.toString()));assertSame(e,host(c).getElectricalSource());assertEquals(rows,e.getFamily().size());}
    }
    @Test void missingGeneratorWrongHostAndNetworkIsolationKeepTheOriginalGuard()throws Exception {
        var a=load(true,0,-1,false,false);var b=load(true,0,-1,false,false);var x=(FamilyWt3e1)host(a).getElectricalSource();assertNotSame(x.getFamily(),((FamilyWt3e1)host(b).getElectricalSource()).getFamily());var builder=new DStabNetworkBuilder(a.getDStabilityNet());int rows=x.getFamily().size();assertNull(builder.addWt3e1Source("Bus999","1",x.getData()));assertNull(builder.addWt3e1Source("Bus1","99",x.getData()));assertNull(builder.addWt3e1Source("Bus2","1",x.getData()));assertEquals(rows,x.getFamily().size());
    }
    @Test void allSelectorsKeepFlatFaultGraphsForThreeHostsAndBothOrdinaryRuntimes()throws Exception {
        for(int kind=0;kind<3;kind++)for(int runtime=0;runtime<2;runtime++)for(boolean fault:new boolean[]{false,true})for(int mode=0;mode<9;mode++)run(kind,runtime,fault,mode,false);
    }
    @Test void bypassThresholdSignedGainAndRemoteRecordsKeepImportedFeedback()throws Exception {for(int kind=0;kind<3;kind++)for(int mode:new int[]{9,10,11,12})run(kind,1,true,mode,false);}
    @Test void selectedShaftAndPitchComposeWithSelectedElectricalImports()throws Exception {for(int kind=0;kind<3;kind++)for(int runtime=0;runtime<2;runtime++)run(kind,runtime,true,-1,true);}
    @Test void nativeWt3g2SharedCompleteGraphsRetainSelectedElectricalCoordinates()throws Exception {for(int mode=-1;mode<13;mode++)run(2,2,true,mode,false);}
    @Test void nativeReparsePreservesExistingTupleUntilAnExplicitPitchRebind()throws Exception {
        var c=load(true,0,-1,true,false);var old=host(c).getElectricalSource();parse(c,electrical(-1),false);assertInstanceOf(Wt3e1Model.class,host(c).getElectricalSource());assertSame(old,host(c).getShaftModel().getElectricalSource());parse(c,JavaFirstWt3g1PortIntegrationTest.PITCH,false);assertSame(host(c).getElectricalSource(),host(c).getShaftModel().getElectricalSource());
    }
    @Test void wt3g1AndSelectedManagedChildrenRemainUnsupportedInSharedRuntime()throws Exception {
        for(int kind=0;kind<2;kind++){var c=load(true,kind,-1,true,false);assertThrows(IllegalArgumentException.class,()->initialize(c,2,false,.1));assertEquals(Map.of(),host(c).getElectricalSource().getNamedStates());}
        var c=load(true,2,-1,true,true);assertThrows(UnsupportedOperationException.class,()->new Wt3g2IntegrationBundle((Wt3g2Model)device(c)));
    }
    @Test void preparedSharedElectricalReplacementRejectsBeforeAdvancement()throws Exception {
        var c=load(true,2,-1,true,false);initialize(c,2,false,.1);var g=(Wt3g2Model)host(c);var old=g.getElectricalSource();var states=old.getNamedStates();g.setElectricalSource(new Wt3e1Model(old.getData(),g));assertFalse(c.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(states,old.getNamedStates());
    }
    @Test void nativeHostSelectedOrdinaryReferenceKeepsOriginalCeilings()throws Exception {reference(0,0);}
    @Test void nativeHostSelectedExtendedReferenceKeepsOriginalCeilings()throws Exception {reference(0,1);}
    @Test void selectedHostSelectedOrdinaryReferenceKeepsOriginalCeilings()throws Exception {reference(1,0);}
    @Test void selectedHostSelectedExtendedReferenceKeepsOriginalCeilings()throws Exception {reference(1,1);}
    void reference(int kind,int runtime)throws Exception {
        var a=load(false,kind,-1,false,false);var b=load(true,kind,-1,false,false);initialize(a,runtime,true,1);initialize(b,runtime,true,1);var actual=new ArrayList<double[]>();String[] names={"Voltage regulator filter","Voltage regulator integrator","Torque regulator filter","Torque regulator integrator","Voltage sensor","Power filter","MVAR/Vref integrator","Voltage-error/internal-voltage integrator","WindVar lag","Fast-PF electrical-power filter"};
        for(int k=0;k<=2000;k++){assertEquals(sample(a),sample(b),"original endpoint "+k);var n=b.getDStabilityNet();var h=host(b);var states=h.getElectricalSource().getNamedStates();double[] row=new double[17];row[0]=b.getDynSimuAlgorithm().getSimuTime();for(int i=0;i<10;i++)row[i+1]=states.get(names[i]);row[11]=n.getBus("Bus1").getVoltageMag();row[12]=n.getBus("Bus2").getVoltageMag();row[13]=h.getP();row[14]=h.getQ();row[15]=Math.toDegrees(n.getBus("Bus1").getVoltage().getArgument());row[16]=Math.toDegrees(n.getBus("Bus2").getVoltage().getArgument());actual.add(row);if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}}
        var type=org.interpss.core.dstab.mach.Wt3e1PsseSmibConformanceTest.class;var points=type.getDeclaredField("CHECKPOINTS");points.setAccessible(true);var limits=type.getDeclaredField("CEILING");limits.setAccessible(true);var channels=type.getDeclaredField("CHANNELS");channels.setAccessible(true);var interpolate=type.getDeclaredMethod("interpolate",List.class,double.class);interpolate.setAccessible(true);double[] maximum=new double[16],ceiling=(double[])limits.get(null);int count=0;
        for(double[] expected:(double[][])points.get(null)){double[] row=(double[])interpolate.invoke(null,actual,expected[0]);count++;for(int i=0;i<16;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-expected[i+1]));}assertEquals(7,count);String[] labels=(String[])channels.get(null);for(int i=0;i<16;i++)assertTrue(maximum[i]<=ceiling[i],labels[i]+" error="+maximum[i]);System.out.println("WT3E1 selected kind="+kind+" runtime="+runtime+" unchanged reference maxima="+Arrays.toString(maximum));
    }
}
