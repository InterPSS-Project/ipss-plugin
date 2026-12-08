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
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.wind.family.*;

/** Imported source ownership and full electrical/shaft/aero/pitch consumer parity. */
class JavaFirstGewtgdu1PortIntegrationTest {
    static final String ROOT="testData/adpter/psse/v33/SMIB/";
    static final String RECORD="1 'USRMDL' '1' 'GEWTGDU1' 106 0 1 6 0 4 0 .02 .04 .1 .01 .09 .05 /\n";
    @TempDir Path temporary;
    record Fixture(com.interpss.simu.SimuContext context,Gewtgcu1Model model) { }
    void parse(Fixture f,String record)throws Exception {
        var file=Files.createTempFile(temporary,"wind-source-",".dyr");Files.writeString(file,record);
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(f.context.getDStabilityNet())).setStrictImport(true);
        parser.parseDynFile(file.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
    }
    Fixture load(boolean family,int solver,boolean fault)throws Exception {
        org.interpss.IpssCorePlugin.init();
        var c=new org.interpss.fadapter.psse.PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).loadDStab(ROOT+"SMIB_v33_wt2g1.raw",ROOT+"SMIB_v33_gewtgcu1_gewtecu1.dyr");
        var m=assertInstanceOf(Gewtgcu1Model.class,((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice());
        m.setDriveTrain(new Gewt2mu1Model(new Gewt2mu1Data(4.61,.09,.68,1.37,.19)));
        m.setAerodynamicModel(new Gewtaru1Model(new Gewtaru1Data(19.1,2.2,26,-1.2,.047,1.16,52,97,1180)));
        m.setPitchController(new Gewtptu1Model(new Gewtptu1Data(.21,11.7,3.2,1.9,1.4,-1.2,25,-4.8,4.2,.73)));
        var f=new Fixture(c,m);parse(f,RECORD);
        if(family)Gewtgdu1Models.install(DynModelSelector.legacy().use("GEWTGDU1",DynModelSelector.Implementation.FAMILY),c.getDStabilityNet(),m,m.getWindModel().getData());
        var a=c.getDynSimuAlgorithm();a.getAclfAlgorithm().getDataCheckConfig().setAllowGenWithoutMachine(true);assertTrue(a.getAclfAlgorithm().loadflow());
        a.setSimuStepSec(1.0/240);a.setTotalSimuTimeSec(.1);a.setSimuOutputHandler(new StateMonitor());
        if(solver==1)a.setSolver(new com.interpss.dstab.algo.dynamic.DynamicSimulationSolverBase(a));
        if(solver==2)a.setSolver(new org.interpss.dstab.algo.StaggeredEulerSolver(a));
        if(fault)c.getDStabilityNet().addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",c.getDStabilityNet(),com.interpss.core.acsc.fault.SimpleFaultCode.GROUND_3P,new Complex(0,.05),null,.05,.025),"source-fault");
        return f;
    }
    static Map<String,Object> sample(Fixture f) {
        var v=new LinkedHashMap<String,Object>();var m=f.model;var w=m.getWindSource();
        v.put("source.time",w.getTime());v.put("source.wind",w.getWindSpeed());v.put("source.gust",w.getGust());v.put("source.ramp",w.getRamp());v.put("source.base",w.getInitialWindSpeed());
        v.put("P",m.getP());v.put("Q",m.getQ());v.put("output",m.getOutputObject());v.put("named",m.getNamedStates());v.put("recorder",Map.copyOf(m.getStates(null)));
        for(var bus:f.context.getDStabilityNet().getBusList()){v.put(bus.getId()+".V",bus.getVoltage());v.put(bus.getId()+".frequency",bus.getFreq());}
        double[] state=new double[m.staggeredStateCount()];m.readStaggeredState(state,0);for(int i=0;i<state.length;i++)v.put("coordinate"+i,state[i]);
        return v;
    }
    void run(int solver,boolean fault)throws Exception {
        var a=load(false,solver,fault);var b=load(true,solver,fault);
        assertTrue(a.context.getDynSimuAlgorithm().initialization());assertTrue(b.context.getDynSimuAlgorithm().initialization());
        assertFalse(b.model.getElectricalController().isTripped());assertEquals(sample(a),sample(b));
        double min=Double.POSITIVE_INFINITY;
        for(int i=0;i<24;i++){assertTrue(a.context.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.context.getDynSimuAlgorithm().solveDEqnStep(true));assertEquals(sample(a),sample(b),"endpoint "+i);min=Math.min(min,b.model.getDStabBus().getVoltageMag());}
        if(fault)assertTrue(min<.95,"disturbance must exercise voltage feedback");
        assertEquals(.1,b.model.getWindSource().getTime(),1e-12);
    }
    @Test void bothOrdinaryRuntimesKeepExactImportedFullStackTraces()throws Exception {for(int solver:new int[]{0,1})for(boolean fault:new boolean[]{false,true})run(solver,fault);}
    @Test void retainedStaggeredStackTicksSourceOncePerAcceptedEndpoint()throws Exception {run(2,true);}
    @Test void exactWrapperDataAndNativeDefaultSurviveSelection()throws Exception {
        var f=load(false,0,false);var source=f.model.getWindModel();assertEquals(13,org.interpss.fadapter.psse.dyr.DynamicModelCatalog.find("GEWTGDU1").orElseThrow().parameterCount());
        assertEquals(new Gewtgdu1Data(.02,.04,.1,.01,.09,.05),source.getData());
        var selected=Gewtgdu1Models.install(DynModelSelector.legacy().use("GEWTGDU1",DynModelSelector.Implementation.FAMILY),f.context.getDStabilityNet(),f.model,source.getData());
        assertInstanceOf(FamilyGewtgdu1.class,selected);assertSame(source.getData(),selected.getData());assertSame(selected,f.model.getWindSource());assertThrows(UnsupportedOperationException.class,f.model::getWindModel);
    }
    @Test void validNativeReimportRestoresOriginalOwnershipRoute()throws Exception {var f=load(true,0,false);parse(f,RECORD);assertInstanceOf(Gewtgdu1Model.class,f.model.getWindSource());assertSame(f.model.getWindSource(),f.model.getWindModel());}
    @Test void malformedWrapperCannotDisplaceSelectedSource()throws Exception {for(String record:List.of(RECORD.replace("106 0 1 6 0 4","106 0 1 7 0 4"),RECORD.replace(".02 .04 .1",".02 0 .1"),RECORD.replace("GEWTGDU1","UNKNOWN_WIND_SOURCE"))){var f=load(true,0,false);var owner=f.model.getWindSource();assertThrows(Exception.class,()->parse(f,record));assertSame(owner,f.model.getWindSource());}}
    @Test void distinctNetworksCannotShareSourceMemory()throws Exception {var a=load(true,0,false);var b=load(true,0,false);var left=(FamilyGewtgdu1)a.model.getWindSource();var right=(FamilyGewtgdu1)b.model.getWindSource();assertNotSame(left.getFamily(),right.getFamily());assertTrue(a.context.getDynSimuAlgorithm().initialization());assertEquals(0,right.getWindSpeed());assertTrue(left.getWindSpeed()>0);}
    @Test void observationAndRateQueriesCannotAdvanceImportedSourceClock()throws Exception {var f=load(true,0,false);assertTrue(f.context.getDynSimuAlgorithm().initialization());f.model.prepareStaggeredIntegration(1.0/240);double[] rates=new double[f.model.staggeredStateCount()];for(int i=0;i<20;i++){sample(f);f.model.evaluateStaggered(1.0/240,rates,0);}assertEquals(0,f.model.getWindSource().getTime());}
    @Test void sourceReplacementRetainsExistingStaggeredIdentityRejection()throws Exception {var f=load(true,2,false);assertTrue(f.context.getDynSimuAlgorithm().initialization());f.model.setWindModel(new Gewtgdu1Model(new Gewtgdu1Data(0,0,0,0,0,0)));assertFalse(f.model.isStaggeredAttachmentIntact());assertThrows(IllegalStateException.class,()->f.model.evaluateStaggered(1.0/240,new double[f.model.staggeredStateCount()],0));}
}
