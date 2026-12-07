package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.defaultImpl.DStabSolverImpl;
import com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.MachineModelType;
import com.interpss.dstab.mach.impl.SalientPoleMachineImpl;
import com.interpss.dstab.mach.family.*;

/** Generic configuration from native imported data; never equates generic swing with named IEEEVC GENSAL. */
class JavaFirstSalientPolePortIntegrationTest {
    static final String RECORD="1 'GENSAL' '1' 5.8 .05 .07 4.3 1.2 1.72 1.58 .31 .2 .1 .08 .32 /\n";
    @TempDir Path temporary;
    static com.interpss.simu.SimuContext load()throws Exception{return JavaFirstGentraPortIntegrationTest.load();}
    void parse(com.interpss.simu.SimuContext c,String record)throws Exception{var file=Files.createTempFile(temporary,"salient-",".dyr");Files.writeString(file,record);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());}
    /** Both arms explicitly choose generic semantics, keeping the named importer itself unchanged. */
    static SalientPoleMachineImpl generic(Machine old,boolean family)throws Exception {
        var net=(com.interpss.dstab.BaseDStabNetwork<?,?>)old.getDStabBus().getNetwork();var gen=old.getParentGen();var controls=List.copyOf(old.getControllerList());var bus=old.getDStabBus();
        var selector=DynModelSelector.legacy();if(family)selector.use("SALIENT",DynModelSelector.Implementation.FAMILY);
        var m=(SalientPoleMachineImpl)SyncMachineModels.createMachine(selector,old.getId(),old.getName(),MachineModelType.EQ11_SALIENT_POLE,net,bus.getId(),gen.getId());
        m.setMachData(new com.interpss.state.dstab.MachineDataState(old.getMachData()).create());m.setStatus(old.isActive());m.setPoles(old.getPoles());for(var control:controls)control.setMachine(m);assertSame(m,net.getMachine(old.getId()));return m;
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c){
        var v=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){v.put(bus.getId()+".V",bus.getVoltage());v.put(bus.getId()+".frequency",bus.getFreq());}
        for(String id:List.of("Bus1-mach1","Bus2-mach1")){var m=c.getDStabilityNet().getMachine(id);v.put(id+".angle",m.getAngle());v.put(id+".speed",m.getSpeed());v.put(id+".Pe",m.getPe());v.put(id+".Pm",m.getPm());v.put(id+".Efd",m.getEfd());v.put(id+".current",m.getIgen());v.put(id+".Y",m.getYgen());
            if(m instanceof SalientPoleMachineImpl s){v.put(id+".Eq1",s.getEq1());v.put(id+".Psikd",s.getPsikd());v.put(id+".Psid11",s.getPsid11());v.put(id+".Psiq11",s.getPsiq11());v.put(id+".electrical",s.captureSalientElectricalState());v.put(id+".mechanical",s.captureMechanicalIntegrationState());v.put(id+".IfdMachine",s.calculateIfd(com.interpss.dstab.mach.MachineIfdBase.MACHINE));v.put(id+".IfdExciter",s.calculateIfd(com.interpss.dstab.mach.MachineIfdBase.EXCITER));}
            m.getStates(null).forEach((key,value)->{if(value instanceof Number)v.put(id+".record."+key,value);});for(var control:m.getControllerList()){v.put(id+control.getId()+".output",control.getOutput(m));v.put(id+control.getId()+".record",control.getStates(m,null));}
        }v.forEach((key,value)->{if(value instanceof Number n)assertTrue(Double.isFinite(n.doubleValue()),key);});return Map.copyOf(v);
    }
    @Test void importedConstantsAndIdentitySurviveExplicitGenericConfiguration()throws Exception {
        var a=load();var b=load();parse(a,RECORD);parse(b,RECORD);var old=(SalientPoleMachineImpl)b.getDStabilityNet().getMachine("Bus1-mach1");assertEquals(com.interpss.dstab.mach.ieeevc.IeeeVcSalientPoleMachine.class,old.getClass());assertEquals(12,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("GENSAL").orElseThrow().parameterCount());assertEquals(1.2*100/60,old.getD());assertEquals(8,old.getSe100());assertEquals(32,old.getSe120());
        var sourceGen=old.getParentGen();var n=generic(a.getDStabilityNet().getMachine("Bus1-mach1"),false);var m=(FamilySalientPoleMachine)generic(old,true);assertEquals(SalientPoleMachineImpl.class,n.getClass());assertEquals(old.getRating(),m.getRating());assertEquals(old.getRatedVoltage(),m.getRatedVoltage());assertEquals(old.getRa(),m.getRa());assertEquals(old.getD(),m.getD());assertEquals(old.getMachData().getGrounding().getGroundCode(),m.getMachData().getGrounding().getGroundCode());assertEquals(5,m.getFamily().layout().stateCount());assertSame(sourceGen,m.getParentGen());
    }
    void run(boolean extended,boolean fault,boolean lifecycle)throws Exception {
        var a=load();var b=load();for(var c:List.of(a,b)){parse(c,RECORD);parse(c,"1 'SEXS' '1' .1 10 100 .05 -5 5 /\n1 'TGOV1' '1' .05 .2 3 0 .1 .5 0 /\n");}generic(a.getDStabilityNet().getMachine("Bus1-mach1"),false);generic(b.getDStabilityNet().getMachine("Bus1-mach1"),true);
        for(var c:List.of(a,b)){var algo=c.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(extended?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));if(fault)c.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.03,.02),"Fault");assertTrue(algo.initialization());}
        assertEquals(sample(a),sample(b));double initial=a.getDStabilityNet().getMachine("Bus1-mach1").getPe(),movement=0;for(int k=0;k<200;k++){if(lifecycle)for(var c:List.of(a,b)){var m=c.getDStabilityNet().getMachine("Bus1-mach1");if(k==30||k==90)m.getExciter().setStatus(k!=30);if(k==120)m.setPm(m.getPm()+.03125);}assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"step "+k);movement=Math.max(movement,Math.abs(a.getDStabilityNet().getMachine("Bus1-mach1").getPe()-initial));}if(fault)assertTrue(movement>1e-5);
    }
    @Test void bothOrdinarySolversKeepImportedDataGenericFlatAndFaultTraces()throws Exception{for(boolean solver:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(solver,fault,false);}
    @Test void importedExciterGovernorAndStatusEditsKeepPublicationOrder()throws Exception{for(boolean solver:new boolean[]{false,true})run(solver,true,true);}
    @Test void malformedNamedRecordsCannotDisplaceAnAttachedGenericFamily()throws Exception {
        for(String variant:List.of("missing","extra")){var c=load();parse(c,RECORD);var m=generic(c.getDStabilityNet().getMachine("Bus1-mach1"),true);var tokens=new ArrayList<>(List.of(RECORD.substring(0,RECORD.lastIndexOf('/')).trim().split("\\s+")));switch(variant){case "missing"->tokens.removeLast();case "extra"->tokens.add("99");default->fail(variant);}assertThrows(com.interpss.common.exp.InterpssException.class,()->parse(c,String.join(" ",tokens)+" /\n"),variant);assertSame(m,c.getDStabilityNet().getMachine("Bus1-mach1"));}
    }
    @Test void validatorKeepsGenericNativeIdentityAndDoesNotMutateData()throws Exception {
        for(boolean active:new boolean[]{false,true})for(boolean bad:new boolean[]{false,true}){var a=load();var b=load();parse(a,RECORD);parse(b,RECORD);var n=generic(a.getDStabilityNet().getMachine("Bus1-mach1"),false);var m=generic(b.getDStabilityNet().getMachine("Bus1-mach1"),true);n.setStatus(active);m.setStatus(active);if(bad){n.setTd011(.0001);m.setTd011(.0001);}var before=new com.interpss.state.dstab.MachineDataState(m.getMachData());var left=org.interpss.dstab.validation.DynamicParameterValidator.validate(a.getDStabilityNet(),.0005,2,ignored->1);var right=org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1);assertEquals(left,right);assertEquals(1,right.checkedModels().get("SalientPoleMachineImpl"));assertEquals(before.td011,m.getTd011());assertEquals(before.xd,m.getXd());assertEquals(before.xl,m.getXl());assertEquals(before.se100,m.getSe100());assertEquals(before.rating,m.getRating());}
    }
    @Test void namedGensalAndGensaeReceivingKeepTheirExistingDistinctClasses()throws Exception {
        for(String name:List.of("GENSAL","GENSAE")){var c=load();parse(c,RECORD.replace("GENSAL",name));var m=c.getDStabilityNet().getMachine("Bus1-mach1");assertEquals(name.equals("GENSAL")?com.interpss.dstab.mach.ieeevc.IeeeVcSalientPoleMachine.class:com.interpss.dstab.mach.model.GensaeMachine.class,m.getClass());assertFalse(m instanceof FamilySalientPoleMachine);}
    }
    @Test void snapshotAndStaggeredRemainRejectedForTheGenericFamily()throws Exception {
        var c=load();parse(c,RECORD);var m=generic(c.getDStabilityNet().getMachine("Bus1-mach1"),true);assertThrows(IllegalArgumentException.class,()->new com.interpss.state.dstab.MachineState(m));assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());var algo=c.getDynSimuAlgorithm();algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));assertThrows(UnsupportedOperationException.class,algo::initialization);
    }
    @Test void physicalOrderingRemainsAValidatorConcernRatherThanANewParserRule()throws Exception {
        for(String variant:List.of("time","reactance","nonfinite")){var c=load();parse(c,switch(variant){case "time"->RECORD.replace("5.8 .05 .07","5.8 0 .07");case "reactance"->RECORD.replace(".31 .2 .1",".31 1.8 .1");default->RECORD.replace("5.8 .05 .07","NaN .05 .07");});var m=generic(c.getDStabilityNet().getMachine("Bus1-mach1"),true);var report=org.interpss.dstab.validation.DynamicParameterValidator.validate(c.getDStabilityNet(),.0005,2,ignored->1);assertFalse(report.issues().isEmpty());switch(variant){case "time"->assertEquals(0,m.getTd011());case "reactance"->assertEquals(1.8,m.getXd11());default->assertTrue(Double.isNaN(m.getTd01()));}}

    }
}
