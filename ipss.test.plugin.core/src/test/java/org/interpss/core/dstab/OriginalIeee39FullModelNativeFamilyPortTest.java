package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static org.interpss.core.dstab.OriginalIeee39FullModelProfile.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.interpss.IpssCorePlugin;
import org.junit.jupiter.api.Test;

/** Exact port parity for the original IEEE39 FullModel workflow. Native and
 * Family owners are distinct before initialization. No physical-arm claim. */
public class OriginalIeee39FullModelNativeFamilyPortTest {
    @Test public void originalFullModelFiveMillisecondTenSecondProfilePreservesAllFortyEightActualChannels()throws Exception {
        IpssCorePlugin.init();
        Arm nativeArm=run(false);Arm familyArm=run(true);
        @SuppressWarnings("unchecked") var nativeRoster=(List<Map<String,Object>>)nativeArm.metadata().get("coldRoster");
        @SuppressWarnings("unchecked") var familyRoster=(List<Map<String,Object>>)familyArm.metadata().get("coldRoster");
        assertEquals(10,nativeRoster.size());assertEquals(10,familyRoster.size());
        for(int row=0;row<10;row++){
            assertEquals(nativeRoster.get(row).get("id"),familyRoster.get(row).get("id"));
            for(String key:List.of("machineNumbers","exciterNumbers","governorNumbers"))
                assertEquals(nativeRoster.get(row).get(key),familyRoster.get(row).get(key),"Original cold entered data "+row+"/"+key);
        }
        assertEquals(48,nativeArm.channels().size());
        assertEquals(nativeArm.channels().keySet(),familyArm.channels().keySet());
        var difference=differences(nativeArm.channels(),familyArm.channels());
        save("port-comparison",Map.of("native",nativeArm.metadata(),"family",familyArm.metadata(),"channels",48,
                "differences",difference,"claim","retained native versus distinct Family port; physical qualification pending"));
        assertTrue(difference.isEmpty(),"Original native/Family bit/time/index/measured differences: "+difference.size());
        // Counterfactual changes a detached copy only: no reference data or
        // original numerical result is edited and no simulation is repeated.
        var injected=new TreeMap<>(familyArm.channels());
        String key=injected.firstKey();var original=injected.get(key);var copy=new ArrayList<>(original);
        Point point=copy.get(0);double changed=Math.nextUp(point.value());
        copy.set(0,new Point(point.index(),point.time(),changed,point.timeBits(),Long.toHexString(Double.doubleToRawLongBits(changed)),point.measured()));
        injected.put(key,List.copyOf(copy));
        assertEquals(1,differences(nativeArm.channels(),injected).size(),"One raw-value corruption must reject");
        assertSame(original,familyArm.channels().get(key));
        assertTrue(differences(nativeArm.channels(),familyArm.channels()).isEmpty(),"Accepted originals remain untouched");
    }
    private static List<Map<String,Object>> differences(Map<String,List<Point>> a,Map<String,List<Point>> b){
        var result=new ArrayList<Map<String,Object>>();
        if(!a.keySet().equals(b.keySet()))result.add(Map.of("kind","channel-set","native",a.keySet(),"family",b.keySet()));
        for(String channel:a.keySet()){
            var x=a.get(channel);var y=b.get(channel);
            if(y==null)continue;
            if(x.size()!=y.size())result.add(Map.of("channel",channel,"kind","point-count","native",x.size(),"family",y.size()));
            for(int k=0;k<Math.min(x.size(),y.size());k++){
                Point p=x.get(k),q=y.get(k);
                if(p.index()!=q.index()||!p.timeBits().equals(q.timeBits())||!p.valueBits().equals(q.valueBits())||p.measured()!=q.measured())
                    result.add(Map.of("channel",channel,"position",k,"native",p,"family",q));
            }
        }
        return result;
    }
}
