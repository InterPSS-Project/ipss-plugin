package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.*;
import com.interpss.dstab.algo.*;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.gov.tgov1.*;
import com.interpss.dstab.controller.runtime.InitialEndpointAction;
import com.interpss.dstab.mach.*;
import com.interpss.dstab.mach.impl.*;
import com.interpss.dstab.mach.family.*;
import com.interpss.dstab.mach.ieeevc.*;

/** Native GENCLS/IEEEVC receiving and explicit family consumers; equations remain in private Core. */
class JavaFirstIeeeVcGenclsPortIntegrationTest {
    static final String ROOT="testData/adpter/psse/v33/SMIB/";
    @TempDir Path temporary;
    com.interpss.simu.SimuContext load(boolean governor)throws Exception {
        IpssCorePlugin.init();var dyr=Files.createTempFile(temporary,"classical-",".dyr");Files.writeString(dyr,"1 'GENCLS' '1' 4.3 1.2 /\n2 'GENCLS' '1' 99999 0 /\n"+(governor?"1 'TGOV1' '1' .05 .25 3 0 .04 5 0 /\n":""));
        var loader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");var c=loader.loadDStab(ROOT+"SMIB_v33_gentra.raw",dyr.toString());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return c;
    }
    void parse(com.interpss.simu.SimuContext c,String record)throws Exception {var file=Files.createTempFile(temporary,"record-",".dyr");Files.writeString(file,record);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());}
    static FamilyIeeeVcGenclsMachine replace(IeeeVcEConstMachine old) {
        var net=(BaseDStabNetwork<?,?>)old.getDStabBus().getNetwork();var gen=old.getParentGen();var controls=List.copyOf(old.getControllerList());var m=(FamilyIeeeVcGenclsMachine)IeeeVcGenclsModels.create(DynModelSelector.legacy().use("IEEEVC_GENCLS",DynModelSelector.Implementation.FAMILY),net);
        m.setId(old.getId());m.setName(old.getName());m.setMachType(old.getMachType());m.setMachData(new com.interpss.state.dstab.MachineDataState(old.getMachData()).create());m.setStatus(old.isActive());m.setPoles(old.getPoles());m.setIeeeVcData(old.getIeeeVcData());gen.setDynamicGenDevice(m);m.setParentGen(gen);for(var control:controls)control.setMachine(m);assertSame(m,net.getMachine(old.getId()));assertSame(old.getIeeeVcData(),m.getIeeeVcData());return m;
    }
    static List<Object> signature(EConstMachineImpl m){return List.of(m.getId(),m.getName(),m.getMachType(),m.isActive(),m.getPoles(),m.getH(),m.getD(),m.getRa(),m.getXd1(),m.getRating(),m.getRatedVoltage(),m.getZMultiFactor(),m.getIMultiFactor(),m.getVMultiFactor(),m.getMachData().getGrounding().getGroundCode(),m.getMachData().getGrounding().getZ());}
    static void replaceAll(com.interpss.simu.SimuContext c){for(var bus:c.getDStabilityNet().getBusList())for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof IeeeVcEConstMachine m)replace(m);}
    static Map<String,Double> sample(com.interpss.simu.SimuContext c) {
        var result=new LinkedHashMap<String,Double>();for(var bus:c.getDStabilityNet().getBusList()){result.put(bus.getId()+".Vr",bus.getVoltage().getReal());result.put(bus.getId()+".Vi",bus.getVoltage().getImaginary());result.put(bus.getId()+".frequency",bus.getFreq());for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof EConstMachineImpl m){String id=m.getId();result.put(id+".angle",m.getAngle());result.put(id+".speed",m.getSpeed());result.put(id+".E",m.getE());result.put(id+".Pe",m.getPe());result.put(id+".Pm",m.getPm());var history=m.captureMechanicalIntegrationState();result.put(id+".firstSpeed",history.speedDerivative());result.put(id+".firstAngle",history.angleDerivative());result.put(id+".trialSpeed",history.predictedSpeed());result.put(id+".initialPm",history.initialMechanicalPower());var current=m.getIgen();result.put(id+".Ir",current.getReal());result.put(id+".Ii",current.getImaginary());result.put(id+".sense",((IeeeVoltageCompensatedMachine)m).getCmlMachineVoltage());m.getStates(null).forEach((k,v)->{if(v instanceof Number n)result.put(id+".record."+k,n.doubleValue());});if(m.getGovernor()!=null){result.put(id+".governor",m.getGovernor().getOutput(m));((ICMLStateProvider)m.getGovernor()).getNamedStates().forEach((k,v)->result.put(id+".named."+k,v));m.getGovernor().getStates(m,null).forEach((k,v)->{if(v instanceof Number n)result.put(id+".govRecord."+k,n.doubleValue());});}}}result.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(result);
    }
    @Test void recordAndBuilderBasesGroundingAndDampingSurviveReplacement()throws Exception {
        assertEquals(2,DynamicModelCatalog.find("GENCLS").orElseThrow().parameterCount());assertEquals(2,DynamicModelCatalog.find("IEEEVC").orElseThrow().parameterCount());
        for(int profile=0;profile<3;profile++){var c=load(false);if(profile>0)new DStabNetworkBuilder(c.getDStabilityNet()).addGencls("Bus1","1",profile==1?50:150,profile==1?80:120,4.3,1.2,.025,.31);var old=(IeeeVcEConstMachine)c.getDStabilityNet().getMachine("Bus1-mach1");assertEquals(1.2*100/60,old.getD());assertEquals(.31,old.getXd1());var before=signature(old);var m=replace(old);assertEquals(before,signature(m));assertEquals(2,m.getFamily().layout().stateCount());}
    }
    @Test void ieeeVcAttachesBeforeOrAfterSelectionWithoutChangingItsIdentity()throws Exception {
        for(boolean before:new boolean[]{false,true}){var a=load(false);var b=load(false);if(before){parse(a,"1 'IEEEVC' '1' .03125 .125 /\n");parse(b,"1 'IEEEVC' '1' .03125 .125 /\n");}replaceAll(b);if(!before){parse(a,"1 'IEEEVC' '1' .03125 .125 /\n");parse(b,"1 'IEEEVC' '1' .03125 .125 /\n");}for(var c:List.of(a,b)){var algo=c.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());}assertEquals(sample(a),sample(b));}
    }
    void run(boolean extended,boolean familyGovernor,boolean fault,boolean lifecycle)throws Exception {
        var a=load(true);var b=load(true);for(var c:List.of(a,b))parse(c,"1 'IEEEVC' '1' .015625 .0625 /\n");replaceAll(b);if(familyGovernor){var m=b.getDStabilityNet().getMachine("Bus1-mach1");var old=(PsseTGov1SteamTurGovernor)m.getGovernor();m.getControllerList().remove(old);Tgov1Models.install(DynModelSelector.legacy().use("TGOV1",DynModelSelector.Implementation.FAMILY),old.getId(),old.getName(),old.getData(),m);}
        for(var c:List.of(a,b)){var algo=c.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.15);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(extended?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));if(fault)c.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());}
        assertEquals(sample(a),sample(b));double initial=a.getDStabilityNet().getMachine("Bus1-mach1").getPe(),movement=0;
        for(int k=0;k<300;k++){if(lifecycle)for(var c:List.of(a,b)){var m=c.getDStabilityNet().getMachine("Bus1-mach1");if(k==30||k==90)m.getGovernor().setStatus(k!=30);if(k==60)((IeeeVoltageCompensatedMachine)m).setIeeeVcData(new IeeeVcData(-.015625,.03125));if(k==120)m.setPm(m.getPm()+.03125);}assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"step "+k);movement=Math.max(movement,Math.abs(a.getDStabilityNet().getMachine("Bus1-mach1").getPe()-initial));}if(fault)assertTrue(movement>1e-5);
    }
    @Test void importedNativeGovernorKeepsBothOrdinarySolversFlatAndFaultTraces()throws Exception {for(boolean solver:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(solver,false,fault,false);}
    @Test void familyGovernorCompensationAndStatusChangesKeepTheImportedTrajectory()throws Exception {for(boolean solver:new boolean[]{false,true})run(solver,true,true,true);}
    @Test void strictCardinalityAndInvalidCompensationPreserveAnAttachedFamily()throws Exception {
        for(String record:List.of("1 'GENCLS' '1' 4.3 /\n","1 'GENCLS' '1' 4.3 1.2 99 /\n","1 'IEEEVC' '1' .1 /\n","1 'IEEEVC' '1' .1 .2 .3 /\n","1 'IEEEVC' '1' NaN .2 /\n")){var c=load(false);parse(c,"1 'IEEEVC' '1' .03125 .125 /\n");var m=replace((IeeeVcEConstMachine)c.getDStabilityNet().getMachine("Bus1-mach1"));var data=m.getIeeeVcData();assertThrows(com.interpss.common.exp.InterpssException.class,()->parse(c,record));assertSame(m,c.getDStabilityNet().getMachine("Bus1-mach1"));assertSame(data,m.getIeeeVcData());}
    }
    @Test void existingClassicalValidationRulesAndNativeIdentityRemainNonMutating()throws Exception {
        for(boolean active:new boolean[]{false,true})for(int profile=0;profile<5;profile++){var a=load(false);var b=load(false);var m=replace((IeeeVcEConstMachine)b.getDStabilityNet().getMachine("Bus1-mach1"));for(var c:List.of(a,b)){var source=(EConstMachineImpl)c.getDStabilityNet().getMachine("Bus1-mach1");source.setStatus(active);switch(profile){case 1->source.setH(-1);case 2->source.setD(Double.NaN);case 3->source.setRa(-.01);case 4->source.setXd1(0);default->{}}}var before=signature(m);var left=org.interpss.dstab.validation.DynamicParameterValidator.validate(a.getDStabilityNet(),.0005,2,ignored->1);var right=org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1);assertEquals(left,right);assertEquals(2,right.checkedModels().get("IeeeVcEConstMachine"));assertFalse(right.checkedModels().containsKey("FamilyIeeeVcGenclsMachine"));assertEquals(before,signature(m));}
    }
    static final class PhysicalLoad extends com.interpss.dstab.device.impl.DynamicBusDeviceImpl implements InitialEndpointAction {
        final EConstMachineImpl source;boolean applied;double initialPm;
        PhysicalLoad(EConstMachineImpl source){this.source=source;setId("initial-physical-load");setExtendedDeviceId(getId());setDeviceType(com.interpss.dstab.device.DynamicBusDeviceType.DYNAMIC_LOAD);}
        @Override public boolean initStates(BaseDStabBus<?,?> bus){applied=false;return true;}
        @Override public boolean nextStep(double h,DynamicSimuMethod method,int stage){return true;}
        @Override public boolean afterStep(double h){return true;}
        @Override public boolean updateAttributes(boolean changed){return true;}
        @Override public Object getOutputObject(){return applied?new Complex(-.1,0):Complex.ZERO;}
        @Override public Hashtable<String,Object> getStates(Object ref){var t=new Hashtable<String,Object>();t.put(com.interpss.dstab.common.DStabOutSymbol.OUT_SYMBOL_BUS_DEVICE_ID,getExtendedDeviceId());return t;}
        @Override public boolean acceptInitialEndpoint(){if(applied)return false;assertEquals(source.getPe(),source.getPm(),1e-5);initialPm=source.getPm();applied=true;return true;}
    }
    @Test void publicCdc6tConsumerAndPhysicalInitialActionKeepSourcePowerAndPorts()throws Exception {
        IpssCorePlugin.init();for(boolean physical:new boolean[]{false,true}){var a=Cdc6tCoupledNetworkTest.load(Files.createTempDirectory(temporary,"cdc-native-"));var b=Cdc6tCoupledNetworkTest.load(Files.createTempDirectory(temporary,"cdc-family-"));replaceAll(b.context());PhysicalLoad left=null,right=null;if(physical){left=new PhysicalLoad((EConstMachineImpl)a.context().getDStabilityNet().getMachine("Bus1-mach1"));right=new PhysicalLoad((EConstMachineImpl)b.context().getDStabilityNet().getMachine("Bus1-mach1"));left.setDStabBus(a.context().getDStabilityNet().getBus("Bus7"));right.setDStabBus(b.context().getDStabilityNet().getBus("Bus7"));}
            for(var f:List.of(a,b)){var algo=f.context().getDynSimuAlgorithm();algo.setSolver(new DynamicSimulationSolverBase(algo));algo.setSimuStepSec(.0005);algo.setSimuOutputHandler(new StateMonitor());assertTrue(algo.initialization());}assertEquals(sample(a.context()),sample(b.context()));if(physical){assertEquals(left.initialPm,right.initialPm);assertEquals(right.initialPm,right.source.getPm());assertTrue(Math.abs(right.source.getPe()-right.source.getPm())>1e-4);assertFalse(right.acceptInitialEndpoint());}
            for(int k=0;k<20;k++){assertTrue(a.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.context().getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a.context()),sample(b.context()));double[] x=new double[3],y=new double[3];a.runtime().readStaggeredState(x,0);b.runtime().readStaggeredState(y,0);assertArrayEquals(x,y);}if(physical)assertEquals(right.initialPm,right.source.getPm());
        }
    }
    @Test void largeInertiaMissingSourceReactanceKeepsTheParserFallback()throws Exception {
        var c=load(false);var gen=c.getDStabilityNet().getDStabBus("Bus1").getContributeGen("1");gen.setSourceZ(Complex.ZERO);parse(c,"1 'GENCLS' '1' 100000 0 /\n");var n=(IeeeVcEConstMachine)c.getDStabilityNet().getMachine("Bus1-mach1");assertEquals(.00001,n.getXd1());var before=signature(n);assertEquals(before,signature(replace(n)));
    }
    @Test void familyStaggeredAndFullSnapshotPathsAreExplicitlyRejected()throws Exception {
        var c=load(true);var m=replace((IeeeVcEConstMachine)c.getDStabilityNet().getMachine("Bus1-mach1"));assertThrows(IllegalArgumentException.class,()->new com.interpss.state.dstab.MachineState(m));var algo=c.getDynSimuAlgorithm();algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(new StaggeredEulerSolverBase(algo));assertThrows(UnsupportedOperationException.class,algo::initialization);assertEquals(0,m.captureMechanicalIntegrationState().predictedSpeed());
    }
}
