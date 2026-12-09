package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.WttqaNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import com.interpss.dstab.controller.cml.ICMLStateProvider;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Actual selected torque owner, aliases, mixed wind families and paired network observations. */
class JavaFirstWttqa1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    com.interpss.simu.SimuContext load(WttqaNativeReference.Profile p,String upstream,boolean selected,int flag) throws Exception {
        String records=p.input().replace("WTTQAU1","WTTQA1");
        String old=records.lines().filter(x->x.contains("'WTTQA1'")).findFirst().orElseThrow();
        String[] fields=old.trim().split("\\s+");fields[3]=Integer.toString(flag);if(selected)fields[1]="'WTTQAU1'";
        records=records.replace(old,String.join(" ",fields));
        Path raw=Files.createTempFile(temporary,"wttqa-",".raw");Files.writeString(raw,WttqaNativeReference.network());
        Path dyr=Files.createTempFile(temporary,"wttqa-",".dyr");Files.writeString(dyr,records);
        String previous=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,upstream+(selected?",WTTQA1":""));
            var c=new PSSEMultiFileLoader().loadDStab(raw.toString());var n=c.getDStabilityNet();
            n.setBypassDataCheck(true);n.setAllowGenWithoutMach(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(n)).setStrictImport(true);parser.parseDynFile(dyr.toString());
            assertTrue(parser.getLastImportReport().isStrictlyComplete());assertEquals(7,parser.getLastImportReport().totalRecordCount());return c;
        } finally {if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    static WindControlStack stack(com.interpss.simu.SimuContext c) {return JavaFirstWtara1PortIntegrationTest.stack(c);}
    static void bits(double expected,double actual) {JavaFirstWtara1PortIntegrationTest.bits(expected,actual);}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b) {
        var n=stack(a).getTorqueController();var f=stack(b).getTorqueController();
        assertEquals(n.getData(),f.getData());assertEquals(n.isNativeRecordConvention(),f.isNativeRecordConvention());
        bits(n.getInitialPower(),f.getInitialPower());bits(n.getFilteredPower(),f.getFilteredPower());
        bits(n.getSpeedReference(),f.getSpeedReference());bits(n.getTorqueIntegral(),f.getTorqueIntegral());
        bits(n.getCurveOutput(),f.getCurveOutput());bits(n.getTorque(),f.getTorque());bits(n.getPref(),f.getPref());
        assertEquals(n.getStateDerivativeSnapshot(),f.getStateDerivativeSnapshot());
        var x=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(a)).getNamedStates();
        var y=((ICMLStateProvider)JavaFirstWtara1PortIntegrationTest.device(b)).getNamedStates();
        assertEquals(x.keySet(),y.keySet());for(String key:x.keySet())bits(x.get(key),y.get(key));
        for(String id:new String[]{"Bus1","Bus2","Bus3"}) {
            var av=a.getDStabilityNet().getBus(id).getVoltage();var bv=b.getDStabilityNet().getBus(id).getVoltage();
            bits(av.getReal(),bv.getReal());bits(av.getImaginary(),bv.getImaginary());
        }
    }
    @Test void allSelectorsAndAliasRetainBothRuntimeAndMixedWindFamilyTrajectories() throws Exception {
        for(String name:new String[]{"curve-coarse","dip-coarse"}) {
            var p=WttqaNativeReference.profiles().stream().filter(x->x.name().equals(name)).findFirst().orElseThrow();
            for(int flag=0;flag<3;flag++)for(int runtime=0;runtime<2;runtime++)
            for(String upstream:new String[]{"","WTDTA1,WTARA1"}) {
                var a=load(p,upstream,false,flag);var b=load(p,upstream,true,flag);
                assertEquals(Regca1Model.class,JavaFirstWtara1PortIntegrationTest.device(b).getClass());
                assertEquals(Reeca1Model.class,((Regca1Model)JavaFirstWtara1PortIntegrationTest.device(b)).getActiveElectricalController().getClass());
                if(!upstream.isEmpty()) {
                    assertInstanceOf(FamilyNativeWtdta1.class,stack(b).getDriveTrain());
                    assertInstanceOf(com.interpss.dstab.renewable.family.FamilyWtara1.class,stack(b).getAerodynamics());
                }
                var f=assertInstanceOf(FamilyWttqa1.class,stack(b).getTorqueController());
                assertSame(f.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("WTTQA1"));
                assertEquals(flag,f.getData().tFlag());assertTrue(f.isNativeRecordConvention());
                JavaFirstWtara1PortIntegrationTest.initialize(a,.0005,runtime,true);
                JavaFirstWtara1PortIntegrationTest.initialize(b,.0005,runtime,true);same(a,b);
                for(int tick=0;tick<800;tick++) {
                    assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);
                }
            }
        }
    }
    @Test void explicitBuilderConventionsReplacementAndMissingTargetAllocationStayDistinct() throws Exception {
        var p=WttqaNativeReference.profiles().getFirst();var c=load(p,"",true,2);
        var f=assertInstanceOf(FamilyWttqa1.class,stack(c).getTorqueController());
        var builder=new DStabNetworkBuilder(c.getDStabilityNet());String previous=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,"WTTQA1");
            var typed=builder.addWttqa1("Bus1","1",f.getData());assertEquals(Wttqa1Model.class,typed.getClass());
            assertFalse(typed.isNativeRecordConvention());assertSame(typed,stack(c).getTorqueController());
            var nativeModel=builder.addWttqa1FromNativeRecord("Bus1","1",f.getData());
            assertEquals(Wttqa1Model.class,nativeModel.getClass());assertTrue(nativeModel.isNativeRecordConvention());
            var selected=assertInstanceOf(FamilyWttqa1.class,builder.addWttqa1Source("Bus1","1",f.getData()));
            assertSame(selected,stack(c).getTorqueController());assertSame(f.getFamily(),selected.getFamily());
            assertEquals(2,f.getFamily().size());assertNull(builder.addWttqa1Source("Bus999","1",f.getData()));
            assertEquals(2,f.getFamily().size());
            var other=load(p,"",true,0);var isolated=assertInstanceOf(FamilyWttqa1.class,stack(other).getTorqueController());
            assertNotSame(selected.getFamily(),isolated.getFamily());
        } finally {if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
}
