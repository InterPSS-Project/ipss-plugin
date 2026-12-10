package org.interpss.core.dstab;

import com.interpss.dstab.algo.DynamicSimuAlgorithm;
import com.interpss.dstab.svc.Svsmo3t2Model;

/** Retained native captures encode one controller advance per network interval.
 * This explicit diagnostic setting does not change the production default.
 */
final class Svsmo3t2TestResolution {
    private Svsmo3t2TestResolution() { }
    static void retainSourceResolution(DynamicSimuAlgorithm algorithm) {
        for (var bus : algorithm.getNetwork().getBusList())
            for (var device : bus.getDynamicBusDeviceList())
                if (device instanceof Svsmo3t2Model model) { JavaFirstSvsmo3t2Ownership.check(model); model.setLocalStepCount(1); }
    }
}
