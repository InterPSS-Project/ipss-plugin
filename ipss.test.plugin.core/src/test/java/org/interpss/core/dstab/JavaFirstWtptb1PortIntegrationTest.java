package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.WttqaNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Selected standard/wrapped/deferred pitch imports with actual host/child assertions. */
class JavaFirstWtptb1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    com.interpss.simu.SimuContext load(boolean selected,boolean mixed,boolean bypass,boolean omitPitch) throws Exception {
        var p=WttqaNativeReference.profiles().stream().filter(x->x.name().equals("curve-coarse")).findFirst().orElseThrow();
        String records=p.input().replace("WTPTAU1","WTPTA1");
        String old=records.lines().filter(x->x.contains("'WTPTA1'")).findFirst().orElseThrow();records=records.replace(old,"");
        String pitch=(selected?"1 'USRMDL' '1' 'WTPTBU1' 104 0 0 14 3 1 ":"1 'WTPTB1' '1' ")
                +"29 177 23.72 2.93 .25 "+(bypass?"0":".3")+" 27 0 5 -5 5 -5 30 0 /\n";
        if(!omitPitch)records=selected?pitch+records:records+"\n"+pitch;
        Path raw=Files.createTempFile(temporary,"wtptb-",".raw");Files.writeString(raw,WttqaNativeReference.network());
        Path dyr=Files.createTempFile(temporary,"wtptb-",".dyr");Files.writeString(dyr,records);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,(mixed?"WTDTA1,WTARA1,WTTQA1":"")+(selected?",WTPTB1":""));
            var c=new PSSEMultiFileLoader().loadDStab(raw.toString());var net=c.getDStabilityNet();
            net.setAllowGenWithoutMach(true);net.setBypassDataCheck(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(dyr.toString());
            assertTrue(parser.getLastImportReport().isStrictlyComplete());assertEquals(omitPitch?6:7,parser.getLastImportReport().totalRecordCount());return c;
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static WindControlStack stack(com.interpss.simu.SimuContext c) {return JavaFirstWtara1PortIntegrationTest.stack(c);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b) {
        var n=stack(a).getPitchControllerB();var f=stack(b).getPitchControllerB();assertEquals(n.getData(),f.getData());
        var x=n.getNativeStates();var y=f.getNativeStates();for(int k=0;k<3;k++)JavaFirstWtara1PortIntegrationTest.bits(x[k],y[k]);
        var an=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(a)).getNamedStates();
        var bn=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(b)).getNamedStates();
        assertEquals(an.keySet(),bn.keySet());for(String key:an.keySet())JavaFirstWtara1PortIntegrationTest.bits(an.get(key),bn.get(key));
        for(String id:new String[]{"Bus1","Bus2","Bus3"}) {
            var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();
            JavaFirstWtara1PortIntegrationTest.bits(av.getReal(),bv.getReal());JavaFirstWtara1PortIntegrationTest.bits(av.getImaginary(),bv.getImaginary());
        }
    }
    @Test void deferredWrappedPitchOnActualMixedWindFamiliesRetainsFaultTripAndBothRuntimeTrajectories() throws Exception {
        for(boolean bypass:new boolean[]{false,true})for(boolean mixed:new boolean[]{false,true})
        for(boolean trip:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++) {
            var a=load(false,mixed,bypass,false);var b=load(true,mixed,bypass,false);
            assertEquals(Regca1Model.class,JavaFirstWtara1PortIntegrationTest.device(b).getClass());
            assertEquals(Reeca1Model.class,((Regca1Model)JavaFirstWtara1PortIntegrationTest.device(b)).getActiveElectricalController().getClass());
            var f=assertInstanceOf(FamilyWtptb1.class,stack(b).getPitchControllerB());
            assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("WTPTB1"));
            if(mixed) {
                assertInstanceOf(FamilyNativeWtdta1.class,stack(b).getDriveTrain());assertInstanceOf(FamilyWttqa1.class,stack(b).getTorqueController());
                assertInstanceOf(com.interpss.dstab.renewable.family.FamilyWtara1.class,stack(b).getAerodynamics());
            }
            for(var c:new com.interpss.simu.SimuContext[]{a,b}) {
                if(trip)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent(
                        "Bus1","1",c.getDStabilityNet(),.15),"PitchTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,true);
            }
            same(a,b);double[] frozen=null;
            for(int tick=0;tick<800;tick++) {
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(trip&&tick==320)frozen=f.getNativeStates();if(trip&&tick>320)assertArrayEquals(frozen,f.getNativeStates(),0);
            }
        }
    }
    @Test void prerequisitesDuplicatesAndExplicitBuilderRejectOrRetainBeforeAllocation() throws Exception {
        var c=load(false,false,false,true);var builder=new DStabNetworkBuilder(c.getDStabilityNet());
        var data=new Wtptb1Data(29,177,23.72,2.93,.25,.3,27,0,5,-5,5,-5,30,0);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,"WTPTB1");
            var missing=stack(c).getAerodynamics();stack(c).setAerodynamics(null);
            assertNull(builder.addWtptb1Source("Bus1","1",data));
            assertFalse(FamilyRegistry.of(c.getDStabilityNet()).families().containsKey("WTPTB1"));stack(c).setAerodynamics(missing);
            var explicit=builder.addWtptb1("Bus1","1",data);assertEquals(Wtptb1Model.class,explicit.getClass());assertSame(explicit,stack(c).getPitchControllerB());
            assertNull(builder.addWtptb1Source("Bus1","1",data));assertFalse(FamilyRegistry.of(c.getDStabilityNet()).families().containsKey("WTPTB1"));
            var selected=load(true,false,false,false);var owner=assertInstanceOf(FamilyWtptb1.class,stack(selected).getPitchControllerB());
            var next=new DStabNetworkBuilder(selected.getDStabilityNet());int rows=owner.getFamily().size();
            assertNull(next.addWtptb1Source("Bus1","1",data));assertNull(next.addWtptb1Source("Bus999","1",data));assertEquals(rows,owner.getFamily().size());
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
}
