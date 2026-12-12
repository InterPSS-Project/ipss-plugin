package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static com.interpss.dstab.controller.exc.ieee1981dc1.Ieee1981Dc1Equations.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.controller.exc.ieee1981dc1.IEEE1981DC1Exciter;
import com.interpss.dstab.controller.exc.ieeex1.Ieeex1Exciter;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.family.GenrouEquations;

/** Typed attachment on the installed Core library; Core owns block equations
 * and independent references. Map: docs/java-first-ieee1981dc1-engine-integration.md. */
class JavaFirstIeee1981Dc1EngineIntegrationTest {
    private static final String ROOT="testData/adpter/psse/v33/SMIB/";
    private static final double H=.005;
    private static double[] entered(){return new double[]{10,.15,.1,.5,8,-8,1,.8,.05,.6,2,0,4,.25};}
    private static com.interpss.simu.SimuContext load(int profile)throws Exception {
        IpssCorePlugin.init();var loader=new PSSEMultiFileLoader().setDynamicRunConfigJson(
                "{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");
        var c=loader.loadDStab(ROOT+"SMIB_v33.raw",ROOT+"SMIB_v33_genrou_ieeex1.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());var m=c.getDStabilityNet().getMachine("Bus1-mach1");
        var old=assertInstanceOf(Ieeex1Exciter.class,m.getExciter());m.getControllerList().remove(old);
        var p=entered();if(profile==2||profile==5)p[3]=0;if(profile==3||profile==5)p[1]=0;
        if(profile==4||profile==5)p[9]=0;if(profile==8)p[6]=0;if(profile==11){p[0]=40;p[4]=3;p[5]=-3;}
        var source=new DStabNetworkBuilder(c.getDStabilityNet()).addExcIeee1981Dc1("Bus1","1",p[0],p[1],p[2],p[3],p[4],p[5],p[6],p[7],p[8],p[9],p[10],p[11],p[12],p[13]);
        assertEquals(IEEE1981DC1Exciter.class,source.getClass());assertSame(source,m.getExciter());assertEquals("ESDC1A",source.getName());
        source.setTransducerTimeConstant(profile==1||profile==5?0:.03);
        if(profile==6)source.k1=-1;if(profile==7)source.k1=.5;
        if(profile==9){source.setTransducerTimeConstant(.00375);source.configureAsPsseIeeex1();source.configureIntegrationStep(.123);}
        if(profile==10){m.getParentGen().setMvaBase(200);m.setRating(200,org.interpss.numeric.datatype.Unit.UnitType.mVA,c.getDStabilityNet().getBaseKva());m.setRatedVoltage(.8*m.getRatedVoltage());m.setRa(.02);}
        c.getDynSimuAlgorithm().getAclfAlgorithm().setTolerance(1e-12);assertTrue(c.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());return c;
    }
    private static IEEE1981DC1Exciter source(com.interpss.simu.SimuContext c){return (IEEE1981DC1Exciter)c.getDStabilityNet().getMachine("Bus1-mach1").getExciter();}
    private static FamilyDStab engine(com.interpss.simu.SimuContext c,NetworkSolver.Backend backend){return new FamilyDStab(c.getDStabilityNet(),backend,H,NetworkIteration.converged(40,1e-11).withStepRollback());}
    @Test void fourteenTypedFieldsCopyToExactClassAndReceiveWithoutOldInitialization()throws Exception {
        var c=load(0);var owner=source(c);var p=entered();
        String[] getters={"Ka","Ta","Tc","Tb","Vrmax","Vrmin","Ke","Te","Kf","Tf","E1","Se_e1","E2","Se_e2"};
        for(int k=0;k<14;k++)assertEquals(p[k],((Number)owner.getData().getClass().getMethod("get"+getters[k]).invoke(owner.getData())).doubleValue());
        var e=engine(c,NetworkSolver.Backend.SPARSE);var f=e.family("IEEE1981DC1");assertEquals(1,f.size());assertEquals(5,f.layout().stateCount());assertEquals(6,f.layout().recordingChannels().size());
        int[] columns={KA,TA0,TC,TB0,VRMAX0,VRMIN0,KE,TE0,KF,TF0,E1,SE1,E2,SE2};for(int k=0;k<14;k++)assertEquals(p[k],f.store().p[columns[k]][0]);
        var initial=e.sample();e.run(H,.2,s->initial.forEach((key,value)->assertEquals(value,s.get(key),1e-7,key)));
        assertEquals(0,owner.getRefPoint());assertEquals(39.35,owner.ka);assertEquals(.03,owner.tr);
    }
    @Test void twelveDeclaredProfilesHaveMovingFaultsBackendAgreementAndExactReplay()throws Exception {
        for(int profile=0;profile<12;profile++) {
            var a=engine(load(profile),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            var b=engine(load(profile),NetworkSolver.Backend.DENSE).busFault("Bus1",new Complex(0,.2),.05,.05);
            a.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=a.sample().get("Bus1-mach1.efd"),movement=0;
            for(int k=0;k<100;k++) {
                a.step(H);b.step(H);var expected=b.sample();var sample=a.sample();sample.forEach((key,value)->assertEquals(expected.get(key),value,1e-10,key));
                sample.values().forEach(value->assertTrue(Double.isFinite(value)));trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.efd")-initial));
            }
            assertTrue(movement>1e-5,"Moving profile "+profile);a.restore();for(var expected:trace){a.step(H);assertEquals(expected,a.sample());}
        }
    }
    @Test void installedGraphUsesNormalizedVoltageAndSingleFieldBoundaryOnUnequalBases()throws Exception {
        var e=engine(load(10),NetworkSolver.Backend.SPARSE).busFault("Bus1",new Complex(0,.2),.05,.05);var f=e.family("IEEE1981DC1");var m=e.family("GENROU");boolean distinct=false;
        for(int k=0;k<100;k++) {
            e.step(H);assertEquals(m.output(0,GenrouEquations.Y_VT),f.inputValue(0,EC));assertEquals(0,f.inputValue(0,VS));
            assertEquals(e.sample().get("Bus1-mach1.efd"),f.output(0,EFD));distinct|=Math.abs(f.inputValue(0,EC)-m.output(0,GenrouEquations.Y_VBUS))>.01;
        }
        assertTrue(distinct);
    }
    @Test void referenceDataConfigurationAndRecordingDoNotAlterAttachedRows()throws Exception {
        var c=load(9);var e=engine(c,NetworkSolver.Backend.SPARSE);var baseline=engine(load(9),NetworkSolver.Backend.SPARSE);var owner=source(c);
        assertEquals(.005,e.family("IEEE1981DC1").store().p[TR][0]);owner.setRefPoint(99);owner.configureIntegrationStep(1,100);owner.getData().setKa(999);owner.k1=999;owner.tr=999;
        var monitor=new com.interpss.dstab.cache.StateMonitor();monitor.addControllerMonitor("Bus1-mach1",ControllerRecording.Role.EXCITER);assertEquals(6,monitor.prepareControllerMonitoring(e,64).channels().size());
        for(int k=0;k<20;k++){e.step(H);baseline.step(H);var before=e.sample();monitor.recordControllers();monitor.recordControllers();assertEquals(before,e.sample());assertEquals(baseline.sample(),e.sample());}
        assertEquals(baseline.networkSolves(),e.networkSolves());
    }
    @Test void invalidEnteredTimeAndInsufficientClassicRailsRejectAtTheirOwnBoundaries()throws Exception {
        var bad=load(0);source(bad).getData().setTe(0);assertThrows(IllegalArgumentException.class,()->engine(bad,NetworkSolver.Backend.SPARSE));
        var narrow=load(0);source(narrow).getData().setVrmax(.1);assertThrows(IllegalStateException.class,()->engine(narrow,NetworkSolver.Backend.SPARSE));
    }
}
