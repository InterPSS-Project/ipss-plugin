package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.core.dstab.reference.ReferenceLoadModel;
import org.interpss.fadapter.psse.PsseFamilyDStabFactory;
import org.interpss.fadapter.psse.dyr.DynamicModelImportStatus;
import org.junit.jupiter.api.Test;
import org.interpss.numeric.datatype.Unit.UnitType;

import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.controller.auxiliary.AuxiliarySourceReferenceEquations;
import com.interpss.dstab.controller.auxiliary.PreparedLcfb1PublicationEquations;
import com.interpss.dstab.controller.auxiliary.RetainedMachineObservationEquations;
import com.interpss.dstab.controller.equation.ModelFamily;
import com.interpss.dstab.controller.equation.PureProjectedControllerEquations;
import com.interpss.dstab.controller.gov.lcfb1.Lcfb1PrefController;
import com.interpss.dstab.controller.gov.tgov1.PsseTGov1SteamTurGovernor;
import com.interpss.dstab.controller.gov.tgov1.Tgov1Equations;
import com.interpss.dstab.engine.FamilyDStab;
import com.interpss.dstab.engine.NetworkIteration;
import com.interpss.dstab.engine.NetworkSolver;
import com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine;

/** Public parsed physical-engine consumer; no native trajectory comparison.
 * Uses the original CONST_Z fixture and its declared interval/fault unchanged. */
class ParsedTgov1LcfbPhysicalConsumerTest {
    private static final double H=.0005;
    private static final int SAVE=40,END=240;
    private static final Path CASE=Path.of("testData","adpter","psse","v33","SMIB");
    private static final String RAW="SMIB_v33.raw",DYR="SMIB_v33_genrou_tgov1_lcfb1.dyr";

    private static String hash(Path path)throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)));
    }
    /** Public, value-only native observations. No init/output/current getter is called. */
    private static List<Long> sourcePoint(IeeeVcRoundRotorMachine machine,
            PsseTGov1SteamTurGovernor governor,Lcfb1PrefController auxiliary) {
        var result=new ArrayList<Long>();
        for(double value:new double[]{machine.getAngle(),machine.getSpeed(),machine.getPm(),machine.getPe(),
                governor.getRefPoint(),auxiliary.getSensedPower(),auxiliary.getPowerSetpoint(),auxiliary.getReferenceBias()})
            result.add(Double.doubleToRawLongBits(value));
        return List.copyOf(result);
    }
    private static List<Double> governorCard(PsseTGov1SteamTurGovernor governor) {
        var d=governor.getData();return List.of(d.getR(),d.getT1(),d.getT2(),d.getT3(),d.getvMax(),d.getvMin(),d.getDt(),d.getDbH(),d.getDbL(),d.getTrate(),governor.k);
    }
    private static List<ModelFamily<?>> rows(FamilyDStab engine) {
        return List.of(engine.family("IEEEVC_GENROU"),engine.family("IEEEVC_GENCLS"),engine.family("TGOV1"),
                engine.family("MACHINE_AUXILIARY_LCFB1_0"),engine.family("MACHINE_AUXILIARY_NATIVE_REFERENCE"),
                engine.family("MACHINE_AUXILIARY_RETAINED_MACHINE"));
    }
    /** Public checkpoint coordinates only, not transient RHS/bounds/start workspace. */
    private static List<Long> persistentPoint(FamilyDStab engine) {
        var values=new ArrayList<Long>();values.add(Double.doubleToRawLongBits(engine.time()));
        for(var family:rows(engine)){
            var s=family.store();values.add((long)family.size());
            for(var bank:new double[][][]{s.u,s.x,s.x0,s.f0,s.y,s.d,s.u0,s.uPred}){
                if(bank==null){values.add(Long.MIN_VALUE);continue;}
                values.add((long)bank.length);
                for(var column:bank){if(column==null){values.add(Long.MIN_VALUE);continue;}for(int row=0;row<family.size();row++)values.add(Double.doubleToRawLongBits(column[row]));}
            }
            for(int row=0;row<family.size();row++){values.add(Double.doubleToRawLongBits(s.t[row]));values.add(family.stepPending(row)?1L:0L);}
            if(s.u0Valid!=null)for(int row=0;row<family.size();row++)values.add(s.u0Valid[row]?1L:0L);
        }
        return List.copyOf(values);
    }
    /** Ordinary parameter columns are fixed after receiving, not publicly rewound. */
    private static List<Long> parameters(FamilyDStab engine) {
        var values=new ArrayList<Long>();for(var family:rows(engine))for(var column:family.store().p)
            for(int row=0;row<family.size();row++)values.add(Double.doubleToRawLongBits(column[row]));return List.copyOf(values);
    }
    private static void finite(FamilyDStab engine) {
        for(var family:rows(engine))for(int row=0;row<family.size();row++){
            assertFalse(family.stepPending(row));assertTrue(Double.isFinite(family.store().t[row]));
            for(int k=0;k<family.layout().stateCount();k++)assertTrue(Double.isFinite(family.state(row,k)),family.name()+" state");
            for(int k=0;k<family.layout().discreteCount();k++)assertTrue(Double.isFinite(family.discrete(row,k)),family.name()+" history");
            for(int k=0;k<family.layout().outputCount();k++)assertTrue(Double.isFinite(family.output(row,k)),family.name()+" output");
        }
        assertTrue(engine.sample().values().stream().allMatch(Double::isFinite));
    }
    private static double stateMotion(ModelFamily<?> family,double[] initial) {
        double maximum=0;for(int k=0;k<initial.length;k++)maximum=Math.max(maximum,Math.abs(family.state(0,k)-initial[k]));return maximum;
    }
    private static double[] states(ModelFamily<?> family) {
        double[] result=new double[family.layout().stateCount()];for(int k=0;k<result.length;k++)result[k]=family.state(0,k);return result;
    }
    private static double command(ModelFamily<?> auxiliary,PsseTGov1SteamTurGovernor source,double inverseRating) {
        double baseline=auxiliary.discrete(0,PreparedLcfb1PublicationEquations.BASE_REFERENCE);
        double bias=auxiliary.output(0,auxiliary.layout().outputIndex("BIAS"));
        return (baseline*inverseRating)*source.getData().getR()+bias;
    }

    @Test void originalParsedTgov1LcfbReceivesMovesThroughItsFaultAndReplaysAcceptedCheckpoint()throws Exception {
        IpssCorePlugin.init();String rawHash=hash(CASE.resolve(RAW)),dyrHash=hash(CASE.resolve(DYR));
        var loader=ReferenceLoadModel.constantImpedanceLoader();var context=loader.loadDStab(CASE.resolve(RAW).toString(),CASE.resolve(DYR).toString());
        BaseDStabNetwork<?,?> network=context.getDStabilityNet();var report=loader.getLastDynamicImportReport();
        assertTrue(report.isStrictlyComplete());assertEquals(4,report.count(DynamicModelImportStatus.ATTACHED));
        var machine=assertInstanceOf(IeeeVcRoundRotorMachine.class,network.getMachine("Bus1-mach1"));assertEquals(IeeeVcRoundRotorMachine.class,machine.getClass());
        assertInstanceOf(com.interpss.dstab.mach.ieeevc.IeeeVcEConstMachine.class,network.getMachine("Bus2-mach1"));
        var sourceGovernor=assertInstanceOf(PsseTGov1SteamTurGovernor.class,machine.getGovernor());assertEquals(PsseTGov1SteamTurGovernor.class,sourceGovernor.getClass());
        var attached=machine.getDStabBus().getDynamicBusDeviceList();assertEquals(1,attached.size());
        var sourceAuxiliary=assertInstanceOf(Lcfb1PrefController.class,attached.getFirst());assertSame(machine,sourceAuxiliary.getMachine());assertSame(sourceGovernor,sourceAuxiliary.getGovernor());
        var lf=context.getDynSimuAlgorithm().getAclfAlgorithm();double tolerance=lf.getTolerance();assertTrue(lf.loadflow());
        double machineMva=machine.getRating(UnitType.mVA,network.getBaseKva());
        double terminalBaseline=machine.getParentGen().getGen().getReal()*network.getBaseKva()/1000.0/machineMva;
        double rate=sourceGovernor.getData().getTrate();double inverseRating=1.0/(rate>1e-9&&machineMva>1e-9?rate/machineMva:1.0);
        var sourceBefore=sourcePoint(machine,sourceGovernor,sourceAuxiliary);var cardBefore=governorCard(sourceGovernor);var auxiliaryCard=sourceAuxiliary.getData();
        var prepared=PsseFamilyDStabFactory.prepare(network,NetworkSolver.Backend.SPARSE,H,NetworkIteration.converged(80,1e-11).withStepRollback(),List.of());
        assertTrue(prepared.governorPolicyReport().isEmpty());var engine=prepared.engine();assertEquals(sourceBefore,sourcePoint(machine,sourceGovernor,sourceAuxiliary));
        assertTrue(engine.initialNetworkBalance().powerChecked());assertTrue(engine.initialNetworkBalance().balanced());assertTrue(engine.settledInitialNetworkBalance().balanced());
        assertEquals(tolerance,engine.initialPowerTolerance().tolerancePu(),0);assertEquals(tolerance,engine.settledInitialNetworkBalance().powerTolerancePu(),0);assertEquals(0,engine.time(),0);
        engine.busFault("Bus1",new Complex(0,.2),.05,.05);
        var fixedParameters=parameters(engine);
        var governor=engine.family("TGOV1");var auxiliary=engine.family("MACHINE_AUXILIARY_LCFB1_0");var reference=engine.family("MACHINE_AUXILIARY_NATIVE_REFERENCE");var retained=engine.family("MACHINE_AUXILIARY_RETAINED_MACHINE");
        assertEquals(1,governor.size());assertEquals(1,auxiliary.size());assertEquals(1,reference.size());assertEquals(1,retained.size());
        assertTrue(PureProjectedControllerEquations.owns(Tgov1Equations.INSTANCE,governor.equations()));assertInstanceOf(PreparedLcfb1PublicationEquations.class,auxiliary.equations());
        assertInstanceOf(AuxiliarySourceReferenceEquations.class,reference.equations());assertSame(RetainedMachineObservationEquations.INSTANCE,retained.equations());
        assertEquals(1,auxiliary.discrete(0,PreparedLcfb1PublicationEquations.REFERENCE_PENDING),0);assertEquals(terminalBaseline,auxiliary.discrete(0,PreparedLcfb1PublicationEquations.BASE_REFERENCE),0);
        assertEquals(0,auxiliary.output(0,auxiliary.layout().outputIndex("BIAS")),0);
        assertEquals(governor.store().p[Tgov1Equations.VREF][0],governor.inputValue(0,Tgov1Equations.REFERENCE),0,"Cold target inverse is preserved before pending consumption");
        double[] initialAuxiliary=states(auxiliary),initialGovernor=states(governor);double auxiliaryMotion=0,governorMotion=0,biasMotion=0;
        var trace=new ArrayList<Map<String,Double>>();var history=new ArrayList<List<Long>>();List<Long> saved=null;Map<String,Double> savedSample=null;
        for(int tick=1;tick<=END;tick++){
            engine.step(H);assertEquals(tick*H,engine.time(),0);finite(engine);
            assertEquals(0,auxiliary.discrete(0,PreparedLcfb1PublicationEquations.REFERENCE_PENDING),0);
            double expected=command(auxiliary,sourceGovernor,inverseRating);assertEquals(expected,reference.output(0,reference.layout().outputIndex("VALUE")),0);assertEquals(expected,governor.inputValue(0,Tgov1Equations.REFERENCE),0);
            auxiliaryMotion=Math.max(auxiliaryMotion,stateMotion(auxiliary,initialAuxiliary));governorMotion=Math.max(governorMotion,stateMotion(governor,initialGovernor));biasMotion=Math.max(biasMotion,Math.abs(auxiliary.output(0,auxiliary.layout().outputIndex("BIAS"))));
            if(tick==SAVE){engine.checkpoint();saved=persistentPoint(engine);savedSample=Map.copyOf(engine.sample());}
            if(tick>SAVE){trace.add(Map.copyOf(engine.sample()));history.add(persistentPoint(engine));}
        }
        assertTrue(auxiliaryMotion>1e-9,"A genuine LCFB coordinate must move");assertTrue(governorMotion>1e-9,"A genuine TGOV1 coordinate must move");assertTrue(biasMotion>1e-9,"The fault must exercise an actual LCFB bias command");
        assertEquals(sourceBefore,sourcePoint(machine,sourceGovernor,sourceAuxiliary));assertEquals(cardBefore,governorCard(sourceGovernor));assertEquals(auxiliaryCard,sourceAuxiliary.getData());
        engine.restore();assertEquals(saved,persistentPoint(engine));assertEquals(savedSample,engine.sample());assertEquals(fixedParameters,parameters(engine),"Fixed parameters were never changed; public restore does not promise to rewind them");
        for(int tick=SAVE+1;tick<=END;tick++){engine.step(H);finite(engine);assertEquals(trace.get(tick-SAVE-1),engine.sample());assertEquals(history.get(tick-SAVE-1),persistentPoint(engine));}
        assertEquals(sourceBefore,sourcePoint(machine,sourceGovernor,sourceAuxiliary));assertEquals(cardBefore,governorCard(sourceGovernor));assertEquals(auxiliaryCard,sourceAuxiliary.getData());
        assertEquals(fixedParameters,parameters(engine));assertEquals(rawHash,hash(CASE.resolve(RAW)));assertEquals(dyrHash,hash(CASE.resolve(DYR)));
    }
}
