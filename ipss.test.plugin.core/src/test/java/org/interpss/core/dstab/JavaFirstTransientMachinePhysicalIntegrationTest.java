package org.interpss.core.dstab;
import org.interpss.test.DynamicTestSettings;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.dyr.DynamicModelCatalog;
import org.interpss.core.dstab.reference.GensalNativeReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.interpss.dstab.*;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.exc.sexs.SexsData;
import com.interpss.dstab.engine.*;
import com.interpss.dstab.mach.*;
import com.interpss.dstab.mach.impl.*;
import com.interpss.dstab.mach.ieeevc.*;
import com.interpss.dstab.mach.model.*;
import com.interpss.dstab.mach.family.TransientMachinePhysicalEquations;
import com.interpss.dstab.common.DStabOutSymbol;
import com.interpss.simu.SimuContext;
import org.interpss.numeric.datatype.Unit.UnitType;

/** Actual artifact/import/API delivery only; strict equation integration remains in Core. */
class JavaFirstTransientMachinePhysicalIntegrationTest {
    static final String MIXED_RAW="testData/IEEE9Bus/ieee9.raw",MIXED_DYR="testData/IEEE9Bus/ieee9_dyn_onlyGen.dyr",SMIB="testData/adpter/psse/v33/SMIB/";
    static final double H=.0025;
    static final NetworkIteration POLICY=NetworkIteration.converged(80,1e-11).withStepRollback();
    @TempDir Path temporary;
    record Loaded(PSSEMultiFileLoader loader,SimuContext context) { }
    static PSSEMultiFileLoader loader(){return new PSSEMultiFileLoader().setAutoDiscoverCasePreparationFiles(false).setDynamicRunConfigJson("{\"activeStaticLoadModel\":\"CONST_Z\",\"reactiveStaticLoadModel\":\"CONST_Z\"}");}
    static Loaded load(String raw,String dyr)throws Exception{IpssCorePlugin.init();var loader=loader();var c=loader.loadDStab(raw,dyr);assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());return new Loaded(loader,c);}
    static void loadflow(Loaded loaded)throws Exception{var lf=loaded.context.getDynSimuAlgorithm().getAclfAlgorithm();lf.setTolerance(1e-12);assertTrue(lf.loadflow());}
    static FamilyDStab prepare(Loaded loaded,NetworkSolver.Backend backend)throws Exception{loadflow(loaded);return loaded.loader.prepareFamilyDStab(loaded.context,backend,H,POLICY).engine();}
    static double[] sourcePoint(Machine m){return new double[]{m.getAngle(),m.getSpeed(),m.getPm(),m.getPe(),m.getEfd(),m.getMachData().getXd(),m.getMachData().getIMultiFactor(),m.getMachData().getZMultiFactor()};}

    @Test void originalSchemasRetainActualNamedMachineIdentity()throws Exception{
        var salient=load(SMIB+"SMIB_v33.raw",SMIB+"SMIB_v33_gensal.dyr");assertEquals(IeeeVcSalientPoleMachine.class,salient.context.getDStabilityNet().getMachine("Bus1-mach1").getClass());
        var gentra=load(SMIB+"SMIB_v33_gentra.raw",SMIB+"SMIB_v33_gentra.dyr");var g=assertInstanceOf(GentraMachine.class,gentra.context.getDStabilityNet().getMachine("Bus1-mach1"));assertEquals(.2,g.getGentraData().accelerationFactor());assertEquals(.08,g.getSe100());assertEquals(.32,g.getSe120());assertEquals(g.getGentraData().s1(),g.getSe100());assertEquals(g.getGentraData().s12(),g.getSe120());
        var profile=GensalNativeReference.profiles().stream().filter(p->p.name().equals("exponential-flat-coarse")).findFirst().orElseThrow();assertTrue(profile.input().contains("GENSAE"));Path raw=temporary.resolve("existing-exponential.raw"),dyr=temporary.resolve("existing-exponential.dyr");Files.writeString(raw,profile.network());Files.writeString(dyr,profile.input());var exponential=load(raw.toString(),dyr.toString());assertEquals(GensaeMachine.class,exponential.context.getDStabilityNet().getMachine("Bus1-mach1").getClass());
        assertEquals(12,DynamicModelCatalog.find("GENSAL").orElseThrow().parameterCount());assertEquals(12,DynamicModelCatalog.find("GENSAE").orElseThrow().parameterCount());assertEquals(9,DynamicModelCatalog.find("GENTRA").orElseThrow().parameterCount());assertTrue(DynamicModelCatalog.find("EQ1").isEmpty());assertTrue(DynamicModelCatalog.find("EQ1ED1").isEmpty());
    }
    @Test void originalMixedNativeCaseMovesThroughActualCoreAndReplays()throws Exception{
        var a=load(MIXED_RAW,MIXED_DYR);var b=load(MIXED_RAW,MIXED_DYR);loadflow(a);loadflow(b);var n=a.context.getDStabilityNet();assertEquals(IeeeVcSalientPoleMachine.class,n.getMachine("Bus1-mach1").getClass());assertEquals(IeeeVcRoundRotorMachine.class,n.getMachine("Bus2-mach1").getClass());double[] before=sourcePoint(n.getMachine("Bus1-mach1"));var e=a.loader.prepareFamilyDStab(a.context,NetworkSolver.Backend.SPARSE,H,POLICY).engine();var dense=b.loader.prepareFamilyDStab(b.context,NetworkSolver.Backend.DENSE,H,POLICY).engine();assertArrayEquals(before,sourcePoint(n.getMachine("Bus1-mach1")));assertEquals(1,e.family("IEEEVC_SALIENT").size());assertEquals(2,e.family("IEEEVC_GENROU").size());
        for(var bus:n.getBusList())for(var gen:bus.getContributeGenList())if(gen.getDynamicGenDevice() instanceof Machine m){m.setSpeed(9);m.setAngle(99);m.setPm(Double.NaN);m.setPe(Double.NaN);m.setEfd(Double.NaN);m.getMachData().setXd(Double.NaN);m.getMachData().setIMultiFactor(123);m.getMachData().setZMultiFactor(456);}
        for(var engine:List.of(e,dense))engine.busFault("Bus5",new Complex(0,.2),.1,.05);e.checkpoint();var trace=new ArrayList<Map<String,Double>>();double initial=e.sample().get("Bus1-mach1.angle"),movement=0;for(int k=0;k<160;k++){e.step(H);dense.step(H);var sample=e.sample();for(var point:sample.entrySet()){assertTrue(Double.isFinite(point.getValue()));assertEquals(point.getValue(),dense.sample().get(point.getKey()),1e-10,point.getKey());}trace.add(sample);movement=Math.max(movement,Math.abs(sample.get("Bus1-mach1.angle")-initial));}assertTrue(movement>1e-6);e.restore();for(var point:trace){e.step(H);assertEquals(point,e.sample());}
    }
    static void genericSalient(com.interpss.dstab.BaseDStabNetwork<?,?> n,String bus)throws Exception{var m=(SalientPoleMachine)DStabObjectFactory.createMachine(bus+"-mach1","generic API salient",MachineModelType.EQ11_SALIENT_POLE,n,bus,"1");m.setRating(100,UnitType.mVA,n.getBaseKva());m.setRatedVoltage(n.getDStabBus(bus).getBaseVoltage());m.setH(4);m.setD(6);m.setRa(.025);var d=m.getMachData();d.setXd(1.5);d.setXq(1.25);d.setXl(.1);d.setXd1(.3);d.setTd01(5);d.setXd11(.2);d.setXq11(.2);d.setTd011(.05);d.setTq011(.07);d.setSe100(0);d.setSe120(0);d.setSliner(.8);}
    /** API construction declares matching source impedance before any solve. */
    static void matchingSource(Machine m){var d=m.getMachData();double x=switch(m.getMachType()){case EQ1_MODEL,EQ1_ED1_MODEL->d.getXd1();case EQ11_SALIENT_POLE->d.getXd11();default->throw new IllegalArgumentException("Unexpected API machine kind");};double bus=m.getDStabBus().getBaseVoltage(),rated=m.getRatedVoltage(),zMult=rated*rated/bus/bus/m.getParentGen().getMvaBase()*m.getDStabBus().getNetwork().getBaseMva();var source=m.getMachType()==MachineModelType.EQ11_SALIENT_POLE?new Complex(m.getRa(),x):new Complex(1./zMult,0).divide(m.getYgen());m.getParentGen().setSourceZ(source);m.getParentGen().setPosGenZ(source);}
    static void commonControllers(DStabNetworkBuilder builder,String bus){var data=new SexsData();data.setTaOverTb(.1);data.setTb(10);data.setK(100);data.setTe(.05);data.setEmin(-5);data.setEmax(5);assertNotNull(builder.addExcSexs(bus,"1",data));assertNotNull(builder.addGovTgov1(bus,"1",.05,.2,3,0,.1,.5,0));}
    @Test void programmaticSixIdentityBatchUsesSharedColdPortsAndRecording()throws Exception{
        String[][] families={{"EQ1","EQ1ED1"},{"GENTRA","SALIENT"},{"IEEEVC_SALIENT","GENSAE"}};
        for(int group=0;group<3;group++){var loaded=load(MIXED_RAW,MIXED_DYR);var n=loaded.context.getDStabilityNet();var builder=new DStabNetworkBuilder(n);double kv2=n.getDStabBus("Bus2").getBaseVoltage()/1000,kv3=n.getDStabBus("Bus3").getBaseVoltage()/1000;
            if(group==0){assertNotNull(builder.addEq1("Bus2","1",100,kv2,5,4,1.2,1.5,1.25,.3,.1,0,0));assertNotNull(builder.addEq1Ed1("Bus3","1",100,kv3,5,.6,4,1.2,1.5,1.25,.3,.4,.1,0,0));assertEquals(Eq1MachineImpl.class,n.getMachine("Bus2-mach1").getClass());assertEquals(Eq1Ed1MachineImpl.class,n.getMachine("Bus3-mach1").getClass());}
            else if(group==1){assertNotNull(builder.addGentra("Bus2","1",100,kv2,new GentraData(5,4,1.2,1.5,1.25,.3,0,0,.2)));genericSalient(n,"Bus3");assertEquals(GentraMachine.class,n.getMachine("Bus2-mach1").getClass());assertEquals(SalientPoleMachineImpl.class,n.getMachine("Bus3-mach1").getClass());}
            else {assertNotNull(builder.addGensal("Bus2","1",100,kv2,5,.05,.07,4,1.2,1.5,1.25,.3,.2,.1,0,0));assertNotNull(builder.addGensae("Bus3","1",100,kv3,5,.05,.07,4,1.2,1.5,1.25,.3,.2,.1,10,40));assertEquals(IeeeVcSalientPoleMachine.class,n.getMachine("Bus2-mach1").getClass());assertEquals(GensaeMachine.class,n.getMachine("Bus3-mach1").getClass());}
            matchingSource(n.getMachine("Bus2-mach1"));matchingSource(n.getMachine("Bus3-mach1"));commonControllers(builder,"Bus2");commonControllers(builder,"Bus3");var declared2=n.getMachine("Bus2-mach1").getParentGen().getSourceZ();var declared3=n.getMachine("Bus3-mach1").getParentGen().getSourceZ();var e=prepare(loaded,NetworkSolver.Backend.SPARSE);assertEquals(declared2,n.getMachine("Bus2-mach1").getParentGen().getSourceZ());assertEquals(declared3,n.getMachine("Bus3-mach1").getParentGen().getSourceZ());var before=e.sample();for(String family:families[group]){var f=e.family(family);int row=f.size()-1;var law=assertInstanceOf(TransientMachinePhysicalEquations.class,f.equations());var ports=law.ports(f);assertEquals(PhysicalMachinePorts.Bank.STATE,ports.require(PhysicalMachinePorts.Signal.SPEED).bank());assertEquals("PM",ports.require(PhysicalMachinePorts.Command.MECHANICAL_POWER));assertEquals("EFD",ports.require(PhysicalMachinePorts.Command.FIELD_VOLTAGE));assertEquals(1,f.state(row,1));assertTrue(Double.isFinite(f.inputValue(row,f.layout().inputIndex("EFD"))));}
            var recorder=e.prepareControllerRecording(2,ControllerRecording.Selection.channels("Bus2-mach1",ControllerRecording.Role.GOVERNOR,DStabOutSymbol.OUT_SYMBOL_GOV_PM),ControllerRecording.Selection.all("Bus2-mach1",ControllerRecording.Role.EXCITER));assertFalse(recorder.channels().isEmpty());recorder.record();recorder.record();for(int c=0;c<recorder.channels().size();c++)assertEquals(recorder.value(c,0),recorder.value(c,1));assertEquals(before,e.sample());
        }
    }
    @Test void originalSaturatedGentraImportIsAnExplicitSelectedOwnerNegative()throws Exception{var loaded=load(SMIB+"SMIB_v33_gentra.raw",SMIB+"SMIB_v33_gentra.dyr");var m=assertInstanceOf(GentraMachine.class,loaded.context.getDStabilityNet().getMachine("Bus1-mach1"));var data=m.getGentraData();loadflow(loaded);assertThrows(IllegalArgumentException.class,()->loaded.loader.prepareFamilyDStab(loaded.context,NetworkSolver.Backend.SPARSE,H,POLICY));assertSame(data,m.getGentraData());assertEquals(.08,m.getSe100());assertEquals(.32,m.getSe120());}
    @Test void everyNumericalOwnerResolvesToTheExpectedActualCoreJar()throws Exception{var origin=FamilyDStab.class.getProtectionDomain().getCodeSource().getLocation();Path jar=Path.of(origin.toURI());assertTrue(Files.isRegularFile(jar));assertTrue(jar.toString().endsWith(".jar"));for(String name:List.of("com.interpss.dstab.engine.SynchronousMachines","com.interpss.dstab.engine.TransientMachineOwners","com.interpss.dstab.engine.PhysicalMachinePorts","com.interpss.dstab.engine.ControllerRecording","com.interpss.dstab.mach.family.TransientMachinePhysicalEquations","com.interpss.dstab.mach.family.SynchronousTerminalObservation","com.interpss.dstab.mach.family.Eq1Equations","com.interpss.dstab.mach.family.TwoAxisEquations","com.interpss.dstab.mach.family.SalientPoleEquations","com.interpss.dstab.mach.family.IeeeVcSalientEquations","com.interpss.dstab.mach.family.GensaeEquations","com.interpss.dstab.controller.equation.ModelFamily","com.interpss.dstab.controller.equation.FamilyGraph","com.interpss.dstab.controller.equation.ModifiedEulerScheme"))assertEquals(origin,Class.forName(name).getProtectionDomain().getCodeSource().getLocation(),name);String expected=DynamicTestSettings.CONFIG.string("ipss.qualification.expectedCoreSha");if(expected!=null)assertEquals(expected,HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jar))));}
}
