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
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.family.FamilyWt4e1;

/** Exact selected WT4E1 records, actual converter graphs and unchanged independent channel ceilings. */
class JavaFirstWt4e1PortIntegrationTest {
    static final Path ROOT=Path.of("testData","adpter","psse","v33","SMIB");
    @TempDir Path temporary;
    static Wt4g1Model host(com.interpss.simu.SimuContext c) { return (Wt4g1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice(); }
    static String records(int mode)throws Exception {
        String original=Files.readString(ROOT.resolve("SMIB_v33_wt4e1.dyr"));String row=original.lines().filter(s->s.contains("'WT4E1'")).findFirst().orElseThrow();String[] fields=row.split("\\s+");
        if(mode==1||mode==2)for(int i:new int[]{7,13,17,20,25,26})fields[i]=mode==1?"0":"1e-10";
        if(mode==3)for(int i:new int[]{8,9,10,11,21,24})fields[i]="-"+fields[i];
        if(mode==4)fields[3]="2";if(mode==5)fields[3]="999";
        return original.replace(row,String.join(" ",fields));
    }
    com.interpss.simu.SimuContext load(boolean selected,int mode)throws Exception {
        org.interpss.IpssCorePlugin.init();String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            if(selected)System.setProperty(DynModelSelector.PROPERTY,"WT4E1");else System.clearProperty(DynModelSelector.PROPERTY);
            Path file=Files.createTempFile(temporary,"wt4e1-",".dyr");Files.writeString(file,records(mode));
            return new PSSEMultiFileLoader().loadDStab(ROOT.resolve("SMIB_v33_wt3g2.raw").toString(),file.toString());
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static void initialize(com.interpss.simu.SimuContext c,int runtime,boolean fault,double duration)throws Exception {
        var a=c.getDynSimuAlgorithm();a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(a.getAclfAlgorithm().loadflow());
        a.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(duration);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(runtime==1)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));if(runtime==2)a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));
        if(fault)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,1),null,.05,.05),"WindFault");
        assertTrue(a.initialization());
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c) {
        var result=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){result.put(bus.getId()+".V",bus.getVoltage());result.put(bus.getId()+".frequency",bus.getFreq());}
        var g=host(c);result.put("ip",g.getActiveCurrentState());result.put("iq",g.getReactiveCurrentState());result.put("filter",g.getFilteredVoltageState());result.put("p",g.getP());result.put("q",g.getQ());result.put("deltaQ",g.getDeltaQ());result.put("output",g.getOutputObject());result.put("states",Map.copyOf(g.getStates(g)));result.put("named",g.getElectricalSource().getNamedStates());return result;
    }
    @Test void exactRecordSelectsCanonicalOwnerAndTypedBuilderRemainsNative()throws Exception {
        var a=load(false,0);var b=load(true,0);assertInstanceOf(Wt4e1Model.class,host(a).getElectricalSource());var selected=assertInstanceOf(FamilyWt4e1.class,host(b).getElectricalSource());
        assertEquals(host(a).getElectricalSource().getData(),selected.getData());assertEquals(27,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT4E1").orElseThrow().parameterCount());assertTrue(selected.getNamedStates().isEmpty());assertThrows(UnsupportedOperationException.class,()->host(b).getElectricalController());
        String prior=System.getProperty(DynModelSelector.PROPERTY);try {System.setProperty(DynModelSelector.PROPERTY,"WT4E1");var nativeOwner=new DStabNetworkBuilder(b.getDStabilityNet()).addWt4e1("Bus1","1",selected.getData());assertInstanceOf(Wt4e1Model.class,nativeOwner);assertSame(nativeOwner,host(b).getElectricalController());}
        finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void strictCardinalityRejectsMissingAndExtraFieldsWithoutReplacingTheOwner()throws Exception {
        var c=load(true,0);var owner=host(c).getElectricalSource();String row=records(0).lines().filter(s->s.contains("'WT4E1'")).findFirst().orElseThrow();
        for(String bad:new String[]{row.replace(" 1.08 /"," /"),row.replace(" /"," 3.0 /")}) {
            assertNotEquals(row,bad);Path file=Files.createTempFile(temporary,"invalid-",".dyr");Files.writeString(file,bad);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);
            assertThrows(Exception.class,()->parser.parseDynFile(file.toString()));assertSame(owner,host(c).getElectricalSource());
        }
    }
    @Test void missingGeneratorAndWrongHostGuardDoNotAddRows()throws Exception {
        var c=load(true,0);var owner=(FamilyWt4e1)host(c).getElectricalSource();var builder=new DStabNetworkBuilder(c.getDStabilityNet());int count=owner.getFamily().size();
        assertNull(builder.addWt4e1Source("Bus999","1",owner.getData()));assertNull(builder.addWt4e1Source("Bus1","99",owner.getData()));assertNull(builder.addWt4e1Source("Bus2","1",owner.getData()));assertEquals(count,owner.getFamily().size());assertSame(owner,host(c).getElectricalSource());
    }
    @Test void actualOrdinaryAndSharedGraphsRetainFlatFaultBypassSignedGainAndRemoteProfiles()throws Exception {
        for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})for(int mode=0;mode<6;mode++) {
            var a=load(false,mode);var b=load(true,mode);initialize(a,runtime,fault,.125);initialize(b,runtime,fault,.125);assertEquals(sample(a),sample(b));double p=host(a).getP(),movement=0;
            for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"WT4E1 endpoint "+k);movement=Math.max(movement,Math.abs(host(a).getP()-p));}
            if(fault)assertTrue(movement>1e-5);
        }
    }
    @Test void selectedRowsStayNetworkLocalAndNativeReparseReplacesTheExplicitSource()throws Exception {
        var a=load(true,0);var b=load(true,0);var x=(FamilyWt4e1)host(a).getElectricalSource();var y=(FamilyWt4e1)host(b).getElectricalSource();assertNotSame(x.getFamily(),y.getFamily());
        String prior=System.getProperty(DynModelSelector.PROPERTY);try {System.clearProperty(DynModelSelector.PROPERTY);Path file=Files.createTempFile(temporary,"native-",".dyr");Files.writeString(file,records(0).lines().filter(s->s.contains("'WT4E1'")).findFirst().orElseThrow());var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(a.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());assertInstanceOf(Wt4e1Model.class,host(a).getElectricalSource());}
        finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void preparedSharedGroupReplacementIsRejectedBeforeAdvance()throws Exception {
        var c=load(true,0);initialize(c,2,false,.1);var g=host(c);var prior=g.getElectricalSource();var snapshot=sample(c);g.setElectricalSource(new Wt4e1Model(prior.getData(),g));assertFalse(g.isStaggeredAttachmentIntact());assertFalse(c.getDynSimuAlgorithm().solveDEqnStep(true));g.setElectricalSource(prior);assertEquals(snapshot,sample(c));
    }
    @Test void selectedOrdinaryReferenceKeepsAllOriginalChannelCeilings()throws Exception { reference(0); }
    @Test void selectedExtendedReferenceKeepsAllOriginalChannelCeilings()throws Exception { reference(1); }
    @Test void selectedSharedReferenceKeepsAllOriginalChannelCeilings()throws Exception { reference(2); }
    void reference(int runtime)throws Exception {
        var a=load(false,0);var b=load(true,0);initialize(a,runtime,true,1);initialize(b,runtime,true,1);var actual=new ArrayList<double[]>();
        String[] names={"Voltage regulator filter","Voltage regulator integrator","Active-power regulator integrator","Active-power regulator feedback","Voltage sensor","Power filter","MVAR/Vref integrator","Voltage-error/internal-voltage integrator","WindVar lag","Fast-PF electrical-power filter"};
        for(int k=0;k<=2000;k++) {
            assertEquals(sample(a),sample(b),"reference endpoint "+k);var n=b.getDStabilityNet();var g=host(b);var s=g.getElectricalSource().getNamedStates();double[] row=new double[20];row[0]=b.getDynSimuAlgorithm().getSimuTime();row[1]=g.getActiveCurrentState();row[2]=g.getReactiveCurrentState();row[3]=g.getFilteredVoltageState();for(int i=0;i<10;i++)row[4+i]=s.get(names[i]);row[14]=n.getBus("Bus1").getVoltageMag();row[15]=n.getBus("Bus2").getVoltageMag();row[16]=g.getP();row[17]=g.getQ();row[18]=Math.toDegrees(n.getBus("Bus1").getVoltage().getArgument());row[19]=Math.toDegrees(n.getBus("Bus2").getVoltage().getArgument());actual.add(row);
            if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}
        }
        var type=org.interpss.core.dstab.mach.Wt4e1PsseSmibConformanceTest.class;var points=type.getDeclaredField("CHECKPOINTS");points.setAccessible(true);var limits=type.getDeclaredField("CEILING");limits.setAccessible(true);var channels=type.getDeclaredField("CHANNELS");channels.setAccessible(true);var interpolate=type.getDeclaredMethod("interpolate",List.class,double.class);interpolate.setAccessible(true);
        double[] max=new double[19],ceiling=(double[])limits.get(null);int count=0;for(double[] expected:(double[][])points.get(null)){double[] row=(double[])interpolate.invoke(null,actual,expected[0]);count++;for(int i=0;i<19;i++)max[i]=Math.max(max[i],Math.abs(row[i+1]-expected[i+1]));}
        assertEquals(7,count);String[] labels=(String[])channels.get(null);for(int i=0;i<19;i++)assertTrue(max[i]<=ceiling[i],labels[i]+" error="+max[i]);System.out.println("WT4E1 selected runtime="+runtime+" unchanged reference maxima="+Arrays.toString(max));
    }
}
