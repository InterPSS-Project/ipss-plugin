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

/** Selected standard/wrapped/deferred weak-grid imports with actual host/child assertions. */
class JavaFirstWtgwgoaPortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    com.interpss.simu.SimuContext load(boolean selected,boolean noPlant,boolean disabled,boolean omitOption) throws Exception {
        var p=WttqaNativeReference.profiles().stream().filter(x->x.name().equals("curve-coarse")).findFirst().orElseThrow();
        String records=p.input();
        if(!noPlant)records+="\n"+Files.readString(Path.of("testData/adpter/psse/v33/renewable/regca_reeca_repca_bus1062.dyr"))
                .lines().filter(line->line.contains("'REPCA1'")).findFirst().orElseThrow()+"\n";
        String option=(selected?"1 'USRMDL' '1' 'WTGWGOAU' 109 0 0 8 3 3 ":"1 'WTGWGOA' '1' ")
                +".99 .08 .4 "+(disabled?".05":".16")+" .2 .1 .005 .02 /\n";
        if(!omitOption)records=selected?option+records:records+"\n"+option;
        Path raw=Files.createTempFile(temporary,"wtgwgoa-",".raw");Files.writeString(raw,WttqaNativeReference.network());
        Path dyr=Files.createTempFile(temporary,"wtgwgoa-",".dyr");Files.writeString(dyr,records);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,selected?"WTGWGOA":"");
            var c=new PSSEMultiFileLoader().loadDStab(raw.toString());var net=c.getDStabilityNet();
            net.setAllowGenWithoutMach(true);net.setBypassDataCheck(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(net)).setStrictImport(true);parser.parseDynFile(dyr.toString());
            assertTrue(parser.getLastImportReport().isStrictlyComplete());assertEquals((noPlant?7:8)+(omitOption?0:1),parser.getLastImportReport().totalRecordCount());return c;
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static RenewableElectricalController control(com.interpss.simu.SimuContext c) {return ((Regca1Model)JavaFirstWtara1PortIntegrationTest.device(c)).getActiveElectricalController();}
    static WindControlStack stack(com.interpss.simu.SimuContext c) {return JavaFirstWtara1PortIntegrationTest.stack(c);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b) {
        var n=control(a).getWeakGridController();var f=control(b).getWeakGridController();assertEquals(n.getData(),f.getData());assertEquals(n.getMode(),f.getMode());JavaFirstWtara1PortIntegrationTest.bits(n.getReference(),f.getReference());
        for(int i=0;i<3;i++)JavaFirstWtara1PortIntegrationTest.bits(n.getNativeVars()[i],f.getNativeVars()[i]);
        var x=n.getNativeStates();var y=f.getNativeStates();for(int k=0;k<3;k++)JavaFirstWtara1PortIntegrationTest.bits(x[k],y[k]);
        var an=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(a)).getNamedStates();
        var bn=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(b)).getNamedStates();
        assertEquals(an.keySet(),bn.keySet());for(String key:an.keySet())JavaFirstWtara1PortIntegrationTest.bits(an.get(key),bn.get(key));
        for(String id:new String[]{"Bus1","Bus2","Bus3"}) {
            var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();
            JavaFirstWtara1PortIntegrationTest.bits(av.getReal(),bv.getReal());JavaFirstWtara1PortIntegrationTest.bits(av.getImaginary(),bv.getImaginary());
        }
    }
    @Test void deferredWeakGridOnActualHostsRetainsFaultTripAndBothRuntimeTrajectories() throws Exception {
        for(boolean disabled:new boolean[]{false,true})for(boolean noPlant:new boolean[]{false,true})
        for(boolean trip:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++) {
            var a=load(false,noPlant,disabled,false);var b=load(true,noPlant,disabled,false);
            assertEquals(Regca1Model.class,JavaFirstWtara1PortIntegrationTest.device(b).getClass());
            assertEquals(Reeca1Model.class,((Regca1Model)JavaFirstWtara1PortIntegrationTest.device(b)).getActiveElectricalController().getClass());
            assertEquals(!noPlant,control(b).getPlantController()!=null);
            var f=assertInstanceOf(FamilyWtgwgoa.class,control(b).getWeakGridController());
            assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("WTGWGOA"));
            for(var c:new com.interpss.simu.SimuContext[]{a,b}) {
                if(trip)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent(
                        "Bus1","1",c.getDStabilityNet(),.15),"WeakGridTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,true);
            }
            same(a,b);double[] frozen=null;
            for(int tick=0;tick<2400;tick++) {
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(trip&&tick==500)frozen=f.getNativeStates();if(trip&&tick>500)assertArrayEquals(frozen,f.getNativeStates(),0);
            }
        }
    }
    @Test void duplicatesAndExplicitBuilderRejectOrRetainBeforeAllocation() throws Exception {
        var c=load(false,false,false,true);var builder=new DStabNetworkBuilder(c.getDStabilityNet());
        var data=new WtgwgoaData(.99,.08,.4,.16,.2,.1,.005,.02);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,"WTGWGOA");
            var explicit=builder.addWtgwgoa("Bus1","1",data);assertEquals(WtgwgoaModel.class,explicit.getClass());assertSame(explicit,control(c).getWeakGridController());
            assertNull(builder.addWtgwgoaSource("Bus1","1",data));assertFalse(FamilyRegistry.of(c.getDStabilityNet()).families().containsKey("WTGWGOA"));
            var selected=load(true,false,false,false);var owner=assertInstanceOf(FamilyWtgwgoa.class,control(selected).getWeakGridController());
            var next=new DStabNetworkBuilder(selected.getDStabilityNet());int rows=owner.getFamily().size();
            assertNull(next.addWtgwgoaSource("Bus1","1",data));assertNull(next.addWtgwgoaSource("Bus999","1",data));assertEquals(rows,owner.getFamily().size());
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
}
