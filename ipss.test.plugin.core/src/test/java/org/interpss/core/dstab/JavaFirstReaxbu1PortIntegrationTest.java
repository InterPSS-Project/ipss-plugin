package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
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

/** Strict imported auxiliary records and moving actual GE/REGCA/REGCB electrical feedback. */
class JavaFirstReaxbu1PortIntegrationTest {
    static final double STEP=.0005;
    static final String ROOT="testData/adpter/psse/v33/SMIB/";
    // Wide output limits retain the generic absolute operating point, as in the original host replay profiles.
    static final String AUX="1 'USRMDL' '1' 'REAX3BU1' 107 0 1 7 2 4 1 .17 1.83 .94 9999 -9999 9999 -9999 /\n";
    static final String PLANT="1 'USRBUS' 'PLNTBU1' 504 0 7 28 7 15 1 1 2 '1' 0 0 1 "
            +".21 1.37 .63 .04 .13 .57 .012 .073 .045 .52 -.43 -.011 .016 .82 -.71 1.08 .47 .26 -.0025 .0035 .61 -.49 .91 -.79 .19 11.7 13.4 123 /\n";
    static final String REGCA="1 'REGCA1' '1' 1 .02 10 .9 .5 1.22 1.2 .8 .4 -1.3 .02 .7 0 0 .8 /\n";
    static final String REGCB="1 'REGCB1' '1' 0 1 .021 .018 70 -72 .4 .012 1.25 /\n";
    static final String A="0 0 0 0 0 0 .7 1.3 0 0 0 0 1 -1 1 0 0 0 0 2 -2 2 -2 0 0 0 0 0 0 100 -100 2 0 2 .01 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0",B="0 0 0 0 0 .7 1.3 0 0 0 0 1 -1 1 0 2 -2 2 -2 0 0 0 0 0 100 -100 2 0 2 .01",C="0 1 1 1 1 .88 1.12 .023 -.04 .03 .55 .91 -.87 0 .031 .92 -.89 1.08 -.95 .12 .18 1.15 4.7 .019 1.8 -1.6 .96 -.88 1.17 .037 .2 .75 1.3 1.05 0 0 0 0 .2 .72 1.3 1.08 0 0 0 0 13750 .64 .92 .14",D="0 1 1 0 0 1 .82 1.18 .025 -.03 .04 2.3 .95 -.92 0 .07 .06 .08 .03 .85 -.75 1.12 .88 .4 3.1 .6 4.2 .02 .04 1.7 -1.5 1.05 -.9 1.24 .05 .20 .30 .35 .55 .50 .75 .65 .95 .80 1.10 .95 1.18 1.05 1.16 1.15 1.05 1.25 .80 1.35 .20 .20 .25 .35 .50 .50 .70 .65 .90 .80 1.05 .95 1.20 1.05 1.15 1.15 1.00 1.25 .70 1.35 .10 .01 .07 .03 .04 .5 .25 1.45 .09";
    static final List<String> KINDS=List.of("GE","CA","CB","CC","CD","BA","BD");
    @TempDir Path temporary;
    record Fixture(com.interpss.simu.SimuContext context,DynamicGenDevice device,
            RenewableElectricalController electrical,DStabNetworkBuilder builder) {
        Reaxbu1Control auxiliary(){return device instanceof Gewtgcu1Model ge?ge.getAuxiliarySource():electrical.getAuxiliarySource();}
    }
    void parse(Fixture f,String record)throws Exception {
        var file=Files.createTempFile(temporary,"auxiliary-",".dyr");Files.writeString(file,record);
        var parser=new PSSEDStabDirectParser(f.builder()).setStrictImport(true);parser.parseDynFile(file.toString());
        assertTrue(parser.getLastImportReport().isStrictlyComplete());
    }
    Fixture load(String kind,boolean selected,int solver,boolean fault,boolean plantFirst,boolean latePlant,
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
        if(plantFirst)parse(f,PLANT);parse(f,record);if(!plantFirst&&!latePlant)parse(f,PLANT);
        if(selected)select(f);
        if(latePlant)parse(f,PLANT);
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
        var old=assertInstanceOf(Reaxbu1Model.class,f.auxiliary());var plant=old.getPlantController();
        var selector=DynModelSelector.legacy().use("REAXBU1",DynModelSelector.Implementation.FAMILY);Reaxbu1Control source;
        if(f.device() instanceof Gewtgcu1Model ge)source=Reaxbu1Models.install(selector,f.context().getDStabilityNet(),ge,old.getModelName(),old.getData());
        else {f.electrical().setAuxiliaryController(null);source=Reaxbu1Models.installOnElectrical(selector,f.context().getDStabilityNet(),f.electrical(),old.getModelName(),old.getData());}
        source.setPlantController(plant);return (FamilyReaxbu1)source;
    }
    static Map<String,Object> sample(Fixture f)throws Exception {
        var values=new LinkedHashMap<String,Object>();var aux=f.auxiliary();
        values.put("aux.named",aux.getNamedStates());values.put("aux.snapshot",aux.getStateDerivativeSnapshot());
        values.put("aux.q",aux.getReactiveOutput());values.put("aux.p",aux.getActiveOutput());
        values.put("aux.qref",aux.getReactiveReference());values.put("aux.pref",aux.getActiveReference());
        values.put("plant.named",aux.getPlantController().getNamedStates());values.put("plant.snapshot",aux.getPlantController().getStateDerivativeSnapshot());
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
    void run(String kind,int solver,boolean fault,String record,boolean children,boolean plantFirst,boolean latePlant)throws Exception {
        var a=load(kind,false,solver,fault,plantFirst,latePlant,record,false);var b=load(kind,true,solver,fault,plantFirst,latePlant,record,children);
        assertNotNull(b.auxiliary().getPlantController());assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());assertEquals(sample(a),sample(b));
        if(b.device() instanceof Gewtgcu1Model ge)assertFalse(ge.getElectricalController().isTripped());
        if(solver==2) {
            var shared=assertInstanceOf(com.interpss.dstab.algo.dynamic.StaggeredEulerSolverBase.class,b.context().getDynSimuAlgorithm().getSolver());
            assertEquals(1,shared.getBoundSharedPlantCount());assertEquals(1,shared.getBoundAuxiliaryCount());
        }
        double minimum=Double.POSITIVE_INFINITY;
        for(int k=0;k<40;k++) {
            double q=k<20?.03:-.02,p=k<25?.02:-.01;a.auxiliary().getPlantController().setAuxiliaryInputs(0,q,p);b.auxiliary().getPlantController().setAuxiliaryInputs(0,q,p);
            assertTrue(a.context().getDynSimuAlgorithm().solveDEqnStep(true),kind+" native endpoint "+k);assertTrue(b.context().getDynSimuAlgorithm().solveDEqnStep(true),kind+" selected endpoint "+k);
            assertEquals(sample(a),sample(b),kind+" endpoint "+k);minimum=Math.min(minimum,b.device().getDStabBus().getVoltageMag());
        }
        if(fault)assertTrue(minimum<.95,"fault must exercise actual converter/electrical feedback: "+kind);
    }
    @Test void bothNativeWrapperNamesKeepOneIconSevenConstantsAndExplicitSelectedOwnership()throws Exception {
        for(String name:List.of("REAX3BU1","REAX4BU1"))for(String kind:List.of("GE","CA","BD")) {
            var f=load(kind,false,0,false,true,false,AUX.replace("REAX3BU1",name),false);var old=f.auxiliary();var source=select(f);
            assertSame(old.getData(),source.getData());assertEquals(name,source.getModelName());assertEquals(new Reaxbu1Data(1,.17,1.83,.94,9999,-9999,9999,-9999),source.getData());
            assertEquals(14,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find(name).orElseThrow().parameterCount());assertNotNull(source.getPlantController());
            if(f.device() instanceof Gewtgcu1Model ge)assertThrows(UnsupportedOperationException.class,ge::getAuxiliaryController);else assertThrows(UnsupportedOperationException.class,f.electrical()::getAuxiliaryController);
        }
    }
    @Test void actualGeElectricalFeedbackKeepsAllThreeRuntimesFlatFaultAndSelectedChildren()throws Exception {
        for(int solver:new int[]{0,1,2})for(boolean fault:new boolean[]{false,true})for(boolean plantFirst:new boolean[]{false,true})run("GE",solver,fault,AUX,true,plantFirst,false);
    }
    @Test void importedRegcaElectricalFamiliesKeepBothOrdinaryFlatAndFaultGraphs()throws Exception {
        for(String kind:List.of("CA","CB","CC","CD"))for(int solver:new int[]{0,1})for(boolean fault:new boolean[]{false,true})run(kind,solver,fault,AUX,false,false,false);
    }
    @Test void importedRegcbAndNativeSharedGraphsRegisterUpstreamSourcesOnce()throws Exception {
        for(String kind:List.of("BA","BD"))for(int solver:new int[]{0,1,2})run(kind,solver,true,AUX,false,true,false);
        for(String kind:List.of("CA","CB","CC","CD"))run(kind,2,true,AUX,false,true,false);
    }
    @Test void zeroAndThresholdMeasurementTimeKeepAlgebraicAuxiliaryCommands()throws Exception {
        for(String kind:List.of("GE","CA","BA"))for(int solver:new int[]{0,1,2})for(String time:List.of("0","1e-10"))run(kind,solver,true,AUX.replace(".17 1.83",time+" 1.83"),false,true,false);
    }
    @Test void zeroParticipationRetainsTheAbsoluteHostBoundaryDuringActualFeedback()throws Exception {
        for(String kind:List.of("GE","CA","BD"))for(int solver:new int[]{0,2})for(String gains:List.of("0 .94","1.83 0","0 0"))run(kind,solver,true,AUX.replace("1.83 .94",gains),false,false,false);
    }
    @Test void latePlantRecordsBindSelectedGeAndGenericOwnersWithoutTypedAccess()throws Exception {
        for(String kind:KINDS)run(kind,2,true,AUX,false,false,true);
    }
    @Test void malformedRecordsCannotDisplaceTheSelectedOwnerOrItsExistingPlant()throws Exception {
        for(String kind:List.of("GE","CA","BD"))for(String record:List.of(AUX.replace("107 0 1 7 2 4","107 0 1 7 3 4"),AUX.replace("-9999 /","/"),AUX.replace("-9999 /","-9999 99 /"),AUX.replace(".17 1.83","-.17 1.83"),AUX.replace("9999 -9999","-9999 9999"),AUX.replace("1.83","NaN"),AUX.replace("REAX3BU1","UNKNOWN_REAXB"))) {
            var f=load(kind,true,0,false,true,false,AUX,false);var owner=f.auxiliary();var plant=owner.getPlantController();assertThrows(Exception.class,()->parse(f,record));assertSame(owner,f.auxiliary());assertSame(plant,owner.getPlantController());
        }
    }
    @Test void nativeReimportPreservesTheOriginalGeReplacementAndGenericOccupiedPortPolicies()throws Exception {
        var ge=load("GE",true,0,false,true,false,AUX,true);var plant=ge.auxiliary().getPlantController();parse(ge,AUX);assertInstanceOf(Reaxbu1Model.class,ge.auxiliary());assertSame(plant,ge.auxiliary().getPlantController());
        for(String kind:KINDS)if(!kind.equals("GE")) {
            var f=load(kind,true,0,false,true,false,AUX,false);var source=(FamilyReaxbu1)f.auxiliary();int size=source.getFamily().size();
            assertThrows(Exception.class,()->parse(f,AUX));assertSame(source,f.auxiliary());assertEquals(size,source.getFamily().size());
        }
    }
    @Test void sharedRateQueriesChangeOnlyTheLastObservationAndDoNotAdvancePlantOrAuxiliaryCoordinates()throws Exception {
        for(String kind:KINDS) {
            var a=load(kind,false,2,false,true,false,AUX,false);var b=load(kind,true,2,false,true,false,AUX,false);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
            var before=b.auxiliary().getNamedStates();var plant=b.auxiliary().getPlantController().getNamedStates();double[] n={91,92,93,94},f=n.clone();
            for(int k=0;k<5;k++){a.auxiliary().evaluateStaggered(Double.NaN,n,1);b.auxiliary().evaluateStaggered(Double.NaN,f,1);assertArrayEquals(n,f);assertEquals(sample(a),sample(b));}
            assertEquals(before,b.auxiliary().getNamedStates());assertEquals(plant,b.auxiliary().getPlantController().getNamedStates());
        }
    }
    @Test void preparedOwnerOrPlantReplacementRetainsSharedAttachmentRejection()throws Exception {
        for(String kind:KINDS)for(boolean plant:new boolean[]{false,true}) {
            var f=load(kind,true,2,false,true,false,AUX,false);assertTrue(f.context().getDynSimuAlgorithm().initialization());var source=f.auxiliary();
            if(plant)source.setPlantController(new Plntbu1Model(source.getPlantController().getData()));
            else {
                var data=source.getData();var selector=DynModelSelector.legacy().use("REAXBU1",DynModelSelector.Implementation.FAMILY);
                if(f.device() instanceof Gewtgcu1Model ge)Reaxbu1Models.install(selector,f.context().getDStabilityNet(),ge,source.getModelName(),data);
                else {f.electrical().setAuxiliarySource(null);Reaxbu1Models.installOnElectrical(selector,f.context().getDStabilityNet(),f.electrical(),source.getModelName(),data);}
            }
            assertFalse(f.context().getDynSimuAlgorithm().solveDEqnStep(true));
        }
    }
    @Test void hostReceivingRetainsNativeInterruptedAuxiliaryAndPlantHistoryRules()throws Exception {
        for(String kind:List.of("GE","CA","BD")) {
            var a=load(kind,false,0,false,true,false,AUX,false);var b=load(kind,true,0,false,true,false,AUX,false);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
            a.auxiliary().getPlantController().setAuxiliaryInputs(0,.03,.02);b.auxiliary().getPlantController().setAuxiliaryInputs(0,.03,.02);
            a.auxiliary().step(STEP,0);b.auxiliary().step(STEP,0);assertEquals(a.auxiliary().getNamedStates(),b.auxiliary().getNamedStates());
            assertTrue(a.device().initStates(a.device().getDStabBus()));assertTrue(b.device().initStates(b.device().getDStabBus()));assertEquals(sample(a),sample(b));
            assertThrows(IllegalStateException.class,()->a.auxiliary().step(STEP,1));assertThrows(IllegalStateException.class,()->b.auxiliary().step(STEP,1));assertEquals(sample(a),sample(b));
        }
    }
    @Test void installedSelectedKernelKeepsTheClosedFormBaseConversionAndTwoAxisLagCeilings() {
        var data=new Reaxbu1Data(1,.2,2,3,2,-2,2,-2);var model=new FamilyReaxbu1(new ModelFamily<>(Reaxbu1Equations.INSTANCE).withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),"REAX4BU1",data);
        model.initializeOutputs(.1,.2,2);model.setExternalSignals(.2,-.1);model.step(.01,0);assertEquals(.14,model.getReactiveOutput(),1e-15);assertEquals(.17,model.getActiveOutput(),1e-15);
        model.step(.01,1);assertEquals(.139,model.getReactiveOutput(),1e-15);assertEquals(.17075,model.getActiveOutput(),1e-15);
    }
}
