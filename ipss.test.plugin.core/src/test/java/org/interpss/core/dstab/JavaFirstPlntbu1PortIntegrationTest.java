package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static org.interpss.core.dstab.JavaFirstReaxbu1PortIntegrationTest.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.device.DynamicGenDevice;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.controller.runtime.IntegrationStateAccess;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.wind.Reaxbu1Control;
import com.interpss.dstab.wind.family.*;

/** Strict explicit PLNTBU1 import and original GE/REGCA/REGCB network feedback. */
class JavaFirstPlntbu1PortIntegrationTest {
    @TempDir Path temporary;
    JavaFirstReaxbu1PortIntegrationTest helper() { var h=new JavaFirstReaxbu1PortIntegrationTest();h.temporary=temporary;return h; }
    void parse(Fixture f,String record,boolean selected)throws Exception {
        String before=System.getProperty(DynModelSelector.PROPERTY);
        try {
            if(selected)System.setProperty(DynModelSelector.PROPERTY,"PLNTBU1");else System.clearProperty(DynModelSelector.PROPERTY);
            helper().parse(f,record);
        } finally {if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
    }
    Fixture load(String kind,boolean selectedPlant,boolean selectedAux,int solver,boolean fault,boolean plantFirst,boolean latePlant,
            String record,boolean children)throws Exception {
        org.interpss.IpssCorePlugin.init();com.interpss.simu.SimuContext context;
        if(kind.equals("GE")) {
            var h=new JavaFirstGewtgdu1PortIntegrationTest();h.temporary=temporary;
            context=h.load(children,solver,false).context();
        } else {
            char family=kind.charAt(1);String name=family=='D'?"REECD":"REEC"+family+"1";
            String parameters=switch(family){case 'A'->A;case 'B'->B;case 'C'->C;default->D;};
            String records=(kind.charAt(0)=='B'?REGCB:REGCA)+"1 '"+name+"' '1' "+parameters+" /\n2 'GENCLS' '1' 99999 0 /\n";
            var dyr=Files.createTempFile(temporary,"aux-host-",".dyr");Files.writeString(dyr,records);
            var loader=new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false);
            context=loader.loadDStab(ROOT+(kind.charAt(0)=='B'?"SMIB_v33_regcb1.raw":"SMIB_v33_wt2g1.raw"),dyr.toString());
            assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete(),loader.getLastDynamicImportReport().failureSummary());
        }
        var gen=(DStabGen)context.getDStabilityNet().getDStabBus("Bus1").getContributeGen("1");gen.setMvaBase(80);
        var device=assertInstanceOf(DynamicGenDevice.class,gen.getDynamicGenDevice());RenewableElectricalController electrical=device instanceof Regca1Model ca?ca.getActiveElectricalController():device instanceof Regcb1Model cb?cb.getActiveElectricalController():null;
        var f=new Fixture(context,device,electrical,new DStabNetworkBuilder(context.getDStabilityNet()));
        if(plantFirst)parse(f,PLANT,selectedPlant);helper().parse(f,record);if(!plantFirst&&!latePlant)parse(f,PLANT,selectedPlant);
        if(selectedAux)select(f);
        if(latePlant)parse(f,PLANT,selectedPlant);
        if(children&&device instanceof Gewtgcu1Model ge) {
            var selector=DynModelSelector.legacy().use("GEWT2MU1",DynModelSelector.Implementation.FAMILY).use("GEWTARU1",DynModelSelector.Implementation.FAMILY).use("GEWTPTU1",DynModelSelector.Implementation.FAMILY);
            Gewt2mu1Models.install(selector,context.getDStabilityNet(),ge,ge.getShaftModel().getData());
            Gewtaru1Models.install(selector,context.getDStabilityNet(),ge,ge.getAerodynamicSource().getData());
            Gewtptu1Models.install(selector,context.getDStabilityNet(),ge,ge.getPitchControl().getData());
        }
        var algorithm=context.getDynSimuAlgorithm();algorithm.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(algorithm.getAclfAlgorithm().loadflow());
        algorithm.setSimuStepSec(STEP);algorithm.setTotalSimuTimeSec(.02);algorithm.setSimuOutputHandler(new com.interpss.dstab.cache.StateMonitor());
        if(solver==1)algorithm.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(algorithm));
        if(solver==2)algorithm.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(algorithm));
        if(fault)context.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createBusFaultEvent("Bus1",context.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.05),null,.005,.005),"aux-fault");
        return f;
    }
    static FamilyReaxbu1 select(Fixture f) {
        var old=assertInstanceOf(Reaxbu1Model.class,f.auxiliary());var plant=old.getPlantSource();
        var selector=DynModelSelector.legacy().use("REAXBU1",DynModelSelector.Implementation.FAMILY);Reaxbu1Control source;
        if(f.device() instanceof Gewtgcu1Model ge)source=Reaxbu1Models.install(selector,f.context().getDStabilityNet(),ge,old.getModelName(),old.getData());
        else {f.electrical().setAuxiliaryController(null);source=Reaxbu1Models.installOnElectrical(selector,f.context().getDStabilityNet(),f.electrical(),old.getModelName(),old.getData());}
        source.setPlantSource(plant);return (FamilyReaxbu1)source;
    }
    static Map<String,Object> sample(Fixture f)throws Exception {
        var values=new LinkedHashMap<String,Object>();var aux=f.auxiliary();
        values.put("aux.named",aux.getNamedStates());values.put("aux.snapshot",aux.getStateDerivativeSnapshot());
        values.put("aux.q",aux.getReactiveOutput());values.put("aux.p",aux.getActiveOutput());
        values.put("aux.qref",aux.getReactiveReference());values.put("aux.pref",aux.getActiveReference());
        values.put("plant.q",aux.getPlantSource().getReactiveOutput());values.put("plant.p",aux.getPlantSource().getActiveOutput());
        values.put("plant.data",aux.getPlantSource().getData());values.put("plant.named",aux.getPlantSource().getNamedStates());values.put("plant.snapshot",aux.getPlantSource().getStateDerivativeSnapshot());
        if(f.device() instanceof Gewtgcu1Model ge) {values.put("wind.time",ge.getWindSource().getTime());values.put("wind.speed",ge.getWindSource().getWindSpeed());}
        values.put("device.output",f.device().getOutputObject());values.put("device.recorder",Map.copyOf(f.device().getStates(null)));
        if(f.device() instanceof ICMLStateProvider p)values.put("device.named",p.getNamedStates());
        if(f.device() instanceof IntegrationStateAccess p)values.put("device.snapshot",p.getStateDerivativeSnapshot());
        if(f.electrical()!=null) {
            var c=f.electrical();values.put("electrical.ip",c.getIpcmd());values.put("electrical.iq",c.getIqcmd());values.put("electrical.pref",c.getPlantPowerReference(.5));
            if(c instanceof ICMLStateProvider p)values.put("electrical.named",p.getNamedStates());
            if(c instanceof IntegrationStateAccess p)values.put("electrical.snapshot",p.getStateDerivativeSnapshot());
            for(var field:c.getClass().getDeclaredFields())if(field.getType().isPrimitive()&&!java.lang.reflect.Modifier.isStatic(field.getModifiers())){field.setAccessible(true);values.put("electrical."+field.getName(),field.get(c));}
        }
        for(var bus:f.context().getDStabilityNet().getBusList()){values.put(bus.getId()+".V",bus.getVoltage());values.put(bus.getId()+".frequency",bus.getFreq());}
        return values;
    }
    void run(String kind,int solver,boolean fault,boolean auxiliary,boolean children,boolean first,boolean late)throws Exception {
        var a=load(kind,false,false,solver,fault,first,late,AUX,false);var b=load(kind,true,auxiliary,solver,fault,first,late,AUX,children);
        assertInstanceOf(Plntbu1Model.class,a.auxiliary().getPlantSource());assertInstanceOf(FamilyPlntbu1.class,b.auxiliary().getPlantSource());
        assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());assertEquals(sample(a),sample(b));
        if(b.device() instanceof Gewtgcu1Model ge)assertFalse(ge.getElectricalController().isTripped());
        if(solver==2) {var shared=(com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase)b.context().getDynSimuAlgorithm().getSolver();assertEquals(1,shared.getBoundSharedPlantCount());assertEquals(1,shared.getBoundAuxiliaryCount());}
        double minimum=Double.POSITIVE_INFINITY,movement=0;
        for(int k=0;k<40;k++) {
            for(var f:List.of(a,b))f.auxiliary().getPlantSource().setAuxiliaryInputs(0,k<20?.03:-.02,k<25?.02:-.01);
            assertTrue(a.context().getDynSimuAlgorithm().solveDEqnStep(true),kind+" native endpoint "+k);assertTrue(b.context().getDynSimuAlgorithm().solveDEqnStep(true),kind+" selected endpoint "+k);
            assertEquals(sample(a),sample(b),kind+" endpoint "+k);minimum=Math.min(minimum,b.device().getDStabBus().getVoltageMag());
            movement=Math.max(movement,Math.abs(b.auxiliary().getPlantSource().getReactiveOutput()));
        }
        assertTrue(movement>1e-8,"the physical plant command must move: "+kind);
        if(fault)assertTrue(minimum<.95,"fault must exercise actual converter/electrical feedback: "+kind);
    }
    @Test void exactNativeWrapperKeepsSevenIconsTwentyEightConstantsAndExplicitOwnerSelection()throws Exception {
        for(String kind:KINDS)for(boolean first:new boolean[]{false,true}) {
            var a=load(kind,false,false,0,false,first,false,AUX,false);var b=load(kind,true,true,0,false,first,false,AUX,false);
            assertEquals(41,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("PLNTBU1").orElseThrow().parameterCount());
            var p=assertInstanceOf(FamilyPlntbu1.class,b.auxiliary().getPlantSource());assertEquals(a.auxiliary().getPlantSource().getData(),p.getData());
            assertEquals(1,p.getFamily().size());assertThrows(UnsupportedOperationException.class,b.auxiliary()::getPlantController);
            assertEquals(123,p.getData().plantBaseMva());assertEquals("1",p.getData().branchId());
        }
    }
    @Test void actualGeGraphsKeepBothOrdinaryAndSharedFlatFaultFeedbackWithSelectedChildren()throws Exception {
        for(int solver:new int[]{0,1,2})for(boolean fault:new boolean[]{false,true})for(boolean aux:new boolean[]{false,true})run("GE",solver,fault,aux,true,false,false);
    }
    @Test void actualRegcaGraphsKeepAllFourElectricalFamiliesAndNativeOrSelectedAuxiliaries()throws Exception {
        for(String kind:List.of("CA","CB","CC","CD"))for(int solver:new int[]{0,1})for(boolean fault:new boolean[]{false,true})for(boolean aux:new boolean[]{false,true})run(kind,solver,fault,aux,false,true,false);
    }
    @Test void actualRegcbAndRegcaSharedGraphsDiscoverTheSelectedPlantOnce()throws Exception {
        for(String kind:List.of("BA","BD"))for(int solver:new int[]{0,1,2})for(boolean aux:new boolean[]{false,true})run(kind,solver,true,aux,false,false,false);
        for(String kind:List.of("CA","CB","CC","CD"))run(kind,2,true,true,false,true,false);
    }
    @Test void lateSelectedPlantRecordsBindPreviouslySelectedGeAndGenericAuxiliaryOwners()throws Exception {
        for(String kind:KINDS)run(kind,2,true,true,false,false,true);
    }
    @Test void malformedDuplicateAndUnresolvedPlantRecordsPreserveExistingSelectedOwnerAndRowCount()throws Exception {
        var bad=List.of(PLANT.replace("504 0 7 28 7 15","505 0 7 28 7 15"),PLANT.replace("13.4 123 /","13.4 /"),PLANT.replace("123 /","123 99 /"),
                PLANT.replace(".21 1.37","-.21 1.37"),PLANT.replace(".82 -.71","-.82 .71"),PLANT.replace("1.37","NaN"),
                PLANT.replace("1 1 2 '1'","1 1 99 '1'"),PLANT);
        for(String kind:List.of("GE","CA","BD")) {
            var f=load(kind,true,true,0,false,true,false,AUX,false);var aux=f.auxiliary();var p=(FamilyPlntbu1)aux.getPlantSource();
            var nativeFixture=load(kind,false,false,0,false,true,false,AUX,false);int rejected=0,skipped=0;
            for(String record:bad) {
                Throwable nativeFailure=null;
                try {parse(nativeFixture,record,false);}catch(Throwable failure){nativeFailure=failure;}
                if(nativeFailure==null){parse(f,record,true);skipped++;}
                else {Throwable selectedFailure=assertThrows(Throwable.class,()->parse(f,record,true));assertEquals(nativeFailure.getClass(),selectedFailure.getClass());rejected++;}
                assertSame(aux,f.auxiliary());assertSame(p,aux.getPlantSource());assertEquals(1,p.getFamily().size());assertEquals(sample(nativeFixture),sample(f));
            }
            assertTrue(rejected>=6,"malformed allocation/data controls must reject");assertTrue(skipped>=1,"unresolved-target policy must be exercised");
            // Existing parser policy skips an absent target bus; preserve it in both selections.
            String absent=PLANT.replace("1 'USRBUS'","99 'USRBUS'");parse(nativeFixture,absent,false);parse(f,absent,true);
            assertSame(aux,f.auxiliary());assertSame(p,aux.getPlantSource());assertEquals(1,p.getFamily().size());assertEquals(sample(nativeFixture),sample(f));
        }
    }
    @Test void typedNativeBuilderEntryAndNativeReimportKeepTheirExistingReplacementAndOccupiedPortRules()throws Exception {
        var f=load("GE",true,true,0,false,true,false,AUX,false);var plant=f.auxiliary().getPlantSource();
        parse(f,AUX,true);assertInstanceOf(Reaxbu1Model.class,f.auxiliary());assertSame(plant,f.auxiliary().getPlantSource());
        String before=System.getProperty(DynModelSelector.PROPERTY);
        try {System.setProperty(DynModelSelector.PROPERTY,"PLNTBU1");var nativePlant=new DStabNetworkBuilder(f.context().getDStabilityNet()).addPlntbu1("Bus1",plant.getData());assertInstanceOf(Plntbu1Model.class,nativePlant);assertSame(nativePlant,f.auxiliary().getPlantSource());}
        finally {if(before==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,before);}
        for(String kind:KINDS)if(!kind.equals("GE")) {
            var g=load(kind,true,true,0,false,true,false,AUX,false);var owner=g.auxiliary();var source=owner.getPlantSource();
            assertThrows(Exception.class,()->parse(g,AUX,true));assertSame(owner,g.auxiliary());assertSame(source,owner.getPlantSource());
        }
    }
    @Test void preparedSelectedPlantReplacementRejectsAcrossEveryActualHostGraph()throws Exception {
        for(String kind:KINDS) {
            var f=load(kind,true,true,2,false,true,false,AUX,false);assertTrue(f.context().getDynSimuAlgorithm().initialization());
            var replacement=Plntbu1Models.create(DynModelSelector.legacy().use("PLNTBU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.auxiliary().getPlantSource().getData(),null,null,null,true);
            f.auxiliary().setPlantSource(replacement);assertFalse(f.context().getDynSimuAlgorithm().solveDEqnStep(true));
        }
    }
    @Test void sharedPlantAndAuxiliaryQueriesKeepCoordinatesWhilePublishingOnlyMatchingObservations()throws Exception {
        for(String kind:KINDS) {
            var a=load(kind,false,false,2,false,true,false,AUX,false);var b=load(kind,true,true,2,false,true,false,AUX,false);
            assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
            var before=b.auxiliary().getNamedStates();double[] n=new double[9],f=n.clone();
            for(int k=0;k<3;k++) {
                a.auxiliary().getPlantSource().evaluateStaggered(Double.NaN,n,1);b.auxiliary().getPlantSource().evaluateStaggered(Double.NaN,f,1);assertArrayEquals(n,f);
                a.auxiliary().evaluateStaggered(Double.NaN,n,1);b.auxiliary().evaluateStaggered(Double.NaN,f,1);assertArrayEquals(n,f);assertEquals(sample(a),sample(b));
            }
            assertEquals(before,b.auxiliary().getNamedStates());
        }
    }
    @Test void actualHostReceivingPreservesInterruptedNativePlantAndAuxiliaryHistoryRules()throws Exception {
        for(String kind:List.of("GE","CA","BD")) {
            var a=load(kind,false,false,0,false,true,false,AUX,false);var b=load(kind,true,true,0,false,true,false,AUX,false);
            assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
            for(var f:List.of(a,b)){f.auxiliary().getPlantSource().setAuxiliaryInputs(0,.03,.02);f.auxiliary().step(STEP,0);}
            assertEquals(sample(a),sample(b));assertTrue(a.device().initStates(a.device().getDStabBus()));assertTrue(b.device().initStates(b.device().getDStabBus()));assertEquals(sample(a),sample(b));
            assertThrows(IllegalStateException.class,()->a.auxiliary().step(STEP,1));assertThrows(IllegalStateException.class,()->b.auxiliary().step(STEP,1));assertEquals(sample(a),sample(b));
        }
    }
    @Test void installedSelectedPlantKeepsTheOriginalIndependentSevenStateCheckpoint() {
        var data=new Plntbu1Data(1,1,2,"1",0,0,1,.2,1.4,.6,.03,.12,.55,.02,.08,.04,.5,-.4,-.01,.015,.8,-.7,1.1,.45,.25,-.002,.003,.6,-.5,.9,-.8,.18,12,14,0);
        var f=new FamilyPlntbu1(new ModelFamily<>(Plntbu1Equations.INSTANCE).withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);
        f.setBoundary(Complex.ONE,Complex.ONE,new Complex(.4,.12),1);assertTrue(f.initialize());f.setBoundary(new Complex(.98,0),new Complex(.98,0),new Complex(.35,.08),.996);f.setAuxiliaryInputs(0,.02,.01);
        assertTrue(f.step(.01,0));assertTrue(f.step(.01,1));double[] x=new double[7];f.readStaggeredState(x,0);
        assertArrayEquals(new double[]{1.003747,.11805,.000036,.0006769444444444445,.39804,.0001755,.002323577160493827},x,1e-12);
        assertEquals(.002949208333333333,f.getReactiveOutput(),1e-12);assertEquals(.002323577160493827,f.getActiveOutput(),1e-12);
    }
}
