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
import com.interpss.dstab.controller.runtime.StaggeredEulerParticipant;
import com.interpss.dstab.device.DynamicGenDevice;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.family.*;

/** Strict WT3G2 selection, complete imported groups and unchanged original reference gates. */
class JavaFirstWt3g2PortIntegrationTest {
    static final Path ROOT=Path.of("testData","adpter","psse","v33","SMIB");
    @TempDir Path temporary;
    static DStabGen generator(com.interpss.simu.SimuContext c){return (DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1");}
    static DynamicGenDevice device(com.interpss.simu.SimuContext c){return (DynamicGenDevice)generator(c).getDynamicGenDevice();}
    static Wt3GeneratorModel host(com.interpss.simu.SimuContext c){return (Wt3GeneratorModel)device(c);}
    static Wt3g2Data data(com.interpss.simu.SimuContext c){var d=device(c);return d instanceof FamilyWt3g2Model f?f.getData():((Wt3g2Model)d).getData();}
    static double correction(com.interpss.simu.SimuContext c){var d=device(c);return d instanceof FamilyWt3g2Model f?f.getDeltaQ():((Wt3g2Model)d).getDeltaQ();}
    static StaggeredEulerParticipant group(com.interpss.simu.SimuContext c){return device(c) instanceof FamilyWt3g2Model f?new Wt3g2ManagedBundle(f):new Wt3g2IntegrationBundle((Wt3g2Model)device(c));}
    static String selection(int flags){return "WT3G2"+((flags&1)!=0?",WT3E1":"")+((flags&2)!=0?",WT3T1":"")+((flags&4)!=0?",WT3P1":"");}
    static String records(int mask,int flags,int profile)throws Exception {
        String text=Files.readString(ROOT.resolve("SMIB_v33_wt3g2.dyr"));String row=text.lines().filter(s->s.contains("'WT3G2'")).findFirst().orElseThrow();String[] f=row.split("\\s+");
        if(profile==1||profile==2)for(int i:new int[]{4,5,16})f[i]=profile==1?"0":"1e-10";
        if(profile==3){f[6]="0";f[7]="0";}if(profile==4)f[14]="0";text=text.replace(row,String.join(" ",f));
        row=text.lines().filter(s->s.contains("'WT3E1'")).findFirst().orElseThrow();
        if((mask&1)==0)text=text.replace(row,"");else if(flags>=0){f=row.split("\\s+");f[4]=Integer.toString(flags%3-1);f[5]=Integer.toString(flags/3);text=text.replace(row,String.join(" ",f));}
        if((mask&2)!=0)text+=profile==6?JavaFirstWt3g1PortIntegrationTest.SHAFT.replace("22.5 .72","22.5 0"):JavaFirstWt3g1PortIntegrationTest.SHAFT;
        if((mask&4)!=0)text+=JavaFirstWt3g1PortIntegrationTest.PITCH;
        return text;
    }
    com.interpss.simu.SimuContext load(String selected,int mask,int flags,int profile)throws Exception {
        org.interpss.IpssCorePlugin.init();String prior=System.getProperty(DynModelSelector.PROPERTY);
        try{if(selected.isEmpty())System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,selected);
            Path file=Files.createTempFile(temporary,"wt3g2-",".dyr");Files.writeString(file,records(mask,flags,profile));
            var c=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).loadDStab(ROOT.resolve("SMIB_v33_wt3g2.raw").toString(),file.toString());
            if(profile==5)generator(c).setMvaBase(50);return c;
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    void parse(com.interpss.simu.SimuContext c,String text,String selected)throws Exception {
        String prior=System.getProperty(DynModelSelector.PROPERTY);try{if(selected.isEmpty())System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,selected);
            Path file=Files.createTempFile(temporary,"wt3g2-reparse-",".dyr");Files.writeString(file,text);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);
            parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
        }finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static void initialize(com.interpss.simu.SimuContext c,int runtime,boolean fault,double duration)throws Exception {
        var a=c.getDynSimuAlgorithm();a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(a.getAclfAlgorithm().loadflow());
        a.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(duration);a.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(runtime==1)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));if(runtime==2)a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));
        if(fault)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.1),null,.05,.05),"WindFault");
        assertTrue(a.initialization());
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c){
        var values=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        var d=device(c);var h=host(c);values.put("source",d.getOutputObject());values.put("recorder",Map.copyOf(d.getStates(null)));values.put("converter",((ICMLStateProvider)d).getNamedStates());values.put("P",h.getP());values.put("Q",h.getQ());values.put("HVRC",correction(c));
        var e=h.getElectricalSource();if(e!=null){values.put("electrical",e.getNamedStates());values.put("electrical.speed",e.getSpeedDeviation());values.put("electrical.rates",e.getStateDerivativeSnapshot());}
        var s=h.getShaftModel();if(s!=null){values.put("shaft",s.getNamedStates());values.put("shaft.pitch",s.getPitch());values.put("shaft.aero",s.getAerodynamicPower());if(s.getPitchControl()!=null)values.put("pitch",s.getPitchControl().getNamedStates());}
        return values;
    }
    void run(int mask,int selectedFlags,int flags,int profile,int runtime,boolean fault)throws Exception {
        var a=load("",mask,flags,profile);var b=load(selection(selectedFlags),mask,flags,profile);assertInstanceOf(FamilyWt3g2Model.class,device(b));
        if((mask&1)!=0)assertEquals((selectedFlags&1)!=0,host(b).getElectricalSource() instanceof FamilyWt3e1);else assertNull(host(b).getElectricalSource());
        if((mask&2)!=0){var shaft=host(b).getShaftModel();assertEquals((selectedFlags&2)!=0,shaft instanceof FamilyWt3t1);assertEquals(profile==6,shaft.isSingleMass());
            if((mask&4)!=0)assertEquals((selectedFlags&4)!=0,shaft.getPitchControl() instanceof FamilyWt3p1);else assertNull(shaft.getPitchControl());
        }else assertNull(host(b).getShaftModel());
        initialize(a,runtime,fault,.125);initialize(b,runtime,fault,.125);assertEquals(sample(a),sample(b));double initial=host(a).getP(),movement=0,initialV=a.getDStabilityNet().getBus("Bus1").getVoltageMag(),voltageMovement=0;
        for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"converter endpoint "+k);movement=Math.max(movement,Math.abs(host(a).getP()-initial));voltageMovement=Math.max(voltageMovement,Math.abs(a.getDStabilityNet().getBus("Bus1").getVoltageMag()-initialV));}
        if(fault){if(profile==1||profile==2)assertTrue(voltageMovement>1e-5);else assertTrue(movement>1e-5);}
    }
    @Test void exactRecordSelectsCanonicalOwnerAndNativeTypedBuildersRemainNative()throws Exception {
        var a=load("",1,-1,0);var b=load(selection(7),1,-1,0);assertInstanceOf(FamilyWt3g2Model.class,device(b));assertEquals(data(a),data(b));assertEquals(14,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT3G2").orElseThrow().parameterCount());
        assertEquals(new Wt3g2Data(50,.018,.023,20,.55,.12,2,.48,.88,1.15,1.18,2.1,4.7,.025),data(b));assertInstanceOf(FamilyWt3e1.class,host(b).getElectricalSource());assertTrue(((ICMLStateProvider)device(b)).getNamedStates().isEmpty());
        var shaftData=new Wt3t1Data(1.08,4.8,.15,.009,22.5,.72,1.9,1.3);var pitchData=new Wt3p1Data(.27,135,23,2.7,27,0,25,9,.92);String prior=System.getProperty(DynModelSelector.PROPERTY);try{System.setProperty(DynModelSelector.PROPERTY,selection(7));var builder=new DStabNetworkBuilder(b.getDStabilityNet());var n=builder.addWt3g2("Bus1","1",data(b));assertInstanceOf(Wt3g2Model.class,n);assertSame(n,device(b));assertNull(n.getElectricalSource());assertNull(n.getShaftModel());var e=builder.addWt3e1("Bus1","1",host(a).getElectricalSource().getData());assertInstanceOf(Wt3e1Model.class,e);assertSame(e,n.getElectricalSource());var t=builder.addWt3t1("Bus1","1",shaftData);assertInstanceOf(Wt3t1Model.class,t);assertSame(t,n.getShaftModel());var p=builder.addWt3p1("Bus1","1",pitchData);assertInstanceOf(Wt3p1Model.class,p);assertSame(p,t.getPitchControl());}
        finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void strictShortLongFractionalAndInvalidConverterRecordsPreserveTheSelectedGraph()throws Exception {
        var c=load(selection(7),7,-1,0);var owner=(FamilyWt3g2Model)device(c);var e=host(c).getElectricalSource();var s=host(c).getShaftModel();int rows=owner.getFamily().size();String row=records(7,-1,0).lines().filter(x->x.contains("'WT3G2'")).findFirst().orElseThrow();String[] f=row.split("\\s+");
        var bad=new ArrayList<String>();bad.add(String.join(" ",Arrays.copyOf(f,f.length-2))+" /");bad.add(row.replace(" /"," 9 /"));
        for(String[] change:new String[][]{{"3","0"},{"3","50.25"},{"4","-.01"},{"10",".95"},{"12","NaN"}}){var fields=f.clone();fields[Integer.parseInt(change[0])]=change[1];bad.add(String.join(" ",fields));}
        for(String text:bad){assertThrows(Exception.class,()->parse(c,text,selection(7)));assertSame(owner,device(c));assertSame(e,host(c).getElectricalSource());assertSame(s,host(c).getShaftModel());assertEquals(rows,owner.getFamily().size());}
    }
    @Test void strictElectricalShaftAndPitchRecordsCannotDisplaceAnySelectedLeaf()throws Exception {
        var c=load(selection(7),7,-1,0);var owner=device(c);var h=host(c);var e=h.getElectricalSource();var s=h.getShaftModel();var p=s.getPitchControl();
        for(String model:new String[]{"WT3E1","WT3T1","WT3P1"}){String row=records(7,-1,0).lines().filter(x->x.contains("'"+model+"'")).findFirst().orElseThrow();String[] fields=row.split("\\s+");
            for(String bad:new String[]{String.join(" ",Arrays.copyOf(fields,fields.length-2))+" /",row.replace(" /"," 9 /")}){assertThrows(Exception.class,()->parse(c,bad,selection(7)));assertSame(owner,device(c));assertSame(e,h.getElectricalSource());assertSame(s,h.getShaftModel());assertSame(p,s.getPitchControl());}}
    }
    @Test void missingGeneratorsAndWrongElectricalHostsCannotAddRows()throws Exception {
        var c=load(selection(7),7,-1,0);var owner=(FamilyWt3g2Model)device(c);var e=host(c).getElectricalSource();int count=owner.getFamily().size();var builder=new DStabNetworkBuilder(c.getDStabilityNet());String prior=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,selection(7));assertNull(builder.addWt3g2Source("Bus999","1",data(c)));assertNull(builder.addWt3g2Source("Bus1","99",data(c)));assertNull(builder.addWt3e1Source("Bus2","1",e.getData()));assertNull(builder.addWt3t1Source("Bus999","1",host(c).getShaftModel().getData()));assertNull(builder.addWt3t1Source("Bus2","1",host(c).getShaftModel().getData()));assertNull(builder.addWt3p1Source("Bus999","1",host(c).getShaftModel().getPitchControl().getData()));assertNull(builder.addWt3p1Source("Bus2","1",host(c).getShaftModel().getPitchControl().getData()));assertEquals(count,owner.getFamily().size());assertSame(owner,device(c));assertSame(e,host(c).getElectricalSource());}
        finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    @Test void selectedShaftAndPitchOnNativeConverterStillRequireAnExplicitManagedOwner()throws Exception {
        for(String selected:new String[]{"WT3T1","WT3P1"}){
            var c=load(selected,7,-1,0);var n=assertInstanceOf(Wt3g2Model.class,device(c));
            if(selected.equals("WT3T1"))assertInstanceOf(FamilyWt3t1.class,n.getShaftModel());
            else assertInstanceOf(FamilyWt3p1.class,n.getShaftModel().getPitchControl());
            assertThrows(UnsupportedOperationException.class,()->new Wt3g2IntegrationBundle(n));assertTrue(n.getNamedStates().isEmpty());
        }
    }
    @Test void standaloneOrdinaryExtendedAndSharedFlatFaultProfilesKeepEveryEndpoint()throws Exception {for(int runtime=0;runtime<3;runtime++)for(boolean fault:new boolean[]{false,true})for(int profile=0;profile<6;profile++)run(0,0,-1,profile,runtime,fault);}
    @Test void importedFullGraphsKeepAllEightLeafSelectionsAndBothShaftMassVariants()throws Exception {for(int runtime=0;runtime<3;runtime++)for(int selected=0;selected<8;selected++)for(int profile:new int[]{0,6})run(7,selected,-1,profile,runtime,true);}
    @Test void importedElectricalFlagsAndBareOrShaftOnlyGroupsKeepActiveFeedback()throws Exception {for(int flags=0;flags<9;flags++)run(7,7,flags,0,2,true);for(int mask:new int[]{1,2,3,6})run(mask,7,-1,0,2,true);}
    @Test void rowsAreNetworkLocalAndReparseNeverCopiesAnOldChildGraph()throws Exception {
        var a=load(selection(7),7,-1,0);var b=load(selection(7),7,-1,0);var old=(FamilyWt3g2Model)device(a);var other=(FamilyWt3g2Model)device(b);var e=host(a).getElectricalSource();var s=host(a).getShaftModel();assertNotSame(old.getFamily(),other.getFamily());
        String converter=records(7,-1,0).lines().filter(x->x.contains("'WT3G2'")).findFirst().orElseThrow();parse(a,converter,selection(7));var next=(FamilyWt3g2Model)device(a);assertSame(old.getFamily(),next.getFamily());assertNotEquals(old.getRow(),next.getRow());assertNull(next.getElectricalSource());assertNull(next.getShaftModel());assertSame(e,old.getElectricalSource());assertSame(s,old.getShaftModel());parse(a,converter,"");assertInstanceOf(Wt3g2Model.class,device(a));
    }
    @Test void preparedConverterAndEveryChildReplacementRejectBeforeAnyAdvance()throws Exception {
        for(int changed=0;changed<4;changed++){
            var c=load(selection(7),7,-1,0);initialize(c,2,false,.1);var owner=(FamilyWt3g2Model)device(c);var h=host(c);var e=h.getElectricalSource();var s=h.getShaftModel();var p=s.getPitchControl();var bundle=new Wt3g2ManagedBundle(owner);var before=sample(c);
            switch(changed){case 0:new DStabNetworkBuilder(c.getDStabilityNet()).addWt3g2("Bus1","1",data(c));break;case 1:h.setElectricalSource(new Wt3e1Model(e.getData(),h));break;case 2:h.setShaftModel(new Wt3t1Model(s.getData()));break;default:s.setPitchSources(new Wt3p1Model(p.getData()),e);}
            assertFalse(bundle.attachmentsUnchanged());assertFalse(c.getDynSimuAlgorithm().solveDEqnStep(true));generator(c).setDynamicGenDevice(owner);h.setElectricalSource(e);h.setShaftModel(s);s.setPitchSources(p,e);assertEquals(before,sample(c));
        }
    }
    @Test void selectedOwnerEventCachesAndImmutableNamedKeysRemainNative()throws Exception {
        var a=load("",1,-1,0);var b=load(selection(1),1,-1,0);initialize(a,0,false,.1);initialize(b,0,false,.1);var f=(FamilyWt3g2Model)device(b);
        assertThrows(UnsupportedOperationException.class,()->f.getNamedStates().put("Converter lag for Iqcmd",0.));assertEquals(Set.of("Converter lag for Ipcmd","Converter lag for Iqcmd","PLL first integrator","PLL second integrator","Voltage sensor for LVPL"),f.getNamedStates().keySet());
        var before=sample(b);assertThrows(IllegalArgumentException.class,()->f.setCommands(.8,Double.NaN));assertEquals(before,sample(b));
        for(var c:List.of(a,b))c.getDStabilityNet().getBus("Bus1").setVoltage(new Complex(1.2,.125));assertEquals(device(a).updateAttributes(true),device(b).updateAttributes(true));assertEquals(sample(a),sample(b));
    }
    @Test void ordinaryReferenceWithNativeElectricalKeepsOriginalCeilings()throws Exception {reference(0,false);}
    @Test void extendedReferenceWithNativeElectricalKeepsOriginalCeilings()throws Exception {reference(1,false);}
    @Test void sharedReferenceWithNativeElectricalKeepsOriginalCeilings()throws Exception {reference(2,false);}
    @Test void ordinaryReferenceWithSelectedElectricalKeepsOriginalCeilings()throws Exception {reference(0,true);}
    @Test void extendedReferenceWithSelectedElectricalKeepsOriginalCeilings()throws Exception {reference(1,true);}
    @Test void sharedReferenceWithSelectedElectricalKeepsOriginalCeilings()throws Exception {reference(2,true);}
    void reference(int runtime,boolean selectedElectrical)throws Exception {
        var a=load("",1,-1,0);var b=load(selection(selectedElectrical?1:0),1,-1,0);assertEquals(selectedElectrical,host(b).getElectricalSource() instanceof FamilyWt3e1);initialize(a,runtime,true,1);initialize(b,runtime,true,1);var actual=new ArrayList<double[]>();
        for(int k=0;k<=2000;k++){assertEquals(sample(a),sample(b),"reference endpoint "+k);var net=b.getDStabilityNet();var s=((ICMLStateProvider)device(b)).getNamedStates();var h=host(b);
            actual.add(new double[]{b.getDynSimuAlgorithm().getSimuTime(),net.getBus("Bus1").getVoltageMag(),net.getBus("Bus2").getVoltageMag(),h.getP(),h.getQ(),s.get("Converter lag for Ipcmd"),s.get("Converter lag for Iqcmd"),s.get("PLL first integrator"),s.get("PLL second integrator"),s.get("Voltage sensor for LVPL"),correction(b),Math.toDegrees(net.getBus("Bus1").getVoltage().getArgument()),Math.toDegrees(net.getBus("Bus2").getVoltage().getArgument())});
            if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}}
        var type=org.interpss.core.dstab.mach.Wt3g2PsseSmibConformanceTest.class;var read=type.getDeclaredMethod("read",Path.class);read.setAccessible(true);Object csv=read.invoke(null,Path.of("testData/reference/psse/smib-wt3g2/psse.csv"));
        var columns=csv.getClass().getDeclaredMethod("columns");var rows=csv.getClass().getDeclaredMethod("rows");columns.setAccessible(true);rows.setAccessible(true);@SuppressWarnings("unchecked")var map=(Map<String,Integer>)columns.invoke(csv);@SuppressWarnings("unchecked")var expected=(List<double[]>)rows.invoke(csv);var interpolate=type.getDeclaredMethod("interpolate",List.class,double.class);interpolate.setAccessible(true);
        String[] names={"V_BUS1","V_BUS2","P_PU","Q_PU","IP_STATE","IQ_STATE","PLL_1","PLL_2","LVPL_V","DELTA_Q","A_BUS1","A_BUS2"};double[] ceiling={.0055,.011,.0085,.0014,.014,.075,1.2e-5,.008,.008,1e-12,1.5,1.5},maximum=new double[12];int count=0;
        // Reuse the frozen original interpolation, time window and event-adjacent exclusions.
        for(double[] point:expected){double t=point[0];if(t< -1e-9||t>1+1e-8||Math.abs(t-.05)<.0005||Math.abs(t-.10)<.0005)continue;count++;double[] row=(double[])interpolate.invoke(null,actual,t);for(int i=0;i<12;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-point[map.get(names[i])]));}
        assertTrue(count>0);for(int i=0;i<12;i++)assertTrue(maximum[i]<=ceiling[i],names[i]+" error="+maximum[i]);System.out.println("WT3G2 selected electrical="+selectedElectrical+" runtime="+runtime+" reference samples="+count+" original maxima="+Arrays.toString(maximum));
    }
}
