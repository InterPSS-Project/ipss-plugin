package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.equation.FamilyController;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.family.FamilyIeeeVcGenrouMachine;
import com.interpss.dstab.mach.family.FamilyIeeeVcSalientMachine;
import com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine;
import com.interpss.dstab.mach.ieeevc.IeeeVcSalientPoleMachine;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieee1968Type1Exciter;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieeet1Models;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.IeeeSteamTCDRGovernor;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.TcdrModels;

/** Cold import factory/identity checks only. These methods do not initialize or
 * advance dynamics and cannot qualify the original15s physical system case. */
class OriginalIeee9FamilyImportSelectionTest {
    private static final String ROOT="testData/adpter/psse/v30/IEEE9Bus/";
    private static final String[] IDS={"Bus1-mach1","Bus2-mach1","Bus3-mach1"};
    private static DynModelSelector selected(){
        var s=DynModelSelector.legacy();
        for(String key:new String[]{"IEEEVC_GENROU","IEEEVC_SALIENT","IEEET1","TCDR"})s.use(key,DynModelSelector.Implementation.FAMILY);
        return s;
    }
    private static com.interpss.simu.SimuContext load(PSSEMultiFileLoader loader)throws Exception{
        IpssCorePlugin.init();
        var context=loader.loadDStab(ROOT+"ieee9.raw",ROOT+"ieee9.seq",ROOT+"ieee9_dyn_fullModel_v33.dyr");
        var report=loader.getLastDynamicImportReport();
        assertEquals(9,report.totalRecordCount());
        assertEquals(9,report.count(org.interpss.fadapter.psse.dyr.DynamicModelImportStatus.ATTACHED),report.failureSummary());
        assertTrue(report.failures().isEmpty(),report.failureSummary());
        assertEquals(Map.of("GENSAL",1,"GENROU",2,"IEEET1",3,"IEEEG1",3),report.attachedCountsByModel());
        return context;
    }
    private static void roster(BaseDStabNetwork<?,?> net,boolean family){
        assertFalse(net.isDStabNetInitialized());
        assertEquals(family?FamilyIeeeVcSalientMachine.class:IeeeVcSalientPoleMachine.class,net.getMachine(IDS[0]).getClass());
        for(int k=1;k<3;k++){
            assertEquals(family?FamilyIeeeVcGenrouMachine.class:IeeeVcRoundRotorMachine.class,net.getMachine(IDS[k]).getClass());
            try{assertEquals(false,net.getMachine(IDS[k]).getClass().getMethod("isExponentialSaturation").invoke(net.getMachine(IDS[k])));}
            catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
        }
        for(String id:IDS){
            var m=net.getMachine(id);assertSame(m,m.getParentGen().getDynamicGenDevice());
            assertSame(m.getDStabBus(),m.getParentGen().getParentBus());assertTrue(m.isActive());
            assertEquals(family?Ieeet1Models.Controller.class:Ieee1968Type1Exciter.class,m.getExciter().getClass());
            assertEquals(family?TcdrModels.Controller.class:IeeeSteamTCDRGovernor.class,m.getGovernor().getClass());
            assertEquals(2,m.getControllerList().size());assertSame(m,m.getExciter().getMachine());assertSame(m,m.getGovernor().getMachine());
            assertTrue(m.getControllerList().contains(m.getExciter()));assertTrue(m.getControllerList().contains(m.getGovernor()));
        }
    }
    @Test void explicitDefaultPreservesNativeOwnersDespiteAmbientFamilyProperty()throws Exception{
        String previous=System.getProperty(DynModelSelector.PROPERTY);
        try{System.setProperty(DynModelSelector.PROPERTY,"ALL");roster(load(new PSSEMultiFileLoader()).getDStabilityNet(),false);}
        finally{if(previous==null)System.clearProperty(DynModelSelector.PROPERTY);else System.setProperty(DynModelSelector.PROPERTY,previous);}
    }
    @Test void explicitSelectionCreatesAllNineDistinctFamilyOwnersBeforeAnyDynamicReceiving()throws Exception{
        var nativeContext=load(new PSSEMultiFileLoader());var selectedContext=load(new PSSEMultiFileLoader().setDynamicModelSelector(selected()));
        var nativeNet=nativeContext.getDStabilityNet();var familyNet=selectedContext.getDStabilityNet();roster(nativeNet,false);roster(familyNet,true);
        for(String id:IDS){
            Machine a=nativeNet.getMachine(id),b=familyNet.getMachine(id);
            assertEquals(numbers(a.getMachData()),numbers(b.getMachData()),id+" entered machine parameters");
            assertEquals(numbers(a.getExciter().getClass().getMethod("getData").invoke(a.getExciter())),
                    numbers(b.getExciter().getClass().getMethod("getData").invoke(b.getExciter())),id+" entered exciter record");
            assertEquals(numbers(a.getGovernor().getClass().getMethod("getData").invoke(a.getGovernor())),
                    numbers(b.getGovernor().getClass().getMethod("getData").invoke(b.getGovernor())),id+" entered governor record");
        }
        selectedContext.getDynSimuAlgorithm().setRefMachine(familyNet.getMachine("Bus2-mach1"));
        assertSame(familyNet.getMachine("Bus2-mach1"),selectedContext.getDynSimuAlgorithm().getRefMachine());
        assertEquals(nativeNet.getStaticLoadModel(),familyNet.getStaticLoadModel());
        assertEquals(nativeNet.getReactiveStaticLoadModel(),familyNet.getReactiveStaticLoadModel());
        assertEquals(nativeNet.isStaticLoadIncludedInYMatrix(),familyNet.isStaticLoadIncludedInYMatrix());
    }
    @Test void selectionCopiesChoicesAndFamilyRegistriesStayNetworkLocal()throws Exception{
        var choices=selected();var loader=new PSSEMultiFileLoader().setDynamicModelSelector(choices);
        for(String key:new String[]{"IEEEVC_GENROU","IEEEVC_SALIENT","IEEET1","TCDR"})choices.use(key,DynModelSelector.Implementation.LEGACY);
        var a=load(loader).getDStabilityNet();var b=load(new PSSEMultiFileLoader().setDynamicModelSelector(selected())).getDStabilityNet();roster(a,true);roster(b,true);
        var a2=(FamilyIeeeVcGenrouMachine)a.getMachine(IDS[1]);var a3=(FamilyIeeeVcGenrouMachine)a.getMachine(IDS[2]);
        var b2=(FamilyIeeeVcGenrouMachine)b.getMachine(IDS[1]);assertSame(a2.getFamily(),a3.getFamily());assertNotSame(a2.getFamily(),b2.getFamily());
        assertEquals(2,a2.getFamily().size());
        var ae=(FamilyController<?>)a.getMachine(IDS[0]).getExciter();var be=(FamilyController<?>)b.getMachine(IDS[0]).getExciter();
        assertEquals(3,ae.getFamily().size());assertNotSame(ae.getFamily(),be.getFamily());
        var ag=(FamilyController<?>)a.getMachine(IDS[0]).getGovernor();assertEquals(3,ag.getFamily().size());
    }
    @Test void coldCharacteristicSetterPreservesBothGenrouAndGenroeOnNativeAndFamilyOwners()throws Exception{
        for(boolean family:new boolean[]{false,true}){
            var net=load(family?new PSSEMultiFileLoader().setDynamicModelSelector(selected()):new PSSEMultiFileLoader()).getDStabilityNet();
            var builder=new org.interpss.fadapter.builder.DStabNetworkBuilder(net);
            var machine=(com.interpss.dstab.mach.RoundRotorMachine)net.getMachine(IDS[1]);
            builder.setGenrouSaturation(machine,true);
            assertEquals(true,machine.getClass().getMethod("isExponentialSaturation").invoke(machine));
            builder.setGenrouSaturation(machine,false);
            assertEquals(false,machine.getClass().getMethod("isExponentialSaturation").invoke(machine));
            assertFalse(net.isDStabNetInitialized());
        }
    }

    /** Primitive entered metadata only; no native initialization/RHS, field-current,
     * controller output or accepted-history getter is invoked. */
    private static Map<String,Long> numbers(Object data)throws Exception{
        var result=new TreeMap<String,Long>();
        for(Method method:data.getClass().getMethods())if(method.getParameterCount()==0&&method.getName().startsWith("get")){
            if(method.getReturnType()==double.class)result.put(method.getName(),Double.doubleToRawLongBits((double)method.invoke(data)));
            else if(method.getReturnType()==int.class)result.put(method.getName(),((Integer)method.invoke(data)).longValue());
        }
        assertFalse(result.isEmpty());return result;
    }
}
