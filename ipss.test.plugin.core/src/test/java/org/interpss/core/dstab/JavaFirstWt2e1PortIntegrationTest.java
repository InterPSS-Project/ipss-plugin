package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.mach.family.FamilyWt2g1Machine;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.*;
import com.interpss.dstab.wind.family.*;

/** Strict selected rotor imports, actual electrical/mechanical graphs and original reference ceilings. */
class JavaFirstWt2e1PortIntegrationTest {
    static final String ROOT=JavaFirstWt2g1PortIntegrationTest.ROOT;
    static final String RECORD="1 'WT2E1' '1' .020 .030 .120 .800 1.000 .000 /\n";
    @TempDir Path temporary;
    static Wt2e1Host host(com.interpss.simu.SimuContext c){return (Wt2e1Host)c.getDStabilityNet().getMachine("Bus1-mach1");}
    static Wt2e1Control rotor(com.interpss.simu.SimuContext c){return host(c).getRotorResistanceSource();}
    void parse(com.interpss.simu.SimuContext c,String record,boolean selected)throws Exception {
        String before=System.getProperty(DynModelSelector.PROPERTY);
        try {
            if(selected)System.setProperty(DynModelSelector.PROPERTY,"WT2E1");else System.clearProperty(DynModelSelector.PROPERTY);
            var file=Files.createTempFile(temporary,"rotor-",".dyr");Files.writeString(file,record);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
        } finally {if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
    }
    com.interpss.simu.SimuContext load(boolean electrical,boolean selected,int aero,boolean children,boolean single,String record)throws Exception {
        org.interpss.IpssCorePlugin.init();var c=new org.interpss.fadapter.psse.PSSEMultiFileLoader().loadDStab(ROOT+"SMIB_v33_wt2g1.raw",ROOT+"SMIB_v33_wt2g1.dyr");
        if(electrical)JavaFirstWt2g1PortIntegrationTest.replace(c.getDStabilityNet().getMachine("Bus1-mach1"));
        if(aero>=0) {
            String shaft=JavaFirstWt12a1PortIntegrationTest.SHAFT;if(single)shaft=shaft.replace(".820 4.700 .900","0 4.700 .900");parse(c,shaft,false);
            if(aero>0)parse(c,aero==1?JavaFirstWt12a1PortIntegrationTest.RECORD:JavaFirstWt12a1bPortIntegrationTest.RECORD,false);
            if(children)JavaFirstWt12t1PortIntegrationTest.select(c,true);
        }
        parse(c,record,selected);return c;
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c) {
        var values=new LinkedHashMap<String,Object>();
        for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        for(String id:List.of("Bus1-mach1","Bus2-mach1")) {
            var m=c.getDStabilityNet().getMachine(id);values.put(id+".angle",m.getAngle());values.put(id+".speed",m.getSpeed());values.put(id+".Pe",m.getPe());values.put(id+".Q",m.getQGen());values.put(id+".Pm",m.getPm());values.put(id+".Efd",m.getEfd());
            values.put(id+".I",m.getIgen());values.put(id+".Y",m.getYgen());values.put(id+".output",m.getOutputObject());values.put(id+".recorder",Map.copyOf(m.getStates(m)));if(m instanceof ICMLStateProvider p)values.put(id+".named",p.getNamedStates());
        }
        var m=c.getDStabilityNet().getMachine("Bus1-mach1");values.put("rotor.command",m instanceof Wt2g1Machine n?n.getRotorControlVoltage():((FamilyWt2g1Machine)m).getRotorControlVoltage());values.put("rotor.resistance",m instanceof Wt2g1Machine n?n.getRotorResistance():((FamilyWt2g1Machine)m).getRotorResistance());
        var r=rotor(c);values.put("rotor.named",r.getNamedStates());values.put("rotor.output",r.getOutput());values.put("rotor.min",r.getEffectiveOutputMin());values.put("rotor.max",r.getEffectiveOutputMax());values.put("rotor.corrected",r.isInitializationLimitCorrected());
        var shaft=((Wt12ShaftHost)m).getShaftModel();if(shaft!=null){values.put("shaft.named",shaft.getNamedStates());values.put("shaft.Pm",shaft.getGeneratorMechanicalPower());values.put("shaft.Paero",shaft.getAerodynamicPower());var a=shaft.getAerodynamicController();if(a!=null){values.put("aero.named",a.getNamedStates());values.put("aero.output",a.getOutput());values.put("aero.speedRef",a.getSpeedReference());values.put("aero.powerRef",a.getPowerReference());}}
        return values;
    }
    void run(boolean electrical,int solver,boolean fault,int aero,boolean single,String record)throws Exception {
        var a=load(electrical,false,aero,false,single,record);var b=load(electrical,true,aero,true,single,record);
        assertInstanceOf(Wt2e1Model.class,rotor(a));assertInstanceOf(FamilyWt2e1.class,rotor(b));
        JavaFirstWt12t1PortIntegrationTest.initialize(a,solver==1,solver==2,fault,.125);JavaFirstWt12t1PortIntegrationTest.initialize(b,solver==1,solver==2,fault,.125);assertEquals(sample(a),sample(b));
        double initial=a.getDStabilityNet().getMachine("Bus1-mach1").getPe(),movement=0;
        for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"rotor endpoint "+k);movement=Math.max(movement,Math.abs(a.getDStabilityNet().getMachine("Bus1-mach1").getPe()-initial));}
        if(fault)assertTrue(movement>1e-5,"actual electrical fault feedback must move");
    }
    @Test void exactSixConstantRecordRetainsNativeDefaultAndBothSupportedSelectedHostTypes()throws Exception {
        for(boolean electrical:new boolean[]{false,true}) {
            var a=load(electrical,false,-1,false,false,RECORD);var b=load(electrical,true,-1,false,false,RECORD);assertEquals(new Wt2e1Data(.02,.03,.12,.8,1,0),rotor(b).getData());assertEquals(rotor(a).getData(),rotor(b).getData());
            assertEquals(6,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT2E1").orElseThrow().parameterCount());var f=assertInstanceOf(FamilyWt2e1.class,rotor(b));assertEquals(1,f.getFamily().size());
            if(electrical)assertThrows(UnsupportedOperationException.class,()->((FamilyWt2g1Machine)b.getDStabilityNet().getMachine("Bus1-mach1")).getRotorResistanceController());else assertThrows(UnsupportedOperationException.class,()->((Wt2g1Machine)b.getDStabilityNet().getMachine("Bus1-mach1")).getRotorResistanceController());
            JavaFirstWt12t1PortIntegrationTest.initialize(a,false,false,false,.1);JavaFirstWt12t1PortIntegrationTest.initialize(b,false,false,false,.1);assertEquals(sample(a),sample(b));
        }
    }
    @Test void bothElectricalOwnersAndOrdinaryRuntimesKeepImportedFlatFaultAndBypassFeedback()throws Exception {
        for(boolean electrical:new boolean[]{false,true})for(int solver:new int[]{0,1})for(boolean fault:new boolean[]{false,true})for(String record:List.of(RECORD,RECORD.replace(".020 .030","0 0")))run(electrical,solver,fault,-1,false,record);
    }
    @Test void selectedShaftAndAerodynamicChildrenComposeWithTheActualRotorAndElectricalRows()throws Exception {
        for(boolean electrical:new boolean[]{false,true})for(int solver:new int[]{0,1})for(int aero:new int[]{1,2})run(electrical,solver,true,aero,false,RECORD);
    }
    @Test void originalNativeSharedCompleteGroupsKeepRotorMechanicalAndAerodynamicCoordinates()throws Exception {
        for(int aero:new int[]{-1,0,1,2})for(boolean single:new boolean[]{false,true})if(aero>=0||!single)run(false,2,true,aero,single,RECORD);
    }
    @Test void signedGainAndCorrectedEffectiveBoundsRetainActualNetworkCommandFeedback()throws Exception {
        for(String record:List.of(RECORD.replace(".800","-.800"),RECORD.replace("1.000 .000","-.025 -.050")))for(int solver:new int[]{0,1,2})run(false,solver,true,1,false,record);
    }
    @Test void malformedRowsCannotReplaceAnExistingSelectedController()throws Exception {
        for(boolean electrical:new boolean[]{false,true}) {
            var c=load(electrical,true,-1,false,false,RECORD);var f=(FamilyWt2e1)rotor(c);
            for(String record:List.of(RECORD.replace(".000 /","/"),RECORD.replace(".000 /",".000 99 /"),RECORD.replace(".020","-.020"),RECORD.replace(".120","0"),RECORD.replace("1.000 .000","0 1"),RECORD.replace(".800","NaN"),RECORD.replace("WT2E1","UNKNOWN_ROTOR"))) {
                assertThrows(Exception.class,()->parse(c,record,true));assertSame(f,rotor(c));assertEquals(1,f.getFamily().size());
            }
        }
    }
    @Test void nativeTypedEntryReimportAndUnsupportedHostsKeepOriginalAdmissionPolicies()throws Exception {
        for(boolean electrical:new boolean[]{false,true}) {
            var c=load(electrical,true,-1,false,false,RECORD);var f=(FamilyWt2e1)rotor(c);var data=f.getData();parse(c,RECORD,false);assertInstanceOf(Wt2e1Model.class,rotor(c));assertNotSame(f,rotor(c));assertEquals(1,f.getFamily().size());
            String before=System.getProperty(DynModelSelector.PROPERTY);
            try {System.setProperty(DynModelSelector.PROPERTY,"WT2E1");var builder=new DStabNetworkBuilder(c.getDStabilityNet());var n=builder.addWt2e1("Bus1","1",data);assertInstanceOf(Wt2e1Model.class,n);assertSame(n,rotor(c));assertNull(builder.addWt2e1Source("Bus2","1",data));assertNull(builder.addWt2e1Source("Bus99","1",data));assertEquals(1,f.getFamily().size());}
            finally {if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
        }
    }
    @Test void preparedSharedRotorReplacementRejectsBeforeItsOldSelectedCoordinatesAdvance()throws Exception {
        var c=load(false,true,1,true,false,RECORD);JavaFirstWt12t1PortIntegrationTest.initialize(c,false,true,false,.1);var old=rotor(c);var point=old.getNamedStates();
        host(c).setRotorResistanceSource(new Wt2e1Model(old.getData(),host(c).getWt2g1Data()));assertFalse(c.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(point,old.getNamedStates());
    }
    @Test void interruptedReceivingResetsRotorHistoryAndPureQueriesPreserveItsCoordinates()throws Exception {
        for(boolean electrical:new boolean[]{false,true}) {
            var a=load(electrical,false,1,false,false,RECORD);var b=load(electrical,true,1,true,false,RECORD);JavaFirstWt12t1PortIntegrationTest.initialize(a,false,false,false,.1);JavaFirstWt12t1PortIntegrationTest.initialize(b,false,false,false,.1);
            rotor(a).step(.0005,.04,.6,0);rotor(b).step(.0005,.04,.6,0);assertEquals(sample(a),sample(b));
            assertTrue(a.getDStabilityNet().getMachine("Bus1-mach1").initStates(a.getDStabilityNet().getDStabBus("Bus1")));assertTrue(b.getDStabilityNet().getMachine("Bus1-mach1").initStates(b.getDStabilityNet().getDStabBus("Bus1")));assertEquals(sample(a),sample(b));
            assertThrows(IllegalStateException.class,()->rotor(a).step(.001,.03,.5,1));assertThrows(IllegalStateException.class,()->rotor(b).step(.001,.03,.5,1));
            var before=rotor(b).getNamedStates();double output=rotor(b).getOutput();for(int k=0;k<10;k++)assertEquals(sample(a),sample(b));assertEquals(before,rotor(b).getNamedStates());assertEquals(output,rotor(b).getOutput());
        }
    }
    @Test void selectedElectricalSharedIntegrationStillRejectsRatherThanSubstitutingANativeMachine()throws Exception {
        var c=load(true,true,1,true,false,RECORD);var a=c.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.0005);a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));
        var e=assertThrows(IllegalArgumentException.class,a::initialization);assertTrue(e.getMessage().contains("Unsupported staggered-Euler generator"));
    }
    @Test void selectedOrdinaryFullLoopRetainsOriginalIndependentTrajectoryCeilings()throws Exception {reference(false);}
    @Test void selectedSharedFullLoopRetainsOriginalIndependentTrajectoryCeilings()throws Exception {reference(true);}
    void reference(boolean shared)throws Exception {
        org.interpss.IpssCorePlugin.init();var a=new org.interpss.fadapter.psse.PSSEMultiFileLoader().loadDStab(ROOT+"SMIB_v33_wt2g1.raw",ROOT+"SMIB_v33_wt2e1.dyr");
        String before=System.getProperty(DynModelSelector.PROPERTY);com.interpss.simu.SimuContext b;
        try {System.setProperty(DynModelSelector.PROPERTY,"WT2E1");b=new org.interpss.fadapter.psse.PSSEMultiFileLoader().loadDStab(ROOT+"SMIB_v33_wt2g1.raw",ROOT+"SMIB_v33_wt2e1.dyr");}
        finally {if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
        assertInstanceOf(FamilyWt2e1.class,rotor(b));JavaFirstWt12t1PortIntegrationTest.initialize(a,false,shared,true,1);JavaFirstWt12t1PortIntegrationTest.initialize(b,false,shared,true,1);
        var actual=new ArrayList<double[]>();
        for(int k=0;k<=2000;k++) {
            assertEquals(sample(a),sample(b),"original reference endpoint "+k);var net=b.getDStabilityNet();var m=(Wt2g1Machine)net.getMachine("Bus1-mach1");var v=net.getBus("Bus1").getVoltage();var power=v.multiply(m.getIgen().subtract(v.multiply(m.getYgen())).conjugate());var x=rotor(b).getNamedStates();
            actual.add(new double[]{b.getDynSimuAlgorithm().getSimuTime(),net.getBus("Bus1").getVoltageMag(),net.getBus("Bus2").getVoltageMag(),power.getReal(),power.getImaginary(),m.getSpeed()-1,x.get("Rotor speed filter"),x.get("Power filter"),x.get("PI integrator")});
            if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}
        }
        var lines=org.interpss.core.dstab.reference.EmbeddedNativeTrajectoryValues.lines("smib-wt2e1/psse.csv");var columns=Arrays.asList(lines.getFirst().split(","));String[] names={"V_BUS1","V_BUS2","P_PU","Q_PU","SPEED_DEV","SPEED_FILTER","POWER_FILTER","PI_INTEGRATOR"};
        double[] maximum=new double[names.length],ceilings={.0055,.0101,.0154,.0206,2e-9,2e-9,.0090,.0270};var interpolate=org.interpss.core.dstab.mach.Wt2e1PsseSmibConformanceTest.class.getDeclaredMethod("interpolate",List.class,double.class);interpolate.setAccessible(true);int count=0;
        for(String line:lines.subList(1,lines.size())) {double[] expected=Arrays.stream(line.split(",")).mapToDouble(Double::parseDouble).toArray();double time=expected[0];if(time< -1e-9||time>1+1e-8||Math.abs(time-.05)<.0005||Math.abs(time-.1)<.0005)continue;double[] row=(double[])interpolate.invoke(null,actual,time);count++;for(int i=0;i<names.length;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-expected[columns.indexOf(names[i])]));}
        assertTrue(count>0);for(int i=0;i<names.length;i++)assertTrue(maximum[i]<=ceilings[i],names[i]+" error="+maximum[i]);System.out.println("Selected WT2E1 shared="+shared+" original checkpoints="+count+" maxima="+Arrays.toString(maximum));
    }
}
