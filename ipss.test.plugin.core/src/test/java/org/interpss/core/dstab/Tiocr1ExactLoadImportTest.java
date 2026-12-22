package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.dstab.algo.StaggeredEulerSolver;
import org.interpss.fadapter.psse.*;
import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.algo.dynamic.*;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.relay.model.Tiocr1RelayModel;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Native records select exact identities; typed wildcards must not leak into import. */
public class Tiocr1ExactLoadImportTest {
    @TempDir Path directory;
    private static final Path ROOT=Path.of("testData/adpter/psse/v33/HspModels");

    @ParameterizedTest @CsvSource({"*,false","*,true","#,false","#,true"})
    void importedSymbolShedsOnlyItsOwnPowerDuringFault(String id,boolean staggered)throws Exception {
        IpssCorePlugin.init();
        // Keep the public case's 100 MW / 50 Mvar total, split between unequal loads.
        Path raw=directory.resolve("network.raw"),dyr=directory.resolve("dynamic.dyr");
        Files.writeString(raw,Files.readString(ROOT.resolve("network.raw")).replace(
                "2,'1',1,1,1,100.000,50.000",
                "2,'1',1,1,1,60,35,0,0,0,0,1,1,0\n2,'"+id+"',1,1,1,40,15"));
        Files.writeString(dyr,Files.readString(ROOT.resolve("tiocr1-load-only.dyr"))
                .replace("1 1 2 '1'","1 1 2 '"+id+"'"));
        var loader=new PSSEMultiFileLoader();
        var context=loader.loadDStab(raw.toString(),dyr.toString());
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        var net=context.getDStabilityNet();
        var host=net.getDStabBus("Bus2");
        assertEquals(2,host.getContributeLoadList().size());
        var relay=net.getDStabBus("Bus1").getDynamicBusDeviceList().stream()
                .filter(Tiocr1RelayModel.class::isInstance).map(Tiocr1RelayModel.class::cast).findFirst().orElseThrow();
        var algorithm=context.getDynSimuAlgorithm();
        assertTrue(algorithm.getAclfAlgorithm().loadflow());
        net.setStaticLoadIncludedInYMatrix(true);
        algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);
        algorithm.setSimuStepSec(.0005);
        algorithm.setTotalSimuTimeSec(.12);
        algorithm.setSimuOutputHandler(new StateMonitor());
        if(staggered)algorithm.setSolver(new StaggeredEulerSolver(algorithm));
        net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus1",net,SimpleFaultCode.GROUND_3P,
                new Complex(0,.2),null,.05,.05),"Fault");
        assertTrue(algorithm.initialization());
        int row=host.getSortNumber();
        var before=net.getYMatrix().getA(row,row);
        assertEquals(0,relay.getNetworkActionVersion());
        assertTrue(algorithm.performSimulation());
        assertTrue(relay.isOperated());
        assertEquals(1,relay.getNetworkActionVersion());
        assertTrue(net.getBranchList().stream().allMatch(b->b.isActive()));

        // On a 100 MVA base the 10% trip removes 4 MW and 1.5 Mvar at the initial voltage.
        var removedY=before.subtract(net.getYMatrix().getA(row,row));
        var removedPower=removedY.conjugate().multiply(host.getInitVoltMag()*host.getInitVoltMag());
        assertEquals(.04,removedPower.getReal(),1e-12);
        assertEquals(.015,removedPower.getImaginary(),1e-12);
    }
    @ParameterizedTest @CsvSource({"*,false","*,true","#,false","#,true"})
    void symbolicTargetsRequireAnExistingExactIdentity(String id,boolean literalExists)throws Exception {
        var context=base();var net=context.getDStabilityNet();
        if(literalExists)net.getDStabBus("Bus2").getContributeLoad("1").setId(id);
        int before=net.getBusList().stream().mapToInt(b->b.getDynamicBusDeviceList().size()).sum();
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setIgnoreMissingHosts(false).setStrictImport(true);
        Path input=directory.resolve("relay.dyr");Files.writeString(input,record(2,id));
        if(literalExists) {
            parser.parseDynFile(input.toString());
            assertTrue(parser.getLastImportReport().isStrictlyComplete());
            assertEquals(before+2,net.getBusList().stream().mapToInt(b->b.getDynamicBusDeviceList().size()).sum());
            return;
        }
        assertThrows(Exception.class,()->parser.parseDynFile(input.toString()));
        assertFalse(parser.getLastImportReport().isStrictlyComplete());
        assertTrue(parser.getLastImportReport().failures().getFirst().message().contains("does not expand wildcard load IDs"));
        assertEquals(before,net.getBusList().stream().mapToInt(b->b.getDynamicBusDeviceList().size()).sum());
    }
    @ParameterizedTest @CsvSource({"2,1","0,*","0,#"})
    void exactAndNoLoadActionsRemainSupported(int bus,String id)throws Exception {
        var context=base();var net=context.getDStabilityNet();
        var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setIgnoreMissingHosts(false).setStrictImport(true);
        Path input=directory.resolve("relay.dyr");Files.writeString(input,record(bus,id));parser.parseDynFile(input.toString());
        assertTrue(parser.getLastImportReport().isStrictlyComplete());
        assertEquals(1,net.getBusList().stream().flatMap(b->b.getDynamicBusDeviceList().stream()).filter(com.interpss.dstab.relay.model.Tiocr1RelayModel.class::isInstance).count());
    }
    @ParameterizedTest @org.junit.jupiter.params.provider.ValueSource(strings={"*","#"})
    void typedWildcardRemainsAnExplicitApplicationChoice(String id)throws Exception {
        var context=base();var net=context.getDStabilityNet();assertTrue(context.getDynSimuAlgorithm().getAclfAlgorithm().loadflow());
        var host=net.getDStabBus("Bus2");var branch=net.getBranchList().getFirst();
        var curve=new com.interpss.dstab.relay.model.Tiocr1Data(new double[]{.4,.1,1.1,.04,1.5,.03,2,.02,3,.01,5,.005,.01,.1});
        var relay=new com.interpss.dstab.relay.model.Tiocr1RelayModel(branch,true,1,true,host,id,new com.interpss.core.aclf.AclfBranch[3],curve);
        assertTrue(relay.initStates(relay.getDStabBus()));
    }
    private com.interpss.simu.SimuContext base()throws Exception {
        IpssCorePlugin.init();Path dynamic=directory.resolve("base.dyr");
        Files.writeString(dynamic,Files.readString(ROOT.resolve("tiocr1-1.dyr")).replaceAll("(?m)^.*TIOCR1.*$",""));
        return new PSSEMultiFileLoader().loadDStab(ROOT.resolve("network.raw").toString(),dynamic.toString());
    }
    private static String record(int bus,String id) {
        return "1 'TIOCR1' 2 '1' 1 1 "+bus+" '"+id+"' 1 2 '1' 0 0 '0' 0 0 '0' .40 .1 1.1 .04 1.5 .03 2 .02 3 .01 5 .005 .01 .1 /\n";
    }
}

