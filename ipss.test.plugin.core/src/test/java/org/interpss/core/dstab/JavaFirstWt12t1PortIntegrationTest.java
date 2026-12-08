package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.*;
import com.interpss.dstab.wind.family.*;

/** Imported shaft ownership and original reference gates, with explicit selected aerodynamic feedback. */
class JavaFirstWt12t1PortIntegrationTest {
    static final String ROOT=JavaFirstWt12a1PortIntegrationTest.ROOT;
    static final String RECORD=JavaFirstWt12a1PortIntegrationTest.SHAFT;
    @TempDir Path temporary;
    static Wt12ShaftHost host(com.interpss.simu.SimuContext c){return (Wt12ShaftHost)c.getDStabilityNet().getMachine("Bus1-mach1");}
    static Wt12ShaftModel shaft(com.interpss.simu.SimuContext c){return host(c).getShaftModel();}
    void parse(com.interpss.simu.SimuContext c,String record)throws Exception {
        var file=Files.createTempFile(temporary,"shaft-",".dyr");Files.writeString(file,record);
        var parser=new org.interpss.fadapter.psse.PSSEDStabDirectParser(new org.interpss.fadapter.builder.DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);
        parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
    }
    com.interpss.simu.SimuContext load(int type,boolean electrical,boolean selected,int aero,boolean selectedAero)throws Exception {
        org.interpss.IpssCorePlugin.init();var c=new org.interpss.fadapter.psse.PSSEMultiFileLoader()
                .setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_P\",\"reactiveStaticLoadModel\":\"CONST_P\"}")
                .loadDStab(ROOT+(type==1?"SMIB_v33_wt1g1.raw":"SMIB_v33_wt2g1.raw"),ROOT+(type==1?"SMIB_v33_wt12t1.dyr":"SMIB_v33_wt2g1.dyr"));
        if(type==2)parse(c,RECORD);
        if(aero!=0)parse(c,aero==1?JavaFirstWt12a1PortIntegrationTest.RECORD:JavaFirstWt12a1bPortIntegrationTest.RECORD);
        if(electrical){var old=c.getDStabilityNet().getMachine("Bus1-mach1");if(type==1)JavaFirstWt1g1PortIntegrationTest.replace(old);else JavaFirstWt2g1PortIntegrationTest.replace(old);}
        if(selected)select(c,selectedAero);return c;
    }
    static FamilyWt12t1 select(com.interpss.simu.SimuContext c,boolean selectedAero) {
        var old=assertInstanceOf(Wt12t1Model.class,shaft(c));var child=old.getAerodynamicController();
        var selector=DynModelSelector.legacy().use("WT12T1",DynModelSelector.Implementation.FAMILY);
        var f=(FamilyWt12t1)Wt12t1Models.install(selector,c.getDStabilityNet(),host(c),old.getData());
        f.setAerodynamicController(child);
        if(selectedAero&&child instanceof Wt12a1Model a)Wt12a1Models.installOnShaft(selector.use("WT12A1",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),f,a.getData());
        if(selectedAero&&child instanceof Wt12a1bModel a)Wt12a1bModels.installOnShaft(selector.use("WT12A1B",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),f,a.getData(),a.getSpecification());
        return f;
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c) {
        var values=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        for(String id:List.of("Bus1-mach1","Bus2-mach1")) {
            var m=c.getDStabilityNet().getMachine(id);values.put(id+".angle",m.getAngle());values.put(id+".speed",m.getSpeed());values.put(id+".Pe",m.getPe());values.put(id+".Q",m.getQGen());values.put(id+".Pm",m.getPm());
            values.put(id+".Efd",m.getEfd());values.put(id+".I",m.getIgen());values.put(id+".Y",m.getYgen());values.put(id+".recorder",Map.copyOf(m.getStates(m)));
            if(m instanceof ICMLStateProvider p)values.put(id+".named",p.getNamedStates());
        }
        var s=shaft(c);values.put("shaft.named",s.getNamedStates());values.put("shaft.Paero",s.getAerodynamicPower());values.put("shaft.Pm",s.getGeneratorMechanicalPower());
        var a=s.getAerodynamicController();if(a!=null){values.put("aero.named",a.getNamedStates());values.put("aero.output",a.getOutput());values.put("aero.speedRef",a.getSpeedReference());values.put("aero.powerRef",a.getPowerReference());}
        return values;
    }
    static void initialize(com.interpss.simu.SimuContext c,boolean extended,boolean staggered,boolean fault,double time)throws Exception {
        var a=c.getDynSimuAlgorithm();assertTrue(a.getAclfAlgorithm().loadflow());a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(time);a.setSimuOutputHandler(new StateMonitor());
        if(extended)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));
        if(staggered)a.setSolver(new org.interpss.dstab.algo.PsseStaggeredEulerSolver(a));
        if(fault)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.1),null,.05,.05),"WindFault");
        assertTrue(a.initialization());
    }
    void run(int type,boolean electrical,boolean extended,boolean fault,int aero,boolean selectedAero,boolean single)throws Exception {
        var a=load(type,electrical,false,aero,false);var b=load(type,electrical,false,aero,false);
        if(single){String one=RECORD.replace(".820 4.700 .900","0 4.700 .900");parse(a,one);parse(b,one);if(aero!=0){String child=aero==1?JavaFirstWt12a1PortIntegrationTest.RECORD:JavaFirstWt12a1bPortIntegrationTest.RECORD;parse(a,child);parse(b,child);}}
        select(b,selectedAero);initialize(a,extended,false,fault,.125);initialize(b,extended,false,fault,.125);assertEquals(sample(a),sample(b));
        double start=a.getDStabilityNet().getMachine("Bus1-mach1").getPe(),move=0;
        for(int k=0;k<250;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"shaft endpoint "+k);move=Math.max(move,Math.abs(a.getDStabilityNet().getMachine("Bus1-mach1").getPe()-start));}
        if(fault)assertTrue(move>1e-5);
    }
    @Test void exactFiveConstantRecordKeepsTypedDataAndNativeDefault()throws Exception {
        for(int type:new int[]{1,2}){var c=load(type,false,false,0,false);var old=assertInstanceOf(Wt12t1Model.class,shaft(c));var f=select(c,false);assertSame(old.getData(),f.getData());
            assertEquals(new Wt12t1Data(5.4,.05,.82,4.7,.9),f.getData());assertEquals(5,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT12T1").orElseThrow().parameterCount());assertTrue(f.usesNormalizedGeneratorShaftTorque());
            if(type==1)assertThrows(UnsupportedOperationException.class,()->((Wt1g1Machine)c.getDStabilityNet().getMachine("Bus1-mach1")).getDriveTrain());
            else assertThrows(UnsupportedOperationException.class,()->((Wt2g1Machine)c.getDStabilityNet().getMachine("Bus1-mach1")).getDriveTrain());}
    }
    @Test void bothElectricalTypesAndOrdinaryRuntimesKeepImportedFlatAndFaultTraces()throws Exception {
        for(int type:new int[]{1,2})for(boolean extended:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(type,false,extended,fault,0,false,false);
    }
    @Test void selectedElectricalAndAerodynamicOwnersKeepTheirOwnRowsAndShaftFeedback()throws Exception {
        for(int type:new int[]{1,2})for(boolean extended:new boolean[]{false,true})for(int aero:new int[]{1,2})run(type,true,extended,true,aero,true,false);
    }
    @Test void singleMassImportedFeedbackKeepsReceivedSpeedTorqueLaw()throws Exception {
        for(int type:new int[]{1,2})for(int aero:new int[]{0,1,2})run(type,false,true,true,aero,true,true);
    }
    @Test void lateNativeAerodynamicRecordsAttachToSelectedShaftWithoutReplacingIt()throws Exception {
        for(int type:new int[]{1,2})for(boolean electrical:new boolean[]{false,true}) {
            var c=load(type,electrical,true,0,false);var owner=shaft(c);
            parse(c,JavaFirstWt12a1PortIntegrationTest.RECORD);assertSame(owner,shaft(c));assertInstanceOf(Wt12a1Model.class,owner.getAerodynamicController());
            parse(c,JavaFirstWt12a1bPortIntegrationTest.EXPLICIT);assertSame(owner,shaft(c));assertInstanceOf(Wt12a1bModel.class,owner.getAerodynamicController());initialize(c,false,false,false,.1);
        }
    }
    @Test void malformedShaftRowsCannotDisplaceSelectedMechanicalOwner()throws Exception {
        for(String record:List.of(RECORD.replace(".900 /","/"),RECORD.replace(".900 /",".900 99 /"),RECORD.replace("5.400","0"),RECORD.replace(".820","1.1"),RECORD.replace(".050","NaN"),RECORD.replace("WT12T1","UNKNOWN_SHAFT"))) {
            var c=load(1,false,true,0,false);var old=shaft(c);assertThrows(Exception.class,()->parse(c,record));assertSame(old,shaft(c));
        }
    }
    @Test void validShaftReimportRestoresDefaultConstructorAndLateChildAttachment()throws Exception {
        for(int type:new int[]{1,2}){var c=load(type,true,true,1,true);parse(c,RECORD+JavaFirstWt12a1PortIntegrationTest.RECORD);assertInstanceOf(Wt12t1Model.class,shaft(c));assertInstanceOf(Wt12a1Model.class,shaft(c).getAerodynamicController());}
    }
    @Test void unrelatedKeysAndMissingHostCannotAliasOrOrphanASelectedRow()throws Exception {
        var c=load(1,false,true,0,false);var f=(FamilyWt12t1)shaft(c);int size=f.getFamily().size();
        for(String key:List.of("GEWT2MU1","WT12A1","WT12A1B","WT1G1","WT2G1"))assertInstanceOf(Wt12t1Model.class,Wt12t1Models.create(DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),f.getData()));
        assertThrows(NullPointerException.class,()->Wt12t1Models.install(DynModelSelector.legacy().use("WT12T1",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),null,f.getData()));assertEquals(size,f.getFamily().size());
    }
    @Test void networkIsolationPureQueriesAndValidatorKeepNativeData()throws Exception {
        var a=load(1,false,true,0,false);var b=load(1,false,true,0,false);var x=(FamilyWt12t1)shaft(a);var y=(FamilyWt12t1)shaft(b);assertNotSame(x.getFamily(),y.getFamily());
        initialize(a,false,false,false,.1);var before=x.getNamedStates();for(int k=0;k<20;k++){x.getNamedStates();x.getAerodynamicPower();x.getGeneratorMechanicalPower();}assertEquals(before,x.getNamedStates());assertEquals(Map.of(),y.getNamedStates());
        var n=load(1,false,false,0,false);assertEquals(org.interpss.dstab.validation.DynamicParameterValidator.validate(n.getDStabilityNet(),.0005,2,ignored->1),org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1));
    }
    @Test void originalSharedLeafCoordinatesAndCompositeRatesRemainExact()throws Exception {
        for(int aero:new int[]{0,1,2}){var a=load(1,false,false,aero,false);var b=load(1,false,true,aero,true);initialize(a,false,false,false,.1);initialize(b,false,false,false,.1);
            var s=shaft(a);var t=shaft(b);double[] x=new double[s.staggeredStateCount()],y=x.clone();s.setStaggeredInputs(.6,.8);t.setStaggeredInputs(.6,.8);s.readStaggeredState(x,0);t.readStaggeredState(y,0);assertArrayEquals(x,y);
            x[1]+=.001;s.applyStaggeredState(x,0,.0005);t.applyStaggeredState(x,0,.0005);s.evaluateStaggered(.0005,x,0);t.evaluateStaggered(.0005,y,0);assertArrayEquals(x,y);assertEquals(sample(a),sample(b));}
    }
    @Test void selectedFullFaultTraceKeepsOriginalOrdinaryReferenceCeilings()throws Exception {reference(false);}
    @Test void selectedFullFaultTraceKeepsOriginalSharedReferenceCeilings()throws Exception {reference(true);}
    void reference(boolean staggered)throws Exception {
        var a=load(1,false,false,0,false);var b=load(1,false,true,0,false);initialize(a,false,staggered,true,1);initialize(b,false,staggered,true,1);var actual=new ArrayList<double[]>();
        for(int k=0;k<=2000;k++) {
            assertEquals(sample(a),sample(b),"original reference endpoint "+k);var net=b.getDStabilityNet();var m=(Wt1g1Machine)net.getMachine("Bus1-mach1");var s=shaft(b);var voltage=net.getBus("Bus1").getVoltage();var current=m.getIgen().subtract(voltage.multiply(m.getYgen()));var power=voltage.multiply(current.conjugate());
            actual.add(new double[]{b.getDynSimuAlgorithm().getSimuTime(),s.getShaftAngle(),s.getTurbineSpeed()-1,s.getGeneratorSpeed()-1,s.getGeneratorAngleDeviation(),s.getAerodynamicPower(),m.getElectricalTorque(),net.getBus("Bus1").getVoltageMag(),net.getBus("Bus2").getVoltageMag(),power.getReal(),power.getImaginary(),m.getSpeed()-1});
            if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}
        }
        var lines=org.interpss.core.dstab.reference.EmbeddedNativeTrajectoryValues.lines("smib-wt12t1/psse.csv");var columns=Arrays.asList(lines.getFirst().split(","));String[] names={"SHAFT_ANGLE","TURBINE_SPEED_DEV","GENERATOR_SPEED_DEV","GENERATOR_ANGLE_DEV","PAERO","TELEC","V_BUS1","V_BUS2","P_PU","Q_PU","SPEED_DEV"};
        double[] maximum=new double[names.length],ceilings={.0051,1.2e-4,3.6e-4,.0052,.0011,.027,.0040,.0083,.027,.0031,3.6e-4};
        var interpolate=org.interpss.core.dstab.mach.Wt1g1PsseSmibConformanceTest.class.getDeclaredMethod("interpolate",List.class,double.class);interpolate.setAccessible(true);int count=0;
        for(String line:lines.subList(1,lines.size())){double[] expected=Arrays.stream(line.split(",")).mapToDouble(Double::parseDouble).toArray();double time=expected[0];if(time< -1e-9||Math.abs(time-.05)<.0005||Math.abs(time-.10)<.0005)continue;double[] row=(double[])interpolate.invoke(null,actual,time);count++;for(int i=0;i<names.length;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-expected[columns.indexOf(names[i])]));}
        assertTrue(count>0);for(int i=0;i<names.length;i++)assertTrue(maximum[i]<=ceilings[i],names[i]+" error="+maximum[i]);System.out.println("Selected WT12T1 shared="+staggered+" original checkpoints="+count+" maxima="+Arrays.toString(maximum));
    }
}
