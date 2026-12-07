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
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.impl.Eq1MachineImpl;
import com.interpss.dstab.mach.family.*;
import com.interpss.dstab.mach.ieeevc.*;
import com.interpss.dstab.mach.model.*;

/** Actual native record receiving and explicit family replacement; no copied equations. */
class JavaFirstGentraPortIntegrationTest {
    static final String ROOT="testData/adpter/psse/v33/SMIB/",RECORD="1 'GENTRA' '1' 5.80 4.30 1.20 1.72 1.58 0.31 0.08 0.32 0.20 /\n";
    @TempDir Path temporary;
    static com.interpss.simu.SimuContext load()throws Exception {
        IpssCorePlugin.init();return new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}").loadDStab(ROOT+"SMIB_v33_gentra.raw",ROOT+"SMIB_v33_gentra.dyr");
    }
    void parse(com.interpss.simu.SimuContext c,String record)throws Exception {
        Path file=Files.createTempFile(temporary,"record-",".dyr");Files.writeString(file,record);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
    }
    static FamilyGentraMachine replace(GentraMachine old) {
        var gen=old.getParentGen();var net=(com.interpss.dstab.BaseDStabNetwork<?,?>)old.getDStabBus().getNetwork();var controls=List.copyOf(old.getControllerList());
        var m=(FamilyGentraMachine)GentraModels.create(DynModelSelector.legacy().use("GENTRA",DynModelSelector.Implementation.FAMILY),net,old.getGentraData());
        m.setId(old.getId());m.setName(old.getName());m.setMachType(old.getMachType());m.setMachData(new com.interpss.state.dstab.MachineDataState(old.getMachData()).create());m.setStatus(old.isActive());m.setPoles(old.getPoles());m.setIeeeVcData(old.getIeeeVcData());
        gen.setDynamicGenDevice(m);m.setParentGen(gen);for(var control:controls)control.setMachine(m);
        assertSame(m,net.getMachine(old.getId()));assertSame(old.getGentraData(),m.getGentraData());assertSame(old.getIeeeVcData(),m.getIeeeVcData());return m;
    }
    static GentraData data(Machine m){return m instanceof GentraMachine n?n.getGentraData():((FamilyGentraMachine)m).getGentraData();}
    static double edp(Machine m){return m instanceof GentraMachine n?n.getEdp():((FamilyGentraMachine)m).getEdp();}
    static Map<String,Double> sample(com.interpss.simu.SimuContext c) {
        var values=new LinkedHashMap<String,Double>();
        for(var bus:c.getDStabilityNet().getBusList()){values.put(bus.getId()+".re",bus.getVoltage().getReal());values.put(bus.getId()+".im",bus.getVoltage().getImaginary());values.put(bus.getId()+".frequency",bus.getFreq());}
        for(String id:List.of("Bus1-mach1","Bus2-mach1")) {
            var m=c.getDStabilityNet().getMachine(id);values.put(id+".angle",m.getAngle());values.put(id+".speed",m.getSpeed());values.put(id+".Pe",m.getPe());values.put(id+".Pm",m.getPm());values.put(id+".Efd",m.getEfd());
            var current=m.getIgen();values.put(id+".Ir",current.getReal());values.put(id+".Ii",current.getImaginary());
            if(m instanceof Eq1MachineImpl eq){values.put(id+".Eq1",eq.getEq1());values.put(id+".Edp",edp(m));var h=eq.captureEq1ElectricalState();values.put(id+".fEq1",h.dEq1_dt());values.put(id+".trialEq1",h.Eq1());values.put(id+".sense",((IeeeVoltageCompensatedMachine)m).getCmlMachineVoltage());((ICMLStateProvider)m).getNamedStates().forEach((k,v)->values.put(id+".named."+k,v));}
            m.getStates(null).forEach((k,v)->{if(v instanceof Number n)values.put(id+".record."+k,n.doubleValue());});
            if(m.getExciter()!=null){values.put(id+".exc.output",m.getExciter().getOutput(m));((ICMLStateProvider)m.getExciter()).getNamedStates().forEach((k,v)->values.put(id+".exc."+k,v));}
        }
        values.forEach((k,v)->assertTrue(Double.isFinite(v),k));return Map.copyOf(values);
    }
    @Test void nativeRecordAndBuilderConventionsSurviveExplicitReplacement()throws Exception {
        var c=load();var old=(GentraMachine)c.getDStabilityNet().getMachine("Bus1-mach1");assertEquals(9,DynamicModelCatalog.find("GENTRA").orElseThrow().parameterCount());
        assertEquals(new GentraData(5.8,4.3,1.2,1.72,1.58,.31,.08,.32,.2),old.getGentraData());assertEquals(.31,old.getXl());assertEquals(old.getXd1(),old.getXl());assertEquals(.08,old.getSe100());assertEquals(.32,old.getSe120());assertEquals(1.2*100/60,old.getD());
        var m=replace(old);assertEquals(old.getRating(),m.getRating());assertEquals(old.getRatedVoltage(),m.getRatedVoltage());assertEquals(old.getRa(),m.getRa());assertEquals(old.getD(),m.getD());assertEquals(old.getMachData().getGrounding().getGroundCode(),m.getMachData().getGrounding().getGroundCode());assertEquals(3,m.getFamily().layout().stateCount());
    }
    @Test void ieeeVcCanAttachBeforeOrAfterSelectionAndRetainsTheSameData()throws Exception {
        for(boolean before:new boolean[]{false,true}){var a=load();var b=load();if(before){parse(a,"1 'IEEEVC' '1' .03125 .125 /\n");parse(b,"1 'IEEEVC' '1' .03125 .125 /\n");}var old=(GentraMachine)b.getDStabilityNet().getMachine("Bus1-mach1");var m=replace(old);if(!before){parse(a,"1 'IEEEVC' '1' .03125 .125 /\n");parse(b,"1 'IEEEVC' '1' .03125 .125 /\n");}assertEquals(((GentraMachine)a.getDStabilityNet().getMachine("Bus1-mach1")).getIeeeVcData(),m.getIeeeVcData());assertTrue(a.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());assertTrue(b.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());a.getDynSimuAlgorithm().setSimuOutputHandler(new StateMonitor());b.getDynSimuAlgorithm().setSimuOutputHandler(new StateMonitor());assertTrue(a.getDynSimuAlgorithm().initialization());assertTrue(b.getDynSimuAlgorithm().initialization());assertEquals(sample(a),sample(b));}
    }
    void run(boolean extended,boolean fault,boolean excitation,boolean lifecycle)throws Exception {
        var a=load();var b=load();for(var c:List.of(a,b)){parse(c,"1 'IEEEVC' '1' .015625 .0625 /\n");if(excitation)parse(c,"1 'SEXS' '1' .1 10 100 .05 -5 5 /\n");}
        replace((GentraMachine)b.getDStabilityNet().getMachine("Bus1-mach1"));
        for(var c:List.of(a,b)){var algo=c.getDynSimuAlgorithm();var net=c.getDStabilityNet();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.15);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(extended?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));if(fault)net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"Fault");assertTrue(algo.initialization());}
        assertEquals(sample(a),sample(b));double initial=a.getDStabilityNet().getMachine("Bus1-mach1").getPe(),movement=0;
        for(int k=0;k<300;k++) {
            if(lifecycle)for(var c:List.of(a,b)){var m=c.getDStabilityNet().getMachine("Bus1-mach1");if(excitation&&(k==30||k==90))m.getExciter().setStatus(k!=30);if(k==60)((IeeeVoltageCompensatedMachine)m).setIeeeVcData(new IeeeVcData(-.015625,.03125));if(k==120)m.setPm(m.getPm()+.03125);}
            assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"step "+k);movement=Math.max(movement,Math.abs(a.getDStabilityNet().getMachine("Bus1-mach1").getPe()-initial));
        }if(fault)assertTrue(movement>1e-5);
    }
    @Test void bothOrdinarySolversKeepTheActualImportedFlatAndFaultTraces()throws Exception {for(boolean solver:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(solver,fault,false,false);}
    @Test void importedExciterAndCompensationKeepLifecycleAndNetworkEventOrdering()throws Exception {for(boolean solver:new boolean[]{false,true})run(solver,true,true,true);}
    @Test void malformedNativeRecordsDoNotDisplaceTheAttachedFamily()throws Exception {
        for(String variant:List.of("missing","extra","time","reactance","nonfinite")){var c=load();var selected=replace((GentraMachine)c.getDStabilityNet().getMachine("Bus1-mach1"));var tokens=new ArrayList<>(List.of(RECORD.substring(0,RECORD.lastIndexOf('/')).trim().split("\\s+")));switch(variant){case "missing"->tokens.removeLast();case "extra"->tokens.add("99");case "time"->tokens.set(3,"0");case "reactance"->tokens.set(8,"1.8");case "nonfinite"->tokens.set(4,"NaN");default->fail(variant);}assertThrows(com.interpss.common.exp.InterpssException.class,()->parse(c,String.join(" ",tokens)+" /\n"));assertSame(selected,c.getDStabilityNet().getMachine("Bus1-mach1"));}
    }
    @Test void malformedIeeeVcDoesNotReplaceCompensationOrTheMachine()throws Exception {
        for(String record:List.of("1 'IEEEVC' '1' .1 /\n","1 'IEEEVC' '1' .1 .2 .3 /\n","1 'IEEEVC' '1' NaN .2 /\n")){var c=load();parse(c,"1 'IEEEVC' '1' .03125 .125 /\n");var m=replace((GentraMachine)c.getDStabilityNet().getMachine("Bus1-mach1"));var data=m.getIeeeVcData();assertThrows(com.interpss.common.exp.InterpssException.class,()->parse(c,record));assertSame(m,c.getDStabilityNet().getMachine("Bus1-mach1"));assertSame(data,m.getIeeeVcData());}
    }
    @Test void validationKeepsNativeUncoveredIdentityWithoutInventingModelChecks()throws Exception {
        for(boolean active:new boolean[]{false,true}){var a=load();var b=load();var m=replace((GentraMachine)b.getDStabilityNet().getMachine("Bus1-mach1"));a.getDStabilityNet().getMachine("Bus1-mach1").setStatus(active);m.setStatus(active);var old=data(m);var left=org.interpss.dstab.validation.DynamicParameterValidator.validate(a.getDStabilityNet(),.0005,2,ignored->1);var right=org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1);assertEquals(left,right);assertEquals(1,right.uncoveredModels().get("GentraMachine"));assertFalse(right.uncoveredModels().containsKey("FamilyGentraMachine"));assertSame(old,data(m));}
    }
    @Test void namedStateKeysRemainImmutableAndAccelerationFactorIsPreserved()throws Exception {
        var c=load();var m=replace((GentraMachine)c.getDStabilityNet().getMachine("Bus1-mach1"));assertEquals(.2,m.getGentraData().accelerationFactor());assertEquals(Set.of("E'q","Speed Deviation","Angle"),m.getNamedStates().keySet());assertThrows(UnsupportedOperationException.class,()->m.getNamedStates().put("Angle",1.));assertEquals(m.getEq1(),m.getNamedStates().get("E'q"));assertEquals((m.getXq()-m.getXd1())*m.getIdq().q,m.getEdp());
    }
}
