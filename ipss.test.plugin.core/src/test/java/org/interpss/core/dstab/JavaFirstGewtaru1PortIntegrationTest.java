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

/** Imported aerodynamic row ownership and retained complete-stack cache, clock and analytic gates. */
class JavaFirstGewtaru1PortIntegrationTest {
    static final double STEP=1.0/240;
    static final String RECORD="1 'USRMDL' '1' 'GEWTARU1' 105 0 1 9 1 4 0 18.7 2.4 25.5 -1.5 .043 1.19 51.7 96.5 1175 /\n";
    @TempDir Path temporary;
    JavaFirstGewtgdu1PortIntegrationTest helper(){var h=new JavaFirstGewtgdu1PortIntegrationTest();h.temporary=temporary;return h;}
    void parse(JavaFirstGewtgdu1PortIntegrationTest.Fixture f,String text)throws Exception{helper().parse(f,text);}
    JavaFirstGewtgdu1PortIntegrationTest.Fixture load(boolean selected,boolean children,int solver,boolean fault,String record)throws Exception {
        var f=helper().load(children,solver,fault);parse(f,record);
        if(children)Gewt2mu1Models.install(DynModelSelector.legacy().use("GEWT2MU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),f.model().getShaftModel().getData());
        if(selected)select(f);return f;
    }
    static FamilyGewtaru1 select(JavaFirstGewtgdu1PortIntegrationTest.Fixture f) {
        var old=assertInstanceOf(Gewtaru1Model.class,f.model().getAerodynamicSource());
        return (FamilyGewtaru1)Gewtaru1Models.install(DynModelSelector.legacy().use("GEWTARU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),old.getData());
    }
    static Map<String,Object> sample(JavaFirstGewtgdu1PortIntegrationTest.Fixture f) {
        var values=new LinkedHashMap<>(JavaFirstGewtgdu1PortIntegrationTest.sample(f));var a=f.model().getAerodynamicSource();
        values.put("aero.named",a.getNamedStates());values.put("aero.torque",a.getTorque());values.put("aero.adjustment",a.getAdjustment());values.put("aero.initialPitch",a.getInitialPitch());
        values.put("aero.lambda",a.getLambda());values.put("aero.cp",a.getPowerCoefficient());values.put("aero.wind",a.getWindVelocity());values.put("aero.power",a.getMechanicalPower(f.model().getShaftModel().getTurbineSpeed()));
        return values;
    }
    void run(int solver,boolean fault,boolean children,String record)throws Exception {
        var a=load(false,false,solver,fault,record);var b=load(true,children,solver,fault,record);
        assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        assertFalse(b.model().getElectricalController().isTripped());assertEquals(sample(a),sample(b));double minimum=Double.POSITIVE_INFINITY;
        for(int k=0;k<24;k++){assertTrue(a.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.context().getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"aerodynamic endpoint "+k);minimum=Math.min(minimum,b.model().getDStabBus().getVoltageMag());}
        if(fault)assertTrue(minimum<.95,"the fault must exercise electrical feedback");assertEquals(.1,b.model().getWindSource().getTime(),1e-12);
    }
    @Test void exactNineConstantWrapperAndAllocationStayNativeUntilExplicitSelection()throws Exception {
        var f=load(false,false,0,false,RECORD);var old=f.model().getAerodynamicModel();var row=select(f);
        assertSame(old.getData(),row.getData());assertEquals(new Gewtaru1Data(18.7,2.4,25.5,-1.5,.043,1.19,51.7,96.5,1175),row.getData());
        assertEquals(16,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("GEWTARU1").orElseThrow().parameterCount());
        assertThrows(UnsupportedOperationException.class,f.model()::getAerodynamicModel);assertSame(row,f.model().getAerodynamicSource());
    }
    @Test void bothOrdinaryRuntimesKeepActualImportedFlatAndFaultAerodynamicFeedback()throws Exception {for(int solver:new int[]{0,1})for(boolean fault:new boolean[]{false,true})run(solver,fault,false,RECORD);}
    @Test void zeroLagAndThresholdRecordsKeepNativeAlgebraicTorquePublication()throws Exception {for(String time:List.of("0","1e-10"))for(int solver:new int[]{0,1})run(solver,true,false,RECORD.replace(".043 1.19",time+" 1.19"));}
    @Test void selectedAerodynamicShaftAndWindRowsKeepBothOrdinaryAndSharedCompleteGroups()throws Exception {for(int solver:new int[]{0,1,2})run(solver,true,true,RECORD);}
    @Test void nativeSharedGroupKeepsDynamicAndAlgebraicAerodynamicCoordinates()throws Exception {for(String time:List.of(".043","0","1e-10"))run(2,true,false,RECORD.replace(".043 1.19",time+" 1.19"));}
    @Test void malformedWrapperAllocationOrConstantsCannotDisplaceTheSelectedAerodynamicOwner()throws Exception {
        for(String record:List.of(RECORD.replace("105 0 1 9 1 4 0","105 0 1 9 2 4 0"),RECORD.replace("1175 /","/"),RECORD.replace("1175 /","1175 99 /"),RECORD.replace("18.7 2.4","2 3"),RECORD.replace(".043 1.19","-.043 1.19"),RECORD.replace("1.19","NaN"),RECORD.replace("GEWTARU1","UNKNOWN_GE_AERO"))) {
            var f=load(true,false,0,false,RECORD);var owner=f.model().getAerodynamicSource();assertThrows(Exception.class,()->parse(f,record));assertSame(owner,f.model().getAerodynamicSource());
        }
    }
    @Test void lateWindAndValidAerodynamicReimportPreserveTheOtherSelectedChildren()throws Exception {
        var f=load(true,true,0,false,RECORD);var aero=f.model().getAerodynamicSource();var shaft=f.model().getShaftModel();
        parse(f,JavaFirstGewtgdu1PortIntegrationTest.RECORD);assertSame(aero,f.model().getAerodynamicSource());assertSame(shaft,f.model().getShaftModel());
        parse(f,RECORD);assertInstanceOf(Gewtaru1Model.class,f.model().getAerodynamicSource());assertSame(f.model().getAerodynamicModel(),f.model().getAerodynamicSource());assertSame(shaft,f.model().getShaftModel());
        select(f);assertTrue(f.context().getDynSimuAlgorithm().initialization());
    }
    @Test void networkIsolationPureQueriesAndCanonicalSelectionCannotAliasOrOrphanARow()throws Exception {
        var a=load(true,false,0,false,RECORD);var b=load(true,false,0,false,RECORD);var x=(FamilyGewtaru1)a.model().getAerodynamicSource();var y=(FamilyGewtaru1)b.model().getAerodynamicSource();assertNotSame(x.getFamily(),y.getFamily());
        var net=a.context().getDStabilityNet();for(String key:List.of("GEWTGCU1","GEWTGDU1","GEWT2MU1","GEWTPTU1","GEWTARU1U"))assertInstanceOf(Gewtaru1Model.class,Gewtaru1Models.create(DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY),net,x.getData()));
        int size=x.getFamily().size();assertThrows(NullPointerException.class,()->Gewtaru1Models.install(DynModelSelector.legacy().use("GEWTARU1",DynModelSelector.Implementation.FAMILY),net,null,x.getData()));assertEquals(size,x.getFamily().size());
        assertTrue(a.context().getDynSimuAlgorithm().initialization());var before=x.getNamedStates();for(int k=0;k<20;k++){x.getNamedStates();x.getTorque();x.getPowerCoefficient();x.powerCoefficient(k,k+.5);}assertEquals(before,x.getNamedStates());assertEquals(Map.of(),y.getNamedStates());
    }
    @Test void sharedPreparationAndRateQueriesKeepTheNativeCachesWithoutAdvancingWindOrTorque()throws Exception {
        var a=load(false,false,0,false,RECORD);var b=load(true,true,0,false,RECORD);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        double torque=b.model().getAerodynamicSource().getTorque();a.model().prepareStaggeredIntegration(STEP);b.model().prepareStaggeredIntegration(STEP);double[] left=new double[a.model().staggeredStateCount()],right=left.clone();
        for(int k=0;k<10;k++){a.model().evaluateStaggered(STEP,left,0);b.model().evaluateStaggered(STEP,right,0);assertArrayEquals(left,right);assertEquals(sample(a),sample(b));}
        assertEquals(torque,b.model().getAerodynamicSource().getTorque());assertEquals(0,b.model().getWindSource().getTime());
    }
    @Test void aerodynamicReplacementRetainsTheExistingPreparedGroupIdentityRejection()throws Exception {
        var f=load(true,false,2,false,RECORD);assertTrue(f.context().getDynSimuAlgorithm().initialization());var data=f.model().getAerodynamicSource().getData();
        Gewtaru1Models.install(DynModelSelector.legacy().use("GEWTARU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),data);
        assertFalse(f.model().isStaggeredAttachmentIntact());assertThrows(IllegalStateException.class,()->f.model().evaluateStaggered(STEP,new double[f.model().staggeredStateCount()],0));
    }
    @Test void converterReceivingRetainsTheNativeInterruptedAerodynamicPredictor()throws Exception {
        var a=load(false,false,0,false,RECORD);var b=load(true,true,0,false,RECORD);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        var x=a.model().getAerodynamicSource();var y=b.model().getAerodynamicSource();x.step(.001,1.07,0);y.step(.001,1.07,0);assertEquals(x.getNamedStates(),y.getNamedStates());
        assertTrue(a.model().initStates(a.model().getDStabBus()));assertTrue(b.model().initStates(b.model().getDStabBus()));assertEquals(sample(a),sample(b));
        x.step(.002,1.03,1);y.step(.002,1.03,1);assertEquals(sample(a),sample(b));
    }
    @Test void selectedPolynomialAndTorqueLagKeepEveryOriginalPublishedAnalyticCeiling() {
        var data=new Gewtaru1Data(18.7,2.4,25.5,-1.5,.043,1.19,51.7,96.5,1175);
        var model=new FamilyGewtaru1(new ModelFamily<>(Gewtaru1Equations.INSTANCE).withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);
        assertEquals(.42013015488990996,model.powerCoefficient(3.2,7.4),1e-15);model.initialize(.61,1,1.5);
        double wind=model.getWindVelocity()*1.03;model.setWindVelocity(wind);double target=model.aerodynamicPower(1,wind,data.pitchMinimum()),dt=.002;
        double first=(target-.61)/data.conversionTime();model.step(dt,1,0);double predicted=.61+dt*first;assertEquals(predicted,model.getTorque(),1e-14);
        double corrected=(target-predicted)/data.conversionTime();model.step(dt,1,1);assertEquals(.61+.5*dt*(first+corrected),model.getTorque(),1e-14);
    }
}
