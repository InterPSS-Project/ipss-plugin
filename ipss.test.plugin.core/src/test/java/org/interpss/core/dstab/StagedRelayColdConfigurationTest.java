package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.interpss.dstab.*;
import com.interpss.dstab.relay.model.*;
import org.interpss.dstab.relay.*;

/** Actual Plugin adapters expose immutable entered metadata without receiving or actions.
 * Block mapping: docs/dynamic-models/java-first-staged-load-relay-cold-source.md. */
public class StagedRelayColdConfigurationTest {
    private static StagedLoadSheddingRelayData data(){return new StagedLoadSheddingRelayData(java.util.Collections.nCopies(5,new LoadSheddingStage(59,.1,.02,.25)),true);}
    /** Exact raw initialized-or-cold timer/latch memory; no output or state callback. */
    private static java.util.List<String> history(AbstractStagedLoadSheddingRelayModel relay)throws Exception {
        var result=new java.util.ArrayList<String>();
        for(Class<?> type=relay.getClass();type!=null&&type!=Object.class;type=type.getSuperclass())
            for(var field:type.getDeclaredFields()) {
                if(java.lang.reflect.Modifier.isStatic(field.getModifiers()))continue;
                Class<?> valueType=field.getType();
                if(valueType==double.class||valueType==boolean.class||valueType==long.class||valueType==double[].class||valueType==boolean[].class) {
                    field.setAccessible(true);Object value=field.get(relay);String key=type.getName()+"."+field.getName();
                    if(value instanceof Double v)result.add(key+"="+Long.toHexString(Double.doubleToRawLongBits(v)));
                    else if(value instanceof double[] values)for(int k=0;k<values.length;k++)result.add(key+"["+k+"]="+Long.toHexString(Double.doubleToRawLongBits(values[k])));
                    else if(value instanceof boolean[] values)for(int k=0;k<values.length;k++)result.add(key+"["+k+"]="+values[k]);
                    else result.add(key+"="+value);
                }
            }
        return java.util.List.copyOf(result);
    }
    @Test void actualFrequencyAdapterKeepsAllGeneratorOrderAndColdHistory()throws Exception {
        var net=DStabObjectFactory.createDStabilityNetwork();DStabBus bus=(DStabBus)DStabObjectFactory.createDStabBus("A",net).orElseThrow();
        var first=DStabObjectFactory.createDStabGen("1");var second=DStabObjectFactory.createDStabGen("2");bus.getContributeGenList().add(first);bus.getContributeGenList().add(second);second.setStatus(false);
        var relay=new Lds3blRelayModel(bus,"#",data(),bus,"-1",.04);var before=history(relay);var d=relay.coldConfiguration();
        assertEquals(StagedLoadSheddingSource.Metric.FREQUENCY_HZ,d.metric());assertTrue(d.wildcard());assertEquals("#",d.loadId());assertSame(bus,d.host());assertSame(relay.getData(),d.data());
        assertEquals(List.of(first,second),d.generatorTransfer().generators());assertSame(first,d.generatorTransfer().generators().get(0));assertSame(second,d.generatorTransfer().generators().get(1));assertEquals(.04,d.generatorTransfer().breakerTime());
        assertThrows(UnsupportedOperationException.class,()->d.generatorTransfer().generators().clear());assertEquals(before,history(relay));assertFalse(relay.isTransferOperated());assertTrue(first.isActive());assertFalse(second.isActive());
        var exact=new Lds3blRelayModel(bus,"1",data(),bus,"2",-.01).coldConfiguration();assertFalse(exact.wildcard());assertSame(second,exact.generatorTransfer().generators().getFirst());assertEquals(-.01,exact.generatorTransfer().breakerTime());
        var absent=new Lds3blRelayModel(bus,"1",data(),null,null,-.08).coldConfiguration();assertNull(absent.generatorTransfer().bus());assertNull(absent.generatorTransfer().generatorId());assertEquals(-.08,absent.generatorTransfer().breakerTime());
    }
    @Test void actualVoltageAdapterKeepsBranchSlotsAndRejectsForeignIdentityCold()throws Exception {
        var net=DStabObjectFactory.createDStabilityNetwork();DStabBus bus=(DStabBus)DStabObjectFactory.createDStabBus("A",net).orElseThrow();DStabObjectFactory.createDStabBus("B",net);
        var line=DStabObjectFactory.createDStabBranch("A","B",net);var relay=new Lvs3blRelayModel(bus,"exact",data(),line,.03,null,.09);
        var before=history(relay);var d=relay.coldConfiguration();assertEquals(StagedLoadSheddingSource.Metric.VOLTAGE_PU,d.metric());assertFalse(d.wildcard());assertNull(d.generatorTransfer());
        assertSame(line,d.branchTransfers().get(0).branch());assertEquals(.03,d.branchTransfers().get(0).breakerTime());assertNull(d.branchTransfers().get(1).branch());assertEquals(.09,d.branchTransfers().get(1).breakerTime());assertEquals(before,history(relay));assertTrue(line.isActive());
        var foreign=DStabObjectFactory.createDStabilityNetwork();DStabObjectFactory.createDStabBus("A",foreign);DStabObjectFactory.createDStabBus("B",foreign);var wrong=DStabObjectFactory.createDStabBranch("A","B",foreign);
        assertThrows(IllegalArgumentException.class,()->new Lvs3blRelayModel(bus,"1",data(),wrong,0,null,0).coldConfiguration());
        assertEquals(-.1,new Lvs3blRelayModel(bus,"1",data(),line,-.1,null,-.2).coldConfiguration().branchTransfers().get(0).breakerTime());
        assertEquals(-.2,new Lvs3blRelayModel(bus,"1",data(),line,-.1,null,-.2).coldConfiguration().branchTransfers().get(1).breakerTime());
    }
}
