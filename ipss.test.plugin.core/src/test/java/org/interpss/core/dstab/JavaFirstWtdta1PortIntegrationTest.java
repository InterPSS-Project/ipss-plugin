package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.WtaraNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.pwd.dyd.PowerWorldDydWtgtAImporter;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Strict native aliases, converted DYD bases, and complete paired physical observations. */
class JavaFirstWtdta1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    com.interpss.simu.SimuContext load(WtaraNativeReference.Profile p,String upstream,boolean selected,
            boolean single,boolean converted,boolean omitDrive,double base) throws Exception {
        String records=p.input().replace("WTDTAU1","WTDTA1").replace("WTDAT1","WTDTA1");
        String old=records.lines().filter(x->x.contains("'WTDTA1'")).findFirst().orElseThrow();
        String replacement="";
        if(!converted&&!omitDrive)replacement="1 '"+(selected?(single?"WTDTAU1":"WTDAT1"):"WTDTA1")
                +"' '1' 5 .1 "+(single?"0":".8")+" 1.5 .2 /";
        records=records.replace(old,replacement);
        Path raw=Files.createTempFile(temporary,"wtdta-",".raw");Files.writeString(raw,p.network());
        Path dyr=Files.createTempFile(temporary,"wtdta-",".dyr");Files.writeString(dyr,records);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,upstream+(selected?",WTDTA1":""));
            var c=new PSSEMultiFileLoader().loadDStab(raw.toString());var net=c.getDStabilityNet();
            net.setBypassDataCheck(true);net.setAllowGenWithoutMach(true);
            ((DStabGen)net.getBus("Bus1").getContributeGen("1")).setMvaBase(base);
            var builder=new DStabNetworkBuilder(net);var parser=new PSSEDStabDirectParser(builder).setStrictImport(true);
            parser.parseDynFile(dyr.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());
            assertEquals(converted||omitDrive?6:7,parser.getLastImportReport().totalRecordCount());
            if(converted) {
                Path dyd=Files.createTempFile(temporary,"wtdta-",".dyd");
                Files.writeString(dyd,"WTGT_A 1 NAME 1 1 : #9 "+(base==50?"0":"100")+" 4 1 .2 3.6 .92\n");
                var result=new PowerWorldDydWtgtAImporter().importFile(dyd,builder,List.of(),List.of());
                assertTrue(result.isStrictlyComplete());assertEquals(1,result.count(PowerWorldDydWtgtAImporter.Status.ATTACHED));
            }
            return c;
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static WindControlStack stack(com.interpss.simu.SimuContext c) {return JavaFirstWtara1PortIntegrationTest.stack(c);}
    static void bits(double expected,double actual) {JavaFirstWtara1PortIntegrationTest.bits(expected,actual);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b) {
        var n=stack(a).getDriveTrain();var f=stack(b).getDriveTrain();
        bits(n.getInitialInputPower(),f.getInitialInputPower());bits(n.getInitialPower(),f.getInitialPower());
        bits(n.getInitialSpeed(),f.getInitialSpeed());bits(n.getInputPowerScale(),f.getInputPowerScale());
        bits(n.getTurbineSpeed(),f.getTurbineSpeed());bits(n.getGeneratorSpeed(),f.getGeneratorSpeed());
        bits(n.getShaftTorque(),f.getShaftTorque());bits(n.getDampingPower(),f.getDampingPower());
        assertEquals(n.getPowerWorldData(),f.getPowerWorldData());assertEquals(n.isNativeRecordConvention(),f.isNativeRecordConvention());
        assertEquals(n.getIntegrationStates(),f.getIntegrationStates());assertEquals(n.getStateDerivativeSnapshot(),f.getStateDerivativeSnapshot());
        var nd=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(a)).getNamedStates();
        var fd=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(b)).getNamedStates();
        assertEquals(nd.keySet(),fd.keySet());for(String key:nd.keySet())bits(nd.get(key),fd.get(key));
        for(String id:new String[]{"Bus1","Bus2","Bus3"}) {
            var x=a.getDStabilityNet().getBus(id).getVoltage();var y=b.getDStabilityNet().getBus(id).getVoltage();
            bits(x.getReal(),y.getReal());bits(x.getImaginary(),y.getImaginary());
        }
    }
    static void runPair(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b,int runtime) throws Exception {
        JavaFirstWtara1PortIntegrationTest.initialize(a,.0005,runtime,true);
        JavaFirstWtara1PortIntegrationTest.initialize(b,.0005,runtime,true);same(a,b);
        for(int tick=0;tick<800;tick++) {
            if(tick==300||tick==500||tick==700) {
                double angle=tick==300?7:tick==500?3:5;
                for(var c:new com.interpss.simu.SimuContext[]{a,b})
                    stack(c).getPitchController().initialize(angle,stack(c).getDriveTrain().getInitialSpeed());
            }
            assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
        }
    }
    @Test void bothAliasesAndMassBranchesRetainBothRuntimeTrajectories() throws Exception {
        for(String name:new String[]{"fault-coarse","nonzero-coarse"}) {
            var p=WtaraNativeReference.profiles().stream().filter(x->x.name().equals(name)).findFirst().orElseThrow();
            for(boolean single:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++) {
                String upstream="";
                var a=load(p,upstream,false,single,false,false,100);var b=load(p,upstream,true,single,false,false,100);
                assertEquals(Regca1Model.class,JavaFirstWtara1PortIntegrationTest.device(b).getClass());
                assertEquals(Reeca1Model.class,((Regca1Model)JavaFirstWtara1PortIntegrationTest.device(b)).getActiveElectricalController().getClass());
                var owner=assertInstanceOf(FamilyNativeWtdta1.class,stack(b).getDriveTrain());
                assertSame(owner.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("WTDTA1"));
                runPair(a,b,runtime);assertEquals(4,owner.getNativeStates().length);
            }
        }
    }
    @Test void convertedDydImportRetainsModelBaseSpeedDatumAndBothRuntimeTrajectories() throws Exception {
        var p=WtaraNativeReference.profiles().stream().filter(x->x.name().equals("nonzero-coarse")).findFirst().orElseThrow();
        for(double base:new double[]{50,200})for(int runtime=0;runtime<2;runtime++) {
            var a=load(p,"",false,false,true,false,base);var b=load(p,"",true,false,true,false,base);
            var owner=assertInstanceOf(FamilyWtdta1.class,stack(b).getDriveTrain());
            assertSame(owner.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("WTDTA1_TYPED"));
            assertFalse(owner.isNativeRecordConvention());bits(base==50?1:2,owner.getInputPowerScale());
            runPair(a,b,runtime);bits(.92,owner.getInitialSpeed());
        }
    }
    @Test void explicitConstructionAndDuplicateMissingTargetGuardsKeepTheirContracts() throws Exception {
        var p=WtaraNativeReference.profiles().getFirst();
        var c=load(p,"",false,false,false,true,100);var builder=new DStabNetworkBuilder(c.getDStabilityNet());
        var data=new Wtdta1Data(5,.1,.8,1.5,.2);String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,"WTDTA1");
            var retained=builder.addWtdta1("Bus1","1",data);assertEquals(Wtdta1Model.class,retained.getClass());
            assertNull(builder.addWtdta1Source("Bus1","1",data));
            assertFalse(FamilyRegistry.of(c.getDStabilityNet()).families().containsKey("WTDTA1"));
            stack(c).setDriveTrain(null);
            var selected=assertInstanceOf(FamilyNativeWtdta1.class,builder.addWtdta1Source("Bus1","1",data));
            int rows=selected.getFamily().size();assertNull(builder.addWtdta1Source("Bus1","1",data));
            assertNull(builder.addWtdta1Source("Bus999","1",data));assertEquals(rows,selected.getFamily().size());
            assertNull(builder.addWtgtASource("Bus1","1",new WtgtAData(4,1,.2,3.6,100,.92)));
            assertFalse(FamilyRegistry.of(c.getDStabilityNet()).families().containsKey("WTDTA1_TYPED"));
            var second=load(p,"",false,false,false,true,100);var other=new DStabNetworkBuilder(second.getDStabilityNet());
            var explicit=other.addWtgtA("Bus1","1",new WtgtAData(4,1,.2,3.6,100,.92));
            assertEquals(Wtdta1Model.class,explicit.getClass());assertFalse(explicit.isNativeRecordConvention());
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
}
