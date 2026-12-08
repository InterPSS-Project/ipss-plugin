package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.Wt3ShaftModel;
import com.interpss.dstab.wind.family.*;

/** Exact imported shaft ownership, late pitch records and unchanged independent fault limits. */
class JavaFirstWt3t1PortIntegrationTest {
    static final String ROOT=JavaFirstWt3g1PortIntegrationTest.ROOT;
    static final String RECORD=JavaFirstWt3g1PortIntegrationTest.SHAFT;
    @TempDir Path temporary;
    static Wt3ShaftModel shaft(com.interpss.simu.SimuContext c){return JavaFirstWt3g1PortIntegrationTest.host(c).getShaftModel();}
    void parse(com.interpss.simu.SimuContext c,String text)throws Exception{var file=Files.createTempFile(temporary,"shaft-",".dyr");Files.writeString(file,text);var parser=new org.interpss.fadapter.psse.PSSEDStabDirectParser(new org.interpss.fadapter.builder.DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());}
    com.interpss.simu.SimuContext load(boolean selected,boolean pitchSelected,boolean g2,boolean converter,boolean withPitch)throws Exception {
        org.interpss.IpssCorePlugin.init();com.interpss.simu.SimuContext c;
        if(withPitch){var helper=new JavaFirstWt3p1PortIntegrationTest();helper.temporary=temporary;c=helper.load(pitchSelected,g2,converter);}
        else if(g2)c=new org.interpss.fadapter.psse.PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).loadDStab(ROOT+"SMIB_v33_wt3g2.raw",ROOT+"SMIB_v33_wt3t1.dyr");
        else {var helper=new JavaFirstWt3g1PortIntegrationTest();helper.temporary=temporary;c=helper.load(converter,4,false);parse(c,RECORD);}
        if(selected)select(c);return c;
    }
    static FamilyWt3t1 select(com.interpss.simu.SimuContext c){var old=assertInstanceOf(Wt3t1Model.class,shaft(c));var host=JavaFirstWt3g1PortIntegrationTest.host(c);var source=(FamilyWt3t1)Wt3t1Models.install(DynModelSelector.legacy().use("WT3T1",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),host,old.getData());source.setPitchControl(old.getPitchControl(),old.getElectricalController());return source;}
    static Map<String,Object> sample(com.interpss.simu.SimuContext c) {
        var values=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        var d=JavaFirstWt3g1PortIntegrationTest.device(c);var host=JavaFirstWt3g1PortIntegrationTest.host(c);var s=shaft(c);values.put("host.source",d.getOutputObject());values.put("host.named",((ICMLStateProvider)d).getNamedStates());values.put("host.recorder",Map.copyOf(d.getStates(null)));values.put("host.P",host.getP());values.put("host.Q",host.getQ());values.put("control.named",host.getElectricalController().getNamedStates());values.put("control.snapshot",host.getElectricalController().getStateDerivativeSnapshot());values.put("shaft.named",s.getNamedStates());values.put("shaft.aero",s.getAerodynamicPower());values.put("shaft.pitch",s.getPitch());values.put("shaft.stiffness",s.shaftStiffness());if(s.getPitchControl()!=null)values.put("pitch.named",s.getPitchControl().getNamedStates());return values;
    }
    void run(boolean g2,boolean converter,boolean pitch,boolean extended,boolean fault,boolean withPitch)throws Exception {
        var a=load(false,pitch,g2,converter,withPitch);var b=load(true,pitch,g2,converter,withPitch);JavaFirstWt3g1PortIntegrationTest.initialize(a,extended,fault,.125);JavaFirstWt3g1PortIntegrationTest.initialize(b,extended,fault,.125);assertEquals(sample(a),sample(b));for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"shaft endpoint "+k);}
    }
    @Test void exactEightConstantRecordKeepsHostDataPitchOwnerAndNativeDefault()throws Exception {
        var c=load(false,false,true,false,true);var host=JavaFirstWt3g1PortIntegrationTest.host(c);var old=shaft(c);assertSame(host.getDriveTrain(),old);var pitch=old.getPitchControl();var f=select(c);assertSame(old.getData(),f.getData());assertSame(pitch,f.getPitchControl());assertEquals(new Wt3t1Data(1.08,4.8,.15,.009,22.5,.72,1.9,1.3),f.getData());assertEquals(8,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT3T1").orElseThrow().parameterCount());assertThrows(UnsupportedOperationException.class,host::getDriveTrain);JavaFirstWt3g1PortIntegrationTest.initialize(c,false,false,.125);assertTrue(f.getNamedStates().containsKey("Shaft twist angle"));
    }
    @Test void bothType3HostsAndOrdinaryRuntimesKeepImportedFlatAndFaultShaftFeedback()throws Exception{for(boolean g2:new boolean[]{false,true})for(boolean extended:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(g2,false,false,extended,fault,true);}
    @Test void selectedConverterPitchAndShaftComposeWithoutChangingTheirSeparateReferences()throws Exception{for(boolean g2:new boolean[]{false,true})for(boolean extended:new boolean[]{false,true})run(g2,!g2,true,extended,true,true);}
    @Test void noPitchAndSingleMassImportedGraphsKeepOriginalMechanicalCallbacks()throws Exception {
        for(boolean g2:new boolean[]{false,true})run(g2,false,false,true,true,false);
        var a=load(false,false,true,false,true);var b=load(false,false,true,false,true);String single=RECORD.replace(".72 1.90","0 1.90");parse(a,single);parse(b,single);parse(a,JavaFirstWt3g1PortIntegrationTest.PITCH);parse(b,JavaFirstWt3g1PortIntegrationTest.PITCH);select(b);JavaFirstWt3g1PortIntegrationTest.initialize(a,true,true,.125);JavaFirstWt3g1PortIntegrationTest.initialize(b,true,true,.125);assertTrue(shaft(b).isSingleMass());for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b));}
    }
    @Test void lateNativePitchBuilderRecordsAttachToSelectedShaftThroughExplicitBoundary()throws Exception {
        var c=load(true,false,true,false,false);var owner=shaft(c);parse(c,JavaFirstWt3g1PortIntegrationTest.PITCH);assertSame(owner,shaft(c));assertInstanceOf(Wt3p1Model.class,owner.getPitchControl());assertSame(owner.getPitchControl(),owner.getPitchController());JavaFirstWt3g1PortIntegrationTest.initialize(c,false,false,.125);assertTrue(owner.getNamedStates().containsKey("Pitch control"));
    }
    @Test void validShaftReimportKeepsDefaultNativeConstructorAndDropsPriorPitchAttachment()throws Exception {
        var c=load(true,true,true,false,true);parse(c,RECORD);assertInstanceOf(Wt3t1Model.class,shaft(c));assertNull(shaft(c).getPitchControl());parse(c,JavaFirstWt3g1PortIntegrationTest.PITCH);select(c);JavaFirstWt3g1PortIntegrationTest.initialize(c,false,false,.125);
    }
    @Test void malformedShaftRowsCannotDisplaceSelectedOwnerOrItsPitch()throws Exception {
        for(String text:List.of(RECORD.replace("1.30 /","/"),RECORD.replace("1.30 /","1.30 99 /"),RECORD.replace("1.08 4.80","0 4.80"),RECORD.replace("4.80 .15","0 .15"),RECORD.replace(".72 1.90","1 1.90"),RECORD.replace("1.08 4.80","NaN 4.80"),RECORD.replace("WT3T1","UNKNOWN_SHAFT"))){var c=load(true,false,true,false,true);var owner=shaft(c);var pitch=owner.getPitchControl();assertThrows(Exception.class,()->parse(c,text));assertSame(owner,shaft(c));assertSame(pitch,shaft(c).getPitchControl());}
    }
    @Test void validatorAndTypedMetadataKeepTheirOriginalCoverageAndEnteredValues()throws Exception {
        var a=load(false,false,true,false,true);var b=load(true,false,true,false,true);var source=shaft(b);var data=source.getData();assertEquals(org.interpss.dstab.validation.DynamicParameterValidator.validate(a.getDStabilityNet(),.0005,2,ignored->1),org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1));assertSame(data,source.getData());assertEquals(Map.of(),source.getNamedStates());
    }
    @Test void independentNetworksAndPureQueriesCannotReceiveOrAdvanceAnotherShaft()throws Exception {
        var a=load(true,false,true,false,false);var b=load(true,false,true,false,false);var x=(FamilyWt3t1)shaft(a);var y=(FamilyWt3t1)shaft(b);assertNotSame(x.getFamily(),y.getFamily());JavaFirstWt3g1PortIntegrationTest.initialize(a,false,false,.125);var before=sample(a);double[] rates=new double[4];for(int k=0;k<20;k++){x.getNamedStates();x.getAerodynamicPower();x.shaftStiffness();x.evaluateStaggered(.8,rates,0);}assertEquals(before,sample(a));assertEquals(Map.of(),y.getNamedStates());
    }
    @Test void nativeManagedBundleRejectsSelectedShaftBeforePreparingImportedOwners()throws Exception {
        var c=load(true,false,true,false,true);var generator=(Wt3g2Model)JavaFirstWt3g1PortIntegrationTest.device(c);assertThrows(UnsupportedOperationException.class,()->new Wt3g2IntegrationBundle(generator));assertEquals(Map.of(),generator.getNamedStates());assertEquals(Map.of(),shaft(c).getNamedStates());
    }
    @Test void relatedSelectorsAndInvalidInstallationCannotAddAnUnownedRow()throws Exception {
        var c=load(true,false,true,false,false);var source=(FamilyWt3t1)shaft(c);int count=source.getFamily().size();for(String key:List.of("WT3T1U","WT3P1","WT3E1","WT3G2"))assertInstanceOf(Wt3t1Model.class,Wt3t1Models.create(DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),source.getData()));assertThrows(NullPointerException.class,()->Wt3t1Models.install(DynModelSelector.legacy().use("WT3T1",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),null,source.getData()));assertEquals(count,source.getFamily().size());
    }
    @Test void originalStandaloneSharedLeafRatesAndAtomicApplicationRemainAvailable()throws Exception {
        var a=load(false,false,true,false,false);var b=load(true,false,true,false,false);JavaFirstWt3g1PortIntegrationTest.initialize(a,false,false,.125);JavaFirstWt3g1PortIntegrationTest.initialize(b,false,false,.125);double[] x=new double[4],y=new double[4];shaft(a).readStaggeredState(x,0);shaft(b).readStaggeredState(y,0);assertArrayEquals(x,y);shaft(a).evaluateStaggered(.7,x,0);shaft(b).evaluateStaggered(.7,y,0);assertArrayEquals(x,y);double[] point={.1,1.02,1.01,.03};shaft(a).applyStaggeredState(point,0,0);shaft(b).applyStaggeredState(point,0,0);assertEquals(sample(a),sample(b));
    }
    @Test void selectedFullFaultTraceMatchesNativeAndEveryOriginalShaftReferenceCeiling()throws Exception {
        var a=load(false,false,true,false,false);var b=load(true,false,true,false,false);JavaFirstWt3g1PortIntegrationTest.initialize(a,false,true,1);JavaFirstWt3g1PortIntegrationTest.initialize(b,false,true,1);var actual=new ArrayList<double[]>();
        for(int k=0;k<=2000;k++){assertEquals(sample(a),sample(b),"shaft reference endpoint "+k);var net=b.getDStabilityNet();var h=JavaFirstWt3g1PortIntegrationTest.host(b);var s=shaft(b);actual.add(new double[]{b.getDynSimuAlgorithm().getSimuTime(),net.getBus("Bus1").getVoltageMag(),net.getBus("Bus2").getVoltageMag(),h.getP(),h.getQ(),s.getShaftAngle(),s.getTurbineSpeed()-1,s.getGeneratorSpeed()-1,s.getGeneratorAngleDeviation(),s.getAerodynamicPower()});if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}}
        var lines=org.interpss.core.dstab.reference.EmbeddedNativeTrajectoryValues.lines("smib-wt3t1/psse.csv");var columns=Arrays.asList(lines.getFirst().split(","));String[] names={"V_BUS1","V_BUS2","P_PU","Q_PU","SHAFT_ANGLE","TURBINE_SPEED_DEV","GENERATOR_SPEED_DEV","GENERATOR_ANGLE_DEV","PAERO"};double[] maximum=new double[names.length],ceilings={.0055,.011,.0085,.0014,.009,.00014,.00030,.017,1e-7};var interpolate=org.interpss.core.dstab.mach.Wt3t1PsseSmibConformanceTest.class.getDeclaredMethod("interpolate",List.class,double.class);interpolate.setAccessible(true);int count=0;
        for(String line:lines.subList(1,lines.size())){double[] expected=Arrays.stream(line.split(",")).mapToDouble(Double::parseDouble).toArray();double time=expected[0];if(time< -1e-9||time>1+1e-8||Math.abs(time-.05)<.0005||Math.abs(time-.10)<.0005)continue;double[] row=(double[])interpolate.invoke(null,actual,time);count++;for(int i=0;i<names.length;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-expected[columns.indexOf(names[i])]));}
        assertTrue(count>0);for(int i=0;i<maximum.length;i++)assertTrue(maximum[i]<=ceilings[i],names[i]+" error="+maximum[i]);System.out.println("Selected WT3T1 original checkpoint samples="+count+" maxima="+Arrays.toString(maximum));
    }
}
