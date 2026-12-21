package org.interpss.core.dstab;
import org.interpss.test.DynamicTestSettings;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import org.apache.commons.math3.complex.Complex;
import org.interpss.IpssCorePlugin;
import org.interpss.fadapter.psse.PSSEMultiFileLoader;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interpss.dstab.algo.DynamicSimuMethod;
import com.interpss.dstab.common.DStabOutSymbol;
import com.interpss.dstab.controller.equation.DynModelSelector;
import com.interpss.dstab.mach.Machine;
import com.interpss.dstab.mach.impl.DynamicMachineImpl;

/** Source observation contract only. Terminal-voltage counterfactuals do not
 * claim to be an independent whole-network trajectory. No dynamic step runs. */
public class Ieee9ReactiveObservationContractTest {
    private record Frame(com.interpss.dstab.BaseDStabNetwork<?,?> network,
            com.interpss.dstab.algo.DynamicSimuAlgorithm algorithm) { }

    @Test public void freshElectricalObservationDoesNotPublishCachedReactivePowerAtZeroTime()throws Exception {
        Frame frame=initialized();var evidence=new ArrayList<Map<String,Object>>();
        for(int n=1;n<=3;n++) {
            Machine m=frame.network.getMachine("Bus"+n+"-mach1");var bus=m.getDStabBus();
            var states=rotorStates(m);double cached=m.getQGen(),time=frame.algorithm.getSimuTime();
            Complex original=bus.getVoltage();double oldPhysical=terminalQ(m);
            // Fixed dyadic values declared before execution; no result fitting.
            Complex changed=original.multiply(new Complex(.8125,.09375));bus.setVoltage(changed);
            Complex freshNorton=m.getIgen();double freshPhysical=terminalQ(m);
            assertTrue(Math.abs(freshPhysical-oldPhysical)>1e-3,"Witness actual electrical change");
            assertEquals(Double.doubleToRawLongBits(cached),Double.doubleToRawLongBits(m.getQGen()),"Fresh Norton read holds cached Q");
            var scalar=((DynamicMachineImpl)m).getScalarStates(frame.network.getMachine("Bus2-mach1"));
            assertEquals(Double.doubleToRawLongBits(cached),Double.doubleToRawLongBits((double)scalar.get(DStabOutSymbol.OUT_SYMBOL_MACH_Q)),"Source scalar output holds Q at zero-time boundary");
            assertEquals(states,rotorStates(m),"Electrical read must not integrate rotor states");assertEquals(time,frame.algorithm.getSimuTime());
            // Source corrector order: updateAttributes(false) runs BEFORE the
            // following final network voltage/current observation.
            assertTrue(m.updateAttributes(false));double exact=terminalQ(m);
            assertEquals(Double.doubleToRawLongBits(exact),Double.doubleToRawLongBits(m.getQGen()),"False writes exact current VI Q");
            double stageQ=m.getQGen();bus.setVoltage(original.multiply(new Complex(.9375,-.0625)));
            double finalPhysical=terminalQ(m);m.getIgen();
            assertTrue(Math.abs(finalPhysical-stageQ)>1e-3,"Final-voltage witness");
            assertEquals(Double.doubleToRawLongBits(stageQ),Double.doubleToRawLongBits(m.getQGen()),"Final solve electrical observation does not republish stage Q");
            assertEquals(states,rotorStates(m));assertEquals(time,frame.algorithm.getSimuTime());
            evidence.add(Map.of("id",m.getId(),"cachedBefore",cached,"freshPhysicalQ",freshPhysical,
                    "stageCache",stageQ,"finalPhysicalQ",finalPhysical,"nortonReal",freshNorton.getReal(),
                    "nortonImag",freshNorton.getImaginary(),"rotorStatesUnchanged",true,"time",time));
        }
        save("native-reactive-cache-contract",evidence);
    }

    @Test public void explicitNetworkChangeAveragingIsSeparateFromFalseStagePublication()throws Exception {
        Frame frame=initialized();var evidence=new ArrayList<Map<String,Object>>();
        for(int n=1;n<=3;n++) {
            Machine m=frame.network.getMachine("Bus"+n+"-mach1");var states=rotorStates(m);double before=m.getQGen();
            m.getDStabBus().setVoltage(m.getDStabBus().getVoltage().multiply(new Complex(.875,.125)));
            double physical=terminalQ(m),expected=.5*(before+physical);assertTrue(Math.abs(physical-before)>1e-3);
            assertTrue(m.updateAttributes(true));assertEquals(Double.doubleToRawLongBits(expected),Double.doubleToRawLongBits(m.getQGen()),"True branch averages old and fresh Q exactly");
            double average=m.getQGen();assertTrue(m.updateAttributes(false));
            assertEquals(Double.doubleToRawLongBits(terminalQ(m)),Double.doubleToRawLongBits(m.getQGen()),"False separately publishes fresh Q");
            assertEquals(states,rotorStates(m));assertEquals(0.,frame.algorithm.getSimuTime());
            evidence.add(Map.of("id",m.getId(),"old",before,"fresh",physical,"trueAverage",average,"falseFresh",m.getQGen()));
        }
        save("native-reactive-true-false-contract",evidence);
    }
    private static double terminalQ(Machine m){Complex voltage=m.getDStabBus().getVoltage();Complex terminal=m.getIgen().subtract(voltage.multiply(m.getYgen()));return voltage.multiply(terminal.conjugate()).getImaginary()/m.getRating();}
    private static Map<String,Long> rotorStates(Machine m)throws Exception {
        var out=new TreeMap<String,Long>();
        for(String getter:List.of("getAngle","getSpeed","getEq1","getPsikd","getPsiq11","getEd1","getPsikq"))
            try{Method method=m.getClass().getMethod(getter);out.put(getter,Double.doubleToRawLongBits((double)method.invoke(m)));}
            catch(NoSuchMethodException absent){if(!getter.equals("getEd1")&&!getter.equals("getPsikq"))throw absent;}
        assertTrue(out.size()>=5);return Map.copyOf(out);
    }
    private static Frame initialized()throws Exception {
        IpssCorePlugin.init();Path inputs=Path.of(DynamicTestSettings.CONFIG.string("interpss.ieee9QContract.inputs","testData/adpter/psse/v30/IEEE9Bus"));
        verify(inputs,"ieee9.raw","c98dfec8d119ae2634a05e1125ac3161a5ef2c3a6212b8eb41cec0483e2b2945");
        verify(inputs,"ieee9.seq","f322518bfb92a11130884aac9b7448d7930b7d170962290ffd0168a8ec3ebdbf");
        verify(inputs,"ieee9_dyn_fullModel_v33.dyr","cea054f8de5a57a9fa8a279b5eb5ad9d2c5e0838b0e3e20c2782fcd13ec730dd");
        var selector=DynModelSelector.legacy();for(String key:List.of("IEEEVC_GENROU","IEEEVC_SALIENT","IEEET1","TCDR"))selector.use(key,DynModelSelector.Implementation.LEGACY);
        var loader=new PSSEMultiFileLoader().setDynamicModelSelector(selector);String root=inputs.toAbsolutePath()+java.io.File.separator;
        var context=loader.loadDStab(root+"ieee9.raw",root+"ieee9.seq",root+"ieee9_dyn_fullModel_v33.dyr");
        assertTrue(loader.getLastDynamicImportReport().isStrictlyComplete());assertEquals(9,loader.getLastDynamicImportReport().totalRecordCount());
        var algorithm=context.getDynSimuAlgorithm();assertTrue(algorithm.getAclfAlgorithm().loadflow());
        algorithm.setSimuMethod(DynamicSimuMethod.MODIFIED_EULER);algorithm.setSimuStepSec(.005);algorithm.setTotalSimuTimeSec(15);
        var monitor=new com.interpss.dstab.cache.StateMonitor();
        monitor.addGeneratorStdMonitor(new String[]{"Bus1-mach1","Bus2-mach1","Bus3-mach1"});
        monitor.addBusStdMonitor(new String[]{"Bus5","Bus4","Bus1"});algorithm.setSimuOutputHandler(monitor);algorithm.setOutPutPerSteps(5);
        algorithm.setRefMachine(context.getDStabilityNet().getMachine("Bus2-mach1"));assertTrue(algorithm.initialization());assertEquals(0.,algorithm.getSimuTime());
        return new Frame(context.getDStabilityNet(),algorithm);
    }
    private static void verify(Path root,String name,String expected)throws Exception {
        String actual=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(root.resolve(name))));
        assertEquals(expected,actual,"Unchanged original input "+name);
    }
    /** Optional private diagnostic export; ordinary test runs create no files. */
    private static void save(String name,Object value)throws Exception {
        String selected=DynamicTestSettings.CONFIG.string("interpss.ieee9QContract.evidence");if(selected==null||selected.isBlank())return;
        Path root=Path.of(selected);Files.createDirectories(root);
        byte[] bytes=new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsBytes(value);
        if(bytes.length>16*1024*1024)throw new IllegalStateException("Bounded diagnostic export exhausted");
        if(Files.getFileStore(root).getUsableSpace()<2L*1024*1024*1024)throw new IllegalStateException("Diagnostic disk reserve unavailable");
        Files.write(root.resolve(name+".json"),bytes);
    }
}
