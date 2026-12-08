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

/** Exact imported direct-torque ownership and retained complete-stack callbacks; independent physical status is unchanged. */
class JavaFirstGewt2mu1PortIntegrationTest {
    static final double STEP=1.0/240;
    static final String RECORD="1 'USRMDL' '1' 'GEWT2MU1' 103 0 1 5 4 3 0 4.37 .08 .71 1.43 .17 /\n";
    @TempDir Path temporary;
    JavaFirstGewtgdu1PortIntegrationTest helper(){var h=new JavaFirstGewtgdu1PortIntegrationTest();h.temporary=temporary;return h;}
    void parse(JavaFirstGewtgdu1PortIntegrationTest.Fixture f,String record)throws Exception {helper().parse(f,record);}
    JavaFirstGewtgdu1PortIntegrationTest.Fixture load(boolean selected,boolean wind,int solver,boolean fault,boolean single)throws Exception {
        var f=helper().load(wind,solver,fault);parse(f,single?RECORD.replace(".71 1.43 .17","0 1.43 .17"):RECORD);
        if(selected)select(f);return f;
    }
    static FamilyGewt2mu1 select(JavaFirstGewtgdu1PortIntegrationTest.Fixture f) {
        var old=assertInstanceOf(Gewt2mu1Model.class,f.model().getShaftModel());
        return (FamilyGewt2mu1)Gewt2mu1Models.install(DynModelSelector.legacy().use("GEWT2MU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),old.getData());
    }
    static Map<String,Object> sample(JavaFirstGewtgdu1PortIntegrationTest.Fixture f) {
        var values=new LinkedHashMap<>(JavaFirstGewtgdu1PortIntegrationTest.sample(f));var s=f.model().getShaftModel();
        values.put("shaft.named",s.getNamedStates());values.put("shaft.aero",s.getAerodynamicPower());values.put("shaft.stiffness",s.shaftStiffness());
        return values;
    }
    void run(int solver,boolean fault,boolean wind,boolean single)throws Exception {
        var a=load(false,false,solver,fault,single);var b=load(true,wind,solver,fault,single);
        assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        assertFalse(b.model().getElectricalController().isTripped());assertEquals(sample(a),sample(b));
        double minimum=Double.POSITIVE_INFINITY;
        for(int k=0;k<24;k++){assertTrue(a.context().getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.context().getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"GE shaft endpoint "+k);minimum=Math.min(minimum,b.model().getDStabBus().getVoltageMag());}
        if(fault)assertTrue(minimum<.95,"disturbance must exercise electrical feedback");
        assertEquals(.1,b.model().getWindSource().getTime(),1e-12);
    }
    @Test void exactFiveConstantWrapperAndAllocationRemainNativeUntilExplicitSelection()throws Exception {
        var f=load(false,false,0,false,false);var old=f.model().getDriveTrain();var selected=select(f);
        assertSame(old.getData(),selected.getData());assertEquals(new Gewt2mu1Data(4.37,.08,.71,1.43,.17),selected.getData());
        assertEquals(12,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("GEWT2MU1").orElseThrow().parameterCount());
        assertEquals(0,selected.getFamily().store().p[Wt12t1Equations.NORMALIZE_GENERATOR_TORQUE][selected.getRow()]);
        assertThrows(UnsupportedOperationException.class,f.model()::getDriveTrain);assertSame(selected,f.model().getShaftModel());
    }
    @Test void bothOrdinaryRuntimesKeepImportedFlatAndFaultCompleteStackTraces()throws Exception {for(int solver:new int[]{0,1})for(boolean fault:new boolean[]{false,true})run(solver,fault,false,false);}
    @Test void singleMassImportKeepsReceivedSpeedAerodynamicTorqueAcrossBothRuntimes()throws Exception {for(int solver:new int[]{0,1})run(solver,true,false,true);}
    @Test void selectedWindAndShaftRowsComposeWithoutChangingEndpointClock()throws Exception {for(int solver:new int[]{0,1})run(solver,true,true,false);}
    @Test void retainedSharedCompleteGroupKeepsFourShaftCoordinatesAndWindTick()throws Exception {for(boolean single:new boolean[]{false,true})run(2,true,true,single);}
    @Test void malformedAllocationOrConstantsCannotDisplaceTheSelectedShaft()throws Exception {
        for(String record:List.of(RECORD.replace("103 0 1 5 4 3 0","103 0 1 5 3 3 0"),RECORD.replace(".17 /","/"),RECORD.replace(".17 /",".17 99 /"),RECORD.replace("4.37","0"),RECORD.replace(".71","1.1"),RECORD.replace(".08","NaN"),RECORD.replace("GEWT2MU1","UNKNOWN_GE_SHAFT"))) {
            var f=load(true,false,0,false,false);var owner=f.model().getShaftModel();assertThrows(Exception.class,()->parse(f,record));assertSame(owner,f.model().getShaftModel());
        }
    }
    @Test void lateWindAndValidShaftReimportKeepTheirExplicitNativeRoutes()throws Exception {
        var f=load(true,true,0,false,false);var owner=f.model().getShaftModel();parse(f,JavaFirstGewtgdu1PortIntegrationTest.RECORD);assertSame(owner,f.model().getShaftModel());
        assertInstanceOf(Gewtgdu1Model.class,f.model().getWindSource());parse(f,RECORD);assertInstanceOf(Gewt2mu1Model.class,f.model().getShaftModel());assertSame(f.model().getDriveTrain(),f.model().getShaftModel());
        select(f);assertTrue(f.context().getDynSimuAlgorithm().initialization());
    }
    @Test void networkIsolationCanonicalSelectionAndMissingHostDoNotAliasNormalizedShafts()throws Exception {
        var a=load(true,false,0,false,false);var b=load(true,false,0,false,false);var f=(FamilyGewt2mu1)a.model().getShaftModel();var g=(FamilyGewt2mu1)b.model().getShaftModel();assertNotSame(f.getFamily(),g.getFamily());
        var net=a.context().getDStabilityNet();for(String key:List.of("WT12T1","GEWTARU1","GEWTGDU1","GEWTGCU1","GEWT2MU1U"))assertInstanceOf(Gewt2mu1Model.class,Gewt2mu1Models.create(DynModelSelector.legacy().use(key,DynModelSelector.Implementation.FAMILY),net,f.getData()));
        int size=f.getFamily().size();assertThrows(NullPointerException.class,()->Gewt2mu1Models.install(DynModelSelector.legacy().use("GEWT2MU1",DynModelSelector.Implementation.FAMILY),net,null,f.getData()));assertEquals(size,f.getFamily().size());
        assertTrue(a.context().getDynSimuAlgorithm().initialization());var before=f.getNamedStates();for(int k=0;k<20;k++){f.getNamedStates();f.getAerodynamicPower();f.shaftStiffness();}assertEquals(before,f.getNamedStates());assertEquals(Map.of(),g.getNamedStates());
    }
    @Test void sharedPreparationAndRateQueriesDoNotAdvanceAcceptedShaftOrWindHistory()throws Exception {
        var a=load(false,false,0,false,false);var b=load(true,true,0,false,false);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        a.model().prepareStaggeredIntegration(STEP);b.model().prepareStaggeredIntegration(STEP);var before=b.model().getShaftModel().getNamedStates();double[] left=new double[a.model().staggeredStateCount()],right=left.clone();
        for(int k=0;k<10;k++){a.model().evaluateStaggered(STEP,left,0);b.model().evaluateStaggered(STEP,right,0);assertArrayEquals(left,right);assertEquals(sample(a),sample(b));}
        assertEquals(before,b.model().getShaftModel().getNamedStates());assertEquals(0,b.model().getWindSource().getTime());
    }
    @Test void sharedOwnerReplacementKeepsTheExistingPreparedIdentityGuard()throws Exception {
        var f=load(true,false,2,false,false);assertTrue(f.context().getDynSimuAlgorithm().initialization());var d=f.model().getShaftModel().getData();
        Gewt2mu1Models.install(DynModelSelector.legacy().use("GEWT2MU1",DynModelSelector.Implementation.FAMILY),f.context().getDStabilityNet(),f.model(),d);
        assertFalse(f.model().isStaggeredAttachmentIntact());assertThrows(IllegalStateException.class,()->f.model().evaluateStaggered(STEP,new double[f.model().staggeredStateCount()],0));
    }
    @Test void converterReinitializationClearsInterruptedSelectedShaftStages()throws Exception {
        var a=load(false,false,0,false,false);var b=load(true,false,0,false,false);assertTrue(a.context().getDynSimuAlgorithm().initialization());assertTrue(b.context().getDynSimuAlgorithm().initialization());
        var x=a.model().getShaftModel();var y=b.model().getShaftModel();x.step(.001,.6,0);y.step(.001,.6,0);assertEquals(x.getNamedStates(),y.getNamedStates());
        assertTrue(a.model().initStates(a.model().getDStabBus()));assertTrue(b.model().initStates(b.model().getDStabBus()));assertEquals(sample(a),sample(b));
        var e=assertThrows(IllegalStateException.class,()->x.step(.001,.6,1));var f=assertThrows(IllegalStateException.class,()->y.step(.001,.6,1));assertEquals(e.getMessage(),f.getMessage());
    }
    @Test void selectedDirectTorqueStagesKeepTheOriginalAnalyticEquationCeilings() {
        var data=new Gewt2mu1Data(4.37,.08,.71,1.43,.17);var model=new FamilyGewt2mu1(new ModelFamily<>(Wt12t1Equations.INSTANCE).withScheme(ModifiedEulerScheme.TIME_FIRST_FROM_START),data);
        model.initialize(.63,1,60);double ht=data.h()*data.turbineInertiaFraction(),hg=data.h()-ht,omega=2*Math.PI*60,torsional=2*Math.PI*data.firstShaftFrequencyHz();
        double stiffness=2*ht*hg*torsional*torsional/(data.h()*omega);assertEquals(stiffness,model.shaftStiffness(),1e-15);
        model.setAerodynamicPower(.67);double angle=model.getShaftAngle(),torque=stiffness*angle,dt=.002;
        double ft=(.67-torque)/(2*ht),fg=(torque-.61)/(2*hg),wt=1+dt*ft,wg=1+dt*fg;
        model.step(dt,.61,0);assertEquals(wt,model.getTurbineSpeed(),1e-15);assertEquals(wg,model.getGeneratorSpeed(),1e-15);assertEquals(angle,model.getShaftAngle(),1e-15);
        double diff=wt-wg,shaft=stiffness*angle,damping=data.shaftDamping()*diff;
        double nextT=(.67/wt-shaft-damping)/(2*ht),nextG=(shaft+damping-.61/wg-data.damp()*(wg-1))/(2*hg);
        model.step(dt,.61,1);assertEquals(1+.5*dt*(ft+nextT),model.getTurbineSpeed(),1e-14);assertEquals(1+.5*dt*(fg+nextG),model.getGeneratorSpeed(),1e-14);assertEquals(angle+.5*dt*omega*diff,model.getShaftAngle(),1e-14);
    }
}
