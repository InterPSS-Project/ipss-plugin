package org.interpss.core.dstab;

import static org.junit.jupiter.api.Assertions.*;
import static org.interpss.core.dstab.OriginalIeee9Profile.*;

import java.util.ArrayList;
import java.util.Map;
import org.interpss.IpssCorePlugin;
import org.junit.jupiter.api.Test;

/** Original retained Native/Family port gate; shared fixture preserves the
 * original receiving, owners, channels and acceptance checks. */
public class OriginalIeee9NativeFamilyPortTest {
    @Test public void originalFiveMillisecondFifteenSecondLgProfilePreservesThirtyChannelsAcrossDistinctOwners() throws Exception {
        IpssCorePlugin.init();
        Arm nativeArm=run(false);Arm familyArm=run(true);
        var differences=new ArrayList<Map<String,Object>>();
        assertEquals(30,nativeArm.channels().size());assertEquals(nativeArm.channels().keySet(),familyArm.channels().keySet());
        for(String channel:nativeArm.channels().keySet()) {
            var a=nativeArm.channels().get(channel);var b=familyArm.channels().get(channel);
            if(a.size()!=b.size())differences.add(Map.of("channel",channel,"kind","point-count","native",a.size(),"family",b.size()));
            for(int k=0;k<Math.min(a.size(),b.size());k++) {
                Point x=a.get(k),y=b.get(k);
                if(x.index()!=y.index()||!x.timeBits().equals(y.timeBits())||!x.valueBits().equals(y.valueBits())||x.measured()!=y.measured())
                    differences.add(Map.of("channel",channel,"position",k,"native",x,"family",y));
            }
        }
        save("port-comparison",Map.of("native",nativeArm.metadata(),"family",familyArm.metadata(),
                "channels",30,"differences",differences,"claim","retained native versus actual Family port, not new-engine physical qualification"));
        assertTrue(differences.isEmpty(),"Original native/trueFamily raw-bit port differences: "+differences.size());
    }

}
