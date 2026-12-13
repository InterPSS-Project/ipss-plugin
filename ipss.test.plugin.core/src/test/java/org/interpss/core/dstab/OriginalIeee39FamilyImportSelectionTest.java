package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.interpss.fadapter.builder.DStabNetworkBuilder;
import org.interpss.fadapter.builder.ImportedFamilySelection;
import org.interpss.fadapter.psse.dyr.DynamicModelImportStatus;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyController;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.family.FamilyIeeeVcGenclsMachine;
import com.interpss.dstab.mach.family.FamilyIeeeVcGenrouMachine;
import com.interpss.dstab.mach.ieeevc.IeeeVcEConstMachine;
import com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieeet1Models;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieee1968Type1Exciter;
import com.interpss.dstab.controller.gov.gast.GastModels;
import com.interpss.dstab.controller.gov.gast.PsseGASTGasTurGovernor;
import com.interpss.dstab.controller.gov.tgov1.Tgov1Models;
import com.interpss.dstab.controller.gov.tgov1.PsseTGov1SteamTurGovernor;
import com.interpss.dstab.controller.gov.ieesgo.IeesgoModels;
import com.interpss.dstab.controller.gov.ieesgo.PsseIEESGOSteamTurGovernor;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.TcdrModels;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.IeeeSteamTCDRGovernor;

/** Actual original IEEE39 cold records only: no loadflow, dynamic receiving or
 * stepping. This does not qualify the original flat/fault system trajectories. */
class OriginalIeee39FamilyImportSelectionTest {
    private static final String ROOT="testData/adpter/psse/v30/IEEE39Bus/";
    private static final String[] KEYS={"IEEEVC_GENROU","IEEEVC_GENCLS","IEEET1","TCDR","GAST","TGOV1","IEESGO"};
    private static DynModelSelector selected(){
        var result=DynModelSelector.legacy();
        for(String key:KEYS)result.use(key,DynModelSelector.Implementation.FAMILY);
        return result;
    }
    private static BaseDStabNetwork<?,?> load(PSSEMultiFileLoader loader,boolean full)throws Exception {
        IpssCorePlugin.init();
        var context=full?loader.loadDStab(ROOT+"IEEE39bus_v30.raw",ROOT+"IEEE39bus_v30.seq",ROOT+"IEEE39bus.dyr")
                :loader.loadDStab(ROOT+"IEEE39bus_v30.raw",ROOT+"IEEE39bus_onlyGen.dyr");
        var report=loader.getLastDynamicImportReport();
        assertEquals(full?28:10,report.totalRecordCount());
        assertEquals(full?28:10,report.count(DynamicModelImportStatus.ATTACHED),report.failureSummary());
        assertTrue(report.failures().isEmpty(),report.failureSummary());
        assertEquals(full?Map.of("GENROU",9,"GENCLS",1,"IEEET1",9,"GAST",1,"TGOV1",3,"IEESGO",2,"IEEEG1",3):Map.of("GENROU",9,"GENCLS",1),report.attachedCountsByModel());
        var net=context.getDStabilityNet();assertFalse(net.isDStabNetInitialized());return net;
    }
    private static void roster(BaseDStabNetwork<?,?> net,boolean family,boolean full){
        for(int bus=30;bus<=39;bus++){
            Machine m=net.getMachine("Bus"+bus+"-mach1");assertNotNull(m);
            assertTrue(m.isActive());assertSame(m,m.getParentGen().getDynamicGenDevice());
            assertSame(m.getDStabBus(),m.getParentGen().getParentBus());
            assertEquals(bus==39?(family?FamilyIeeeVcGenclsMachine.class:IeeeVcEConstMachine.class):(family?FamilyIeeeVcGenrouMachine.class:IeeeVcRoundRotorMachine.class),m.getClass());
            if(bus==39||!full){assertNull(m.getExciter());assertNull(m.getGovernor());continue;}
            assertEquals(family?Ieeet1Models.Controller.class:Ieee1968Type1Exciter.class,m.getExciter().getClass());
            Class<?> governor=switch(bus){case 30->family?GastModels.Controller.class:PsseGASTGasTurGovernor.class;case 31,34,35->family?Tgov1Models.Controller.class:PsseTGov1SteamTurGovernor.class;case 32,38->family?IeesgoModels.Controller.class:PsseIEESGOSteamTurGovernor.class;default->family?TcdrModels.Controller.class:IeeeSteamTCDRGovernor.class;};
            assertEquals(governor,m.getGovernor().getClass());assertEquals(2,m.getControllerList().size());
            assertSame(m,m.getExciter().getMachine());assertSame(m,m.getGovernor().getMachine());
            assertTrue(m.getControllerList().contains(m.getExciter()));assertTrue(m.getControllerList().contains(m.getGovernor()));
        }
    }
    @Test void explicitDefaultPreservesAllOriginalNativeOwnersDespiteAmbientSelection()throws Exception {
        String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"ALL");roster(load(new PSSEMultiFileLoader(),true),false,true);}
        finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    @Test void bothOriginalInputsCreateDistinctSelectedOwnersAndExactEnteredRecords()throws Exception {
        for(boolean full:new boolean[]{false,true}){
            var nativeNet=load(new PSSEMultiFileLoader(),full);
            var familyNet=load(new PSSEMultiFileLoader().setDynamicModelSelector(selected()),full);
            roster(nativeNet,false,full);roster(familyNet,true,full);
            for(int bus=30;bus<=39;bus++){
                Machine a=nativeNet.getMachine("Bus"+bus+"-mach1"),b=familyNet.getMachine("Bus"+bus+"-mach1");
                assertEquals(numbers(a.getMachData()),numbers(b.getMachData()),a.getId()+" entered machine record");
                assertEquals(a.getRating(),b.getRating(),0);assertEquals(a.getRatedVoltage(),b.getRatedVoltage(),0);
                if(full&&bus<39){
                    assertEquals(numbers(data(a.getExciter())),numbers(data(b.getExciter())),a.getId()+" exciter record");
                    assertEquals(numbers(data(a.getGovernor())),numbers(data(b.getGovernor())),a.getId()+" governor record");
                }
            }
            assertEquals(nativeNet.getStaticLoadModel(),familyNet.getStaticLoadModel());
            assertEquals(nativeNet.getReactiveStaticLoadModel(),familyNet.getReactiveStaticLoadModel());
            assertEquals(nativeNet.isStaticLoadIncludedInYMatrix(),familyNet.isStaticLoadIncludedInYMatrix());
            assertFalse(familyNet.isDStabNetInitialized());
        }
    }
    @Test void explicitChoicesAreCopiedAndRegistriesRemainNetworkLocal()throws Exception {
        var choices=selected();var loader=new PSSEMultiFileLoader().setDynamicModelSelector(choices);
        for(String key:KEYS)choices.use(key,DynModelSelector.Implementation.LEGACY);
        var a=load(loader,true);var b=load(new PSSEMultiFileLoader().setDynamicModelSelector(selected()),true);
        roster(a,true,true);roster(b,true,true);
        var a30=(FamilyIeeeVcGenrouMachine)a.getMachine("Bus30-mach1");
        var a38=(FamilyIeeeVcGenrouMachine)a.getMachine("Bus38-mach1");
        var b30=(FamilyIeeeVcGenrouMachine)b.getMachine("Bus30-mach1");
        assertSame(a30.getFamily(),a38.getFamily());assertEquals(9,a30.getFamily().size());assertNotSame(a30.getFamily(),b30.getFamily());
        var ac=(FamilyIeeeVcGenclsMachine)a.getMachine("Bus39-mach1");var bc=(FamilyIeeeVcGenclsMachine)b.getMachine("Bus39-mach1");
        assertEquals(1,ac.getFamily().size());assertNotSame(ac.getFamily(),bc.getFamily());
        for(int bus:new int[]{30,31,32,33}){
            var x=(FamilyController<?>)a.getMachine("Bus"+bus+"-mach1").getGovernor();
            var y=(FamilyController<?>)b.getMachine("Bus"+bus+"-mach1").getGovernor();assertNotSame(x.getFamily(),y.getFamily());
        }
    }
    @Test void selectedSourceFactoriesRetainColdNullAndDroopAdmissionWithoutAttachment(@org.junit.jupiter.api.io.TempDir java.nio.file.Path temporary)throws Exception {
        var net=load(new PSSEMultiFileLoader(),false);
        var builder=new DStabNetworkBuilder(net,ImportedFamilySelection.from(selected()));
        assertNull(builder.addGovTgov1Source("Bus30","1",0,.49,15,0,2.1,7,0));
        assertNull(builder.addGovGastSource("missing","1",.05,.4,.1,3,.9,2,.9,.31,0));
        assertNull(builder.addGovIeesgoSource("missing","1",0,0,.02,.673,3,.45,14.3,.7,1,10,.5));
        assertNull(net.getMachine("Bus30-mach1").getGovernor());assertFalse(net.isDStabNetInitialized());
        // A real missing generator is rejected by the catalog guard before decoding.
        var missing=temporary.resolve("missing-ieesgo.dyr");
        java.nio.file.Files.writeString(missing,"32 'IEESGO' '2' 0 0 .02 .673 3 .45 14.3 .7 1 10 .5 /\n");
        var parser=new org.interpss.fadapter.psse.PSSEDStabDirectParser(builder).setStrictImport(true).setIgnoreMissingHosts(false);
        assertThrows(com.interpss.common.exp.InterpssException.class,()->parser.parseDynFile(missing.toString()));
        assertEquals(1,parser.getLastImportReport().count(DynamicModelImportStatus.MISSING_TARGET));
        assertEquals(0,parser.getLastImportReport().count(DynamicModelImportStatus.ATTACHED));
        // Controlled factory-null counterfactual exercises procGovIeesgo's actual
        // return value with an existing original machine and a valid original row.
        var rejecting=new DStabNetworkBuilder(net,ImportedFamilySelection.from(selected())){
            @Override public com.interpss.dstab.mach.MachineController addGovIeesgoSource(String bus,String id,
                    double t1,double t2,double t3,double t4,double t5,double t6,
                    double k1,double k2,double k3,double pmax,double pmin){return null;}
        };
        var unattached=temporary.resolve("unattached-ieesgo.dyr");
        java.nio.file.Files.writeString(unattached,"32 'IEESGO' '1' 0 0 .02 .673 3 .45 14.3 .7 1 10 .5 /\n");
        var rejected=new org.interpss.fadapter.psse.PSSEDStabDirectParser(rejecting).setStrictImport(true).setIgnoreMissingHosts(false);
        assertThrows(com.interpss.common.exp.InterpssException.class,()->rejected.parseDynFile(unattached.toString()));
        assertEquals(1,rejected.getLastImportReport().count(DynamicModelImportStatus.REJECTED));
        assertEquals(0,rejected.getLastImportReport().count(DynamicModelImportStatus.ATTACHED));
        assertNull(net.getMachine("Bus32-mach1").getGovernor());assertFalse(net.isDStabNetInitialized());

    }
    private static Object data(Object controller)throws Exception{return controller.getClass().getMethod("getData").invoke(controller);}
    /** Entered primitive metadata only; never native outputs, RHS or histories. */
    private static Map<String,Long> numbers(Object data)throws Exception {
        var values=new TreeMap<String,Long>();
        for(Method m:data.getClass().getMethods())if(m.getParameterCount()==0&&m.getName().startsWith("get")){
            if(m.getReturnType()==double.class)values.put(m.getName(),Double.doubleToRawLongBits((double)m.invoke(data)));
            else if(m.getReturnType()==int.class)values.put(m.getName(),((Integer)m.invoke(data)).longValue());
        }
        assertFalse(values.isEmpty());return values;
    }
}
