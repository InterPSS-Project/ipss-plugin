package org.interpss.plugin.piecewise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import org.apache.commons.math3.complex.Complex;
import org.apache.commons.math3.linear.Array2DRowFieldMatrix;
import org.apache.commons.math3.linear.ArrayFieldVector;
import org.apache.commons.math3.linear.FieldLUDecomposition;
import org.interpss.CorePluginFactory;
import org.interpss.fadapter.IpssFileAdapter;
import org.interpss.piecewise.algo.impl.PiecewiseAlgoPosImpl;
import org.junit.jupiter.api.Test;

import com.interpss.algo.subAreaNet.base.BaseCuttingBranch;
import com.interpss.algo.subAreaNet.seqPos.CuttingBranchPos;
import com.interpss.algo.subAreaNet.seqPos.SubAreaPos;
import com.interpss.algo.subAreaNet.seqPos.SubNetworkPos;
import com.interpss.algo.subAreaNet.seqPos.impl.SubAreaPosProcessorImpl;
import com.interpss.algo.subAreaNet.seqPos.impl.SubNetworkPosProcessorImpl;
import com.interpss.core.LoadflowAlgoObjectFactory;
import com.interpss.core.aclf.AclfBranch;
import com.interpss.core.aclf.AclfBus;
import com.interpss.core.aclf.AclfLoadCode;
import com.interpss.core.aclf.AclfNetwork;
import com.interpss.core.net.BranchBusSide;

/** Compare sparse and partitioned solves with independently assembled dense equations. */
public class IEEE14TestAclfNetPiesewise extends PiecewiseAlgoTestSetup {
    private static final double TOL = 1.0e-10;
    private final Map<String, Complex> injection = new LinkedHashMap<>();
    private final Function<AclfBus, Complex> injCurFunc = bus -> injection.get(bus.getId());

    @Test
    public void testCase1() throws Exception {
        AclfNetwork net = getTestNet();
        Map<String, Complex> expected = denseSolution(net);
        var y = net.formYMatrix();
        for (AclfBus bus : net.getBusList()) y.setBi(injCurFunc.apply(bus), bus.getSortNumber());
        y.solveEqn(TOL);
        for (AclfBus bus : net.getBusList())
            assertComplex(expected.get(bus.getId()), y.getX(bus.getSortNumber()), bus.getId());
    }

    @Test
    public void testCase2() throws Exception { manualPartition(false); }

    @Test
    public void testCase4() throws Exception { manualPartition(true); }

    private void manualPartition(boolean threeAreas) throws Exception {
        AclfNetwork net = getTestNet();
        Map<String, Complex> expected = denseSolution(net);
        var algo = new PiecewiseAlgoPosImpl<SubAreaPos>(net);
        algo.getSubAreaNetList().add(new SubAreaPos(1, new String[]{"4", "5"}));
        algo.getSubAreaNetList().add(new SubAreaPos(2, threeAreas
                ? new String[]{"71", "91", "61", "9", "13"} : new String[]{"71", "91", "61"}));
        if (threeAreas) algo.getSubAreaNetList().add(new SubAreaPos(3, new String[]{"14"}));
        for (AclfBus bus : net.getBusList()) {
            String id = bus.getId();
            bus.setSubAreaFlag(Arrays.asList("1", "2", "3", "4", "5").contains(id)
                    ? 1 : threeAreas && id.equals("14") ? 3 : 2);
        }
        CuttingBranchPos[] cuts = cuts(threeAreas);
        for (CuttingBranchPos cut : cuts) {
            AclfBranch branch = net.getBranch(cut.getBranchId());
            cut.setFromSubAreaFlag(branch.getFromBus().getSubAreaFlag());
            cut.setToSubAreaFlag(branch.getToBus().getSubAreaFlag());
            branch.setStatus(false);
        }
        verifyPartition(net, algo, cuts, expected);
    }

    @Test
    public void testCase2_1() throws Exception { automaticPartition(false); }

    @Test
    public void testCase4_1() throws Exception { automaticPartition(true); }

    private void automaticPartition(boolean threeAreas) throws Exception {
        AclfNetwork net = getTestNet();
        Map<String, Complex> expected = denseSolution(net);
        var proc = new SubAreaPosProcessorImpl<SubAreaPos>(net, cuts(threeAreas));
        proc.processSubAreaNet();
        verifyPartition(net, new PiecewiseAlgoPosImpl<SubAreaPos>(net, proc.getSubAreaNetList()),
                proc.getCuttingBranches(), expected);
    }

    @Test
    public void testCase2_2() throws Exception {
        AclfNetwork net = getTestNet();
        Map<String, Complex> expected = denseSolution(net);
        var proc = new SubNetworkPosProcessorImpl<SubNetworkPos>(net, new CuttingBranchPos[]{
                new CuttingBranchPos("4->71(1)", BranchBusSide.TO_SIDE),
                new CuttingBranchPos("4->91(1)", BranchBusSide.TO_SIDE),
                new CuttingBranchPos("5->61(1)", BranchBusSide.TO_SIDE)});
        proc.setIncludeCutBranchInSubNet(false);
        proc.processSubAreaNet();
        verifyPartition(net, new PiecewiseAlgoPosImpl<SubNetworkPos>(net, proc.getSubAreaNetList()),
                proc.getCuttingBranches(), expected);
    }

    private void verifyPartition(AclfNetwork net, PiecewiseAlgoPosImpl<?> algo,
            BaseCuttingBranch<Complex>[] cuts, Map<String, Complex> expected) throws Exception {
        Map<String, Complex> openCircuit = denseSolution(net);
        algo.buildNortonEquivNet(injCurFunc);
        for (AclfBus bus : net.getBusList())
            assertComplex(openCircuit.get(bus.getId()),
                    algo.getBusVoltage(bus.getSubAreaFlag()).get(bus.getId()), "open " + bus.getId());
        algo.calculateCuttingBranchCurrent(cuts);
        for (BaseCuttingBranch<Complex> cut : cuts) {
            AclfBranch branch = net.getBranch(cut.getBranchId());
            // Y-entry accessors return zero for an open branch; evaluate only the
            // reference terminal current with the original connection restored.
            branch.setStatus(true);
            Complex current;
            try {
                current = branch.yff().multiply(expected.get(branch.getFromBus().getId()))
                        .add(branch.yft().multiply(expected.get(branch.getToBus().getId())));
            } finally {
                branch.setStatus(false);
            }
            assertComplex(current, cut.getCurrent(), cut.getBranchId());
        }
        algo.calcuateSubAreaNetVoltage(cuts);
        for (AclfBus bus : net.getBusList())
            assertComplex(expected.get(bus.getId()),
                    algo.getBusVoltage(bus.getSubAreaFlag()).get(bus.getId()), "closed " + bus.getId());
    }

    private static CuttingBranchPos[] cuts(boolean threeAreas) {
        return Arrays.stream(threeAreas
                    ? new String[]{"4->71(1)", "4->91(1)", "5->61(1)", "9->14(1)", "14->13(1)"}
                    : new String[]{"4->71(1)", "4->91(1)", "5->61(1)"})
                    .map(CuttingBranchPos::new).toArray(CuttingBranchPos[]::new);
    }

    private AclfNetwork getTestNet() throws Exception {
        AclfNetwork net = CorePluginFactory.getFileAdapter(IpssFileAdapter.FileFormat.IpssInternal)
                .load("testData/ipssdata/Ieee14-1.ipssdat").getAclfNet();
        assertEquals(17, net.getBusList().size());
        assertEquals(23, net.getBranchList().size());
        var lf = LoadflowAlgoObjectFactory.createLoadflowAlgorithm(net);
        lf.setTolerance(1.0e-10);
        assertTrue(lf.loadflow());
        for (AclfBus bus : net.getBusList()) {
            if (bus.isLoad()) bus.setLoadCode(AclfLoadCode.CONST_Z);
        }
        assertTrue(lf.loadflow());
        // S = V conjugate(I). Freeze the source currents before opening tie lines.
        for (AclfBus bus : net.getBusList()) injection.put(bus.getId(), bus.isGen()
                ? bus.calNetGenResults().divide(bus.getVoltage()).conjugate() : Complex.ZERO);
        return net;
    }

    private Map<String, Complex> denseSolution(AclfNetwork net) {
        var buses = net.getBusList();
        int n = buses.size();
        Map<String, Integer> index = new LinkedHashMap<>();
        Complex[][] matrix = new Complex[n][n];
        Complex[] rhs = new Complex[n];
        for (int i = 0; i < n; i++) {
            Arrays.fill(matrix[i], Complex.ZERO);
            AclfBus bus = buses.get(i);
            index.put(bus.getId(), i);
            matrix[i][i] = bus.getShuntY().add(bus.isConstZLoad()
                    ? bus.calNetLoadResults().conjugate() : Complex.ZERO);
            rhs[i] = injection.get(bus.getId());
        }
        for (AclfBranch branch : net.getBranchList()) if (branch.isActive()) {
            int f = index.get(branch.getFromBus().getId()), t = index.get(branch.getToBus().getId());
            matrix[f][f] = matrix[f][f].add(branch.yff());
            matrix[f][t] = matrix[f][t].add(branch.yft());
            matrix[t][f] = matrix[t][f].add(branch.ytf());
            matrix[t][t] = matrix[t][t].add(branch.ytt());
        }
        var y = new Array2DRowFieldMatrix<Complex>(matrix);
        var result = new FieldLUDecomposition<Complex>(y).getSolver().solve(new ArrayFieldVector<Complex>(rhs));
        var residual = y.operate(result).subtract(new ArrayFieldVector<Complex>(rhs));
        Map<String, Complex> values = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            assertEquals(0.0, residual.getEntry(i).abs(), TOL, "dense KCL " + buses.get(i).getId());
            values.put(buses.get(i).getId(), result.getEntry(i));
        }
        return values;
    }

    private static void assertComplex(Complex expected, Complex actual, String label) {
        assertEquals(0.0, expected.subtract(actual).abs(), TOL, label);
    }
}
