package org.interpss.core.dstab;
import org.interpss.test.DynamicTestSettings;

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

/** Original IEEE39 FullModel retained port fixture. No physical-engine claim.
 * Original source: DStab_IEEE39Bus_Test#test_IEEE39Bus_Dstab_fullModel. */
final class OriginalIeee39FullModelProfile {
    private static final String[] MACHINES={"Bus30-mach1","Bus37-mach1","Bus34-mach1","Bus38-mach1","Bus39-mach1"};
    private static final String[] DYNAMIC={"Bus30-mach1","Bus37-mach1","Bus34-mach1","Bus38-mach1"};
    private static final String[] BUSES={"Bus17","Bus18","Bus15","Bus16","Bus28"};
    private static final String[] KEYS={"IEEEVC_GENROU","IEEEVC_GENCLS","IEEET1","TCDR","GAST","TGOV1","IEESGO"};
    record Point(int index,double time,double value,String timeBits,String valueBits,boolean measured) { }
    record Arm(String kind,Map<String,Object> metadata,Map<String,List<Point>> channels) { }


    static Arm run(boolean family) throws Exception {
        String arm=family?"family":"native";var metadata=new LinkedHashMap<String,Object>();
        var selector=DynModelSelector.legacy();for(String key:KEYS)selector.use(key,family?DynModelSelector.Implementation.FAMILY:DynModelSelector.Implementation.LEGACY);
        var loader=new PSSEMultiFileLoader().setDynamicModelSelector(selector);
        Path root=inputRoot();verifyInputs(root);String prefix=root.toString()+java.io.File.separator;
        var context=loader.loadDStab(prefix+"IEEE39bus_v30.raw",prefix+"IEEE39bus_v30.seq",prefix+"IEEE39bus.dyr");
        var net=context.getDStabilityNet();var algorithm=context.getDynSimuAlgorithm();
        metadata.put("arm",arm);metadata.put("coldRoster",roster(net,family));
        metadata.put("importReport",loader.getLastDynamicImportReport());metadata.put("casePreparationReport",loader.getLastCasePreparationReport());
        metadata.put("governorBlockingEntries",loader.getLastGovernorBlockingEntries());
        metadata.put("familyGovernorPolicyReport",loader.getLastFamilyGovernorPolicyReport());
        metadata.put("loader",provenance(loader.getClass()));metadata.put("solver",provenance(algorithm.getSolver().getClass()));
        metadata.put("referenceId","NONE_ORIGINAL_NO_EXPLICIT_REFERENCE");metadata.put("h",.005);metadata.put("total",10);
        metadata.put("event",Map.of("id","3phaseFault@Bus17","actualCode","GROUND_3P","bus","Bus28","start",1.,"duration",.07,"enteredZLG",List.of(0.,0.)));
        save(arm+"-cold",metadata);
        assertEquals("org.interpss.dstab.algo.DefaultDynamicSimulationSolver",algorithm.getSolver().getClass().getName());
        assertEquals(28,loader.getLastDynamicImportReport().totalRecordCount());assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());
        assertEquals(28,loader.getLastDynamicImportReport().count(org.interpss.fadapter.psse.dyr.DynamicModelImportStatus.ATTACHED));
        assertEquals(Map.of("GENROU",9,"GENCLS",1,"IEEET1",9,"GAST",1,"TGOV1",3,"IEESGO",2,"IEEEG1",3),loader.getLastDynamicImportReport().attachedCountsByModel());
        assertTrue(loader.getLastGovernorBlockingEntries().isEmpty());assertTrue(loader.getLastFamilyGovernorPolicyReport().isEmpty());
        assertEquals(StaticLoadModel.CONST_I,net.getStaticLoadModel());assertEquals(StaticLoadModel.CONST_Z,net.getReactiveStaticLoadModel());
        assertFalse(net.isStaticLoadIncludedInYMatrix());assertFalse(net.isDStabNetInitialized());
        algorithm.getAclfAlgorithm().setTolerance(1e-6);
        assertTrue(algorithm.getAclfAlgorithm().loadflow());
        algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);algorithm.setSimuStepSec(.005);algorithm.setTotalSimuTimeSec(10);
        assertNull(algorithm.getRefMachine(),"Original fullModel does not select a rotor reference");
        net.addDynamicEvent(DStabObjectFactory.createBusFaultEvent("Bus28",net,SimpleFaultCode.GROUND_3P,Complex.ZERO,null,1.,.07),"3phaseFault@Bus17");
        var monitor=new StateMonitor();monitor.addGeneratorStdMonitor(MACHINES);monitor.addBusStdMonitor(BUSES);
        algorithm.setSimuOutputHandler(monitor);algorithm.setOutPutPerSteps(10);
        boolean initialized=algorithm.initialization();metadata.put("initialized",initialized);
        metadata.put("initializedRoster",roster(net,family));metadata.put("initializedActiveOwnerCount",ownerCount(net));
        metadata.put("simulationTimeAfterInitialization",algorithm.getSimuTime());save(arm+"-initialized",metadata);
        assertTrue(initialized,"Actual original retained initialization");assertEquals(28,ownerCount(net));assertNull(algorithm.getRefMachine(),"Original no-reference convention retained after initialization");
        boolean complete=false;Throwable runFailure=null;
        try{complete=algorithm.performSimulation();}
        catch(RuntimeException|Error failure){runFailure=failure;metadata.put("failureClass",failure.getClass().getName());metadata.put("failureMessage",String.valueOf(failure.getMessage()));}
        metadata.put("completed",complete);metadata.put("terminalTime",algorithm.getSimuTime());
        Map<String,List<Point>> channels=channels(monitor);metadata.put("channelCount",channels.size());
        var counts=new TreeMap<String,Integer>();channels.forEach((key,value)->counts.put(key,value.size()));metadata.put("pointCounts",counts);
        Arm result=new Arm(arm,metadata,channels);save(arm+"-trajectory",result);
        if(runFailure instanceof RuntimeException failure)throw failure;
        if(runFailure instanceof Error failure)throw failure;
        assertTrue(complete);assertTrue(Math.abs(algorithm.getSimuTime()-10)<=1e-9,"Original full horizon");
        assertEquals(48,channels.size());
        for(var channel:channels.entrySet()) {
            assertEquals(204,channel.getValue().size(),"All201 nominal points plus applicationPOST and off-output-grid clearPRE/POST");
            for(int k=0;k<=200;k++) {
                double requested=k*.05;assertTrue(channel.getValue().stream().anyMatch(p->Math.abs(p.time-requested)<=1e-9),channel.getKey()+" nominal time "+requested);
            }
            for(Point point:channel.getValue())assertTrue(Double.isFinite(point.time)&&Double.isFinite(point.value),channel.getKey());
        }
        for(var channel:channels.values())for(double boundary:new double[]{1.,1.07})
            assertEquals(2,channel.stream().filter(point->point.time()==boundary).count(),"Both original event sides");
        assertAbsentClassicalField(monitor.getMachEfdTable(),"EFD");
        assertAbsentClassicalField(monitor.getMachIfdTable(),"IFD");
        return result;
    }

    private static List<Map<String,Object>> roster(BaseDStabNetwork<?,?> net,boolean family)throws Exception {
        var result=new ArrayList<Map<String,Object>>();
        for(int bus=30;bus<=39;bus++){
            Machine machine=net.getMachine("Bus"+bus+"-mach1");assertNotNull(machine);assertTrue(machine.isActive());
            Class<?> expected=bus==39?(family?com.interpss.dstab.mach.family.FamilyIeeeVcGenclsMachine.class:com.interpss.dstab.mach.ieeevc.IeeeVcEConstMachine.class)
                    :(family?FamilyIeeeVcGenrouMachine.class:IeeeVcRoundRotorMachine.class);
            assertEquals(expected,machine.getClass());assertSame(machine,machine.getParentGen().getDynamicGenDevice());
            var row=new LinkedHashMap<String,Object>();row.put("id",machine.getId());row.put("machine",provenance(machine.getClass()));row.put("active",machine.isActive());row.put("machineNumbers",numbers(machine.getMachData()));
            if(bus==39){assertNull(machine.getExciter());assertNull(machine.getGovernor());assertTrue(machine.getControllerList().isEmpty());}
            else{
                assertEquals(family?Ieeet1Models.Controller.class:Ieee1968Type1Exciter.class,machine.getExciter().getClass());
                Class<?> governor=switch(bus){
                    case 30->family?com.interpss.dstab.controller.gov.gast.GastModels.Controller.class:com.interpss.dstab.controller.gov.gast.PsseGASTGasTurGovernor.class;
                    case 31,34,35->family?com.interpss.dstab.controller.gov.tgov1.Tgov1Models.Controller.class:com.interpss.dstab.controller.gov.tgov1.PsseTGov1SteamTurGovernor.class;
                    case 32,38->family?com.interpss.dstab.controller.gov.ieesgo.IeesgoModels.Controller.class:com.interpss.dstab.controller.gov.ieesgo.PsseIEESGOSteamTurGovernor.class;
                    default->family?TcdrModels.Controller.class:IeeeSteamTCDRGovernor.class;
                };
                assertEquals(governor,machine.getGovernor().getClass());assertEquals(2,machine.getControllerList().size());
                assertTrue(machine.getExciter().isActive());assertTrue(machine.getGovernor().isActive());
                assertSame(machine,machine.getExciter().getMachine());assertSame(machine,machine.getGovernor().getMachine());
                assertTrue(machine.getControllerList().contains(machine.getExciter()));assertTrue(machine.getControllerList().contains(machine.getGovernor()));
                row.put("exciter",provenance(machine.getExciter().getClass()));row.put("governor",provenance(machine.getGovernor().getClass()));
                row.put("exciterNumbers",numbers(machine.getExciter().getClass().getMethod("getData").invoke(machine.getExciter())));
                row.put("governorNumbers",numbers(machine.getGovernor().getClass().getMethod("getData").invoke(machine.getGovernor())));
            }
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
        add(result,"efd",m.getMachEfdTable(),DYNAMIC);add(result,"ifd",m.getMachIfdTable(),DYNAMIC);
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
    private static void assertAbsentClassicalField(Hashtable<String,Hashtable<Integer,StateMonitor.MonitorRecord>> table,String name){
        var values=table.get("Bus39-mach1");assertTrue(values==null||values.isEmpty(),"Classical39 has no native "+name+" channel; do not manufacture zero samples");
    }
    static Path inputRoot(){return OriginalIeee39OnlyGenProfile.inputRoot();}
    static void verifyInputs(Path root)throws Exception {
        var expected=Map.of("IEEE39bus_v30.raw","337969751311a922a4d1546a3649ba63a922ceaf56c3d49a883d2dde3abed46a",
                "IEEE39bus_v30.seq","eb3718ab7c3dbbd5c72e999d2116ba6fd08134f214c4d66ec8a689898472f998",
                "IEEE39bus.dyr","c837ae01536bb3992319e75695e8214e41bcd88afab4e11e16881c251856bf60");
        for(var entry:expected.entrySet())assertEquals(entry.getValue(),java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(root.resolve(entry.getKey())))),entry.getKey());
    }
    private static String bits(double value){return Long.toHexString(Double.doubleToRawLongBits(value));}
    static void save(String name,Object value)throws Exception {
        String selected=DynamicTestSettings.CONFIG.string("interpss.ieee39FullModelPort.evidence");
        if(selected==null||selected.isBlank())return;
        Path root=Path.of(selected);Files.createDirectories(root);
        String json=new com.google.gson.GsonBuilder().serializeSpecialFloatingPointValues().setPrettyPrinting().create().toJson(value);
        if(json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>16L*1024*1024)
            throw new IllegalStateException("Private evidence file exceeds16MiB budget");
        if(Files.getFileStore(root).getUsableSpace()<2L*1024*1024*1024)
            throw new IllegalStateException("Private evidence requires2GiB free-space reserve");
        Files.writeString(root.resolve(name+".json"),json);
    }
}
