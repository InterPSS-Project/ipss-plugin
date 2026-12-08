package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.device.DynamicGenDevice;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.family.*;

/** Exact imported converter ownership, retained child attachment and original-reference trace parity. */
class JavaFirstWt3g1PortIntegrationTest {
    static final String ROOT="testData/adpter/psse/v33/SMIB/";
    static final String RECORD="1 'WT3G1' '1' 40 .33403 24 .60 .12 1.63 /\n";
    static final String SHAFT="1 'WT3T1' '1' 1.08 4.80 .15 .009 22.5 .72 1.90 1.30 /\n";
    static final String PITCH="1 'WT3P1' '1' .27 135 23 2.7 27 0 25 9 .92 /\n";
    static final String[] KEYS={"Converter lag for Ipcmd","Converter lag for Eqcmd","PLL first integrator","PLL second integrator"};
    @TempDir Path temporary;
    static DynamicGenDevice device(com.interpss.simu.SimuContext c){return (DynamicGenDevice)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static Wt3GeneratorModel host(com.interpss.simu.SimuContext c){return (Wt3GeneratorModel)device(c);}
    void parse(com.interpss.simu.SimuContext c,String text)throws Exception {
        var file=Files.createTempFile(temporary,"type3-",".dyr");Files.writeString(file,text);
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);
        parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
    }
    static String electrical(int mode){return "1 'WT3E1' '1' 0 "+(mode%3-1)+" "+(mode/3)+" 0 0 0 .120 15 4 0 .040 2.5 .5 1.10 .05 .45 -.45 1.10 .020 .40 -.40 4 .10 .88 1.12 35 -.50 1.45 .050 .050 1 .30 .69 .78 .98 .74 1.20 /\n";}
    com.interpss.simu.SimuContext load(boolean selected,int mode,boolean shaft)throws Exception {
        org.interpss.IpssCorePlugin.init();var c=new org.interpss.fadapter.psse.PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false)
                .loadDStab(ROOT+"SMIB_v33_wt2g1.raw",ROOT+"SMIB_v33_wt3g1.dyr");
        if(mode>=0)parse(c,electrical(mode));if(shaft)parse(c,SHAFT+PITCH);if(selected)select(c);return c;
    }
    static FamilyWt3g1Model select(com.interpss.simu.SimuContext c) {
        var nativeModel=assertInstanceOf(Wt3g1Model.class,device(c));
        var f=(FamilyWt3g1Model)Wt3g1Models.create(DynModelSelector.legacy().use("WT3G1",DynModelSelector.Implementation.FAMILY),
                c.getDStabilityNet(),nativeModel.getParentGen(),nativeModel.getDStabBus(),nativeModel.getId(),nativeModel.getData());
        // Child host references are immutable: reconstruct before receiving instead of transferring an old owner.
        if(nativeModel.getElectricalController()!=null)f.setElectricalController(new Wt3e1Model(nativeModel.getElectricalController().getData(),f));
        if(nativeModel.getDriveTrain()!=null){var old=nativeModel.getDriveTrain();var shaft=new Wt3t1Model(old.getData());
            if(old.getPitchController()!=null)shaft.setPitchController(new Wt3p1Model(old.getPitchController().getData()),f.getElectricalController());
            f.setDriveTrain(shaft);}
        nativeModel.setDStabBus(null);
        assertFalse(f.getDStabBus().getDynamicBusDeviceList().contains(nativeModel));
        return f;
    }
    static void initialize(com.interpss.simu.SimuContext c,boolean extended,boolean fault,double duration)throws Exception {
        var a=c.getDynSimuAlgorithm();a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(a.getAclfAlgorithm().loadflow());
        a.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);a.setSimuStepSec(.0005);a.setTotalSimuTimeSec(duration);a.setSimuOutputHandler(new StateMonitor());
        if(extended)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));
        if(fault)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.1),null,.05,.05),"converter-fault");
        assertTrue(a.initialization());
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c) {
        var values=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        var d=device(c);var h=host(c);values.put("host.named",((ICMLStateProvider)d).getNamedStates());values.put("host.recorder",Map.copyOf(d.getStates(null)));values.put("host.source",d.getOutputObject());values.put("host.P",h.getP());values.put("host.Q",h.getQ());
        var ec=h.getElectricalController();if(ec!=null){values.put("control.named",ec.getNamedStates());values.put("control.snapshot",ec.getStateDerivativeSnapshot());values.put("control.speed",ec.getSpeedDeviation());}
        var shaft=h.getDriveTrain();if(shaft!=null){values.put("shaft.named",shaft.getNamedStates());values.put("shaft.Paero",shaft.getAerodynamicPower());values.put("shaft.pitch",shaft.getPitch());if(shaft.getPitchController()!=null)values.put("pitch.named",shaft.getPitchController().getNamedStates());}
        return values;
    }
    void run(boolean extended,boolean fault,int mode,boolean shaft,int count)throws Exception {
        var a=load(false,mode,shaft);var b=load(true,mode,shaft);initialize(a,extended,fault,count*.0005);initialize(b,extended,fault,count*.0005);assertEquals(sample(a),sample(b));
        double initial=host(a).getP(),movement=0;
        for(int k=0;k<count;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"endpoint "+k);movement=Math.max(movement,Math.abs(host(a).getP()-initial));}
        if(fault)assertTrue(movement>1e-5,"fault must exercise electrical feedback");
    }
    @Test void exactNativeRecordKeepsSixFieldsPhysicalAttachmentAndTypedConstants()throws Exception {
        var c=load(false,4,true);var n=(Wt3g1Model)device(c);var data=n.getData();var f=select(c);assertSame(data,f.getData());assertEquals(new Wt3g1Data(40,.33403,24,.6,.12,1.63),data);assertEquals(6,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("WT3G1").orElseThrow().parameterCount());assertSame(f,device(c));assertNotSame(n.getElectricalController(),f.getElectricalController());assertNotSame(n.getDriveTrain(),f.getDriveTrain());assertEquals(n.getDriveTrain().getData(),f.getDriveTrain().getData());initialize(c,false,false,.1);
    }
    @Test void bothOrdinaryRuntimesKeepImportedFlatAndFaultTraces()throws Exception {for(boolean extended:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(extended,fault,-1,false,250);}
    @Test void allNineElectricalModesWithRetainedShaftAndPitchKeepExactFaultFeedback()throws Exception {for(int mode=0;mode<9;mode++)run(true,true,mode,true,250);}
    @Test void selectedFullFaultTraceMatchesNativeAtEveryOriginalReferenceEpoch()throws Exception {
        var a=load(false,-1,false);var b=load(true,-1,false);initialize(a,false,true,1);initialize(b,false,true,1);
        var actual=new ArrayList<double[]>();
        for(int k=0;k<=2000;k++) {
            assertEquals(sample(a),sample(b),"original-reference endpoint "+k);
            var net=b.getDStabilityNet();var f=(FamilyWt3g1Model)device(b);var diagnostic=f.getStates(null);
            actual.add(new double[]{b.getDynSimuAlgorithm().getSimuTime(),net.getBus("Bus1").getVoltageMag(),net.getBus("Bus2").getVoltageMag(),f.getP(),f.getQ(),f.getActiveCurrentState(),f.getInternalVoltageState(),f.getPllIntegralState(),f.getPllAngleState(),((Number)diagnostic.get("WT3G1 Vx")).doubleValue(),((Number)diagnostic.get("WT3G1 Vy")).doubleValue(),((Number)diagnostic.get("WT3G1 Ixinj")).doubleValue(),((Number)diagnostic.get("WT3G1 Iyinj")).doubleValue(),Math.toDegrees(net.getBus("Bus1").getVoltage().getArgument()),Math.toDegrees(net.getBus("Bus2").getVoltage().getArgument())});
            if(k<2000){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));}
        }
        var lines=org.interpss.core.dstab.reference.EmbeddedNativeTrajectoryValues.lines("smib-wt3g1/psse.csv");
        var headings=Arrays.asList(lines.getFirst().split(","));String[] names={"V_BUS1","V_BUS2","P_PU","Q_PU","IP_STATE","EQ_STATE","PLL_1","PLL_2","VX","VY","IXINJ","IYINJ","A_BUS1","A_BUS2"};
        double[] maximum=new double[names.length],ceiling={.0045,.009,.018,.0037,1.2e-6,2.2e-6,1.1e-5,.0068,.0045,.0068,1.2e-6,7.0e-6,.90,1.10};
        // Reuse the exact interpolation implementation and event exclusions of the frozen original gate.
        var interpolation=org.interpss.core.dstab.mach.Wt3g1PsseSmibConformanceTest.class.getDeclaredMethod("interpolate",List.class,double.class);interpolation.setAccessible(true);int compared=0;
        for(String line:lines.subList(1,lines.size())) {
            double[] expected=Arrays.stream(line.split(",")).mapToDouble(Double::parseDouble).toArray();double time=expected[0];
            if(time< -1e-9 || time>1+1e-8 || Math.abs(time-.05)<.0005 || Math.abs(time-.10)<.0005)continue;
            double[] row=(double[])interpolation.invoke(null,actual,time);compared++;
            for(int i=0;i<names.length;i++)maximum[i]=Math.max(maximum[i],Math.abs(row[i+1]-expected[headings.indexOf(names[i])]));
        }
        assertTrue(compared>0);for(int i=0;i<maximum.length;i++)assertTrue(maximum[i]<=ceiling[i],names[i]+" error="+maximum[i]);
        System.out.println("Selected WT3G1 original checkpoint samples="+compared+" maxima="+Arrays.toString(maximum));
    }
    @Test void lateNativeChildRecordsAttachToTheSelectedHostBeforeReceiving()throws Exception {
        var c=load(true,-1,false);var d=device(c);parse(c,electrical(4)+SHAFT+PITCH);assertSame(d,device(c));assertNotNull(host(c).getElectricalController());assertNotNull(host(c).getDriveTrain().getPitchController());initialize(c,false,false,.1);assertEquals(11,((ICMLStateProvider)d).getNamedStates().size());
    }
    @Test void validReimportRestoresTheUnchangedNativeConstructorAndFreshChildRoute()throws Exception {
        var c=load(true,4,true);parse(c,RECORD);var nativeModel=assertInstanceOf(Wt3g1Model.class,device(c));assertNull(nativeModel.getElectricalController());assertNull(nativeModel.getDriveTrain());parse(c,electrical(4)+SHAFT+PITCH);select(c);initialize(c,false,false,.1);
    }
    @Test void malformedExactRecordsCannotDisplaceASelectedConverter()throws Exception {
        for(String record:List.of(RECORD.replace("1.63 /","/"),RECORD.replace("1.63 /","1.63 99 /"),RECORD.replace("40 .33403","0 .33403"),RECORD.replace(".33403 24","0 24"),RECORD.replace("24 .60","NaN .60"),RECORD.replace(".12 1.63","-.12 1.63"),RECORD.replace("WT3G1","UNKNOWN_CONVERTER"))){var c=load(true,-1,false);var owner=device(c);assertThrows(Exception.class,()->parse(c,record));assertSame(owner,device(c));}
    }
    @Test void independentNetworksAndPureQueriesCannotReceiveOrAdvanceAnotherFamily()throws Exception {
        var a=load(true,-1,false);var b=load(true,-1,false);var x=(FamilyWt3g1Model)device(a);var y=(FamilyWt3g1Model)device(b);assertNotSame(x.getFamily(),y.getFamily());initialize(a,false,false,.1);var before=sample(a);for(int k=0;k<10;k++){x.getNamedStates();x.getStates(null);x.getOutputObject();}assertEquals(before,sample(a));assertEquals(Map.of(),y.getNamedStates());
    }
    @Test void originalImmutableCoordinateKeysAndAtomicCommandsRemainAvailable()throws Exception {
        var c=load(true,-1,false);initialize(c,false,false,.1);var f=(FamilyWt3g1Model)device(c);assertEquals(Set.of(KEYS),f.getNamedStates().keySet());assertThrows(UnsupportedOperationException.class,()->f.getNamedStates().put(KEYS[0],0.));var before=sample(c);assertThrows(IllegalArgumentException.class,()->f.setCommands(.2,Double.NaN));assertEquals(before,sample(c));
    }
    @Test void validatorRetainsExistingCoverageAndDoesNotRewriteConverterConstants()throws Exception {
        var a=load(false,-1,false);var b=load(true,-1,false);var f=(FamilyWt3g1Model)device(b);var data=f.getData();var nativeReport=org.interpss.dstab.validation.DynamicParameterValidator.validate(a.getDStabilityNet(),.0005,2,ignored->1);var familyReport=org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1);assertEquals(nativeReport.issues(),familyReport.issues());assertEquals(nativeReport.checkedModels(),familyReport.checkedModels());assertEquals(Map.of("Wt3g1Model",1),nativeReport.uncoveredModels());assertEquals(Map.of("FamilyWt3g1Model",1),familyReport.uncoveredModels());assertSame(data,f.getData());assertEquals(Map.of(),f.getNamedStates());
    }
    @Test void relatedNamesDoNotAliasThisSelectionOrChangeTheDefaultNativeBuilder()throws Exception {
        var c=load(false,-1,false);var n=(Wt3g1Model)device(c);for(String key:List.of("WT3G2","WT3E1","WT3P1","WT3T1"))assertInstanceOf(Wt3g1Model.class,Wt3g1Models.create(DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),n.getParentGen(),n.getDStabBus(),n.getId(),n.getData()));assertInstanceOf(Wt3g1Model.class,new DStabNetworkBuilder(c.getDStabilityNet()).addWt3g1("Bus1","1",n.getData()));
    }
    @Test void selectedReceivingRejectsUnsupportedRuntimeWithoutPreparingChildren()throws Exception {
        var c=load(true,4,true);initialize(c,false,false,.1);var f=(FamilyWt3g1Model)device(c);var before=sample(c);for(var option:com.interpss.dstab.controller.runtime.RetainedRuntimeOptionGuard.Option.values())assertThrows(UnsupportedOperationException.class,()->f.validateRetainedRuntimeOption(option));assertEquals(before,sample(c));
    }
}
