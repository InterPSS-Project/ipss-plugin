package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;

import com.interpss.core.acsc.fault.SimpleFaultCode;
import com.interpss.dstab.BaseDStabNetwork;
import com.interpss.dstab.DStabObjectFactory;
import com.interpss.dstab.StaticLoadModel;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.cache.StateMonitor;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieee1968Type1Exciter;
import com.interpss.dstab.controller.exc.ieee1968type1.Ieeet1Models;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.IeeeSteamTCDRGovernor;
import com.interpss.dstab.controller.gov.ieeesteamtcdr.TcdrModels;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.family.FamilyIeeeVcGenrouMachine;
import com.interpss.dstab.mach.family.FamilyIeeeVcSalientMachine;
import com.interpss.dstab.mach.ieeevc.IeeeVcRoundRotorMachine;
import com.interpss.dstab.mach.ieeevc.IeeeVcSalientPoleMachine;

/** Exact original IEEE9 retained native/Family port comparison: ordinary
 * modified Euler, h=.005, total15s, Bus5 ground-LG fault and all thirty original
 * monitor channels. Source model owners must differ before dynamics initialize.
 * Optional private evidence export does not affect execution or acceptance.
 * Mapping: docs/java-first-explicit-family-import-selection.md.
 * This is port parity, not new-engine physical-system qualification. */
public class OriginalIeee9NativeFamilyPortTest {
    private static final String[] MACHINES={"Bus1-mach1","Bus2-mach1","Bus3-mach1"};
    private static final String[] BUSES={"Bus5","Bus4","Bus1"};
    private static final String[] KEYS={"IEEEVC_GENROU","IEEEVC_SALIENT","IEEET1","TCDR"};
    private record Point(int index,double time,double value,String timeBits,String valueBits,boolean measured) { }
    private record Arm(String kind,Map<String,Object> metadata,Map<String,List<Point>> channels) { }

    @Test public void originalFiveMillisecondFifteenSecondLgProfilePreservesThirtyChannelsAcrossDistinctOwners() throws Exception {
        IpssCorePlugin.init();
        Arm nativeArm=run(false);Arm familyArm=run(true);
        var differences=new ArrayList<Map<String,Object>>();
        assertEquals(30,nativeArm.channels.size());assertEquals(nativeArm.channels.keySet(),familyArm.channels.keySet());
        for(String channel:nativeArm.channels.keySet()) {
            var a=nativeArm.channels.get(channel);var b=familyArm.channels.get(channel);
            if(a.size()!=b.size())differences.add(Map.of("channel",channel,"kind","point-count","native",a.size(),"family",b.size()));
            for(int k=0;k<Math.min(a.size(),b.size());k++) {
                Point x=a.get(k),y=b.get(k);
                if(x.index!=y.index||!x.timeBits.equals(y.timeBits)||!x.valueBits.equals(y.valueBits)||x.measured!=y.measured)
                    differences.add(Map.of("channel",channel,"position",k,"native",x,"family",y));
            }
        }
        save("port-comparison",Map.of("native",nativeArm.metadata,"family",familyArm.metadata,
                "channels",30,"differences",differences,"claim","retained native versus actual Family port, not new-engine physical qualification"));
        assertTrue(differences.isEmpty(),"Original native/trueFamily raw-bit port differences: "+differences.size());
    }

    private static Arm run(boolean family) throws Exception {
        String arm=family?"family":"native";var metadata=new LinkedHashMap<String,Object>();
        var selector=DynModelSelector.legacy();for(String key:KEYS)selector.use(key,family?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY);
        var loader=new PSSEMultiFileLoader().setDynamicModelSelector(selector);
        Path root=inputRoot();verifyInputs(root);String prefix=root.toString()+java.io.File.separator;
        var context=loader.loadDStab(prefix+"ieee9.raw",prefix+"ieee9.seq",prefix+"ieee9_dyn_fullModel_v33.dyr");
        var net=context.getDStabilityNet();var algorithm=context.getDynSimuAlgorithm();
        metadata.put("arm",arm);metadata.put("coldRoster",roster(net,family));
        metadata.put("importReport",loader.getLastDynamicImportReport());metadata.put("casePreparationReport",loader.getLastCasePreparationReport());
        metadata.put("governorBlockingEntries",loader.getLastGovernorBlockingEntries());
        metadata.put("familyGovernorPolicyReport",loader.getLastFamilyGovernorPolicyReport());
        metadata.put("loader",provenance(loader.getClass()));metadata.put("solver",provenance(algorithm.getSolver().getClass()));
        metadata.put("referenceId","Bus2-mach1");metadata.put("h",.005);metadata.put("total",15);
        metadata.put("event",Map.of("id","3phaseFault@Bus5","actualCode","GROUND_LG","bus","Bus5","start",1.,"duration",.05,"enteredZLG",List.of(0.,0.)));
        save(arm+"-cold",metadata);
        assertEquals("org.interpss.dstab.algo.DefaultDynamicSimulationSolver",algorithm.getSolver().getClass().getName());
        assertEquals(9,loader.getLastDynamicImportReport().totalRecordCount());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertEquals(9,loader.getLastDynamicImportReport().count(org.interpss.fadapter.psse.dyr.DynamicModelImportStatus.ATTACHED));
        assertTrue(loader.getLastGovernorBlockingEntries().isEmpty());assertTrue(loader.getLastFamilyGovernorPolicyReport().isEmpty());
        assertEquals(StaticLoadModel.CONST_I,net.getStaticLoadModel());assertEquals(StaticLoadModel.CONST_Z,net.getReactiveStaticLoadModel());
        assertFalse(net.isStaticLoadIncludedInYMatrix());assertFalse(net.isDStabNetInitialized());
        assertTrue(algorithm.getAclfAlgorithm().loadflow());
        algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);algorithm.setSimuStepSec(.005);algorithm.setTotalSimuTimeSec(15);
        algorithm.setRefMachine(net.getMachine("Bus2-mach1"));assertSame(net.getMachine("Bus2-mach1"),algorithm.getRefMachine());
        net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus5",net,SimpleFaultCode.GROUND_LG,Complex.ZERO,null,1.,.05),"3phaseFault@Bus5");
        var monitor=new StateMonitor();monitor.addGeneratorStdMonitor(MACHINES);monitor.addBusStdMonitor(BUSES);
        algorithm.setSimuOutputHandler(monitor);algorithm.setOutPutPerSteps(5);
        boolean initialized=algorithm.initialization();metadata.put("initialized",initialized);
        metadata.put("initializedRoster",roster(net,family));metadata.put("initializedActiveOwnerCount",ownerCount(net));
        metadata.put("simulationTimeAfterInitialization",algorithm.getSimuTime());save(arm+"-initialized",metadata);
        assertTrue(initialized,"Actual original retained initialization");assertEquals(9,ownerCount(net));
        boolean complete=false;Throwable runFailure=null;
        try{complete=algorithm.performSimulation();}
        catch(RuntimeException|Error failure){runFailure=failure;metadata.put("failureClass",failure.getClass().getName());metadata.put("failureMessage",String.valueOf(failure.getMessage()));}
        metadata.put("completed",complete);metadata.put("terminalTime",algorithm.getSimuTime());
        Map<String,List<Point>> channels=channels(monitor);metadata.put("channelCount",channels.size());
        var counts=new TreeMap<String,Integer>();channels.forEach((key,value)->counts.put(key,value.size()));metadata.put("pointCounts",counts);
        Arm result=new Arm(arm,metadata,channels);save(arm+"-trajectory",result);
        if(runFailure instanceof RuntimeException failure)throw failure;
        if(runFailure instanceof Error failure)throw failure;
        assertTrue(complete);assertTrue(Math.abs(algorithm.getSimuTime()-15)<=1e-9,"Original full horizon");
        assertEquals(30,channels.size());
        for(var channel:channels.entrySet()) {
            assertTrue(channel.getValue().size()>=601,"Retain all original nominal points, including any actual event-side duplicates");
            for(int k=0;k<=600;k++) {
                double requested=k*.025;assertTrue(channel.getValue().stream().anyMatch(p->Math.abs(p.time-requested)<=1e-9),channel.getKey()+" nominal time "+requested);
            }
            for(Point point:channel.getValue())assertTrue(Double.isFinite(point.time)&&Double.isFinite(point.value),channel.getKey());
        }
        assertEquals(.71639,monitor.getMachPeTable().get("Bus1-mach1").get(0).value,1e-4);
        assertEquals(.71639,monitor.getMachPeTable().get("Bus1-mach1").get(20).value,1e-4);
        return result;
    }

    private static List<Map<String,Object>> roster(BaseDStabNetwork<?,?> net,boolean family) throws Exception {
        var result=new ArrayList<Map<String,Object>>();
        for(int k=0;k<MACHINES.length;k++) {
            Machine machine=net.getMachine(MACHINES[k]);assertNotNull(machine);assertTrue(machine.isActive());
            assertEquals(family?(k==0?FamilyIeeeVcSalientMachine.class:FamilyIeeeVcGenrouMachine.class)
                    :(k==0?IeeeVcSalientPoleMachine.class:IeeeVcRoundRotorMachine.class),machine.getClass());
            assertEquals(family?Ieeet1Models.Controller.class:Ieee1968Type1Exciter.class,machine.getExciter().getClass());
            assertEquals(family?TcdrModels.Controller.class:IeeeSteamTCDRGovernor.class,machine.getGovernor().getClass());
            assertEquals(2,machine.getControllerList().size());assertSame(machine,machine.getParentGen().getDynamicGenDevice());
            var row=new LinkedHashMap<String,Object>();row.put("machineId",machine.getId());row.put("machine",provenance(machine.getClass()));
            row.put("active",machine.isActive());row.put("exciter",provenance(machine.getExciter().getClass()));row.put("governor",provenance(machine.getGovernor().getClass()));
            row.put("exciterActive",machine.getExciter().isActive());row.put("governorActive",machine.getGovernor().isActive());
            row.put("machineNumbers",numbers(machine.getMachData()));
            row.put("exciterNumbers",numbers(machine.getExciter().getClass().getMethod("getData").invoke(machine.getExciter())));
            row.put("governorNumbers",numbers(machine.getGovernor().getClass().getMethod("getData").invoke(machine.getGovernor())));
            result.add(row);
        }
        return result;
    }
    private static int ownerCount(BaseDStabNetwork<?,?> net) {
        int count=0;for(var bus:net.getBusList())for(var gen:bus.getContributeGenList())
            if(bus.isActive()&&gen.isActive()&&gen.getDynamicGenDevice() instanceof Machine m&&m.isActive()) {
                count++;for(var controller:m.getControllerList())if(controller.isActive())count++;
            }
        return count;
    }
    private static Map<String,String> numbers(Object data)throws Exception {
        var result=new TreeMap<String,String>();
        for(var method:data.getClass().getMethods())if(method.getParameterCount()==0&&method.getName().startsWith("get")) {
            if(method.getReturnType()==double.class)result.put(method.getName(),bits((double)method.invoke(data)));
            else if(method.getReturnType()==int.class)result.put(method.getName(),Integer.toString((int)method.invoke(data)));
        }
        return result;
    }
    private static Map<String,List<Point>> channels(StateMonitor m) {
        var result=new TreeMap<String,List<Point>>();
        add(result,"angle",m.getMachAngleTable(),MACHINES);add(result,"speed",m.getMachSpeedTable(),MACHINES);
        add(result,"efd",m.getMachEfdTable(),MACHINES);add(result,"ifd",m.getMachIfdTable(),MACHINES);
        add(result,"pe",m.getMachPeTable(),MACHINES);add(result,"pm",m.getMachPmTable(),MACHINES);add(result,"qgen",m.getMachQgenTable(),MACHINES);
        add(result,"vmag",m.getBusVoltTable(),BUSES);add(result,"absoluteAngle",m.getBusAngleTable(),BUSES);add(result,"frequency",m.getBusFreqTable(),BUSES);
        return result;
    }
    private static void add(Map<String,List<Point>> out,String name,Hashtable<String,Hashtable<Integer,StateMonitor.MonitorRecord>> table,String[] ids) {
        for(String id:ids) {
            var values=table.get(id);assertNotNull(values,"Original monitored channel "+id+"."+name);
            var points=new ArrayList<Point>();for(var entry:new TreeMap<>(values).entrySet()) {
                var p=entry.getValue();points.add(new Point(entry.getKey(),p.t,p.value,bits(p.t),bits(p.value),p.measured));
            }
            out.put(id+"."+name,List.copyOf(points));
        }
    }
    private static Map<String,String> provenance(Class<?> type)throws Exception {
        String resource="/"+type.getName().replace('.','/')+".class";
        try(InputStream stream=type.getResourceAsStream(resource)) {
            if(stream==null)throw new IllegalStateException("Missing actual loaded class bytes "+type);
            String sha=java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));
            return Map.of("class",type.getName(),"location",String.valueOf(type.getProtectionDomain().getCodeSource().getLocation()),"sha256",sha);
        }
    }
    private static Path inputRoot(){return Path.of(System.getProperty("interpss.ieee9Port.inputs","testData/adpter/psse/v30/IEEE9Bus")).toAbsolutePath();}
    private static void verifyInputs(Path root)throws Exception {
        var expected=Map.of("ieee9.raw","c98dfec8d119ae2634a05e1125ac3161a5ef2c3a6212b8eb41cec0483e2b2945",
                "ieee9.seq","f322518bfb92a11130884aac9b7448d7930b7d170962290ffd0168a8ec3ebdbf",
                "ieee9_dyn_fullModel_v33.dyr","cea054f8de5a57a9fa8a279b5eb5ad9d2c5e0838b0e3e20c2782fcd13ec730dd");
        for(var entry:expected.entrySet())assertEquals(entry.getValue(),java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(root.resolve(entry.getKey())))),entry.getKey());
    }
    private static String bits(double value){return Long.toHexString(Double.doubleToRawLongBits(value));}
    private static void save(String name,Object value)throws Exception {
        String selected=System.getProperty("interpss.ieee9Port.evidence");
        if(selected==null||selected.isBlank())return;
        Path root=Path.of(selected);Files.createDirectories(root);
        String json=new com.google.gson.GsonBuilder().serializeSpecialFloatingPointValues().setPrettyPrinting().create().toJson(value);
        if(json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>512L*1024*1024)
            throw new IllegalStateException("Private evidence file exceeds512MiB budget");
        Files.writeString(root.resolve(name+".json"),json);
    }
}
