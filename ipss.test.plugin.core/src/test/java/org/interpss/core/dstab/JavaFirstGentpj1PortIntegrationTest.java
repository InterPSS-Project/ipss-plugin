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
import com.interpss.dstab.mach.impl.RoundRotorMachineImpl;
import com.interpss.dstab.mach.family.*;

/** Actual named GENTPJ1 receiving and explicit family selection; native data/equations remain unchanged. */
class JavaFirstGentpj1PortIntegrationTest {
    static final String RECORD="1 'GENTPJ1' '1' 5 .05 .7 .07 4 .07 1.5 1.25 .3 .55 .2 .25 .1 .1 .4 .035 /\n";
    @TempDir Path temporary;
    com.interpss.simu.SimuContext load()throws Exception{org.interpss.IpssCorePlugin.init();var c=new org.interpss.fadapter.psse.PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}").loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw","testData/adpter/psse/v33/SMIB/SMIB_v33_gensal.dyr");parse(c,RECORD);return c;}
    void parse(com.interpss.simu.SimuContext c,String record)throws Exception{var file=Files.createTempFile(temporary,"salient-",".dyr");Files.writeString(file,record);var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());}
    /** Explicit pre-initialization replacement preserves the exact native record and IEEEVC metadata. */
    static FamilyGentpj1Machine replace(Machine old){
        var nativeMachine=(com.interpss.dstab.mach.model.Gentpj1Machine)old;var net=(com.interpss.dstab.BaseDStabNetwork<?,?>)old.getDStabBus().getNetwork();var gen=old.getParentGen();var controls=List.copyOf(old.getControllerList());
        var m=(FamilyGentpj1Machine)Gentpj1Models.create(DynModelSelector.legacy().use("GENTPJ1",DynModelSelector.Implementation.FAMILY),net,nativeMachine.getGentpj1Data());m.setId(old.getId());m.setName(old.getName());m.setMachType(old.getMachType());m.setMachData(new com.interpss.state.dstab.MachineDataState(old.getMachData()).create());m.setStatus(old.isActive());m.setPoles(old.getPoles());m.setIeeeVcData(nativeMachine.getIeeeVcData());gen.setDynamicGenDevice(m);m.setParentGen(gen);for(var control:controls)control.setMachine(m);assertSame(m,net.getMachine(old.getId()));assertSame(nativeMachine.getIeeeVcData(),m.getIeeeVcData());return m;
    }
    static Map<String,Object> sample(com.interpss.simu.SimuContext c){
        var v=new LinkedHashMap<String,Object>();for(var bus:c.getDStabilityNet().getBusList()){v.put(bus.getId()+".V",bus.getVoltage());v.put(bus.getId()+".frequency",bus.getFreq());}
        for(String id:List.of("Bus1-mach1","Bus2-mach1")){var m=c.getDStabilityNet().getMachine(id);v.put(id+".angle",m.getAngle());v.put(id+".speed",m.getSpeed());v.put(id+".Pe",m.getPe());v.put(id+".Pm",m.getPm());v.put(id+".Efd",m.getEfd());v.put(id+".current",m.getIgen());v.put(id+".Y",m.getYgen());
            if(m instanceof RoundRotorMachineImpl s){v.put(id+".Ed1",s.getEd1());v.put(id+".Psikq",s.getPsikq());v.put(id+".terminalP",s.getTerminalActivePower());v.put(id+".Eq1",s.getEq1());v.put(id+".Psikd",s.getPsikd());v.put(id+".Psid11",s.getPsid11());v.put(id+".Psiq11",s.getPsiq11());v.put(id+".mechanical",s.captureMechanicalIntegrationState());v.put(id+".named",((com.interpss.dstab.controller.cml.ICMLStateProvider)s).getNamedStates());v.put(id+".sensed",((com.interpss.dstab.mach.ieeevc.IeeeVoltageCompensatedMachine)s).getCmlMachineVoltage());v.put(id+".IfdMachine",s.calculateIfd(com.interpss.dstab.mach.MachineIfdBase.MACHINE));v.put(id+".IfdExciter",s.calculateIfd(com.interpss.dstab.mach.MachineIfdBase.EXCITER));}
            m.getStates(null).forEach((key,value)->{if(value instanceof Number)v.put(id+".record."+key,value);});for(var control:m.getControllerList()){v.put(id+control.getId()+".output",control.getOutput(m));v.put(id+control.getId()+".record",control.getStates(m,null));}
        }v.forEach((key,value)->{if(value instanceof Number n)assertTrue(Double.isFinite(n.doubleValue()),key);});return Map.copyOf(v);
    }
    @Test void importedConstantsAndIdentitySurviveExplicitIeeeVcConfiguration()throws Exception {
        var a=load();var b=load();parse(a,RECORD);parse(b,RECORD);var old=(RoundRotorMachineImpl)b.getDStabilityNet().getMachine("Bus1-mach1");assertEquals(com.interpss.dstab.mach.model.Gentpj1Machine.class,old.getClass());assertEquals(16,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("GENTPJ1").orElseThrow().parameterCount());assertEquals(.07*100/60,old.getD());assertEquals(0,old.getSe100());assertEquals(0,old.getSe120());assertEquals(.1,((com.interpss.dstab.mach.model.Gentpj1Machine)old).getGentpj1Data().s1());assertEquals(.035,((com.interpss.dstab.mach.model.Gentpj1Machine)old).getGentpj1Data().kis());
        var sourceGen=old.getParentGen();var n=a.getDStabilityNet().getMachine("Bus1-mach1");var m=replace(old);assertEquals(com.interpss.dstab.mach.model.Gentpj1Machine.class,n.getClass());assertEquals(old.getRating(),m.getRating());assertEquals(old.getRatedVoltage(),m.getRatedVoltage());assertEquals(old.getRa(),m.getRa());assertEquals(old.getD(),m.getD());assertEquals(old.getMachData().getGrounding().getGroundCode(),m.getMachData().getGrounding().getGroundCode());assertEquals(6,m.getFamily().layout().stateCount());assertSame(sourceGen,m.getParentGen());
    }
    void run(boolean extended,boolean fault,boolean lifecycle,boolean frequency)throws Exception {
        var a=load();var b=load();for(var c:List.of(a,b)){parse(c,RECORD);parse(c,"1 'SEXS' '1' .1 10 100 .05 -5 5 /\n1 'TGOV1' '1' .05 .2 3 0 .1 .5 0 /\n");}replace(b.getDStabilityNet().getMachine("Bus1-mach1"));
        for(var c:List.of(a,b)){var algo=c.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuStepSec(.0005);algo.setTotalSimuTimeSec(.1);algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(extended?new DynamicSimulationSolverBase(algo):new DStabSolverImpl(algo));if(extended){((DynamicSimulationSolverBase)algo.getSolver()).setGenqecNetworkFrequencyDependenceEnabled(frequency);((DynamicSimulationSolverBase)algo.getSolver()).setFluxMachineNetworkFrequencyDependenceEnabled(frequency);}if(fault)c.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.03,.02),"Fault");assertTrue(algo.initialization());}
        assertEquals(sample(a),sample(b));double initial=a.getDStabilityNet().getMachine("Bus1-mach1").getPe(),movement=0;for(int k=0;k<200;k++){if(lifecycle)for(var c:List.of(a,b)){var m=c.getDStabilityNet().getMachine("Bus1-mach1");if(k==30||k==90)m.getExciter().setStatus(k!=30);if(k==120)m.setPm(m.getPm()+.03125);}assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"step "+k);movement=Math.max(movement,Math.abs(a.getDStabilityNet().getMachine("Bus1-mach1").getPe()-initial));}if(fault)assertTrue(movement>1e-5);
    }
    @Test void bothOrdinarySolversKeepNamedGentpj1FlatAndFaultTraces()throws Exception{for(boolean solver:new boolean[]{false,true})for(boolean fault:new boolean[]{false,true})run(solver,fault,false,false);}
    @Test void importedExciterGovernorAndStatusEditsKeepPublicationOrder()throws Exception{for(boolean solver:new boolean[]{false,true})run(solver,true,true,false);}
    @Test void malformedNamedRecordsCannotDisplaceAnAttachedIeeeVcFamily()throws Exception {
        for(String variant:List.of("missing","extra")){var c=load();parse(c,RECORD);var m=replace(c.getDStabilityNet().getMachine("Bus1-mach1"));var tokens=new ArrayList<>(List.of(RECORD.substring(0,RECORD.lastIndexOf('/')).trim().split("\\s+")));switch(variant){case "missing"->tokens.removeLast();case "extra"->tokens.add("99");default->fail(variant);}assertThrows(com.interpss.common.exp.InterpssException.class,()->parse(c,String.join(" ",tokens)+" /\n"),variant);assertSame(m,c.getDStabilityNet().getMachine("Bus1-mach1"));}
    }
    @Test void validatorKeepsGentpj1NativeIdentityAndDoesNotMutateData()throws Exception {
        for(boolean active:new boolean[]{false,true})for(boolean bad:new boolean[]{false,true}){var a=load();var b=load();parse(a,RECORD);parse(b,RECORD);var n=(RoundRotorMachineImpl)a.getDStabilityNet().getMachine("Bus1-mach1");var m=replace(b.getDStabilityNet().getMachine("Bus1-mach1"));n.setStatus(active);m.setStatus(active);if(bad){n.setTd011(.0001);m.setTd011(.0001);}var before=new com.interpss.state.dstab.MachineDataState(m.getMachData());var left=org.interpss.dstab.validation.DynamicParameterValidator.validate(a.getDStabilityNet(),.0005,2,ignored->1);var right=org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1);assertEquals(left,right);assertEquals(1,right.checkedModels().get("Gentpj1Machine"));assertEquals(before.td011,m.getTd011());assertEquals(before.xd,m.getXd());assertEquals(before.xl,m.getXl());assertEquals(before.se100,m.getSe100());assertEquals(before.rating,m.getRating());}
    }
    @Test void nativeTypeJRecordStaysDistinctFromCompoundRecordsAndUnknownAliases()throws Exception {
        var c=load();assertEquals(com.interpss.dstab.mach.model.Gentpj1Machine.class,c.getDStabilityNet().getMachine("Bus1-mach1").getClass());
        parse(c,RECORD.replace("'GENTPJ1' '1' ","'GENQEC' '1' 0 "));assertEquals(com.interpss.dstab.mach.model.GenqecMachine.class,c.getDStabilityNet().getMachine("Bus1-mach1").getClass());
        parse(c,RECORD);var m=replace(c.getDStabilityNet().getMachine("Bus1-mach1"));assertThrows(com.interpss.common.exp.InterpssException.class,()->parse(c,RECORD.replace("GENTPJ1","UNKNOWN_TYPEJ")));assertSame(m,c.getDStabilityNet().getMachine("Bus1-mach1"));
    }
    @Test void snapshotAndStaggeredRemainRejectedForTheIeeeVcFamily()throws Exception {
        var c=load();parse(c,RECORD);var m=replace(c.getDStabilityNet().getMachine("Bus1-mach1"));assertThrows(IllegalArgumentException.class,()->new com.interpss.state.dstab.MachineState(m));assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());var algo=c.getDynSimuAlgorithm();algo.setSimuOutputHandler(new StateMonitor());algo.setSolver(new com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase(algo));assertThrows(UnsupportedOperationException.class,algo::initialization);
    }
    @Test void sourceValuesAndZeroKisRemainUnchangedWhileUnsupportedValuesReject()throws Exception {
        var a=load();var b=load();var record=RECORD.replace(".035 /","0 /");for(var c:List.of(a,b))parse(c,record);var n=(com.interpss.dstab.mach.model.Gentpj1Machine)a.getDStabilityNet().getMachine("Bus1-mach1");var m=replace(b.getDStabilityNet().getMachine("Bus1-mach1"));assertEquals(0,m.getGentpj1Data().kis());assertEquals(n.getGentpj1Data(),m.getGentpj1Data());assertEquals(n.getXd1(),m.getXd1());assertEquals(n.getXq11(),m.getXq11());
        for(String invalid:List.of(RECORD.replace("5 .05","NaN .05"),RECORD.replace("5 .05","0 .05"),RECORD.replace("5 .05","5 0"),RECORD.replace("1.5 1.25 .3 .55","1.5 1.25 2 .55"),RECORD.replace(".035 /","1 /"))){var c=load();assertThrows(Exception.class,()->parse(c,invalid));}
    }
    @Test void removedQWindingAndRetainedCompoundOrderingKeepNativeValidatorReports()throws Exception {
        for(String record:List.of(RECORD.replace("5 .05 .7 .07","5 .05 0 .07"),"1 'GENTPJ1' '1' 5 .04 0 .03 3 .1 1.8 .9 .6 .9 .3 .3 .24 .1 .3 0 /\n","1 'GENTPJ1' '1' 5 .04 .5 .03 3 .1 1.8 1.0 .6 .2 .3 .25 .1 .1 .3 .1 /\n")){
            var a=load();var b=load();parse(a,record);parse(b,record);var n=(RoundRotorMachineImpl)a.getDStabilityNet().getMachine("Bus1-mach1");var m=replace(b.getDStabilityNet().getMachine("Bus1-mach1"));
            var left=org.interpss.dstab.validation.DynamicParameterValidator.validate(a.getDStabilityNet(),.0005,2,ignored->1);var right=org.interpss.dstab.validation.DynamicParameterValidator.validate(b.getDStabilityNet(),.0005,2,ignored->1);assertEquals(left,right);assertEquals(n.getTq01(),m.getTq01());assertEquals(n.getXq11(),m.getXq11());
        }
    }
    @Test void ieeeVcAttachmentBeforeOrAfterSelectionKeepsNativeMetadataAndSensing()throws Exception {
        for(boolean before:new boolean[]{false,true}){var a=load();var b=load();if(before)for(var c:List.of(a,b))parse(c,"1 'IEEEVC' '1' .03125 .125 /\n");var m=replace(b.getDStabilityNet().getMachine("Bus1-mach1"));if(!before)for(var c:List.of(a,b))parse(c,"1 'IEEEVC' '1' .03125 .125 /\n");for(var c:List.of(a,b)){assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());c.getDynSimuAlgorithm().setSimuOutputHandler(new StateMonitor());assertTrue(c.getDynSimuAlgorithm().initialization());}assertEquals(sample(a),sample(b));assertEquals(new com.interpss.dstab.mach.ieeevc.IeeeVcData(.03125,.125),m.getIeeeVcData());}
    }
    @Test void unrelatedRunLevelFrequencyOptionsDoNotChangeNativeTypeJTraces()throws Exception{for(boolean solver:new boolean[]{false,true})run(solver,true,false,true);}
    @Test void nativeNamedCoordinatesKeepTheirOrderSignAndImmutableView()throws Exception {
        var c=load();var m=replace(c.getDStabilityNet().getMachine("Bus1-mach1"));assertEquals(Set.of("E'q","E'd","Psi'd","Psi'q","Speed deviation","Angle","E''q","E''d"),m.getNamedStates().keySet());assertEquals(m.getPsikq(),m.getNamedStates().get("Psi'q"));assertEquals(List.of("E''q","E''d","E'q","E'd","Speed deviation","Angle"),new ArrayList<>(m.getNativeNamedStates().keySet()));assertFalse(m.supportsDeferredCurrentPublication());assertThrows(UnsupportedOperationException.class,()->m.getNamedStates().put("Angle",1.));
    }
    @Test void existingNativeFixtureKeepsExactFamilyTrajectoryWithoutReferenceRegeneration()throws Exception {
        var contexts=new ArrayList<com.interpss.simu.SimuContext>();
        for(int side=0;side<2;side++){
            var c=new org.interpss.fadapter.psse.PSSEMultiFileLoader().loadDStab("testData/adpter/psse/v33/SMIB/SMIB_v33.raw","testData/adpter/psse/v33/SMIB/SMIB_v33_gentpj1.dyr");
            if(side==1)replace(c.getDStabilityNet().getMachine("Bus1-mach1"));c.getDStabilityNet().setStaticLoadIncludedInYMatrix(false);c.getDStabilityNet().setStaticLoadModel(com.interpss.dstab.StaticLoadModel.CONST_P);c.getDStabilityNet().setReactiveStaticLoadModel(com.interpss.dstab.StaticLoadModel.CONST_P);var algo=c.getDynSimuAlgorithm();assertTrue(algo.getAclfAlgorithm().loadflow());algo.setSimuMethod(com.interpss.dstab.algo.DynamicSimuMethod.MODIFIED_EULER);algo.setSimuStepSec(.00025);algo.setTotalSimuTimeSec(1);algo.setSimuOutputHandler(new StateMonitor());
            c.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.2),null,.05,.05),"three-cycle-gentpj1");assertTrue(algo.initialization());contexts.add(c);
        }
        var a=contexts.get(0);var b=contexts.get(1);assertEquals(sample(a),sample(b));for(int k=0;k<4000;k++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"fixture step "+k);}
    }
}
