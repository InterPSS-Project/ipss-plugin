package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.ModifiedEulerScheme;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.family.*;

/** Imported pitch row ownership with the real electrical controller, strict schema and original analytic gates. */
class JavaFirstGewtptu1PortIntegrationTest {
    static final double STEP=1.0/240;
    static final String RECORD="1 'USRMDL' '1' 'GEWTPTU1' 104 0 2 10 3 3 0 0 .21 11.7 3.2 1.9 1.4 -1.2 25 -4.8 4.2 .73 /\n";
    @TempDir Path temporary;
    JavaFirstGewtgdu1PortIntegrationTest helper(){var h=new JavaFirstGewtgdu1PortIntegrationTest();h.temporary=temporary;return h;}
    void parse(JavaFirstGewtgdu1PortIntegrationTest.Fixture f,String text)throws Exception{helper().parse(f,text);}
    JavaFirstGewtgdu1PortIntegrationTest.Fixture load(boolean selected,boolean children,int solver,boolean fault,String record)throws Exception {
        var f=helper().load(children,solver,fault);parse(f,record);
        if(children) {
            Gewt2mu1Models.install(DynModelSelector.legacy().use("GEWT2MU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),f.model().getShaftModel().getData());
            Gewtaru1Models.install(DynModelSelector.legacy().use("GEWTARU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),f.model().getAerodynamicSource().getData());
        }
        if(selected)select(f);return f;
    }
    static FamilyGewtptu1 select(JavaFirstGewtgdu1PortIntegrationTest.Fixture f) {
        var old=assertInstanceOf(Gewtptu1Model.class,f.model().getPitchControl());
        return (FamilyGewtptu1)Gewtptu1Models.install(DynModelSelector.legacy().use("GEWTPTU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),old.getData());
    }
    static Map<String,Object> sample(JavaFirstGewtgdu1PortIntegrationTest.Fixture f) {
        var values=new LinkedHashMap<>(JavaFirstGewtgdu1PortIntegrationTest.sample(f));var p=f.model().getPitchControl();
        values.put("pitch.reference",p.getSpeedReference());values.put("pitch.speedIntegral",p.getSpeedIntegral());
        values.put("pitch.powerIntegral",p.getPowerIntegral());values.put("pitch.output",p.getPitch());
        values.put("aero.named",f.model().getAerodynamicSource().getNamedStates());
        return values;
    }
    void run(int solver,boolean fault,boolean children,String record)throws Exception {
        var a=load(false,false,solver,fault,record);var b=load(true,children,solver,fault,record);
        assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        assertFalse(b.model().getElectricalController().isTripped());assertEquals(sample(a),sample(b));double minimum=Double.POSITIVE_INFINITY;
        for(int k=0;k<24;k++){assertTrue(a.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.context().getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"pitch endpoint "+k);minimum=Math.min(minimum,b.model().getDStabBus().getVoltageMag());}
        if(fault)assertTrue(minimum<.95,"the fault must exercise electrical feedback");assertEquals(.1,b.model().getWindSource().getTime(),1e-12);
    }
    @Test void exactTenConstantWrapperAndAllocationStayNativeUntilExplicitSelection()throws Exception {
        var f=load(false,false,0,false,RECORD);var old=f.model().getPitchController();var row=select(f);
        assertSame(old.getData(),row.getData());assertEquals(new Gewtptu1Data(.21,11.7,3.2,1.9,1.4,-1.2,25,-4.8,4.2,.73),row.getData());
        assertEquals(18,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("GEWTPTU1").orElseThrow().parameterCount());
        assertThrows(UnsupportedOperationException.class,f.model()::getPitchController);assertSame(row,f.model().getPitchControl());
    }
    @Test void bothOrdinaryRuntimesKeepActualImportedFlatAndFaultPitchFeedback()throws Exception {for(int solver:new int[]{0,1})for(boolean fault:new boolean[]{false,true})run(solver,fault,false,RECORD);}
    @Test void zeroLagAndThresholdRecordsKeepIntervalDependentPitchServo()throws Exception {for(String time:List.of("0","1e-10","1.0000000000000002e-10"))for(int solver:new int[]{0,1})run(solver,true,false,RECORD.replace(".21 11.7",time+" 11.7"));}
    @Test void selectedPitchAerodynamicShaftAndWindRowsKeepBothOrdinaryAndSharedCompleteGroups()throws Exception {for(int solver:new int[]{0,1,2})run(solver,true,true,RECORD);}
    @Test void nativeSharedGroupKeepsAllThreePitchCoordinates()throws Exception {for(String time:List.of(".21","0","1e-10"))run(2,true,false,RECORD.replace(".21 11.7",time+" 11.7"));}
    @Test void malformedWrapperOrConstantsCannotDisplaceTheSelectedPitchOwner()throws Exception {
        for(String record:List.of(RECORD.replace("104 0 2 10 3 3 0 0","104 0 2 10 4 3 0 0"),RECORD.replace(".73 /","/"),RECORD.replace(".73 /",".73 99 /"),RECORD.replace("-1.2 25","26 25"),RECORD.replace(".21 11.7","-.21 11.7"),RECORD.replace("11.7","NaN"),RECORD.replace("GEWTPTU1","UNKNOWN_GE_PITCH"))) {
            var f=load(true,false,0,false,RECORD);var owner=f.model().getPitchControl();assertThrows(Exception.class,()->parse(f,record));assertSame(owner,f.model().getPitchControl());
        }
    }
    @Test void lateWindAndValidPitchReimportPreserveTheOtherSelectedChildren()throws Exception {
        var f=load(true,true,0,false,RECORD);var pitch=f.model().getPitchControl();var shaft=f.model().getShaftModel();var aero=f.model().getAerodynamicSource();
        parse(f,JavaFirstGewtgdu1PortIntegrationTest.RECORD);assertSame(pitch,f.model().getPitchControl());assertSame(aero,f.model().getAerodynamicSource());assertSame(shaft,f.model().getShaftModel());
        parse(f,RECORD);assertInstanceOf(Gewtptu1Model.class,f.model().getPitchControl());assertSame(f.model().getPitchController(),f.model().getPitchControl());assertSame(aero,f.model().getAerodynamicSource());assertSame(shaft,f.model().getShaftModel());
        select(f);assertTrue(f.context().getDynSimuAlgorithm().initialization());
    }
    @Test void networkIsolationPureQueriesAndCanonicalSelectionCannotAliasOrOrphanARow()throws Exception {
        var a=load(true,false,0,false,RECORD);var b=load(true,false,0,false,RECORD);var x=(FamilyGewtptu1)a.model().getPitchControl();var y=(FamilyGewtptu1)b.model().getPitchControl();assertNotSame(x.getFamily(),y.getFamily());
        var net=a.context().getDStabilityNet();for(String key:List.of("GEWTGCU1","GEWTGDU1","GEWT2MU1","GEWTARU1","GEWTPTU1U"))assertInstanceOf(Gewtptu1Model.class,Gewtptu1Models.create(DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY),net,x.getData()));
        int size=x.getFamily().size();assertThrows(NullPointerException.class,()->Gewtptu1Models.install(DynModelSelector.legacy().use("GEWTPTU1",DynModelSelector.Implementation.FAMILY),net,null,x.getData()));assertEquals(size,x.getFamily().size());
        assertTrue(a.context().getDynSimuAlgorithm().initialization());var before=x.getNamedStates();for(int k=0;k<20;k++){x.getNamedStates();x.getPitch();x.getSpeedReference();x.getSpeedIntegral();x.getPowerIntegral();}assertEquals(before,x.getNamedStates());assertEquals(Map.of(),y.getNamedStates());
    }
    @Test void sharedPreparationAndRateQueriesKeepPitchCoordinatesWithoutAdvancingWind()throws Exception {
        var a=load(false,false,0,false,RECORD);var b=load(true,true,0,false,RECORD);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        double pitch=b.model().getPitchControl().getPitch();a.model().prepareStaggeredIntegration(STEP);b.model().prepareStaggeredIntegration(STEP);double[] left=new double[a.model().staggeredStateCount()],right=left.clone();
        for(int k=0;k<10;k++){a.model().evaluateStaggered(STEP,left,0);b.model().evaluateStaggered(STEP,right,0);assertArrayEquals(left,right);assertEquals(sample(a),sample(b));}
        assertEquals(pitch,b.model().getPitchControl().getPitch());assertEquals(0,b.model().getWindSource().getTime());
    }
    @Test void pitchReplacementRetainsTheExistingPreparedGroupIdentityRejection()throws Exception {
        var f=load(true,false,2,false,RECORD);assertTrue(f.context().getDynSimuAlgorithm().initialization());var data=f.model().getPitchControl().getData();
        Gewtptu1Models.install(DynModelSelector.legacy().use("GEWTPTU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),data);
        assertFalse(f.model().isStaggeredAttachmentIntact());assertThrows(IllegalStateException.class,()->f.model().evaluateStaggered(STEP,new double[f.model().staggeredStateCount()],0));
    }
    @Test void converterReceivingClearsTheInterruptedPitchPredictor()throws Exception {
        var a=load(false,false,0,false,RECORD);var b=load(true,true,0,false,RECORD);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        var x=a.model().getPitchControl();var y=b.model().getPitchControl();x.step(.001,1.07,1.2,0);y.step(.001,1.07,1.2,0);assertEquals(x.getNamedStates(),y.getNamedStates());
        assertTrue(a.model().initStates(a.model().getDStabBus()));assertTrue(b.model().initStates(b.model().getDStabBus()));assertEquals(sample(a),sample(b));
        assertThrows(IllegalStateException.class,()->x.step(.002,1.03,.8,1));assertThrows(IllegalStateException.class,()->y.step(.002,1.03,.8,1));assertEquals(sample(a),sample(b));
    }
    @Test void selectedPiAndServoKeepEveryOriginalIndependentAnalyticCeiling() {
        var data=new Gewtptu1Data(.2,12,3,2,1.5,0,20,-5,4,.70);
        var model=new FamilyGewtptu1(new ModelFamily<>(Gewtptu1Equations.INSTANCE).withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);
        model.initialize(4,1);model.step(.01,1.02,.75,0);model.step(.01,1.02,.75,1);
        assertEquals(4.0006,model.getSpeedIntegral(),1e-12);assertEquals(.00075,model.getPowerIntegral(),1e-12);assertEquals(4.01660875,model.getPitch(),1e-12);
        model.initialize(20,1);model.step(.1,1.5,1.5,0);model.step(.1,1.5,1.5,1);
        assertEquals(20,model.getPitch(),0);assertEquals(20,model.getSpeedIntegral(),0);assertEquals(0,model.getPowerIntegral(),0);
    }
}
