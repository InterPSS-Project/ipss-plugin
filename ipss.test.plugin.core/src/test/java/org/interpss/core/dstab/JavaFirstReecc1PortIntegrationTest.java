package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.interpss.core.dstab.reference.RepcaNativeReference;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.psse.PSSEDStabDirectParser;
import com.interpss.dstab.DStabGen;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyRegistry;
import com.interpss.dstab.renewable.*;

/** Actual host-role binding and paired retained/family small-network plant trajectories. */
class JavaFirstReecc1PortIntegrationTest extends org.interpss.CorePluginTestSetup {
    @TempDir Path temporary;
    static final Path BASE=Path.of("testData/adpter/psse/v33/renewable");
    com.interpss.simu.SimuContext load(boolean selected,String raw,String records) throws Exception {
        var rawFile=Files.createTempFile(temporary,"plant-",".raw");var dyrFile=Files.createTempFile(temporary,"plant-",".dyr");Files.writeString(rawFile,raw);Files.writeString(dyrFile,records);
        String prior=System.getProperty(DynModelSelector.PROPERTY);
        try {
            System.setProperty(DynModelSelector.PROPERTY,selected?"REECC1,REPCA1":"");var c=new PSSEMultiFileLoader().loadDStab(rawFile.toString());
            c.getDStabilityNet().setAllowGenWithoutMach(true);c.getDStabilityNet().setBypassDataCheck(true);
            var parser=new PSSEDStabDirectParser(new DStabNetworkBuilder(c.getDStabilityNet())).setStrictImport(true);parser.parseDynFile(dyrFile.toString());assertTrue(parser.getLastImportReport().isStrictlyComplete());return c;
        } finally {if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
    static Regca1Model converter(com.interpss.simu.SimuContext c){return (Regca1Model)((DStabGen)c.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();}
    static Reecc1Model electrical(com.interpss.simu.SimuContext c){return (Reecc1Model)converter(c).getActiveElectricalController();}
    static void bits(double a,double b){assertEquals(Double.doubleToRawLongBits(a),Double.doubleToRawLongBits(b),()->a+" != "+b);}
    static double[] values(Reecc1Model m){return new double[]{m.getMeasuredVoltage(),m.getMeasuredActivePower(),m.getActivePowerOrder(),m.getReactiveCurrentState(),m.getReactivePowerIntegral(),m.getVoltageIntegral(),m.getEnergyOutput(),m.getReactiveOutput(),m.getStateOfCharge(),m.getIpcmd(),m.getIqcmd(),m.getTwoStepIpcmd(),m.getTwoStepIqcmd()};}
    static void same(com.interpss.simu.SimuContext a,com.interpss.simu.SimuContext b){
        var as=electrical(a).getStateDerivativeSnapshot();var bs=electrical(b).getStateDerivativeSnapshot();assertEquals(as.stage(),bs.stage());assertEquals(as.rates().keySet(),bs.rates().keySet());for(String key:as.rates().keySet()){bits(as.rates().get(key),bs.rates().get(key));bits(as.evaluationStates().get(key),bs.evaluationStates().get(key));}
        var x=values(electrical(a));var y=values(electrical(b));for(int i=0;i<x.length;i++)bits(x[i],y[i]);assertEquals(electrical(a).isVoltageDip(),electrical(b).isVoltageDip());
        JavaFirstRepca1PortIntegrationTest.same(electrical(a).getPlantController(),electrical(b).getPlantController());
        var an=converter(a).getNamedStates();var bn=converter(b).getNamedStates();assertEquals(an.keySet(),bn.keySet());for(String key:an.keySet())bits(an.get(key),bn.get(key));
        for(String bus:new String[]{"Bus1","Bus2","Bus3"}){var av=a.getDStabilityNet().getBus(bus).getVoltage();var bv=b.getDStabilityNet().getBus(bus).getVoltage();bits(av.getReal(),bv.getReal());bits(av.getImaginary(),bv.getImaginary());}
    }
    static String record(int voltageFlag)throws Exception{
        return Files.readString(BASE.resolve("regca_reecc1_bus1062.dyr")).lines().filter(line->line.contains("'REECC1'")).findFirst().orElseThrow().replaceFirst("0 1 1 1 1","0 0 "+voltageFlag+" 1 1");
    }
    @Test void selectedElectricalAndPlantRowsPreserveBothRuntimeFaultTripAndVoltageModeTrajectories()throws Exception{
        for(int ref:new int[]{0,1})for(boolean trip:new boolean[]{false,true})for(int runtime=0;runtime<2;runtime++){
            var p=RepcaNativeReference.profiles().stream().filter(x->x.data().refFlag()==ref&&x.step()==.0005).findFirst().orElseThrow();
            String electricalRecord=record(ref==0?1:0);String records=p.input().lines().map(line->line.contains("'REECA1'")?electricalRecord:line).reduce("",(a,b)->a+b+"\n");
            var a=load(false,p.network(),records);var b=load(true,p.network(),records);
            assertEquals(Regca1Model.class,converter(b).getClass());assertEquals(Reecc1Model.class,electrical(a).getClass());
            var selected=assertInstanceOf(FamilyReecc1.class,electrical(b));assertSame(selected.getFamily(),FamilyRegistry.of(b.getDStabilityNet()).families().get("REECC1"));assertInstanceOf(FamilyRepca1.class,selected.getPlantController());
            for(var c:new com.interpss.simu.SimuContext[]{a,b}){
                if(trip)c.getDStabilityNet().addDynamicEvent(com.interpss.dstab.DStabObjectFactory.createGeneratorTripEvent("Bus1","1",c.getDStabilityNet(),.15),"ElectricalTrip");
                JavaFirstWtara1PortIntegrationTest.initialize(c,.0005,runtime,true);
            }
            same(a,b);double[] frozen=null;
            for(int tick=0;tick<800;tick++){assertTrue(a.getDynSimuAlgorithm().solveDEqnStep(true));assertTrue(b.getDynSimuAlgorithm().solveDEqnStep(true));same(a,b);if(trip&&tick==320)frozen=values(selected);if(trip&&tick>320)assertArrayEquals(frozen,values(selected),0);}
        }
    }
    @Test void genericPllHostAndMissingDuplicateTargetsKeepTheirOriginalAdmissionPolicy()throws Exception{
        var p=RepcaNativeReference.profiles().getFirst();String current=Files.readString(BASE.resolve("regca_reecd_paux_bus1062.dyr"));
        String electricalRecord=record(1);String records=current.lines().map(line->line.contains("'REGCA1'")?"1 'REGCC' '1' 0 0 9999 -9999 .01 100 1.2 .01 .5 5 20 100 100 -100 .09 /":line.contains("REECD")?electricalRecord:line).reduce("",(a,b)->a+b+"\n");
        var a=load(false,p.network(),records);var b=load(true,p.network(),records);
        var ah=(RegccModel)((DStabGen)a.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();var bh=(RegccModel)((DStabGen)b.getDStabilityNet().getBus("Bus1").getContributeGen("1")).getDynamicGenDevice();
        var n=(Reecc1Model)ah.getActiveElectricalController();var f=assertInstanceOf(FamilyReecc1.class,bh.getActiveElectricalController());n.initialize(.24,.047,1);f.initialize(.24,.047,1);
        for(int tick=0;tick<80;tick++){n.stepTwoStep(.0005,.25,.04,.99,1);f.stepTwoStep(.0005,.25,.04,.99,1);assertArrayEquals(values(n),values(f),0);}
        String prior=System.getProperty(DynModelSelector.PROPERTY);try{System.setProperty(DynModelSelector.PROPERTY,"REECC1");var builder=new DStabNetworkBuilder(b.getDStabilityNet());int count=f.getFamily().size();assertNull(builder.addReecc1Source("Bus1","1",null));assertNull(builder.addReecc1Source("Bus999","1",f.getData()));assertEquals(count,f.getFamily().size());}finally{if(prior==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,prior);}
    }
}
