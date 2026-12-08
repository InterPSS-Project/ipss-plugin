package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.Wt3PitchController;
import com.interpss.dstab.wind.family.*;

/** Imported pitch-owner selection, retained physical feedback and unchanged reference limits. */
class JavaFirstWt3p1PortIntegrationTest {
    static final String ROOT=JavaFirstWt3g1PortIntegrationTest.ROOT;
    static final String RECORD=JavaFirstWt3g1PortIntegrationTest.PITCH;
    @TempDir Path temporary;
    static Wt3t1Model shaft(com.interpss.simu.SimuContext c){return JavaFirstWt3g1PortIntegrationTest.host(c).getDriveTrain();}
    static Wt3PitchController pitch(com.interpss.simu.SimuContext c){return shaft(c).getPitchControl();}
    void parse(com.interpss.simu.SimuContext c,String text)throws Exception{var file=Files.createTempFile(temporary,"pitch-",".dyr");Files.writeString(file,text);var parser=new org.interpss.fadapter.psse.PSSEDStabDirectParser(new org.interpss.fadapter.builder.DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());}
    com.interpss.simu.SimuContext load(boolean selected,boolean g2,boolean converter)throws Exception {
        org.interpss.IpssCorePlugin.init();com.interpss.simu.SimuContext c;
        if(g2)c=new org.interpss.fadapter.psse.PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).loadDStab(ROOT+"SMIB_v33_wt3g2.raw",ROOT+"SMIB_v33_wt3p1.dyr");
        else {var helper=new JavaFirstWt3g1PortIntegrationTest();helper.temporary=temporary;c=helper.load(converter,4,true);}
        if(selected)select(c);return c;
    }
    static FamilyWt3p1 select(com.interpss.simu.SimuContext c){var n=assertInstanceOf(Wt3p1Model.class,pitch(c));return (FamilyWt3p1)Wt3p1Models.install(DynModelSelector.legacy().use("WT3P1",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),shaft(c),JavaFirstWt3g1PortIntegrationTest.host(c).getElectricalController(),n.getData());}
    static Map<String,Object> sample(com.interpss.simu.SimuContext c) {
        var values=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        var d=JavaFirstWt3g1PortIntegrationTest.device(c);var h=JavaFirstWt3g1PortIntegrationTest.host(c);values.put("host.source",d.getOutputObject());values.put("host.recorder",Map.copyOf(d.getStates(null)));values.put("host.named",((ICMLStateProvider)d).getNamedStates());values.put("host.P",h.getP());values.put("host.Q",h.getQ());values.put("control.named",h.getElectricalController().getNamedStates());values.put("control.snapshot",h.getElectricalController().getStateDerivativeSnapshot());values.put("shaft.named",shaft(c).getNamedStates());values.put("shaft.aero",shaft(c).getAerodynamicPower());values.put("shaft.pitch",shaft(c).getPitch());values.put("pitch.named",pitch(c).getNamedStates());return values;
    }
    void run(boolean g2,boolean converter,boolean extended,boolean fault)throws Exception {
        var a=load(false,g2,converter);var b=load(true,g2,converter);JavaFirstWt3g1PortIntegrationTest.initialize(a,extended,fault,.125);JavaFirstWt3g1PortIntegrationTest.initialize(b,extended,fault,.125);assertEquals(sample(a),sample(b));
        for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"pitch endpoint "+k);}
    }
    @Test void exactNineConstantImportRetainsShaftIdentityAndTypedDefaultData()throws Exception {
        var c=load(false,true,false);var s=shaft(c);var n=pitch(c);var f=select(c);assertSame(s,shaft(c));assertSame(n.getData(),f.getData());assertEquals(new Wt3p1Data(.27,135,23,2.7,27,0,25,9,.92),f.getData());assertEquals(9,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT3P1").orElseThrow().parameterCount());assertThrows(UnsupportedOperationException.class,s::getPitchController);JavaFirstWt3g1PortIntegrationTest.initialize(c,false,false,.125);assertEquals(Set.of("Blade output lag","Pitch control","Pitch compensation"),f.getNamedStates().keySet());
    }
    @Test void bothType3HostsAndOrdinaryRuntimesKeepImportedFlatAndFaultFeedback()throws Exception{for(boolean g2:new boolean[]{false,true})for(boolean extended:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(g2,false,extended,fault);}
    @Test void selectedConverterAndPitchComposeThroughUnchangedElectricalAndShaftOwners()throws Exception{for(boolean extended:new boolean[]{false,true})run(false,true,extended,true);}
    @Test void allNineElectricalModesKeepSelectedPitchFeedbackAndNativeSampling()throws Exception {
        for(int mode=0;mode<9;mode++){var a=load(false,true,false);var b=load(false,true,false);parse(a,JavaFirstWt3g1PortIntegrationTest.electrical(mode)+RECORD);parse(b,JavaFirstWt3g1PortIntegrationTest.electrical(mode)+RECORD);select(b);JavaFirstWt3g1PortIntegrationTest.initialize(a,true,true,.125);JavaFirstWt3g1PortIntegrationTest.initialize(b,true,true,.125);for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b));}}
    }
    @Test void malformedRecordsCannotDisplaceSelectedPitchOrItsShaft()throws Exception {
        for(String text:List.of(RECORD.replace(".92 /","/"),RECORD.replace(".92 /",".92 99 /"),RECORD.replace(".27 135","-1 135"),RECORD.replace("25 9","25 -9"),RECORD.replace("135 23","NaN 23"),RECORD.replace("WT3P1","UNKNOWN_PITCH"))){var c=load(true,true,false);var s=shaft(c);var p=pitch(c);assertThrows(Exception.class,()->parse(c,text));assertSame(s,shaft(c));assertSame(p,pitch(c));}
    }
    @Test void lateNativePitchRecordsRestoreDefaultConstructorWithoutReplacingTheShaft()throws Exception {
        var c=load(true,true,false);var s=shaft(c);parse(c,RECORD);assertSame(s,shaft(c));assertInstanceOf(Wt3p1Model.class,pitch(c));assertSame(pitch(c),s.getPitchController());select(c);JavaFirstWt3g1PortIntegrationTest.initialize(c,false,false,.125);
    }
    @Test void nativeManagedBundleRejectsSelectedPitchBeforeReceivingAnyOwner()throws Exception {
        var c=load(true,true,false);var generator=(Wt3g2Model)JavaFirstWt3g1PortIntegrationTest.device(c);assertThrows(UnsupportedOperationException.class,()->new Wt3g2IntegrationBundle(generator));assertEquals(Map.of(),generator.getNamedStates());assertEquals(Map.of(),pitch(c).getNamedStates());
    }
    @Test void relatedNamesAndFailedInstallCannotAliasOrAddAnUnownedRow()throws Exception {
        var c=load(true,true,false);var f=(FamilyWt3p1)pitch(c);int count=f.getFamily().size();for(String key:List.of("WT3P1U","WT3T1","WT3E1"))assertInstanceOf(Wt3p1Model.class,Wt3p1Models.create(DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),f.getData()));assertThrows(NullPointerException.class,()->Wt3p1Models.install(DynModelSelector.legacy().use("WT3P1",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),null,null,f.getData()));assertEquals(count,f.getFamily().size());
    }
    @Test void independentNetworksAndPureQueriesKeepPitchStateAndShaftInputUnchanged()throws Exception {
        var a=load(true,true,false);var b=load(true,true,false);var x=(FamilyWt3p1)pitch(a);var y=(FamilyWt3p1)pitch(b);assertNotSame(x.getFamily(),y.getFamily());JavaFirstWt3g1PortIntegrationTest.initialize(a,false,false,.125);var before=sample(a);double[] rates=new double[3];for(int k=0;k<20;k++){x.getNamedStates();x.getPitch();x.evaluateStaggered(.0005,.1,.03,.9,rates,0);}assertEquals(before,sample(a));assertEquals(Map.of(),y.getNamedStates());
    }
    @Test void reinitializationKeepsOriginalReceivingAndResetsOnlyPitchOrdinaryHistory()throws Exception {
        var a=load(false,true,false);var b=load(true,true,false);JavaFirstWt3g1PortIntegrationTest.initialize(a,false,false,.125);JavaFirstWt3g1PortIntegrationTest.initialize(b,false,false,.125);for(int k=0;k<20;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}assertTrue(JavaFirstWt3g1PortIntegrationTest.device(a).initStates(JavaFirstWt3g1PortIntegrationTest.device(a).getDStabBus()));assertTrue(JavaFirstWt3g1PortIntegrationTest.device(b).initStates(JavaFirstWt3g1PortIntegrationTest.device(b).getDStabBus()));assertEquals(sample(a),sample(b));
    }
    @Test void selectedFaultTraceKeepsEveryNativeEndpointAndOriginalReferenceCeiling()throws Exception {
        var a=load(false,true,false);var b=load(true,true,false);JavaFirstWt3g1PortIntegrationTest.initialize(a,false,true,1);JavaFirstWt3g1PortIntegrationTest.initialize(b,false,true,1);var actual=new ArrayList<double[]>();
        for(int k=0;k<=2000;k++){assertEquals(sample(a),sample(b),"reference endpoint "+k);var net=b.getDStabilityNet();var h=JavaFirstWt3g1PortIntegrationTest.host(b);var s=shaft(b);var p=pitch(b);actual.add(new double[]{b.getDynSimuAlgorithm().getSimuTime(),net.getBus("Bus1").getVoltageMag(),net.getBus("Bus2").getVoltageMag(),h.getP(),h.getQ(),p.getPitch(),p.getPitchControlState(),p.getPitchCompensationState(),s.getShaftAngle(),s.getTurbineSpeed()-1,s.getGeneratorSpeed()-1,s.getGeneratorAngleDeviation(),h.getElectricalController().getPowerOrder(),h.getElectricalController().getSpeedReferenceState()});if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}}
        var lines=org.interpss.core.dstab.reference.EmbeddedNativeTrajectoryValues.lines("smib-wt3p1/psse.csv");var columns=Arrays.asList(lines.getFirst().split(","));String[] names={"V_BUS1","V_BUS2","P_PU","Q_PU","PITCH","PITCH_CONTROL","PITCH_COMPENSATION","SHAFT_ANGLE","TURBINE_SPEED_DEV","GENERATOR_SPEED_DEV","GENERATOR_ANGLE_DEV","WPCMND","WNDSP1"};double[] maximum=new double[names.length],ceilings={.0055,.011,.0085,.0014,.075,.0025,1e-12,.026,.001,.0015,.10,.0032,.00030};
        var interpolate=org.interpss.core.dstab.mach.Wt3p1PsseSmibConformanceTest.class.getDeclaredMethod("interpolate",List.class,double.class);interpolate.setAccessible(true);int count=0;
        for(String line:lines.subList(1,lines.size())){double[] expected=Arrays.stream(line.split(",")).mapToDouble(Double::parseDouble).toArray();double time=expected[0];if(time< -1e-9||time>1+1e-8||Math.abs(time-.05)<.0005||Math.abs(time-.10)<.0005)continue;double[] row=(double[])interpolate.invoke(null,actual,time);count++;for(int i=0;i<names.length;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-expected[columns.indexOf(names[i])]));}
        assertTrue(count>0);for(int i=0;i<maximum.length;i++)assertTrue(maximum[i]<=ceilings[i],names[i]+" error="+maximum[i]);System.out.println("Selected WT3P1 original checkpoint samples="+count+" maxima="+Arrays.toString(maximum));
    }
    @Test void recordedReferenceInputsKeepNativeReplayAndOriginalPitchBounds() {
        var lines=org.interpss.core.dstab.reference.EmbeddedNativeTrajectoryValues.lines("smib-wt3p1/psse.csv");var columns=Arrays.asList(lines.getFirst().split(","));var rows=lines.subList(1,lines.size()).stream().map(l->Arrays.stream(l.split(",")).mapToDouble(Double::parseDouble).toArray()).toList();var data=new Wt3p1Data(.27,135,23,2.7,27,0,25,9,.92);var nativeModel=new Wt3p1Model(data);var selected=new FamilyWt3p1(new ModelFamily<>(Wt3p1Equations.INSTANCE).withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);double[] first=rows.getFirst();nativeModel.initialize(first[columns.indexOf("PITCH")],first[columns.indexOf("GENERATOR_SPEED_DEV")],first[columns.indexOf("WPCMND")]);selected.initialize(first[columns.indexOf("PITCH")],first[columns.indexOf("GENERATOR_SPEED_DEV")],first[columns.indexOf("WPCMND")]);double[] maximum=new double[3],previous=first;
        for(int i=1;i<rows.size();i++){double[] current=rows.get(i);double dt=current[0]-previous[0];if(dt<=1e-10){previous=current;continue;}for(int flag=0;flag<2;flag++){double[] input=flag==0?previous:current;double speed=input[columns.indexOf("GENERATOR_SPEED_DEV")],reference=input[columns.indexOf("WNDSP1")],power=input[columns.indexOf("WPCMND")];nativeModel.step(dt,speed,reference,power,flag);selected.step(dt,speed,reference,power,flag);assertEquals(nativeModel.getNamedStates(),selected.getNamedStates());}double[] values={selected.getPitch(),selected.getPitchControlState(),selected.getPitchCompensationState()};String[] names={"PITCH","PITCH_CONTROL","PITCH_COMPENSATION"};for(int j=0;j<3;j++)maximum[j]=Math.max(maximum[j],Math.abs(values[j]-current[columns.indexOf(names[j])]));previous=current;}
        assertTrue(maximum[0]<.0085);assertTrue(maximum[1]<.0001);assertTrue(maximum[2]<1e-12);System.out.println("Selected WT3P1 recorded-input maxima="+Arrays.toString(maximum));
    }
}
