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
import com.interpss.dstab.controller.runtime.StaggeredGeneratorParticipant;
import com.interpss.dstab.device.DynamicGenDevice;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.Wt4e1Host;
import com.interpss.dstab.wind.family.*;

/** Strict selected converter/controller imports, actual network graphs and retained independent ceilings. */
class JavaFirstWt4g1PortIntegrationTest {
    static final Path ROOT=Path.of("testData","adpter","psse","v33","SMIB");
    @TempDir Path temporary;
    static DStabGen generator(com.interpss.simu.SimuContext c){return (DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1");}
    static DynamicGenDevice device(com.interpss.simu.SimuContext c){return (DynamicGenDevice)generator(c).getDynamicGenDevice();}
    static Wt4e1Host host(com.interpss.simu.SimuContext c){return (Wt4e1Host)device(c);}
    static Wt4g1Data data(com.interpss.simu.SimuContext c){var d=device(c);return d instanceof FamilyWt4g1Model f?f.getData():((Wt4g1Model)d).getData();}
    static StaggeredGeneratorParticipant group(com.interpss.simu.SimuContext c){return (StaggeredGeneratorParticipant)device(c);}
    static String selection(boolean electrical){return electrical?"WT4G1,WT4E1":"WT4G1";}
    static String records(boolean electrical,int flags,int mode)throws Exception {
        String text=Files.readString(ROOT.resolve(electrical?"SMIB_v33_wt4e1.dyr":"SMIB_v33_wt4g1.dyr"));
        String g=text.lines().filter(s->s.contains("'WT4G1'")).findFirst().orElseThrow();String[] f=g.split("\\s+");
        if(mode==1||mode==2)for(int i:new int[]{3,4,11})f[i]=mode==1?"0":"1e-10";
        if(mode==3&&!electrical)f[10]="0";text=text.replace(g,String.join(" ",f));
        if(electrical){String e=text.lines().filter(s->s.contains("'WT4E1'")).findFirst().orElseThrow();f=e.split("\\s+");
            if(flags>=0){f[4]=Integer.toString(flags&1);f[5]=Integer.toString((flags>>1)&1);f[6]=Integer.toString((flags>>2)&1);}
            if(mode==1||mode==2)for(int i:new int[]{7,13,17,20,25,26})f[i]=mode==1?"0":"1e-10";
            if(mode==3)for(int i:new int[]{8,9,10,11,21,24})f[i]="-"+f[i];if(mode==4)f[3]="2";if(mode==5)f[3]="999";
            text=text.replace(e,String.join(" ",f));}
        return text;
    }
    com.interpss.simu.SimuContext load(String selected,boolean electrical,int flags,int mode)throws Exception {
        org.interpss.IpssCorePlugin.init();String prior=System.getProperty(DynModelSelector.PROPERTY);
        try{if(selected.isEmpty())System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,selected);
            Path file=Files.createTempFile(temporary,"wt4g1-",".dyr");Files.writeString(file,records(electrical,flags,mode));
            var c=new PSSEMultiFileLoader().loadDStab(ROOT.resolve("SMIB_v33_wt3g2.raw").toString(),file.toString());if(mode==6)generator(c).setMvaBase(50);return c;
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    void parse(com.interpss.simu.SimuContext c,String text,String selected)throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);try{if(selected.isEmpty())System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,selected);
            Path file=Files.createTempFile(temporary,"wt4g1-reparse-",".dyr");Files.writeString(file,text);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static void initialize(com.interpss.simu.SimuContext c,int runtime,boolean fault,boolean electrical,double duration)throws Exception {
        var a=c.getDynSimuAlgorithm();a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(a.getAclfAlgorithm().loadflow());
        a.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(duration);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(runtime==1)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));if(runtime==2)a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));
        if(fault)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,electrical?1:.1),null,.05,.05),"WindFault");assertTrue(a.initialization());
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c){
        var values=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        var d=device(c);var h=host(c);values.put("output",d.getOutputObject());values.put("recorder",Map.copyOf(d.getStates(null)));values.put("converter",((ICMLStateProvider)d).getNamedStates());values.put("P",h.getP());values.put("Q",h.getQ());
        if(h.getElectricalSource()!=null)values.put("control",h.getElectricalSource().getNamedStates());return values;
    }
    void run(boolean electrical,boolean selectedElectrical,int flags,int mode,int runtime,boolean fault)throws Exception {
        var a=load("",electrical,flags,mode);var b=load(selection(selectedElectrical),electrical,flags,mode);assertInstanceOf(FamilyWt4g1Model.class,device(b));
        if(electrical)assertEquals(selectedElectrical,host(b).getElectricalSource() instanceof FamilyWt4e1);
        initialize(a,runtime,fault,electrical,.125);initialize(b,runtime,fault,electrical,.125);assertEquals(sample(a),sample(b));double initial=host(a).getP(),movement=0,initialV=a.getDStabilityNet().getBus("Bus1").getVoltageMag(),voltageMovement=0;
        for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"converter endpoint "+k);movement=Math.max(movement,Math.abs(host(a).getP()-initial));voltageMovement=Math.max(voltageMovement,Math.abs(a.getDStabilityNet().getBus("Bus1").getVoltageMag()-initialV));}
        if(fault){if(electrical&&(mode==1||mode==2))assertTrue(voltageMovement>1e-5);else assertTrue(movement>1e-5);}
    }
    @Test void exactConverterRecordAndBothTypedBuildersRemainNativeUnderSelection()throws Exception {
        var a=load("",true,-1,0);var b=load(selection(true),true,-1,0);assertInstanceOf(FamilyWt4g1Model.class,device(b));assertEquals(data(a),data(b));assertEquals(9,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT4G1").orElseThrow().parameterCount());assertTrue(((ICMLStateProvider)device(b)).getNamedStates().isEmpty());assertInstanceOf(FamilyWt4e1.class,host(b).getElectricalSource());
        var e=host(b).getElectricalSource().getData();String prior=System.getProperty(DynModelSelector.PROPERTY);try{System.setProperty(DynModelSelector.PROPERTY,selection(true));var builder=new DStabNetworkBuilder(b.getDStabilityNet());var n=builder.addWt4e1("Bus1","1",e);assertInstanceOf(Wt4e1Model.class,n);assertSame(n,host(b).getElectricalSource());var nativeConverter=builder.addWt4g1("Bus1","1",data(b));assertInstanceOf(Wt4g1Model.class,nativeConverter);assertSame(nativeConverter,device(b));assertNull(nativeConverter.getElectricalSource());}
        finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void strictShortAndLongConverterRecordsPreserveTheSelectedRowAndChild()throws Exception {
        var c=load(selection(true),true,-1,0);var owner=(FamilyWt4g1Model)device(c);var child=host(c).getElectricalSource();int rows=owner.getFamily().size();String row=records(true,-1,0).lines().filter(s->s.contains("'WT4G1'")).findFirst().orElseThrow();String[] f=row.split("\\s+");
        for(String bad:new String[]{String.join(" ",Arrays.copyOf(f,f.length-2))+" /",row.replace(" /"," 9 /")}){assertNotEquals(row,bad);assertThrows(Exception.class,()->parse(c,bad,selection(true)));assertSame(owner,device(c));assertSame(child,host(c).getElectricalSource());assertEquals(rows,owner.getFamily().size());}
    }
    @Test void strictElectricalRecordsAndInvalidConverterParametersPreserveBothOwners()throws Exception {
        var c=load(selection(true),true,-1,0);var owner=(FamilyWt4g1Model)device(c);var child=(FamilyWt4e1)host(c).getElectricalSource();int rows=owner.getFamily().size(),electricalRows=child.getFamily().size();String row=records(true,-1,0).lines().filter(s->s.contains("'WT4E1'")).findFirst().orElseThrow();String[] f=row.split("\\s+");
        var invalid=new ArrayList<String>();invalid.add(String.join(" ",Arrays.copyOf(f,f.length-2))+" /");invalid.add(row.replace(" /"," 9 /"));row=records(true,-1,0).lines().filter(s->s.contains("'WT4G1'")).findFirst().orElseThrow();f=row.split("\\s+");f[4]="-.019";invalid.add(String.join(" ",f));f=row.split("\\s+");f[6]=".2";invalid.add(String.join(" ",f));
        for(String bad:invalid){assertThrows(Exception.class,()->parse(c,bad,selection(true)));assertSame(owner,device(c));assertSame(child,host(c).getElectricalSource());assertEquals(rows,owner.getFamily().size());assertEquals(electricalRows,child.getFamily().size());}
    }
    @Test void missingGeneratorAndWrongElectricalHostDoNotAddRows()throws Exception {
        var c=load(selection(true),true,-1,0);var owner=(FamilyWt4g1Model)device(c);var child=(FamilyWt4e1)host(c).getElectricalSource();var builder=new DStabNetworkBuilder(c.getDStabilityNet());int rows=owner.getFamily().size(),e=child.getFamily().size();
        String prior=System.getProperty(DynModelSelector.PROPERTY);try{System.setProperty(DynModelSelector.PROPERTY,selection(true));
        assertNull(builder.addWt4g1Source("Bus999","1",data(c)));assertNull(builder.addWt4g1Source("Bus1","99",data(c)));assertNull(builder.addWt4e1Source("Bus2","1",child.getData()));assertNull(builder.addWt4e1Source("Bus999","1",child.getData()));assertEquals(rows,owner.getFamily().size());assertEquals(e,child.getFamily().size());assertSame(owner,device(c));assertSame(child,host(c).getElectricalSource());
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void standaloneOrdinaryAndSharedFlatFaultProfilesKeepEveryEndpoint()throws Exception {for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})for(int mode:new int[]{0,1,2,3,6})run(false,false,-1,mode,runtime,fault);}
    @Test void coupledGraphsKeepAllElectricalFlagsAndBothElectricalRealizations()throws Exception {for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})for(boolean selectedElectrical:new boolean[]{false,true})for(int flags=0;flags<8;flags++)run(true,selectedElectrical,flags,0,runtime,fault);}
    @Test void coupledBypassSignedGainRemoteAndUnequalBaseProfilesKeepFeedback()throws Exception {for(int runtime=0;runtime<3;runtime++)for(int mode=1;mode<=6;mode++)run(true,true,-1,mode,runtime,true);}
    @Test void rowsStayNetworkLocalAndConverterReparseDoesNotCopyItsPreviousChild()throws Exception {
        var a=load(selection(true),true,-1,0);var b=load(selection(true),true,-1,0);var x=(FamilyWt4g1Model)device(a);var y=(FamilyWt4g1Model)device(b);assertNotSame(x.getFamily(),y.getFamily());var child=x.getElectricalSource();
        String row=records(true,-1,0).lines().filter(s->s.contains("'WT4G1'")).findFirst().orElseThrow();parse(a,row,selection(true));var next=(FamilyWt4g1Model)device(a);assertSame(x.getFamily(),next.getFamily());assertNotEquals(x.getRow(),next.getRow());assertNull(next.getElectricalSource());assertSame(child,x.getElectricalSource());
        parse(a,row,"");assertInstanceOf(Wt4g1Model.class,device(a));assertNull(host(a).getElectricalSource());
    }
    @Test void preparedConverterReplacementIsRejectedBeforeAnyAdvance()throws Exception {
        var c=load(selection(true),true,-1,0);initialize(c,2,false,true,.1);var old=device(c);var before=sample(c);new DStabNetworkBuilder(c.getDStabilityNet()).addWt4g1("Bus1","1",data(c));assertFalse(((StaggeredGeneratorParticipant)old).isStaggeredAttachmentIntact());assertFalse(c.getDynSimuAlgorithm().solveDEqnStep(true));generator(c).setDynamicGenDevice(old);assertEquals(before,sample(c));
    }
    @Test void preparedElectricalReplacementOnSelectedConverterIsRejectedBeforeAdvance()throws Exception {
        var c=load(selection(true),true,-1,0);initialize(c,2,false,true,.1);var h=host(c);var old=h.getElectricalSource();var before=sample(c);h.setElectricalSource(new Wt4e1Model(old.getData(),h));assertFalse(group(c).isStaggeredAttachmentIntact());assertFalse(c.getDynSimuAlgorithm().solveDEqnStep(true));h.setElectricalSource(old);assertEquals(before,sample(c));
    }
    @Test void selectedEventObservationPreservesCachesAndUsesPhysicalCurrent()throws Exception {
        var a=load("",false,-1,0);var b=load(selection(false),false,-1,0);initialize(a,0,false,false,.1);initialize(b,0,false,false,.1);var n=(Wt4g1Model)device(a);var f=(FamilyWt4g1Model)device(b);double oldP=f.getP(),oldQ=f.getQ(),oldDelta=f.getDeltaQ();var states=f.getNamedStates();Complex v=new Complex(1.27*Math.cos(.31),1.27*Math.sin(.31));
        Complex power=f.observeTerminalPower(v);assertEquals(n.observeTerminalPower(v),power);assertEquals(oldP,f.getP());assertEquals(oldQ,f.getQ());assertEquals(oldDelta,f.getDeltaQ());assertEquals(states,f.getNamedStates());n.getDStabBus().setVoltage(v);f.getDStabBus().setVoltage(v);assertEquals(n.getOutputObject(),f.getOutputObject());Complex z=generator(b).getPosGenZ().multiply(generator(b).getZMultiFactor());var current=((Complex)f.getOutputObject()).subtract(v.divide(z));assertEquals(0,power.subtract(v.multiply(current.conjugate())).abs(),1e-12);assertEquals(n.updateAttributes(true),f.updateAttributes(true));assertEquals(sample(a),sample(b));
    }
    @Test void selectedStandaloneOrdinaryReferenceKeepsOriginalCeilings()throws Exception {converterReference(0);}
    @Test void selectedStandaloneExtendedReferenceKeepsOriginalCeilings()throws Exception {converterReference(1);}
    @Test void selectedStandaloneSharedReferenceKeepsOriginalCeilings()throws Exception {converterReference(2);}
    void converterReference(int runtime)throws Exception {
        var a=load("",false,-1,0);var b=load(selection(false),false,-1,0);initialize(a,runtime,true,false,1);initialize(b,runtime,true,false,1);var actual=new ArrayList<double[]>();
        for(int k=0;k<=2000;k++){assertEquals(sample(a),sample(b),"standalone reference endpoint "+k);var net=b.getDStabilityNet();var s=((ICMLStateProvider)device(b)).getNamedStates();var h=host(b);actual.add(new double[]{b.getDynSimuAlgorithm().getSimuTime(),net.getBus("Bus1").getVoltageMag(),net.getBus("Bus2").getVoltageMag(),h.getP(),h.getQ(),s.get("Converter lag for Ipcmd"),s.get("Converter lag for Eqcmd"),s.get("Voltage sensor for LVPL"),((FamilyWt4g1Model)device(b)).getDeltaQ(),Math.toDegrees(net.getBus("Bus1").getVoltage().getArgument()),Math.toDegrees(net.getBus("Bus2").getVoltage().getArgument())});if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}}
        var type=org.interpss.core.dstab.mach.Wt4g1PsseSmibConformanceTest.class;var read=type.getDeclaredMethod("read",Path.class);read.setAccessible(true);Object csv=read.invoke(null,Path.of("testData/reference/psse/smib-wt4g1/psse.csv"));var columns=csv.getClass().getDeclaredMethod("columns");var rows=csv.getClass().getDeclaredMethod("rows");columns.setAccessible(true);rows.setAccessible(true);@SuppressWarnings("unchecked")var map=(Map<String,Integer>)columns.invoke(csv);@SuppressWarnings("unchecked")var expected=(List<double[]>)rows.invoke(csv);var interpolation=type.getDeclaredMethod("interpolate",List.class,double.class);interpolation.setAccessible(true);
        String[] names={"V_BUS1","V_BUS2","P_PU","Q_PU","IP_STATE","EQ_STATE","LVPL_V","DELTA_Q","A_BUS1","A_BUS2"};double[] ceiling={.0055,.011,.008,1.0e-7,.0085,1.0e-7,.007,1.0e-12,1.45,1.45},maximum=new double[10];int count=0;
        for(double[] point:expected){double t=point[0];if(t< -1e-9||t>1+1e-8||Math.abs(t-.05)<.0005||Math.abs(t-.10)<.0005)continue;count++;double[] row=(double[])interpolation.invoke(null,actual,t);for(int i=0;i<10;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-point[map.get(names[i])]));}assertEquals(39,count);for(int i=0;i<10;i++)assertTrue(maximum[i]<=ceiling[i],names[i]+" error="+maximum[i]);System.out.println("WT4G1 selected runtime="+runtime+" unchanged reference maxima="+Arrays.toString(maximum));
    }
    @Test void nativeElectricalOrdinaryReferenceOnSelectedConverterKeepsOriginalCeilings()throws Exception {electricalReference(0,false);}
    @Test void nativeElectricalExtendedReferenceOnSelectedConverterKeepsOriginalCeilings()throws Exception {electricalReference(1,false);}
    @Test void nativeElectricalSharedReferenceOnSelectedConverterKeepsOriginalCeilings()throws Exception {electricalReference(2,false);}
    @Test void selectedElectricalOrdinaryReferenceOnSelectedConverterKeepsOriginalCeilings()throws Exception {electricalReference(0,true);}
    @Test void selectedElectricalExtendedReferenceOnSelectedConverterKeepsOriginalCeilings()throws Exception {electricalReference(1,true);}
    @Test void selectedElectricalSharedReferenceOnSelectedConverterKeepsOriginalCeilings()throws Exception {electricalReference(2,true);}
    void electricalReference(int runtime,boolean selectedElectrical)throws Exception {
        var a=load("",true,-1,0);var b=load(selection(selectedElectrical),true,-1,0);initialize(a,runtime,true,true,1);initialize(b,runtime,true,true,1);var actual=new ArrayList<double[]>();String[] names={"Voltage regulator filter","Voltage regulator integrator","Active-power regulator integrator","Active-power regulator feedback","Voltage sensor","Power filter","MVAR/Vref integrator","Voltage-error/internal-voltage integrator","WindVar lag","Fast-PF electrical-power filter"};
        for(int k=0;k<=2000;k++){assertEquals(sample(a),sample(b),"coupled reference endpoint "+k);var net=b.getDStabilityNet();var d=device(b);var g=((ICMLStateProvider)d).getNamedStates();var h=host(b);var s=h.getElectricalSource().getNamedStates();double[] row=new double[20];row[0]=b.getDynSimuAlgorithm().getSimuTime();row[1]=g.get("Converter lag for Ipcmd");row[2]=g.get("Converter lag for Eqcmd");row[3]=g.get("Voltage sensor for LVPL");for(int i=0;i<10;i++)row[4+i]=s.get(names[i]);row[14]=net.getBus("Bus1").getVoltageMag();row[15]=net.getBus("Bus2").getVoltageMag();row[16]=h.getP();row[17]=h.getQ();row[18]=Math.toDegrees(net.getBus("Bus1").getVoltage().getArgument());row[19]=Math.toDegrees(net.getBus("Bus2").getVoltage().getArgument());actual.add(row);if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}}
        var type=org.interpss.core.dstab.mach.Wt4e1PsseSmibConformanceTest.class;var points=type.getDeclaredField("CHECKPOINTS");points.setAccessible(true);var limits=type.getDeclaredField("CEILING");limits.setAccessible(true);var interpolation=type.getDeclaredMethod("interpolate",List.class,double.class);interpolation.setAccessible(true);double[] maximum=new double[19],ceiling=(double[])limits.get(null);int count=0;for(double[] expected:(double[][])points.get(null)){count++;double[] row=(double[])interpolation.invoke(null,actual,expected[0]);for(int i=0;i<19;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-expected[i+1]));}assertEquals(7,count);for(int i=0;i<19;i++)assertTrue(maximum[i]<=ceiling[i],"channel "+i+" error="+maximum[i]);System.out.println("WT4G1 electrical="+selectedElectrical+" runtime="+runtime+" unchanged reference maxima="+Arrays.toString(maximum));
    }
}
