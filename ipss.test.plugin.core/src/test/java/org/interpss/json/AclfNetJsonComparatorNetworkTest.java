package org.interpss.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Predicate;

import org.apache.commons.math3.complex.Complex;
import org.interpss.CorePluginTestSetup;
import org.interpss.util.AclfNetJsonComparator;
import org.junit.jupiter.api.Test;

import com.interpss.core.CoreObjectFactory;
import com.interpss.core.aclf.AclfBranchCode;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.state.aclf.AclfNetworkState;

class AclfNetJsonComparatorNetworkTest extends CorePluginTestSetup {
    @Test
    void reorderedEntitiesPreserveJsonSemanticsAndSourceState() throws Exception {
        AclfNetwork first = network(200, false), second = network(200, true);
        String before = new AclfNetworkState(first).toString();
        assertComparison(true, first, second, path -> true, 1e-12);
        assertEquals(before, new AclfNetworkState(first).toString());
    }

    @Test
    void lateEntityDifferencesAndPathFiltersArePreserved() throws Exception {
        AclfNetwork first = network(200, false), second = network(200, true);
        second.getBus("Bus199").setName("changed final entity");
        assertComparison(false, first, second, path -> true, 1e-12);
        assertComparison(true, first, second,
                path -> !path.equals("/busAry[Bus199]/name"), 1e-12);
        assertComparison(true, first, second, path -> !path.equals("/busAry"), 1e-12);
        assertComparison(true, first, second, path -> !path.isEmpty(), 1e-12);
    }

    @Test
    void numericToleranceAndMissingEntitiesArePreserved() throws Exception {
        AclfNetwork first = network(200, false), second = network(200, true);
        second.getBus("Bus199").setVoltage(new Complex(1.00005, 0.0));
        assertComparison(true, first, second, path -> true, 1e-4);
        assertComparison(false, first, second, path -> true, 1e-6);
        assertComparison(false, first, network(199, false), path -> true, 1e-12);
    }

    @Test
    void nonfiniteStateValuesRetainExistingJsonSemantics() throws Exception {
        AclfNetwork first = network(3, false), second = network(3, true);
        first.getBus("Bus2").setVoltage(new Complex(Double.NaN, 0.0));
        assertComparison(false, first, second, path -> true, 1e-12);
        second.getBus("Bus2").setVoltage(new Complex(Double.NaN, 0.0));
        assertComparison(true, first, second, path -> true, 1e-12);
    }

    private static void assertComparison(boolean expected, AclfNetwork first,
            AclfNetwork second, Predicate<String> filter, double tolerance) {
        String left = new AclfNetworkState(first).toString();
        String right = new AclfNetworkState(second).toString();
        assertEquals(expected, new AclfNetJsonComparator("tree reference", filter, tolerance)
                .compareJson(left, right));
        assertEquals(expected, new AclfNetJsonComparator("network comparison", filter, tolerance)
                .compareJson(first, second));
    }

    private static AclfNetwork network(int count, boolean reverse) throws Exception {
        AclfNetwork network = CoreObjectFactory.createAclfNetwork();
        network.setName("JSON comparison fixture");
        for (int index = 0; index < count; index++) {
            int number = reverse ? count - index - 1 : index;
            var bus = CoreObjectFactory.createAclfBus("Bus" + number, network).orElseThrow();
            bus.setNumber(number + 1);
            bus.setBaseVoltage(110000.0);
            bus.setVoltage(Complex.ONE);
        }
        for (int index = 0; index < 2; index++) {
            int number = reverse ? 1 - index : index;
            var branch = CoreObjectFactory.createAclfBranch("1", network);
            branch.setBranchCode(AclfBranchCode.LINE);
            branch.setZ(new Complex(0.01, 0.1));
            network.addBranch(branch, "Bus" + number, "Bus" + (number + 1), "1");
        }
        return network;
    }
}
