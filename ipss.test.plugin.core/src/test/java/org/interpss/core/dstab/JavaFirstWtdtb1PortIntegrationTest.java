package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.renewable.*;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;

/** Selected standard/wrapped imports and paired physical histories under fault/trip. */
class JavaFirstWtdtb1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    static final Path ROOT=Path.of("testData/adpter/psse/v33/renewable");
    @TempDir Path temporary;
    com.interpss.simu.SimuContext load(boolean selected,boolean single,boolean bypass,boolean aero) throws Exception {
        return load(selected,single,bypass,aero,true);
    }
    com.interpss.simu.SimuContext load(boolean selected,boolean single,boolean bypass,boolean aero,boolean drive) throws Exception {
        String records=Files.readString(ROOT.resolve("regca_reeca_wtdtb1_bus1062.dyr"));
        String old=records.lines().filter(x->x.contains("'WTDTB1'")).findFirst().orElseThrow();
        String head=selected?"1 'USRMDL' '1' 'WTDTBU1' 103 0 0 6 5 3 ":"1 'WTDTB1' '1' ";
        records=records.replace(old,drive?head+"4.5 1.5 "+(single?"0":".6")+" 2 .4 "+(bypass?"0":".1")+" /":"");
        if(aero)records+="\n1 'WTARA1' '1' .007 2 /\n";
        Path dyr=Files.createTempFile(temporary,"mechanical-",".dyr");Files.writeString(dyr,records);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,selected?"WTDTB1,WTARA1":"");
            var c=new PSSEMultiFileLoader().loadDStab(ROOT.resolve("regca_reeca_repca_bus1062.raw").toString());
            c.getDStabilityNet().setAllowGenWithoutMach(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);
            parser.parseDynFile(dyr.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
            assertEquals(3+(drive?1:0)+(aero?1:0),parser.getLastImportReport().totalRecordCount());return c;
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static WindControlStack stack(com.interpss.simu.SimuContext c) {return JavaFirstWtara1PortIntegrationTest.stack(c);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b) {
        var n=stack(a).getTorsionalEmulation();var f=stack(b).getTorsionalEmulation();
        double[] x=n.getNativeStates(),y=f.getNativeStates();for(int k=0;k<5;k++)JavaFirstWtara1PortIntegrationTest.bits(x[k],y[k]);
        JavaFirstWtara1PortIntegrationTest.bits(n.getInitialInputPower(),f.getInitialInputPower());
        JavaFirstWtara1PortIntegrationTest.bits(n.getGeneratorSpeed(),f.getGeneratorSpeed());
        JavaFirstWtara1PortIntegrationTest.bits(n.getTurbineSpeed(),f.getTurbineSpeed());
        var nd=((Regca1Model)JavaFirstWtara1PortIntegrationTest.device(a)).getNamedStates();
        var fd=((Regca1Model)JavaFirstWtara1PortIntegrationTest.device(b)).getNamedStates();
        assertEquals(nd.keySet(),fd.keySet());for(String key:nd.keySet())JavaFirstWtara1PortIntegrationTest.bits(nd.get(key),fd.get(key));
        for(String bus:new String[]{"Bus1","Bus2","Bus3"}) {
            var av=a.getDStabilityNet().getBus(bus).getVoltage();var bv=b.getDStabilityNet().getBus(bus).getVoltage();
            JavaFirstWtara1PortIntegrationTest.bits(av.getReal(),bv.getReal());JavaFirstWtara1PortIntegrationTest.bits(av.getImaginary(),bv.getImaginary());
        }
    }
    @Test void standardAndWrappedSelectionsRetainBothRuntimeFaultTripAndNamedHistories() throws Exception {
        for(boolean single:new boolean[]{false,true})for(boolean bypass:new boolean[]{false,true})
        for(boolean aero:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++) {
            var a=load(false,single,bypass,aero);var b=load(true,single,bypass,aero);
            var f=assertInstanceOf(FamilyWtdtb1.class,stack(b).getTorsionalEmulation());
            assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("WTDTB1"));
            for(var c:new com.interpss.simu.SimuContext[]{a,b}) {
                c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent(
                        "Bus1","1",c.getDStabilityNet(),.15),"MechanicalTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,true);
            }
            same(a,b);double[] frozen=null;
            for(int tick=0;tick<400;tick++) {
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(tick==320)frozen=f.getNativeStates();if(tick>320)assertArrayEquals(frozen,f.getNativeStates(),0);
            }
        }
    }
    @Test void duplicateAndMissingTargetsRejectBeforeAllocatingAndExplicitBuilderStaysRetained() throws Exception {
        var a=load(true,false,false,false);var b=load(true,false,false,false);
        var x=assertInstanceOf(FamilyWtdtb1.class,stack(a).getTorsionalEmulation());
        var y=assertInstanceOf(FamilyWtdtb1.class,stack(b).getTorsionalEmulation());assertNotSame(x.getFamily(),y.getFamily());
        var builder=new DStabNetworkBuilder(a.getDStabilityNet());int rows=x.getFamily().size();
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,"WTDTB1");
            assertNull(builder.addWtdtb1Source("Bus1","1",x.getData()));
            assertNull(builder.addWtdtb1Source("Bus999","1",x.getData()));assertEquals(rows,x.getFamily().size());
            var empty=load(false,false,false,false,false);
            var explicit=new DStabNetworkBuilder(empty.getDStabilityNet()).addWtdtb1("Bus1","1",x.getData());
            assertEquals(Wtdtb1Model.class,explicit.getClass());assertSame(explicit,stack(empty).getTorsionalEmulation());
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
}
