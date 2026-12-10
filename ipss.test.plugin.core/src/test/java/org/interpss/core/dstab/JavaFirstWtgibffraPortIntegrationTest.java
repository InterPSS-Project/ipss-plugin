package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.WtgibffraNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Actual selected owners, independent auxiliary inputs, frequency routing and trip freeze. */
class JavaFirstWtgibffraPortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final Path BASE=Path.of("testData/adpter/psse/v33/renewable");
    com.interpss.simu.SimuContext load(boolean selected,int frequencyBus,boolean weak,boolean omit,boolean regcb) throws Exception {
        String records=Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr"));
        if(regcb)records=records.lines().map(line->line.contains("'REGCA1'")?"1 'REGCB1' 1 0 1 .02 .02 70 -70 .4 .012 1.25 /":line).reduce("",(a,b)->a+b+"\n");
        var constants=WtgibffraNativeReference.profiles().getFirst().constants();
        String option="1 'WTGIBFFRA' 1 "+frequencyBus+" "+String.join(" ",java.util.Arrays.stream(constants).mapToObj(Double::toString).toList())+" /\n";
        if(weak)records+="\n1 'WTGWGOA' 1 .99 .08 .4 .16 .2 .1 .005 .02 /\n";
        if(!omit)records=selected?option+records:records+"\n"+option;
        var file=Files.createTempFile(temporary,"inertia-",".dyr");Files.writeString(file,records);String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,selected?"WTGIBFFRA":"");
            var c=new PSSEMultiFileLoader().loadDStab(BASE.resolve("regca_reeca_repca_bus1062.raw").toString());
            c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(file.toString());
            assertTrue(parser.getLastImportReport().isStrictlyComplete());assertEquals(3+(omit?0:1)+(weak?1:0),parser.getLastImportReport().totalRecordCount());return c;
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static RenewableConverterHost host(com.interpss.simu.SimuContext c) {return (RenewableConverterHost)((com.interpss.dstab.DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static Reecd1Model control(com.interpss.simu.SimuContext c) {
        var h=host(c);return (Reecd1Model)(h instanceof Regca1Model a?a.getActiveElectricalController():((Regcb1Model)h).getActiveElectricalController());
    }
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b) {
        var n=control(a).getInertialResponseController();var f=control(b).getInertialResponseController();assertEquals(n.getMode(),f.getMode());assertEquals(n.getSelectedBand(),f.getSelectedBand());
        var x=n.getNativeStates();var y=f.getNativeStates();for(int i=0;i<4;i++)JavaFirstWtara1PortIntegrationTest.bits(x[i],y[i]);
        x=n.getVariableSnapshot();y=f.getVariableSnapshot();for(int i=0;i<17;i++)JavaFirstWtara1PortIntegrationTest.bits(x[i],y[i]);
        var an=((Regca1Model)host(a)).getNamedStates();var bn=((Regca1Model)host(b)).getNamedStates();assertEquals(an.keySet(),bn.keySet());
        for(String key:an.keySet())JavaFirstWtara1PortIntegrationTest.bits(an.get(key),bn.get(key));
        for(String id:new String[]{"Bus1","Bus2","Bus3"}) {
            var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();
            JavaFirstWtara1PortIntegrationTest.bits(av.getReal(),bv.getReal());JavaFirstWtara1PortIntegrationTest.bits(av.getImaginary(),bv.getImaginary());
        }
    }
    @Test void selectedInertiaRetainsRemoteLocalFrequencyExternalAuxiliaryWeakGridAndTripTrajectories() throws Exception {
        for(int frequencyBus:new int[]{0,3})for(boolean weak:new boolean[]{false,true})for(boolean trip:new boolean[]{false,true})for(boolean external:new boolean[]{false,true}) {
            var a=load(false,frequencyBus,weak,false,false);var b=load(true,frequencyBus,weak,false,false);
            assertEquals(Regca1Model.class,host(b).getClass());assertEquals(Reecd1Model.class,control(b).getClass());
            var f=assertInstanceOf(FamilyWtgibffra.class,control(b).getInertialResponseController());assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("WTGIBFFRA"));
            assertEquals(weak,control(b).getWeakGridController()!=null);
            for(var c:new com.interpss.simu.SimuContext[]{a,b}) {
                if(trip)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",c.getDStabilityNet(),.2),"InertiaTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,0,false);if(external)control(c).setAuxiliaryPower(.04);
            }
            same(a,b);double[] frozen=null;
            for(int tick=0;tick<5000;tick++) {
                if(tick==100)for(var c:new com.interpss.simu.SimuContext[]{a,b})((com.interpss.dstab.mach.Machine)((com.interpss.dstab.DStabGen)c.getDStabilityNet().getBus("Bus3").getContributeGen("1")).getDynamicGenDevice()).setSpeed(.98);
                assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                if(trip&&tick==500)frozen=f.getNativeStates();if(trip&&tick>500)assertArrayEquals(frozen,f.getNativeStates(),0);
            }
        }
    }
    @Test void actualBothConverterImportsAndRejectedLateDuplicateMissingAttachmentsDoNotAllocateRows() throws Exception {
        var constants=WtgibffraNativeReference.profiles().getFirst().constants();var data=WtgibffraData.fromNativeParameters(3,constants);
        for(boolean regcb:new boolean[]{false,true}) {
            var selected=load(true,3,false,false,regcb);assertEquals(regcb?Regcb1Model.class:Regca1Model.class,host(selected).getClass());
            var f=assertInstanceOf(FamilyWtgibffra.class,control(selected).getInertialResponseController());int rows=f.getFamily().size();
            var builder=new DStabNetworkBuilder(selected.getDStabilityNet());String prior=System.getProperty(DynModelSelector.PROPERTY);
            try {
                System.setProperty(DynModelSelector.PROPERTY,"WTGIBFFRA");assertNull(builder.addWtgibffraSource("Bus1","1",data));assertNull(builder.addWtgibffraSource("Bus999","1",data));assertEquals(rows,f.getFamily().size());
                var absent=load(false,3,false,true,regcb);control(absent).initialize(.24,0,1);
                assertThrows(IllegalStateException.class,()->new DStabNetworkBuilder(absent.getDStabilityNet()).addWtgibffraSource("Bus1","1",data));
                assertFalse(FamilyRegistry.of(absent.getDStabilityNet()).families().containsKey("WTGIBFFRA"));
                var explicit=load(false,3,false,true,regcb);var retained=new DStabNetworkBuilder(explicit.getDStabilityNet()).addWtgibffra("Bus1","1",data);assertEquals(WtgibffraModel.class,retained.getClass());
            } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
        }
    }
}
